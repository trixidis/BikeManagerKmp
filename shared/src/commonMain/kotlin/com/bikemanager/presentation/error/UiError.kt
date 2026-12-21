package com.bikemanager.presentation.error

import com.bikemanager.domain.common.AppError

/**
 * Erreur à montrer à l'utilisateur, sans texte : l'UI la traduit dans la langue de l'appareil
 * (`com.bikemanager.ui.error`, textes dans composeResources).
 */
enum class UiError {
    NETWORK,
    AUTH,
    DATABASE,
    VALIDATION,
    INVALID_CREDENTIALS,
    USER_NOT_FOUND,
    GOOGLE_SIGN_IN,
    UNKNOWN,
}

fun AppError.toUiError(): UiError = when (this) {
    is AppError.NetworkError -> UiError.NETWORK
    is AppError.AuthError -> UiError.AUTH
    is AppError.DatabaseError -> UiError.DATABASE
    is AppError.ValidationError -> UiError.VALIDATION
    is AppError.UnknownError -> UiError.UNKNOWN
}
