package com.bikemanager.presentation.bikes

import com.bikemanager.presentation.error.UiError
import com.bikemanager.domain.model.Bike

/**
 * UI state for the bikes screen.
 * Local-first: SQLite is the single source of truth.
 */
sealed class BikesUiState {
    /**
     * Loading state while fetching bikes from local database.
     */
    data object Loading : BikesUiState()

    /**
     * Success state with the bikes and their current usage (km or hours) by bike id.
     * A bike missing from [totals] displays 0.
     */
    data class Success(
        val bikes: List<Bike>,
        val totals: Map<String, Float> = emptyMap(),
    ) : BikesUiState()

    /**
     * Error state with error message.
     */
    data class Error(val error: UiError) : BikesUiState()

    /**
     * Empty state when no bikes exist locally.
     */
    data class Empty(val placeholder: Unit = Unit) : BikesUiState()
}
