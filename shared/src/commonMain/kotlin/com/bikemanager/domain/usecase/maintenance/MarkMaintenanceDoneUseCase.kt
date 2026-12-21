package com.bikemanager.domain.usecase.maintenance

import com.bikemanager.domain.common.AppError
import com.bikemanager.domain.common.Clock
import com.bikemanager.domain.common.Result
import com.bikemanager.domain.notification.NotificationScheduler
import com.bikemanager.domain.repository.MaintenanceRepository

/**
 * Use case for marking a maintenance as done, now, at [value] km or hours.
 * Its reminder is cancelled once it is done.
 */
class MarkMaintenanceDoneUseCase(
    private val repository: MaintenanceRepository,
    private val notificationScheduler: NotificationScheduler,
    private val clock: Clock,
) {
    suspend operator fun invoke(maintenanceId: String, bikeId: String, value: Float): Result<Unit> {
        if (value < 0) {
            return Result.Failure(
                AppError.ValidationError(
                    errorMessage = "Value must be positive",
                    field = "value"
                )
            )
        }
        if (maintenanceId.isEmpty()) {
            return Result.Failure(
                AppError.ValidationError(
                    errorMessage = "Maintenance id cannot be empty",
                    field = "id"
                )
            )
        }
        val result = repository.markMaintenanceDone(
            id = maintenanceId,
            bikeId = bikeId,
            value = value,
            date = clock.nowMillis()
        )
        if (result is Result.Success) {
            notificationScheduler.cancelReminder(maintenanceId).onReminderFailure(maintenanceId)
        }
        return result
    }
}
