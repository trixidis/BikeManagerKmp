package com.bikemanager.fake

import com.bikemanager.domain.common.ErrorReporter

/** Garde en mémoire ce qui est remonté, pour les assertions. */
class FakeErrorReporter : ErrorReporter {
    val recorded = mutableListOf<Pair<Throwable, String?>>()
    var userId: String? = null
        private set

    override fun recordException(throwable: Throwable, context: String?) {
        recorded += throwable to context
    }

    override fun setUserId(userId: String) {
        this.userId = userId
    }
}
