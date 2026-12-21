package com.bikemanager.domain.usecase.notification

import com.bikemanager.domain.common.Result
import com.bikemanager.domain.model.CountingMethod
import com.bikemanager.domain.notification.MaintenanceReminder
import com.bikemanager.domain.notification.ReminderSettings
import com.bikemanager.fake.FakeNotificationScheduler
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds

class ScheduleMaintenanceReminderUseCaseTest {
    private val scheduler = FakeNotificationScheduler()

    private suspend fun schedule(settings: ReminderSettings) =
        ScheduleMaintenanceReminderUseCase(scheduler, settings)(
            maintenanceId = "m1",
            maintenanceName = "Vidange",
            bikeId = "b1",
            bikeName = "Ducati & Co",
            countingMethod = CountingMethod.HOURS,
        )

    @Test
    fun `invoke schedules a reminder carrying the maintenance and bike`() = runTest {
        val result = schedule(ReminderSettings.Production)

        assertEquals(Result.Success(Unit), result)
        assertEquals(
            MaintenanceReminder(
                maintenanceId = "m1",
                maintenanceName = "Vidange",
                bikeId = "b1",
                bikeName = "Ducati & Co",
                countingMethod = CountingMethod.HOURS,
            ),
            scheduler.scheduledReminder("m1"),
        )
    }

    @Test
    fun `invoke uses the configured reminder delay`() = runTest {
        schedule(ReminderSettings.Production)
        assertEquals(7.days, scheduler.scheduledDelay("m1"))

        schedule(ReminderSettings.Debug)
        assertEquals(10.seconds, scheduler.scheduledDelay("m1"))
    }

    @Test
    fun `cancel removes the scheduled reminder`() = runTest {
        schedule(ReminderSettings.Production)

        CancelMaintenanceReminderUseCase(scheduler)("m1")

        assertFalse(scheduler.isScheduled("m1"))
    }
}
