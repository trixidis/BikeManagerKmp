package com.bikemanager.fake

import com.bikemanager.domain.auth.AppleSignInGateway
import com.bikemanager.domain.auth.AppleSignInOutcome
import com.bikemanager.domain.common.Result
import com.bikemanager.domain.model.User

/**
 * Simule le flux natif : sur [AppleSignInOutcome.SIGNED_IN], connecte [userToSignIn]
 * dans [authRepository], comme le fait Firebase côté plateforme.
 */
class FakeAppleSignInGateway(
    private val authRepository: FakeAuthRepository,
    var result: Result<AppleSignInOutcome> = Result.Success(AppleSignInOutcome.SIGNED_IN),
    var userToSignIn: User? = User(uid = "apple-uid", email = null, displayName = null, photoUrl = null),
) : AppleSignInGateway {
    var calls = 0
        private set

    override suspend fun signIn(): Result<AppleSignInOutcome> {
        calls++
        val current = result
        if (current is Result.Success && current.value == AppleSignInOutcome.SIGNED_IN) {
            authRepository.setCurrentUser(userToSignIn)
        }
        return current
    }
}
