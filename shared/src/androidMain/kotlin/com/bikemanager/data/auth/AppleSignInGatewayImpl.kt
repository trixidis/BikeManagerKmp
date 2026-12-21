package com.bikemanager.data.auth

import com.bikemanager.domain.auth.AppleSignInGateway
import com.bikemanager.domain.auth.AppleSignInOutcome
import com.bikemanager.domain.common.AppError
import com.bikemanager.domain.common.Result
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.OAuthProvider
import io.github.aakira.napier.Napier
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Implémentation Android : Firebase Auth ouvre le flux OAuth Apple dans un Custom Tab
 * et authentifie l'utilisateur (nonce compris).
 */
class AppleSignInGatewayImpl(
    private val activityHolder: CurrentActivityHolder,
) : AppleSignInGateway {

    override suspend fun signIn(): Result<AppleSignInOutcome> {
        val activity = activityHolder.current
            ?: return Result.Failure(AppError.UnknownError("Apple Sign In: no foreground Activity"))

        val provider = OAuthProvider.newBuilder("apple.com")
            .apply { scopes = listOf("email", "name") }
            .build()

        return suspendCancellableCoroutine { continuation ->
            FirebaseAuth.getInstance().startActivityForSignInWithProvider(activity, provider)
                .addOnSuccessListener { authResult ->
                    if (!continuation.isActive) return@addOnSuccessListener
                    continuation.resume(
                        if (authResult.user != null) {
                            Result.Success(AppleSignInOutcome.SIGNED_IN)
                        } else {
                            Result.Failure(AppError.AuthError("Apple Sign In succeeded without a user"))
                        }
                    )
                }
                .addOnFailureListener { exception ->
                    if (!continuation.isActive) return@addOnFailureListener
                    if (exception.message?.contains("cancel", ignoreCase = true) == true) {
                        Napier.d { "Apple Sign In cancelled by user" }
                        continuation.resume(Result.Success(AppleSignInOutcome.CANCELLED))
                    } else {
                        Napier.e(exception) { "Apple Sign In failure" }
                        continuation.resume(
                            Result.Failure(AppError.AuthError(exception.message ?: "Apple Sign In failed", exception))
                        )
                    }
                }
        }
    }
}
