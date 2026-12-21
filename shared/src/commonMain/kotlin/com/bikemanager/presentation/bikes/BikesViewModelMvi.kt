package com.bikemanager.presentation.bikes

import androidx.lifecycle.viewModelScope
import com.bikemanager.domain.common.AppError
import com.bikemanager.domain.common.ErrorReporter
import com.bikemanager.domain.common.ErrorMessages
import com.bikemanager.domain.common.fold
import com.bikemanager.domain.model.Bike
import com.bikemanager.domain.model.CountingMethod
import com.bikemanager.domain.usecase.bike.AddBikeUseCase
import com.bikemanager.domain.usecase.bike.DeleteBikeUseCase
import com.bikemanager.domain.usecase.bike.GetBikesWithUsageUseCase
import com.bikemanager.domain.usecase.bike.UpdateBikeUseCase
import com.bikemanager.presentation.base.MviViewModel
import io.github.aakira.napier.Napier
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

/**
 * ViewModel for managing bikes list screen.
 * Follows MVI pattern with automatic state management from base class.
 *
 * Uses:
 * - StateFlow for persistent UI state (Loading, Empty, Success, Error)
 * - Channel for one-shot events (ShowError, ShowSuccess)
 * - Base MviViewModel for infrastructure (execute, emitEvent, observeFlow)
 *
 * CancellationException handling is guaranteed by base class.
 *
 * @param getBikesWithUsageUseCase Use case to observe the bikes and their current usage
 * @param addBikeUseCase Use case to add a bike
 * @param updateBikeUseCase Use case to update a bike
 * @param deleteBikeUseCase Use case to delete a bike with cascade
 */
class BikesViewModelMvi(
    private val getBikesWithUsageUseCase: GetBikesWithUsageUseCase,
    private val addBikeUseCase: AddBikeUseCase,
    private val updateBikeUseCase: UpdateBikeUseCase,
    private val deleteBikeUseCase: DeleteBikeUseCase,
    errorReporter: ErrorReporter,
) : MviViewModel<BikesUiState, BikeEvent>(
    initialState = BikesUiState.Loading,
    errorReporter = errorReporter,
) {

    /**
     * UI State exposed for backward compatibility with existing UI.
     * Maps from base class state property.
     */
    val uiState: StateFlow<BikesUiState> = state

    private var bikesObserveJob: Job? = null

    init {
        observeBikes()
    }

    // ========== Public API - Intent Handlers ==========

    /**
     * Reload bikes by cancelling the current observation and re-subscribing.
     * Called when the user re-authenticates (e.g. after sign-out/sign-in or account deletion).
     */
    fun reload() {
        updateState { BikesUiState.Loading }
        observeBikes()
    }

    /**
     * Add a new bike with the given name.
     *
     * Validates input and creates a bike with default values.
     *
     * On success:
     * - UI updates automatically via Flow
     * - Emits ShowSuccess event
     *
     * On failure: Emits ShowError event
     *
     * @param name Bike name (must not be blank)
     */
    fun addBike(name: String) {
        if (name.isBlank()) return

        execute(
            onSuccess = {
                Napier.d { "Bike added successfully" }
                emitEvent(BikeEvent.BikeAdded)
            }
        ) {
            addBikeUseCase(Bike(name = name))
        }
    }

    /**
     * Update an existing bike.
     *
     * On success:
     * - UI updates automatically via Flow
     * - Logs success
     *
     * On failure: Emits ShowError event
     *
     * @param bike The bike to update
     */
    fun updateBike(bike: Bike) {
        execute(
            onSuccess = {
                Napier.d { "Bike updated successfully: ${bike.name}" }
            }
        ) {
            updateBikeUseCase(bike)
        }
    }

    /**
     * Update the name of a bike.
     *
     * Finds the bike in current state and updates its name.
     *
     * @param bikeId ID of the bike to update
     * @param newName New name for the bike
     */
    fun updateBikeName(bikeId: String, newName: String) {
        val currentState = _state.value
        if (currentState is BikesUiState.Success) {
            val bike = currentState.bikes.find { it.id == bikeId } ?: return
            updateBike(bike.copy(name = newName))
        }
    }

    /**
     * Update the counting method of a bike.
     *
     * Finds the bike in current state and updates its counting method.
     *
     * @param bikeId ID of the bike to update
     * @param countingMethod New counting method
     */
    fun updateBikeCountingMethod(bikeId: String, countingMethod: CountingMethod) {
        val currentState = _state.value
        if (currentState is BikesUiState.Success) {
            val bike = currentState.bikes.find { it.id == bikeId } ?: return
            updateBike(bike.copy(countingMethod = countingMethod))
        }
    }

    /**
     * Delete a bike and all its associated maintenances (cascade delete).
     *
     * Deletion order:
     * 1. Deletes all maintenances for the bike
     * 2. Deletes the bike itself
     *
     * On success: Emits ShowSuccess event
     * On failure: Emits ShowError event
     *
     * @param bikeId ID of the bike to delete
     */
    fun deleteBike(bikeId: String) {
        execute(
            onSuccess = {
                Napier.d { "Bike and associated maintenances deleted successfully: $bikeId" }
                emitEvent(BikeEvent.BikeDeleted)
            }
        ) {
            deleteBikeUseCase(bikeId)
        }
    }

    // ========== Private Implementation ==========

    /**
     * Observe bikes stream and update state reactively.
     *
     * Cancels any previous observation before starting a new one to prevent
     * duplicate subscriptions (e.g. after sign-out/sign-in cycle).
     *
     * State transitions:
     * - Loading → Success/Empty (on success)
     * - Loading → Error (on failure)
     * - Success → Success/Empty (on updates)
     */
    private fun observeBikes() {
        bikesObserveJob?.cancel()
        bikesObserveJob = viewModelScope.launch {
            getBikesWithUsageUseCase()
                .catch { error ->
                    ensureActive()
                    // Only log - don't emit user-facing error.
                    // Flow termination is expected during sign-out/account deletion
                    // (Firebase listener gets "Permission denied" when auth is revoked).
                    // reload() will re-subscribe with valid auth.
                    Napier.w(error) { "Bikes observation terminated" }
                }
                .collect { result ->
                    updateState {
                        result.fold(
                            onSuccess = { (bikes, totals) ->
                                if (bikes.isEmpty()) {
                                    BikesUiState.Empty()
                                } else {
                                    BikesUiState.Success(bikes, totals)
                                }
                            },
                            onFailure = { error ->
                                BikesUiState.Error(ErrorMessages.getMessage(error))
                            }
                        )
                    }
                }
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
        Napier.e { "Bike error: ${error.message}" }
        emitEvent(BikeEvent.ShowError(ErrorMessages.getMessage(error)))
    }
}
