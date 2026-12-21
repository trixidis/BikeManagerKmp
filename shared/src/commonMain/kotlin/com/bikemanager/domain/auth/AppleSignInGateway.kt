package com.bikemanager.domain.auth

import com.bikemanager.domain.common.Result

/**
 * Lance le flux natif « Sign in with Apple ».
 *
 * L'implémentation authentifie elle-même l'utilisateur auprès du backend (Firebase Auth) :
 * une fois [signIn] réussi, l'utilisateur courant est disponible dans `AuthRepository`.
 * Implémentations plateforme dans `com.bikemanager.data.auth`.
 */
interface AppleSignInGateway {
    /**
     * @return [AppleSignInOutcome.SIGNED_IN] une fois l'utilisateur authentifié,
     * [AppleSignInOutcome.CANCELLED] s'il a annulé, ou un échec.
     */
    suspend fun signIn(): Result<AppleSignInOutcome>
}

enum class AppleSignInOutcome { SIGNED_IN, CANCELLED }
