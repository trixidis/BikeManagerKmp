package com.bikemanager.domain.notification

import com.bikemanager.domain.model.CountingMethod

/**
 * Rappel d'une maintenance "à faire".
 *
 * Porte uniquement des données métier : le texte affiché, le canal et le deep link
 * sont construits par l'implémentation plateforme dans la couche data.
 */
data class MaintenanceReminder(
    val maintenanceId: String,
    val maintenanceName: String,
    val bikeId: String,
    val bikeName: String,
    val countingMethod: CountingMethod,
)
