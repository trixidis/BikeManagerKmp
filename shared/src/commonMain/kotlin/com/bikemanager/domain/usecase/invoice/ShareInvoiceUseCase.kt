package com.bikemanager.domain.usecase.invoice

import com.bikemanager.domain.common.Result
import com.bikemanager.domain.invoice.InvoiceRepository

/** Opens the native share sheet with the invoice pages of a maintenance. */
class ShareInvoiceUseCase(private val repository: InvoiceRepository) {
    suspend operator fun invoke(maintenanceId: String, title: String): Result<Unit> = repository.shareInvoice(maintenanceId, title)
}
