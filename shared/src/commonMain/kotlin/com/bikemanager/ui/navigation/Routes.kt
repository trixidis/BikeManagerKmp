package com.bikemanager.ui.navigation

import com.bikemanager.domain.model.CountingMethod
import kotlinx.serialization.Serializable

@Serializable
sealed interface Route {
    @Serializable
    data object Login : Route

    @Serializable
    data object Bikes : Route

    @Serializable
    data class Maintenances(
        val bikeId: String,
        val bikeName: String,
        val countingMethodString: String,
        val initialTab: Int = 0 // 0 = Fait, 1 = À faire
    ) : Route {
        companion object {
            fun create(
                bikeId: String,
                bikeName: String,
                countingMethod: CountingMethod,
                initialTab: Int = 0
            ): Maintenances {
                return Maintenances(
                    bikeId = bikeId,
                    bikeName = bikeName,
                    countingMethodString = countingMethod.name,
                    initialTab = initialTab
                )
            }
        }

        fun getCountingMethod(): CountingMethod {
            return CountingMethod.valueOf(countingMethodString)
        }
    }

    /**
     * Detail of a done maintenance, with its scanned invoice.
     * The maintenance fields are passed along to avoid reloading it from Firebase.
     */
    @Serializable
    data class MaintenanceDetail(
        val maintenanceId: String,
        val bikeName: String,
        val maintenanceName: String,
        val value: Float,
        val date: Long,
        val countingMethodString: String
    ) : Route {
        fun getCountingMethod(): CountingMethod = CountingMethod.valueOf(countingMethodString)
    }
}
