package com.bikemanager.domain.usecase.auth

import com.bikemanager.domain.auth.AppleSignInGateway
import com.bikemanager.domain.auth.AppleSignInOutcome
import com.bikemanager.domain.common.AppError
import com.bikemanager.domain.common.Result
import com.bikemanager.domain.model.User
import com.bikemanager.domain.repository.AuthRepository

/**
 * Signs in with Apple through the native flow.
 *
 * @return the signed-in user, `Success(null)` when the user cancelled, or a failure
 */
class SignInWithAppleUseCase(
    private val gateway: AppleSignInGateway,
    private val authRepository: AuthRepository,
) {
    suspend operator fun invoke(): Result<User?> =
        when (val result = gateway.signIn()) {
            is Result.Failure -> result
            is Result.Success -> when (result.value) {
                AppleSignInOutcome.CANCELLED -> Result.Success(null)
                AppleSignInOutcome.SIGNED_IN -> authRepository.getCurrentUser()
                    ?.let { Result.Success(it) }
                    ?: Result.Failure(AppError.AuthError("Apple sign-in completed without an authenticated user"))
            }
        }
}
