package com.bikemanager.presentation.maintenances

import com.bikemanager.domain.model.ShareableFiles
import com.bikemanager.presentation.error.toUiError
import androidx.lifecycle.viewModelScope
import com.bikemanager.domain.common.AppError
import com.bikemanager.domain.common.ErrorReporter
import com.bikemanager.domain.common.fold
import com.bikemanager.domain.model.Bike
import com.bikemanager.domain.model.Maintenance
import com.bikemanager.domain.usecase.bike.GetBikeUseCase
import com.bikemanager.domain.usecase.invoice.DeleteInvoiceUseCase
import com.bikemanager.domain.usecase.maintenance.AddDoneMaintenanceUseCase
import com.bikemanager.domain.usecase.maintenance.AddMaintenanceUseCase
import com.bikemanager.domain.usecase.maintenance.AddTodoMaintenanceUseCase
import com.bikemanager.domain.usecase.maintenance.DeleteMaintenanceUseCase
import com.bikemanager.domain.usecase.maintenance.ExportMaintenanceHistoryUseCase
import com.bikemanager.domain.usecase.maintenance.GetMaintenancesUseCase
import com.bikemanager.domain.usecase.maintenance.MarkMaintenanceDoneUseCase
import com.bikemanager.presentation.base.MviViewModel
import io.github.aakira.napier.Napier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel for managing bike maintenances.
 * Follows MVI pattern with automatic state management from base class.
 *
 * Uses:
 * - StateFlow for persistent UI state (Loading, Success, Error)
 * - Channel for one-shot events (ShowError, HistoryExported, ShowUndoSnackbar)
 * - Base MviViewModel for infrastructure (execute, emitEvent, observeFlow)
 *
 * CancellationException handling is guaranteed by base class.
 *
 * Business rules (reminders, invoices, timestamps) live in the use cases: this ViewModel
 * only maps intents to use cases and results to UI state and events.
 *
 * @param bikeId The ID of the bike whose maintenances are managed
 */
