package com.bikemanager.presentation.maintenancedetail

import com.bikemanager.domain.model.ShareableFiles
import com.bikemanager.presentation.error.UiError

/**
 * State of the maintenance detail screen.
 *
 * @property invoice Invoice attached to the maintenance
 * @property isSaving True while a scanned invoice is being written
 */
data class MaintenanceDetailUiState(
    val invoice: InvoiceState = InvoiceState.Loading,
    val isSaving: Boolean = false
)

sealed interface InvoiceState {
    data object Loading : InvoiceState
    data object None : InvoiceState

    /** @property pages JPEG bytes of each page, in reading order (never empty). */
    class Attached(val pages: List<ByteArray>) : InvoiceState
}

sealed interface MaintenanceDetailEvent {
    data object InvoiceSaved : MaintenanceDetailEvent
    data object InvoiceDeleted : MaintenanceDetailEvent
    /** The invoice pages are ready: the UI opens the share sheet with [files], titled [title]. */
    data class ShareInvoice(val files: ShareableFiles, val title: String) : MaintenanceDetailEvent
    data class ShowError(val error: UiError) : MaintenanceDetailEvent
}
