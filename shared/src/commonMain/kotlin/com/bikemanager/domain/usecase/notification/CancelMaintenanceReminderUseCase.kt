package com.bikemanager.domain.usecase.notification

import com.bikemanager.domain.common.Result
import com.bikemanager.domain.notification.NotificationScheduler

/**
 * Use case pour annuler un rappel de maintenance planifié.
 */
class CancelMaintenanceReminderUseCase(
    private val notificationScheduler: NotificationScheduler
) {
    suspend operator fun invoke(maintenanceId: String): Result<Unit> =
        notificationScheduler.cancelReminder(maintenanceId)
}