class MaintenancesViewModelMvi(
    private val bikeId: String,
    private val getMaintenancesUseCase: GetMaintenancesUseCase,
    private val getBikeUseCase: GetBikeUseCase,
    private val addDoneMaintenanceUseCase: AddDoneMaintenanceUseCase,
    private val addTodoMaintenanceUseCase: AddTodoMaintenanceUseCase,
    private val restoreMaintenanceUseCase: AddMaintenanceUseCase,
    private val markMaintenanceDoneUseCase: MarkMaintenanceDoneUseCase,
    private val deleteMaintenanceUseCase: DeleteMaintenanceUseCase,
    private val deleteInvoiceUseCase: DeleteInvoiceUseCase,
    private val exportMaintenanceHistoryUseCase: ExportMaintenanceHistoryUseCase,
    errorReporter: ErrorReporter,
) : MviViewModel<MaintenancesUiState, MaintenanceEvent>(
    initialState = MaintenancesUiState.Loading,
    errorReporter = errorReporter,
) {

    /**
     * UI State exposed for backward compatibility with existing UI.
     * Maps from base class state property.
     */
    val uiState: StateFlow<MaintenancesUiState> = state

    /**
     * Store deleted maintenance for undo functionality.
     * Used for backward compatibility with existing UI.
     */
    private var deletedMaintenance: Maintenance? = null

    /**
     * Current bike state with live countingMethod.
     * Used to fix race condition when countingMethod is changed.
     */
    private val _currentBike = MutableStateFlow<Bike?>(null)
    val currentBike: StateFlow<Bike?> = _currentBike.asStateFlow()

    init {
        observeMaintenances()
        observeBike()
    }

    // ========== Public API - Intent Handlers ==========

    /**
     * Add a completed maintenance record.
     *
     * Validates input and creates a maintenance with:
     * - Current timestamp
     * - isDone = true
     * - User-provided name and value
     *
     * On success: UI updates automatically via Flow
     * On failure: Emits ShowError event
     *
     * @param name Maintenance name (must not be blank)
     * @param value Maintenance value in km/hours (must be >= 0)
     */
    fun addDoneMaintenance(name: String, value: Float) {
        if (name.isBlank() || value < 0) return
        execute { addDoneMaintenanceUseCase(bikeId, name, value) }
    }

    /**
     * Add a todo maintenance item.
     *
     * Creates a maintenance with:
     * - Default values (value = -1, date = 0)
     * - isDone = false
     * - User-provided name
     *
     * On success:
     * - UI updates automatically via Flow
     * - Schedules a reminder notification
     *
     * On failure: Emits ShowError event
     *
     * @param name Maintenance name (must not be blank)
     */
    fun addTodoMaintenance(name: String) {
        if (name.isBlank()) return
        execute { addTodoMaintenanceUseCase(bikeId, name) }
    }

    /**
     * Mark a maintenance as completed.
     *
     * Updates the maintenance with:
     * - isDone = true
     * - New value (current km/hours)
     * - Current timestamp
     *
     * On success:
     * - UI updates automatically via Flow
     * - Cancels the reminder notification
     *
     * On failure: Emits ShowError event
     *
     * @param maintenanceId ID of the maintenance to mark as done
     * @param value Current value in km/hours (must be >= 0)
     */
    fun markMaintenanceDone(maintenanceId: String, value: Float) {
        if (value < 0) return
        execute { markMaintenanceDoneUseCase(maintenanceId, bikeId, value) }
    }

    /**
     * Delete a maintenance with undo support.
     *
     * Stores the deleted maintenance for potential undo operation.
     *
     * On success:
     * - UI updates automatically via Flow
     * - Emits ShowUndoSnackbar event for UI to display snackbar
     * - Cancels the reminder notification
     *
     * On failure: Emits ShowError event
     *
     * @param maintenance The maintenance to delete
     */
    fun deleteMaintenance(maintenance: Maintenance) {
        deletedMaintenance = maintenance

        execute(
            onSuccess = { emitEvent(MaintenanceEvent.ShowUndoSnackbar(maintenance)) }
        ) {
            deleteMaintenanceUseCase(maintenance.id, bikeId)
        }
    }

    /**
     * Restore the previously deleted maintenance.
     *
     * Restores the maintenance at its original position by preserving its ID.
     * Uses addMaintenance with the original ID to restore at the same position.
     *
     * On success: UI updates automatically via Flow
     * On failure: Emits ShowError event
     *
     * Note : le rappel annulé à la suppression n'est pas re-planifié (comportement existant).
     */
    fun undoDelete() {
        val maintenance = deletedMaintenance ?: return
        deletedMaintenance = null

        execute {
            // Pass maintenance with original ID - repository will use it instead of generating new one
            restoreMaintenanceUseCase(maintenance)
        }
    }

    /**
     * Called once the undo snackbar is gone without undo: the deletion is final,
     * so the invoice stored on the device for this maintenance is deleted too.
     */
    fun onDeletionConfirmed(maintenance: Maintenance) {
        if (deletedMaintenance?.id == maintenance.id) deletedMaintenance = null
        viewModelScope.launch {
            deleteInvoiceUseCase(maintenance.id).fold(
                onSuccess = {},
                onFailure = { error -> Napier.w { "Échec de suppression de la facture : ${error.message}" } }
            )
        }
    }

    /**
     * Export the bike's completed maintenance history as a PDF, for the UI to share.
     * Intended for resale: only done maintenances are included, most recent first.
     *
     * On success: Emits HistoryExported with the PDF
     * On failure: Emits ShowError event
     */
    fun exportMaintenanceHistory() {
        val currentState = uiState.value
        if (currentState !is MaintenancesUiState.Success) return
        val bike = _currentBike.value ?: return

        execute(
            onSuccess = { files ->
                emitEvent(MaintenanceEvent.HistoryExported(files as ShareableFiles))
            }
        ) {
            exportMaintenanceHistoryUseCase(
                bikeName = bike.name,
                countingMethod = bike.countingMethod,
                doneMaintenances = currentState.doneMaintenances
            )
        }
    }

    // ========== Private Implementation ==========

    /**
     * Observe maintenances stream and update state reactively.
     *
     * Uses observeFlow() helper from base class which:
     * - Handles CancellationException properly
     * - Manages coroutine lifecycle
     * - Updates state automatically
     *
     * State transitions:
     * - Loading → Success (on success)
     * - Loading → Error (on failure)
     * - Success → Success (on updates)
     */
    private fun observeMaintenances() {
        observeFlow(
            flow = getMaintenancesUseCase(bikeId),
            transform = { result ->
                result.fold(
                    onSuccess = { (done, todo) ->
                        MaintenancesUiState.Success(
                            doneMaintenances = done,
                            todoMaintenances = todo
                        )
                    },
                    onFailure = { error ->
                        // error is AppError (type-safe)
                        MaintenancesUiState.Error(error.toUiError())
                    }
                )
            }
        )
    }

    /**
     * Fetch the current bike to get live countingMethod.
     * Handles bike deletion case by emitting BikeDeleted event.
     */
    private fun observeBike() {
        viewModelScope.launch {
            val result = getBikeUseCase(bikeId)
            result.fold(
                onSuccess = { bike ->
                    if (bike != null) {
                        _currentBike.value = bike
                    } else {
                        // Bike was deleted
                        emitEvent(MaintenanceEvent.BikeDeleted)
                    }
                },
                onFailure = { error ->
                    // Don't block UI, log error
                    Napier.w { "Failed to fetch bike: ${error.message}" }
                }
            )
        }
    }

    /**
     * Convert errors to user-facing messages and emit error event.
     *
     * Called automatically by base class when operations fail.
     * Never receives CancellationException (handled by base class).
     *
     * @param error The application-level error
     */
    override fun handleError(error: AppError) {
        Napier.e { "Maintenance error: ${error.message}" }
        emitEvent(MaintenanceEvent.ShowError(error.toUiError()))
    }
}
