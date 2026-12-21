package com.bikemanager.domain.usecase.maintenance

import com.bikemanager.domain.common.Clock
import com.bikemanager.domain.common.Result
import com.bikemanager.domain.model.Maintenance

/**
 * Records a maintenance already done, today, at [value] km or hours.
 * @return the id of the new maintenance
 */
class AddDoneMaintenanceUseCase(
    private val addMaintenance: AddMaintenanceUseCase,
    private val clock: Clock,
) {
    suspend operator fun invoke(bikeId: String, name: String, value: Float): Result<String> =
        addMaintenance(
            Maintenance(
                name = name,
                value = value,
                date = clock.nowMillis(),
                isDone = true,
                bikeId = bikeId
            )
        )
}
