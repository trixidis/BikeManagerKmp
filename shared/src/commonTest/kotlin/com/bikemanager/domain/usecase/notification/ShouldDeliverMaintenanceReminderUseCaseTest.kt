package com.bikemanager.domain.usecase.notification

import com.bikemanager.domain.model.Bike
import com.bikemanager.domain.model.CountingMethod
import com.bikemanager.domain.notification.MaintenanceReminder
import com.bikemanager.fake.FakeBikeRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ShouldDeliverMaintenanceReminderUseCaseTest {
    private val repository = FakeBikeRepository()
    private val shouldDeliver = ShouldDeliverMaintenanceReminderUseCase(repository)

    private val reminder = MaintenanceReminder(
        maintenanceId = "m1",
        maintenanceName = "Vidange",
        bikeId = "b1",
        bikeName = "MT-07",
        countingMethod = CountingMethod.KM,
    )

    @Test
    fun `reminder is delivered when its bike still exists`() = runTest {
        repository.setBikes(listOf(Bike(id = "b1", name = "MT-07")))

        assertTrue(shouldDeliver(reminder))
    }

    @Test
    fun `reminder is dropped when its bike was deleted`() = runTest {
        repository.setBikes(emptyList())

        assertFalse(shouldDeliver(reminder))
    }

    @Test
    fun `reminder is dropped when the bike cannot be read`() = runTest {
        repository.setBikes(listOf(Bike(id = "b1", name = "MT-07")))
        repository.setGetByIdFails(true)

        assertFalse(shouldDeliver(reminder))
    }
}
