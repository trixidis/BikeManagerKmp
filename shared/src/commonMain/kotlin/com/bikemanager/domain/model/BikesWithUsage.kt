package com.bikemanager.domain.model

/** The bikes, in display order, and the current usage of each (see [currentUsage]), by bike id. */
data class BikesWithUsage(
    val bikes: List<Bike>,
    val usageByBikeId: Map<String, Float>,
)
