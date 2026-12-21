package com.bikemanager.domain.notification

import com.bikemanager.domain.common.Result
import kotlin.time.Duration

/**
 * Planifie et annule les rappels de maintenance.
 * Implémentations plateforme dans `com.bikemanager.data.notification`.
 */
interface NotificationScheduler {
    /**
     * Planifie [reminder] dans [delay]. Remplace un rappel déjà planifié pour la même maintenance.
     */
    suspend fun scheduleReminder(reminder: MaintenanceReminder, delay: Duration): Result<Unit>

    /**
     * Annule le rappel planifié pour [maintenanceId], s'il existe.
     */
    suspend fun cancelReminder(maintenanceId: String): Result<Unit>

    /**
     * Annule tous les rappels planifiés par l'application (ex. à la suppression du compte).
     */
    suspend fun cancelAllReminders(): Result<Unit>
}
