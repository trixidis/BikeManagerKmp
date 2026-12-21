package com.bikemanager.domain.model

/**
 * Represents a maintenance record for a bike.
 *
 * @property id Firebase key (unique identifier)
 * @property name Type of maintenance (e.g., "Vidange", "Pneu avant")
 * @property value Kilometers or hours at which maintenance was done (-1 if not defined)
 * @property date Timestamp in milliseconds when maintenance was done (0 if not done)
 * @property isDone Whether the maintenance has been completed
 * @property bikeId Firebase key of the parent bike
 */
data class Maintenance(
    val id: String = "",
    val name: String,
    val value: Float = -1f,
    val date: Long = 0,
    val isDone: Boolean = false,
    val bikeId: String
)

/**
 * Current usage of a bike (km or hours), deduced from its maintenances:
 * the highest value recorded on a done maintenance, or 0 when none is done.
 * Maintenances to do are ignored (their value is not set, -1).
 */
fun List<Maintenance>.currentUsage(): Float =
    filter { it.isDone }.maxOfOrNull { it.value }?.coerceAtLeast(0f) ?: 0f
