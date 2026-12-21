package com.bikemanager.domain.usecase.invoice

import com.bikemanager.domain.common.Result
import com.bikemanager.domain.invoice.InvoiceRepository

/** Replaces the invoice of a maintenance with [pages] (JPEG bytes, in reading order). */
class SaveInvoiceUseCase(private val repository: InvoiceRepository) {
    suspend operator fun invoke(maintenanceId: String, pages: List<ByteArray>): Result<Unit> = repository.saveInvoice(maintenanceId, pages)
}
