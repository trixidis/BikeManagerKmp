package com.bikemanager.domain.notification

import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds

/**
 * Règle métier : délai entre la création d'une maintenance "à faire" et son rappel.
 * Fourni par Koin (platformModule) selon le type de build.
 */
data class ReminderSettings(val delay: Duration) {
    companion object {
        val Production = ReminderSettings(delay = 7.days)

        /** Délai court pour tester les rappels sans attendre une semaine. */
        val Debug = ReminderSettings(delay = 10.seconds)

        fun forBuild(isDebugBuild: Boolean): ReminderSettings = if (isDebugBuild) Debug else Production
    }
}
