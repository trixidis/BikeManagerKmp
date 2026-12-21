package com.bikemanager.domain.common

/**
 * Remonte les erreurs inattendues à un outil de suivi (Crashlytics en production).
 * Implémentation : `com.bikemanager.data.error.CrashlyticsErrorReporter`.
 *
 * Une implémentation ne doit jamais lever d'exception : le suivi d'erreurs ne doit pas
 * faire planter l'application qu'il surveille.
 */
interface ErrorReporter {
    /** Enregistre une erreur non fatale, avec [context] comme fil d'Ariane. */
    fun recordException(throwable: Throwable, context: String? = null)

    /** Associe les rapports suivants à [userId] (chaîne vide pour l'effacer). */
    fun setUserId(userId: String)
}
