package com.bikemanager.presentation.maintenancedetail

import androidx.lifecycle.viewModelScope
import com.bikemanager.domain.common.AppError
import com.bikemanager.domain.common.ErrorMessages
import com.bikemanager.domain.common.fold
import com.bikemanager.domain.invoice.InvoiceRepository
import com.bikemanager.presentation.base.MviViewModel
import io.github.aakira.napier.Napier
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel of the maintenance detail screen: loads, replaces, deletes and shares
 * the invoice attached to [maintenanceId].
 */
class MaintenanceDetailViewModel(
    private val maintenanceId: String,
    private val invoiceRepository: InvoiceRepository
) : MviViewModel<MaintenanceDetailUiState, MaintenanceDetailEvent>(
    initialState = MaintenanceDetailUiState()
) {

    val uiState: StateFlow<MaintenanceDetailUiState> = state

    init {
        loadInvoice()
    }

    private fun loadInvoice() {
        viewModelScope.launch {
            invoiceRepository.getInvoicePages(maintenanceId).fold(
                onSuccess = { pages -> updateState { it.copy(invoice = pages.toInvoiceState()) } },
                onFailure = { error ->
                    updateState { it.copy(invoice = InvoiceState.None) }
                    handleError(error)
                }
            )
        }
    }

    /** Stores freshly scanned or imported pages, replacing the current invoice. */
    fun onPagesCaptured(pages: List<ByteArray>) {
        if (pages.isEmpty() || state.value.isSaving) return
        updateState { it.copy(isSaving = true) }
        viewModelScope.launch {
            invoiceRepository.saveInvoice(maintenanceId, pages).fold(
                onSuccess = {
                    updateState { it.copy(invoice = InvoiceState.Attached(pages), isSaving = false) }
                    emitEvent(MaintenanceDetailEvent.InvoiceSaved)
                },
                onFailure = { error ->
                    updateState { it.copy(isSaving = false) }
                    handleError(error)
                }
            )
        }
    }

    fun deleteInvoice() {
        execute(
            onSuccess = {
                updateState { it.copy(invoice = InvoiceState.None) }
                emitEvent(MaintenanceDetailEvent.InvoiceDeleted)
            }
        ) {
            invoiceRepository.deleteInvoice(maintenanceId)
        }
    }

    /** @param title Used for the shared file names and the share sheet title. */
    fun shareInvoice(title: String) {
        execute { invoiceRepository.shareInvoice(maintenanceId, title) }
    }

    /** Called when the platform scanner fails to open or to read the pages. */
    fun onScannerError(throwable: Throwable) {
        Napier.e(throwable) { "Invoice scanner error" }
        handleError(AppError.UnknownError(throwable.message ?: "Scanner error", throwable))
    }

    override fun handleError(error: AppError) {
        Napier.e { "Maintenance detail error: ${error.message}" }
        emitEvent(MaintenanceDetailEvent.ShowError(ErrorMessages.getMessage(error)))
    }

    private fun List<ByteArray>.toInvoiceState(): InvoiceState =
        if (isEmpty()) InvoiceState.None else InvoiceState.Attached(this)
}
