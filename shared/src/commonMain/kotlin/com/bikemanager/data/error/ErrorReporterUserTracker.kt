package com.bikemanager.data.error

import com.bikemanager.domain.common.ErrorReporter
import dev.gitlive.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

/**
 * Keeps the crash reports' user id in step with the signed-in user, whatever signed them in or out
 * (Google, Apple, sign-out, account deletion, or a session restored at launch).
 * Created at Koin start, lives as long as the app.
 */
class ErrorReporterUserTracker(
    uids: Flow<String?>,
    reporter: ErrorReporter,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    constructor(auth: FirebaseAuth, reporter: ErrorReporter) :
        this(auth.authStateChanged.map { it?.uid }, reporter)

    init {
        uids.distinctUntilChanged()
            .onEach { uid -> reporter.setUserId(uid.orEmpty()) }
            .catch { reporter.recordException(it, "tracking the signed-in user") }
            .launchIn(scope)
    }
}
