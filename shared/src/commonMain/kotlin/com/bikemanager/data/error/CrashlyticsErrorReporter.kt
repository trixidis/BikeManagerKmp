package com.bikemanager.data.error

import com.bikemanager.domain.common.ErrorReporter
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.crashlytics.crashlytics

/**
 * [ErrorReporter] basé sur Firebase Crashlytics (SDK GitLive KMP).
 * Les crashs fatals sont capturés automatiquement par le SDK ; cette classe remonte
 * les erreurs gérées (non fatales) et leur contexte.
 *
 * Tous les appels sont défensifs : Crashlytics peut être indisponible (ex. tests JVM,
 * sans FirebaseApp initialisée).
 */
class CrashlyticsErrorReporter : ErrorReporter {

    override fun recordException(throwable: Throwable, context: String?) {
        runCatching {
            if (context != null) Firebase.crashlytics.log(context)
            Firebase.crashlytics.recordException(throwable)
        }
    }

    override fun setUserId(userId: String) {
        runCatching { Firebase.crashlytics.setUserId(userId) }
    }
}
