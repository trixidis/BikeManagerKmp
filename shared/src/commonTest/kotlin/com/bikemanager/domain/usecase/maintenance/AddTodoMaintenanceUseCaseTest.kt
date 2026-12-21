package com.bikemanager.domain.usecase.maintenance

import com.bikemanager.domain.common.Result
import com.bikemanager.domain.model.Bike
import com.bikemanager.domain.model.CountingMethod
import com.bikemanager.domain.notification.ReminderSettings
import com.bikemanager.domain.usecase.notification.ScheduleMaintenanceReminderUseCase
import com.bikemanager.fake.FakeBikeRepository
import com.bikemanager.fake.FakeMaintenanceRepository
import com.bikemanager.fake.FakeNotificationScheduler
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class AddTodoMaintenanceUseCaseTest {
    private lateinit var maintenanceRepository: FakeMaintenanceRepository
    private lateinit var bikeRepository: FakeBikeRepository
    private lateinit var scheduler: FakeNotificationScheduler
    private lateinit var useCase: AddTodoMaintenanceUseCase

    @BeforeTest
    fun setup() {
        maintenanceRepository = FakeMaintenanceRepository()
        bikeRepository = FakeBikeRepository()
        scheduler = FakeNotificationScheduler()
        useCase = AddTodoMaintenanceUseCase(
            AddMaintenanceUseCase(maintenanceRepository),
            bikeRepository,
            ScheduleMaintenanceReminderUseCase(scheduler, ReminderSettings.Production)
        )
    }

    @Test
    fun `adds a todo maintenance and schedules its reminder`() = runTest {
        bikeRepository.setBikes(listOf(Bike(id = "bike1", name = "MT-07", countingMethod = CountingMethod.HOURS)))

        val result = assertIs<Result.Success<String>>(useCase("bike1", "Vidange"))

        val maintenance = maintenanceRepository.getCurrentMaintenances().single()
        assertFalse(maintenance.isDone)
        assertEquals("Vidange", maintenance.name)
        val reminder = scheduler.scheduledReminder(result.value)!!
        assertEquals("MT-07", reminder.bikeName)
        assertEquals(CountingMethod.HOURS, reminder.countingMethod)
        assertEquals(ReminderSettings.Production.delay, scheduler.scheduledDelay(result.value))
    }

    @Test
    fun `still adds the maintenance when the bike cannot be read`() = runTest {
        val result = assertIs<Result.Success<String>>(useCase("missing", "Vidange"))

        assertEquals(1, maintenanceRepository.getCurrentMaintenances().size)
        assertFalse(scheduler.isScheduled(result.value))
    }

    @Test
    fun `schedules nothing when the maintenance cannot be added`() = runTest {
        bikeRepository.setBikes(listOf(Bike(id = "bike1", name = "MT-07")))
        maintenanceRepository.setAddFails(true)

        assertTrue(useCase("bike1", "Vidange") is Result.Failure)
        assertTrue(maintenanceRepository.getCurrentMaintenances().isEmpty())
    }
}
