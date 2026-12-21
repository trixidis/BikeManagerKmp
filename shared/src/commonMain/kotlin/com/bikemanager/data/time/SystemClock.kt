package com.bikemanager.data.time

import com.bikemanager.domain.common.Clock
import com.bikemanager.util.currentTimeMillis

/** [Clock] basé sur l'horloge système de la plateforme. */
object SystemClock : Clock {
    override fun nowMillis(): Long = currentTimeMillis()
}
