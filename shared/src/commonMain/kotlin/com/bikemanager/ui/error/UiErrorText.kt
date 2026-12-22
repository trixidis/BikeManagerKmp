package com.bikemanager.ui.error

import androidx.compose.runtime.Composable
import bikemanager.shared.generated.resources.Res
import bikemanager.shared.generated.resources.error_auth
import bikemanager.shared.generated.resources.error_database
import bikemanager.shared.generated.resources.error_google_sign_in
import bikemanager.shared.generated.resources.error_invalid_credentials
import bikemanager.shared.generated.resources.error_network
import bikemanager.shared.generated.resources.error_unknown
import bikemanager.shared.generated.resources.error_user_not_found
import bikemanager.shared.generated.resources.error_validation
import com.bikemanager.presentation.error.UiError
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/** Texte de l'erreur, dans la langue de l'appareil. */
val UiError.resource: StringResource
    get() = when (this) {
        UiError.NETWORK -> Res.string.error_network
        UiError.AUTH -> Res.string.error_auth
        UiError.DATABASE -> Res.string.error_database
        UiError.VALIDATION -> Res.string.error_validation
        UiError.INVALID_CREDENTIALS -> Res.string.error_invalid_credentials
        UiError.USER_NOT_FOUND -> Res.string.error_user_not_found
        UiError.GOOGLE_SIGN_IN -> Res.string.error_google_sign_in
        UiError.UNKNOWN -> Res.string.error_unknown
    }

/** Pour un Composable. */
@Composable
fun UiError.text(): String = stringResource(resource)

/** Pour un contexte suspendu (ex. snackbar dans un `LaunchedEffect`). */
suspend fun UiError.loadText(): String = getString(resource)
