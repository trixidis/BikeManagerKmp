package com.bikemanager.domain.usecase.bike

import com.bikemanager.domain.common.Result
import com.bikemanager.domain.model.BikesWithUsage
import com.bikemanager.domain.model.currentUsage
import com.bikemanager.domain.repository.MaintenanceRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

/**
 * Observes the bikes with their current usage (see [currentUsage]), in real time:
 * the totals follow every change of a bike's maintenances.
 *
 * @return per bike id, its usage; a bike whose maintenances cannot be read gets no entry
 */
class GetBikesWithUsageUseCase(
    private val getBikes: GetBikesUseCase,
    private val maintenanceRepository: MaintenanceRepository,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<Result<BikesWithUsage>> =
        getBikes().flatMapLatest { bikesResult ->
            when (bikesResult) {
                is Result.Failure -> flowOf(bikesResult)
                is Result.Success -> {
                    val bikes = bikesResult.value
                    if (bikes.isEmpty()) {
                        flowOf(Result.Success(BikesWithUsage(bikes, emptyMap())))
                    } else {
                        combine(bikes.map { maintenanceRepository.getMaintenancesByBikeId(it.id) }) { results ->
                            val usages = bikes.zip(results.toList())
                                .mapNotNull { (bike, result) ->
                                    (result as? Result.Success)?.let { bike.id to it.value.currentUsage() }
                                }
                                .toMap()
                            Result.Success(BikesWithUsage(bikes, usages))
                        }
                    }
                }
            }
        }
}
