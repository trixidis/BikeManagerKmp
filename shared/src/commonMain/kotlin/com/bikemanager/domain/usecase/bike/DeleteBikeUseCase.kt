package com.bikemanager.domain.usecase.bike

import com.bikemanager.domain.common.Result
import com.bikemanager.domain.invoice.InvoiceRepository
import com.bikemanager.domain.notification.NotificationScheduler
import com.bikemanager.domain.repository.BikeRepository
import com.bikemanager.domain.repository.MaintenanceRepository
import io.github.aakira.napier.Napier
import kotlinx.coroutines.flow.first

/**
 * Deletes a bike and everything attached to it:
 * its maintenances, their scheduled reminders and their invoices stored on the device.
 *
 * The maintenances are listed first, so that nothing is deleted when they cannot be read.
 * The local cleanup (reminders, invoices) only runs once the bike is deleted, and its failures
 * do not fail the deletion: the user asked for the bike to be gone, and it is.
 */
class DeleteBikeUseCase(
    private val bikeRepository: BikeRepository,
    private val maintenanceRepository: MaintenanceRepository,
    private val invoiceRepository: InvoiceRepository,
    private val notificationScheduler: NotificationScheduler,
) {
    suspend operator fun invoke(bikeId: String): Result<Unit> {
        require(bikeId.isNotEmpty()) { "Bike id cannot be empty" }

        val maintenanceIds = when (val result = maintenanceRepository.getMaintenancesByBikeId(bikeId).first()) {
            is Result.Success -> result.value.map { it.id }
            is Result.Failure -> return result
        }

        val deleteMaintenancesResult = maintenanceRepository.deleteAllMaintenancesForBike(bikeId)
        if (deleteMaintenancesResult is Result.Failure) return deleteMaintenancesResult

        val deleteBikeResult = bikeRepository.deleteBike(bikeId)
        if (deleteBikeResult is Result.Failure) return deleteBikeResult

        maintenanceIds.forEach { maintenanceId ->
            notificationScheduler.cancelReminder(maintenanceId).logFailure("cancel reminder $maintenanceId")
            invoiceRepository.deleteInvoice(maintenanceId).logFailure("delete invoice $maintenanceId")
        }
        return deleteBikeResult
    }

    private fun Result<Unit>.logFailure(action: String) {
        if (this is Result.Failure) Napier.w { "Bike deleted, but could not $action: ${error.message}" }
    }
}
