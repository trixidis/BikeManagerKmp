package com.bikemanager.domain.usecase.maintenance

import com.bikemanager.domain.common.Result
import com.bikemanager.domain.common.map
import com.bikemanager.domain.model.Maintenance
import com.bikemanager.domain.repository.MaintenanceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Maintenances of a bike, split into done and to do, in display order:
 * - done: highest reading first (the most recent service on top);
 * - to do: most recently added first (ids are the database's chronological keys).
 */
class GetMaintenancesUseCase(private val repository: MaintenanceRepository) {

    /** @return a Flow of (doneMaintenances, todoMaintenances) */
    operator fun invoke(bikeId: String): Flow<Result<Pair<List<Maintenance>, List<Maintenance>>>> =
        repository.getMaintenancesByBikeId(bikeId).map { result ->
            result.map { maintenances ->
                val (done, todo) = maintenances.partition { it.isDone }
                done.sortedByDescending { it.value } to todo.sortedByDescending { it.id }
            }
        }
}
