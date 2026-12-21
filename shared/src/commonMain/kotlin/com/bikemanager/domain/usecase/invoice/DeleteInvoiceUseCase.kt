package com.bikemanager.domain.usecase.invoice

import com.bikemanager.domain.common.Result
import com.bikemanager.domain.invoice.InvoiceRepository

/** Deletes the invoice of a maintenance, for instance once its deletion is confirmed. Succeeds when there is none. */
class DeleteInvoiceUseCase(private val repository: InvoiceRepository) {
    suspend operator fun invoke(maintenanceId: String): Result<Unit> = repository.deleteInvoice(maintenanceId)
}
