package com.bikemanager.data.auth

import com.bikemanager.domain.auth.AppleSignInGateway
import com.bikemanager.domain.auth.AppleSignInOutcome
import com.bikemanager.domain.common.AppError
import com.bikemanager.domain.common.Result
import io.github.aakira.napier.Napier
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSNotificationName
import kotlin.coroutines.resume

/**
 * Implémentation iOS : le helper Swift `iosApp/AppleSignInHelper.swift` pilote
 * ASAuthorizationController et Firebase Auth. On lui parle par NSNotification
 * (évite le cinterop) : `StartAppleSignIn` part d'ici, `AppleSignInSuccess`,
 * `AppleSignInFailure` (userInfo["error"]) et `AppleSignInCancelled` reviennent.
 */
class AppleSignInGatewayImpl : AppleSignInGateway {

    override suspend fun signIn(): Result<AppleSignInOutcome> = suspendCancellableCoroutine { continuation ->
        val center = NSNotificationCenter.defaultCenter
        val observers = mutableListOf<Any>()

        fun finish(result: Result<AppleSignInOutcome>) {
            observers.forEach { center.removeObserver(it) }
            observers.clear()
            if (continuation.isActive) continuation.resume(result)
        }

        observers += center.addObserverForName("AppleSignInSuccess" as NSNotificationName, null, null) { _ ->
            finish(Result.Success(AppleSignInOutcome.SIGNED_IN))
        }
        observers += center.addObserverForName("AppleSignInFailure" as NSNotificationName, null, null) { notification ->
            val error = notification?.userInfo?.get("error") as? String ?: "Apple Sign In failed"
            Napier.e { "Apple Sign In failure: $error" }
            finish(Result.Failure(AppError.AuthError(error)))
        }
        observers += center.addObserverForName("AppleSignInCancelled" as NSNotificationName, null, null) { _ ->
            finish(Result.Success(AppleSignInOutcome.CANCELLED))
        }

        continuation.invokeOnCancellation {
            observers.forEach { center.removeObserver(it) }
        }

        center.postNotificationName("StartAppleSignIn" as NSNotificationName, null)
    }
}
