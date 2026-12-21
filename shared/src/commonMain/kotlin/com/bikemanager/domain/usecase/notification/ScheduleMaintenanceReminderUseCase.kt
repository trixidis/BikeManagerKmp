package com.bikemanager.domain.usecase.notification

import com.bikemanager.domain.common.Result
import com.bikemanager.domain.model.CountingMethod
import com.bikemanager.domain.notification.MaintenanceReminder
import com.bikemanager.domain.notification.NotificationScheduler
import com.bikemanager.domain.notification.ReminderSettings

/**
 * Use case pour planifier un rappel de maintenance "à faire".
 */
class ScheduleMaintenanceReminderUseCase(
    private val notificationScheduler: NotificationScheduler,
    private val reminderSettings: ReminderSettings,
) {
    suspend operator fun invoke(
        maintenanceId: String,
        maintenanceName: String,
        bikeId: String,
        bikeName: String,
        countingMethod: CountingMethod
    ): Result<Unit> = notificationScheduler.scheduleReminder(
        reminder = MaintenanceReminder(
            maintenanceId = maintenanceId,
            maintenanceName = maintenanceName,
            bikeId = bikeId,
            bikeName = bikeName,
            countingMethod = countingMethod,
        ),
        delay = reminderSettings.delay,
    )
}
