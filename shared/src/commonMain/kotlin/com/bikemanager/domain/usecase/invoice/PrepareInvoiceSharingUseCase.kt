package com.bikemanager.domain.usecase.invoice

import com.bikemanager.domain.common.Result
import com.bikemanager.domain.invoice.InvoiceRepository
import com.bikemanager.domain.model.ShareableFiles

/** Prepares the invoice pages of a maintenance as files, for the UI to share. */
class PrepareInvoiceSharingUseCase(private val repository: InvoiceRepository) {
    suspend operator fun invoke(maintenanceId: String, title: String): Result<ShareableFiles> =
        repository.prepareInvoiceForSharing(maintenanceId, title)
}
