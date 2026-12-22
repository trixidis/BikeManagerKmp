package com.bikemanager.presentation.maintenances

import com.bikemanager.presentation.error.UiError
import com.bikemanager.domain.model.Maintenance
import com.bikemanager.domain.model.currentUsage

/**
 * UI state for the maintenances screen.
 * Local-first: SQLite is the single source of truth.
 */
sealed class MaintenancesUiState {
    /**
     * Loading state while fetching maintenances from local database.
     */
    data object Loading : MaintenancesUiState()

    /**
     * Success state with done and todo maintenance lists,
     * and the bike's current usage (km or hours, see `currentUsage`).
     */
    data class Success(
        val doneMaintenances: List<Maintenance>,
        val todoMaintenances: List<Maintenance>,
        val currentUsage: Float = doneMaintenances.currentUsage(),
    ) : MaintenancesUiState()

    /**
     * Error state with error message.
     */
    data class Error(val error: UiError) : MaintenancesUiState()
}
