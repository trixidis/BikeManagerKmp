package com.bikemanager.domain.usecase.maintenance

import com.bikemanager.domain.common.AppError
import com.bikemanager.domain.common.Result
import com.bikemanager.domain.notification.NotificationScheduler
import com.bikemanager.domain.repository.MaintenanceRepository
import io.github.aakira.napier.Napier

/**
 * Use case for deleting a maintenance. Its reminder is cancelled once it is deleted.
 *
 * The invoice is kept until the deletion is confirmed (the user can still undo it):
 * see [com.bikemanager.domain.usecase.invoice.DeleteInvoiceUseCase].
 */
class DeleteMaintenanceUseCase(
    private val repository: MaintenanceRepository,
    private val notificationScheduler: NotificationScheduler,
) {
    suspend operator fun invoke(maintenanceId: String, bikeId: String): Result<Unit> {
        if (maintenanceId.isEmpty()) {
            return Result.Failure(
                AppError.ValidationError(
                    errorMessage = "Maintenance id cannot be empty",
                    field = "id"
                )
            )
        }
        val result = repository.deleteMaintenance(maintenanceId, bikeId)
        if (result is Result.Success) {
            notificationScheduler.cancelReminder(maintenanceId).onReminderFailure(maintenanceId)
        }
        return result
    }
}

/** A reminder that cannot be cancelled must not fail the user's action: it is only logged. */
internal fun Result<Unit>.onReminderFailure(maintenanceId: String) {
    if (this is Result.Failure) Napier.w { "Could not cancel reminder $maintenanceId: ${error.message}" }
}
