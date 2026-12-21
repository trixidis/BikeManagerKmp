package com.bikemanager.domain.usecase.notification

import com.bikemanager.domain.common.Result
import com.bikemanager.domain.notification.MaintenanceReminder
import com.bikemanager.domain.repository.BikeRepository

/**
 * Règle métier : un rappel n'est affiché que si sa moto existe toujours.
 * En cas d'erreur de lecture, on préfère ne rien afficher plutôt qu'un rappel orphelin.
 */
class ShouldDeliverMaintenanceReminderUseCase(
    private val bikeRepository: BikeRepository
) {
    suspend operator fun invoke(reminder: MaintenanceReminder): Boolean =
        when (val result = bikeRepository.getBikeById(reminder.bikeId)) {
            is Result.Success -> result.value != null
            is Result.Failure -> false
        }
}
