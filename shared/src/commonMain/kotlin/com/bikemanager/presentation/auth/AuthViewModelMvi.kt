package com.bikemanager.presentation.auth

import com.bikemanager.presentation.error.toUiError
import com.bikemanager.presentation.error.UiError
import com.bikemanager.domain.common.AppError
import com.bikemanager.domain.common.ErrorReporter
import com.bikemanager.domain.common.Result
import com.bikemanager.domain.common.fold
import com.bikemanager.domain.model.User
import com.bikemanager.domain.usecase.auth.DeleteAccountUseCase
import com.bikemanager.domain.usecase.auth.GetCurrentUserUseCase
import com.bikemanager.domain.usecase.auth.SignInUseCase
import com.bikemanager.domain.usecase.auth.SignInWithAppleUseCase
import com.bikemanager.domain.usecase.auth.SignOutUseCase
import com.bikemanager.presentation.base.MviViewModel
import io.github.aakira.napier.Napier
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map

/**
 * ViewModel for managing authentication state.
 * Follows MVI pattern with automatic state management from base class.
 *
 * Uses:
 * - StateFlow for persistent UI state (Checking, Loading, Authenticated, NotAuthenticated, Error)
 * - Channel for one-shot events (ShowError)
 * - Base MviViewModel for infrastructure (execute, emitEvent, updateState)
 *
 * CancellationException handling is guaranteed by base class.
 *
 * @param getCurrentUserUseCase Use case to get current authenticated user
 * @param signInUseCase Use case to sign in with Google
 * @param signInWithAppleUseCase Use case to sign in with Apple
 * @param signOutUseCase Use case to sign out
 * @param deleteAccountUseCase Use case to delete account and all user data
 */
class AuthViewModelMvi(
    private val getCurrentUserUseCase: GetCurrentUserUseCase,
    private val signInUseCase: SignInUseCase,
    private val signInWithAppleUseCase: SignInWithAppleUseCase,
    private val signOutUseCase: SignOutUseCase,
    private val deleteAccountUseCase: DeleteAccountUseCase,
    errorReporter: ErrorReporter,
) : MviViewModel<AuthUiState, AuthEvent>(
    initialState = AuthUiState.Checking,
    errorReporter = errorReporter,
) {

    /**
     * UI State exposed for backward compatibility with existing UI.
     * Maps from base class state property.
     */
    val uiState: StateFlow<AuthUiState> = state

    init {
        observeFlow(
            flow = getCurrentUserUseCase.observeAuthState().map { user -> Result.Success(user) },
            transform = { result ->
                result.fold(
                    onSuccess = { user ->
                        if (user != null) AuthUiState.Authenticated(user) else AuthUiState.NotAuthenticated
                    },
                    onFailure = { AuthUiState.NotAuthenticated }
                )
            }
        )
    }

    // ========== Public API - Intent Handlers ==========

    /**
     * Check the current authentication state.
     *
     * Updates state based on whether a user is currently authenticated.
     * This is a synchronous operation (no network call).
     */
    fun checkAuthState() {
        updateState { AuthUiState.Checking }

        execute {
            val user = getCurrentUserUseCase()
            updateState {
                if (user != null) {
                    AuthUiState.Authenticated(user)
                } else {
                    AuthUiState.NotAuthenticated
                }
            }
            com.bikemanager.domain.common.Result.Success(Unit)
        }
    }

    /**
     * Sign in with Google using the provided ID token.
     *
     * On success:
     * - Updates state to Authenticated
     * - Navigates to main screen (handled by UI)
     *
     * On failure:
     * - Updates state to Error
     * - Emits ShowError event
     *
     * @param idToken The Google ID token
     */
    fun signInWithGoogle(idToken: String) {
        if (idToken.isBlank()) {
            updateState { AuthUiState.Error(UiError.INVALID_CREDENTIALS) }
            emitEvent(AuthEvent.ShowError(UiError.INVALID_CREDENTIALS))
            return
        }

        updateState { AuthUiState.Loading }

        execute(
            onSuccess = { value ->
                val user = value as? User
                if (user != null) {
                    updateState { AuthUiState.Authenticated(user) }
                }
            }
        ) {
            signInUseCase(idToken)
        }
    }

    /**
     * Sign in with Apple through the native flow (the platform authenticates with Firebase).
     *
     * Signed in: state becomes Authenticated. Cancelled: back to NotAuthenticated, no error.
     * Failure: state becomes Error and a ShowError event is emitted.
     */
    fun signInWithApple() {
        updateState { AuthUiState.Loading }

        execute(
            onSuccess = { value ->
                val user = value as? User
                if (user != null) {
                    updateState { AuthUiState.Authenticated(user) }
                } else {
                    Napier.d { "Apple Sign In cancelled by user" }
                    updateState { AuthUiState.NotAuthenticated }
                }
            }
        ) {
            signInWithAppleUseCase()
        }
    }

    /**
     * Sign out the current user.
     *
     * On success or failure:
     * - Updates state to NotAuthenticated
     * - Returns to login screen (handled by UI)
     */
    fun signOut() {
        execute(
            onSuccess = {
                updateState { AuthUiState.NotAuthenticated }
            }
        ) {
            signOutUseCase().also {
                // Always transition to NotAuthenticated, even on error
                it.fold(
                    onSuccess = { },
                    onFailure = { error ->
                        Napier.e(error) { "Error signing out, but proceeding anyway" }
                    }
                )
                updateState { AuthUiState.NotAuthenticated }
            }
        }
    }

    /**
     * Delete the current user's account and all associated data.
     *
     * On success:
     * - Updates state to NotAuthenticated (navigation auto towards Login)
     *
     * On failure:
     * - Updates state to Error with appropriate message
     */
    fun deleteAccount() {
        updateState { AuthUiState.Loading }

        execute(
            onSuccess = {
                updateState { AuthUiState.NotAuthenticated }
            }
        ) {
            deleteAccountUseCase()
        }
    }

    /**
     * Clear error state and return to NotAuthenticated.
     *
     * Used when user dismisses an error message.
     */
    fun clearError() {
        if (_state.value is AuthUiState.Error) {
            updateState { AuthUiState.NotAuthenticated }
        }
    }

    /**
     * Set an error message.
     *
     * Used for client-side validation errors or external error handling.
     *
     * @param error The error to display (translated by the UI)
     */
    fun setError(error: UiError) {
        updateState { AuthUiState.Error(error) }
        emitEvent(AuthEvent.ShowError(error))
    }

    // ========== Error Handling ==========

    /**
     * Convert errors to user-facing messages and update state.
     *
     * Called automatically by base class when operations fail.
     * Never receives CancellationException (handled by base class).
     *
     * For auth errors, we update the state to Error instead of just emitting an event,
     * as the error state needs to persist for the login screen.
     *
     * @param error The application-level error
     */
    override fun handleError(error: AppError) {
        Napier.e { "Auth error: ${error.message}" }
        val uiError = error.toUiError()
        updateState { AuthUiState.Error(uiError) }
        emitEvent(AuthEvent.ShowError(uiError))
    }
}
