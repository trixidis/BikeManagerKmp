package com.bikemanager.domain.common

/**
 * Source de l'heure courante, injectée pour que les dates des use cases soient testables.
 * Implémentation : `com.bikemanager.data.time.SystemClock`.
 */
fun interface Clock {
    /** Millisecondes écoulées depuis l'epoch Unix. */
    fun nowMillis(): Long
}
