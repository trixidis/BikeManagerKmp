package com.bikemanager.domain.usecase.bike

import com.bikemanager.domain.common.Result
import com.bikemanager.domain.model.Bike
import com.bikemanager.domain.repository.BikeRepository

/**
 * Use case for reading one bike. Returns `Success(null)` when the bike no longer exists.
 */
class GetBikeUseCase(private val repository: BikeRepository) {
    suspend operator fun invoke(bikeId: String): Result<Bike?> = repository.getBikeById(bikeId)
}
