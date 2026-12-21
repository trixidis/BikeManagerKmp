package com.bikemanager.fake

import com.bikemanager.domain.common.Clock

/** [Clock] figée sur [nowMillis], modifiable par les tests. */
class FakeClock(var now: Long = 1_700_000_000_000L) : Clock {
    override fun nowMillis(): Long = now
}
