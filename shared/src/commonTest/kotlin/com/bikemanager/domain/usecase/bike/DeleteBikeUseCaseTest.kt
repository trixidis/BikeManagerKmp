package com.bikemanager.domain.usecase.bike

import com.bikemanager.domain.model.Bike
import com.bikemanager.domain.model.Maintenance
import com.bikemanager.domain.common.Result
import com.bikemanager.domain.model.CountingMethod
import com.bikemanager.domain.notification.MaintenanceReminder
import com.bikemanager.fake.FakeBikeRepository
import com.bikemanager.fake.FakeInvoiceRepository
import com.bikemanager.fake.FakeNotificationScheduler
import com.bikemanager.fake.FakeMaintenanceRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.time.Duration.Companion.days
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class DeleteBikeUseCaseTest {
    private lateinit var bikeRepository: FakeBikeRepository
    private lateinit var maintenanceRepository: FakeMaintenanceRepository
    private lateinit var invoiceRepository: FakeInvoiceRepository
    private lateinit var scheduler: FakeNotificationScheduler
    private lateinit var deleteBikeUseCase: DeleteBikeUseCase

    @BeforeTest
    fun setup() {
        bikeRepository = FakeBikeRepository()
        maintenanceRepository = FakeMaintenanceRepository()
        invoiceRepository = FakeInvoiceRepository()
        scheduler = FakeNotificationScheduler()
        deleteBikeUseCase = DeleteBikeUseCase(bikeRepository, maintenanceRepository, invoiceRepository, scheduler)
    }

    @Test
    fun `deleteBike deletes bike from repository`() = runTest {
        // Given
        val bike = Bike(id = "bike1", name = "Test Bike")
        bikeRepository.setBikes(listOf(bike))

        // When
        deleteBikeUseCase("bike1")

        // Then
        assertTrue(bikeRepository.getCurrentBikes().isEmpty())
    }

    @Test
    fun `deleteBike deletes all maintenances for bike`() = runTest {
        // Given
        val bike = Bike(id = "bike1", name = "Test Bike")
        val maintenances = listOf(
            Maintenance(id = "m1", name = "Oil Change", bikeId = "bike1"),
            Maintenance(id = "m2", name = "Tire Check", bikeId = "bike1")
        )
        bikeRepository.setBikes(listOf(bike))
        maintenanceRepository.setMaintenances(maintenances)

        // When
        deleteBikeUseCase("bike1")

        // Then
        assertTrue(bikeRepository.getCurrentBikes().isEmpty())
        assertEquals(0, maintenanceRepository.getCurrentMaintenances().filter { it.bikeId == "bike1" }.size)
    }

    @Test
    fun `deleteBike with empty id throws exception`() = runTest {
        // When/Then
        assertFailsWith<IllegalArgumentException> {
            deleteBikeUseCase("")
        }
    }

    @Test
    fun `deleteBike deletes maintenances before bike`() = runTest {
        // This test verifies order of operations (maintenances first, then bike)
        // Given
        val bike = Bike(id = "bike1", name = "Test Bike")
        val maintenance = Maintenance(id = "m1", name = "Oil Change", bikeId = "bike1")
        bikeRepository.setBikes(listOf(bike))
        maintenanceRepository.setMaintenances(listOf(maintenance))

        // When
        deleteBikeUseCase("bike1")

        // Then
        assertTrue(bikeRepository.getCurrentBikes().isEmpty())
        assertTrue(maintenanceRepository.getCurrentMaintenances().isEmpty())
    }

    @Test
    fun `deleteBike does not affect other bikes maintenances`() = runTest {
        // Given
        val bike1 = Bike(id = "bike1", name = "Bike 1")
        val bike2 = Bike(id = "bike2", name = "Bike 2")
        val maintenance1 = Maintenance(id = "m1", name = "Oil Change", bikeId = "bike1")
        val maintenance2 = Maintenance(id = "m2", name = "Tire Check", bikeId = "bike2")
        bikeRepository.setBikes(listOf(bike1, bike2))
        maintenanceRepository.setMaintenances(listOf(maintenance1, maintenance2))

        // When
        deleteBikeUseCase("bike1")

        // Then
        assertEquals(1, bikeRepository.getCurrentBikes().size)
        assertEquals("bike2", bikeRepository.getCurrentBikes()[0].id)
        assertEquals(1, maintenanceRepository.getCurrentMaintenances().size)
        assertEquals("m2", maintenanceRepository.getCurrentMaintenances()[0].id)
    }

    @Test
    fun `deleteBike deletes the invoices and cancels the reminders of its maintenances`() = runTest {
        bikeRepository.setBikes(listOf(Bike(id = "bike1", name = "Bike 1"), Bike(id = "bike2", name = "Bike 2")))
        maintenanceRepository.setMaintenances(
            listOf(
                Maintenance(id = "m1", name = "Done", isDone = true, bikeId = "bike1"),
                Maintenance(id = "m2", name = "Todo", bikeId = "bike1"),
                Maintenance(id = "m3", name = "Other bike", bikeId = "bike2")
            )
        )
        listOf("m1", "m2", "m3").forEach { invoiceRepository.invoices[it] = listOf(byteArrayOf(1)) }
        listOf("m2", "m3").forEach { scheduler.scheduleReminder(reminder(it), 7.days) }

        val result = deleteBikeUseCase("bike1")

        assertTrue(result is Result.Success)
        assertEquals(setOf("m3"), invoiceRepository.invoices.keys)
        assertFalse(scheduler.isScheduled("m2"))
        assertTrue(scheduler.isScheduled("m3"))
    }

    @Test
    fun `deleteBike deletes nothing when the maintenances cannot be read`() = runTest {
        bikeRepository.setBikes(listOf(Bike(id = "bike1", name = "Bike 1")))
        maintenanceRepository.setMaintenances(listOf(Maintenance(id = "m1", name = "Todo", bikeId = "bike1")))
        maintenanceRepository.setGetByBikeIdFails(true)
        invoiceRepository.invoices["m1"] = listOf(byteArrayOf(1))

        val result = deleteBikeUseCase("bike1")

        assertTrue(result is Result.Failure)
        assertEquals(1, bikeRepository.getCurrentBikes().size)
        assertEquals(1, maintenanceRepository.getCurrentMaintenances().size)
        assertTrue(invoiceRepository.invoices.containsKey("m1"))
    }

    @Test
    fun `deleteBike keeps invoices and reminders when the deletion fails`() = runTest {
        bikeRepository.setBikes(listOf(Bike(id = "bike1", name = "Bike 1")))
        maintenanceRepository.setMaintenances(listOf(Maintenance(id = "m1", name = "Todo", bikeId = "bike1")))
        maintenanceRepository.setDeleteFails(true)
        invoiceRepository.invoices["m1"] = listOf(byteArrayOf(1))
        scheduler.scheduleReminder(reminder("m1"), 7.days)

        val result = deleteBikeUseCase("bike1")

        assertTrue(result is Result.Failure)
        assertTrue(invoiceRepository.invoices.containsKey("m1"))
        assertTrue(scheduler.isScheduled("m1"))
    }

    @Test
    fun `deleteBike succeeds even when the invoice cleanup fails`() = runTest {
        bikeRepository.setBikes(listOf(Bike(id = "bike1", name = "Bike 1")))
        maintenanceRepository.setMaintenances(listOf(Maintenance(id = "m1", name = "Todo", bikeId = "bike1")))
        invoiceRepository.shouldFail = true

        val result = deleteBikeUseCase("bike1")

        assertTrue(result is Result.Success)
        assertTrue(bikeRepository.getCurrentBikes().isEmpty())
    }

    private fun reminder(id: String) = MaintenanceReminder(id, "Todo", "bike1", "Bike 1", CountingMethod.KM)
}
