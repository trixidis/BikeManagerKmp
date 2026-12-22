package com.bikemanager.domain.usecase.bike

import com.bikemanager.domain.common.Result
import com.bikemanager.domain.common.map
import com.bikemanager.domain.model.Bike
import com.bikemanager.domain.repository.BikeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Use case for getting all bikes, in display order (by name, descending, as the app always did).
 */
class GetBikesUseCase(private val repository: BikeRepository) {
    operator fun invoke(): Flow<Result<List<Bike>>> =
        repository.getAllBikes().map { result -> result.map { bikes -> bikes.sortedByDescending { it.name } } }
}
