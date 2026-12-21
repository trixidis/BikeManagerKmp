package com.bikemanager.domain.usecase.invoice

import com.bikemanager.domain.common.Result
import com.bikemanager.domain.invoice.InvoiceRepository

/** Returns the JPEG pages of the invoice of a maintenance, or an empty list when it has none. */
class GetInvoicePagesUseCase(private val repository: InvoiceRepository) {
    suspend operator fun invoke(maintenanceId: String): Result<List<ByteArray>> = repository.getInvoicePages(maintenanceId)
}
