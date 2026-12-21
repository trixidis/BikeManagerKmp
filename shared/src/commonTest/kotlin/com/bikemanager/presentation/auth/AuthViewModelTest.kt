package com.bikemanager.presentation.auth

import app.cash.turbine.test
import com.bikemanager.domain.model.User
import com.bikemanager.domain.usecase.auth.DeleteAccountUseCase
import com.bikemanager.domain.usecase.auth.GetCurrentUserUseCase
import com.bikemanager.domain.usecase.auth.SignInUseCase
import com.bikemanager.domain.usecase.auth.SignInWithAppleUseCase
import com.bikemanager.domain.usecase.auth.SignOutUseCase
import com.bikemanager.fake.FakeAuthRepository
import com.bikemanager.fake.FakeInvoiceRepository
import com.bikemanager.fake.FakeNotificationScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {
    private lateinit var repository: FakeAuthRepository
    private lateinit var getCurrentUserUseCase: GetCurrentUserUseCase
    private lateinit var signInUseCase: SignInUseCase
    private lateinit var signInWithAppleUseCase: SignInWithAppleUseCase
    private lateinit var signOutUseCase: SignOutUseCase
    private lateinit var deleteAccountUseCase: DeleteAccountUseCase
    private lateinit var viewModel: AuthViewModelMvi
    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = FakeAuthRepository()
        getCurrentUserUseCase = GetCurrentUserUseCase(repository)
        signInUseCase = SignInUseCase(repository)
        signInWithAppleUseCase = SignInWithAppleUseCase(repository)
        signOutUseCase = SignOutUseCase(repository)
        deleteAccountUseCase = DeleteAccountUseCase(repository, FakeInvoiceRepository(), FakeNotificationScheduler())
        viewModel = AuthViewModelMvi(getCurrentUserUseCase, signInUseCase, signInWithAppleUseCase, signOutUseCase, deleteAccountUseCase)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is Checking then NotAuthenticated when no user`() = runTest {
        val viewModel = AuthViewModelMvi(getCurrentUserUseCase, signInUseCase, signInWithAppleUseCase, signOutUseCase, deleteAccountUseCase)

        viewModel.uiState.test {
            assertEquals(AuthUiState.Checking, awaitItem())

            advanceUntilIdle()
            assertEquals(AuthUiState.NotAuthenticated, awaitItem())

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `initial state is Checking then Authenticated when user exists`() = runTest {
        val testUser = User(
            uid = "test-uid",
            email = "test@example.com",
            displayName = "Test User",
            photoUrl = null
        )
        repository.setCurrentUser(testUser)

        val viewModel = AuthViewModelMvi(getCurrentUserUseCase, signInUseCase, signInWithAppleUseCase, signOutUseCase, deleteAccountUseCase)

        viewModel.uiState.test {
            assertEquals(AuthUiState.Checking, awaitItem())

            advanceUntilIdle()
            val state = awaitItem()
            assertTrue(state is AuthUiState.Authenticated)
            assertEquals(testUser, (state as AuthUiState.Authenticated).user)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `auth state updates when session is restored after a delay without an explicit refresh`() = runTest {
        // Create the ViewModel inside runTest so its init coroutine doesn't run before collection starts
        val viewModel = AuthViewModelMvi(getCurrentUserUseCase, signInUseCase, signInWithAppleUseCase, signOutUseCase, deleteAccountUseCase)

        viewModel.uiState.test {
            // Given: the ViewModel just started and Firebase hasn't restored any session yet
            assertEquals(AuthUiState.Checking, awaitItem())

            advanceUntilIdle()
            assertEquals(AuthUiState.NotAuthenticated, awaitItem())

            // When: Firebase asynchronously restores a cached session after startup
            val restoredUser = User(
                uid = "restored-uid",
                email = "restored@example.com",
                displayName = "Restored User",
                photoUrl = null
            )
            repository.setCurrentUser(restoredUser)
            advanceUntilIdle()

            // Then: the ViewModel reflects the restored session on its own, without checkAuthState()
            val state = awaitItem()
            assertTrue(state is AuthUiState.Authenticated)
            assertEquals(restoredUser, (state as AuthUiState.Authenticated).user)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `signInWithGoogle transitions to Loading then Authenticated on success`() = runTest {
        val viewModel = AuthViewModelMvi(getCurrentUserUseCase, signInUseCase, signInWithAppleUseCase, signOutUseCase, deleteAccountUseCase)
        advanceUntilIdle()

        viewModel.uiState.test {
            // Skip initial states
            awaitItem()

            viewModel.signInWithGoogle("test-token")

            assertEquals(AuthUiState.Loading, awaitItem())

            advanceUntilIdle()
            val state = awaitItem()
            assertTrue(state is AuthUiState.Authenticated)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `signInWithGoogle with auth error shows French error message`() = runTest {
        repository.setSignInFails(true, com.bikemanager.domain.common.AppError.AuthError("Auth failed"))

        val viewModel = AuthViewModelMvi(getCurrentUserUseCase, signInUseCase, signInWithAppleUseCase, signOutUseCase, deleteAccountUseCase)
        advanceUntilIdle()

        viewModel.uiState.test {
            // Skip initial state
            awaitItem()

            viewModel.signInWithGoogle("test-token")

            assertEquals(AuthUiState.Loading, awaitItem())

            advanceUntilIdle()
            val state = awaitItem()
            assertTrue(state is AuthUiState.Error)
            assertEquals("Erreur d'authentification. Veuillez vous reconnecter.", (state as AuthUiState.Error).message)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `signInWithGoogle with network error shows French error message`() = runTest {
        repository.setSignInFails(true, com.bikemanager.domain.common.AppError.NetworkError("Network failed"))

        val viewModel = AuthViewModelMvi(getCurrentUserUseCase, signInUseCase, signInWithAppleUseCase, signOutUseCase, deleteAccountUseCase)
        advanceUntilIdle()

        viewModel.uiState.test {
            // Skip initial state
            awaitItem()

            viewModel.signInWithGoogle("test-token")

            assertEquals(AuthUiState.Loading, awaitItem())

            advanceUntilIdle()
            val state = awaitItem()
            assertTrue(state is AuthUiState.Error)
            assertEquals("Erreur de connexion. Veuillez vérifier votre connexion internet et réessayer.", (state as AuthUiState.Error).message)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `signInWithGoogle with blank token shows French validation error`() = runTest {
        val viewModel = AuthViewModelMvi(getCurrentUserUseCase, signInUseCase, signInWithAppleUseCase, signOutUseCase, deleteAccountUseCase)
        advanceUntilIdle()

        viewModel.uiState.test {
            awaitItem()

            viewModel.signInWithGoogle("")
            val state = awaitItem()
            assertTrue(state is AuthUiState.Error)
            assertEquals("Identifiants invalides. Veuillez réessayer.", (state as AuthUiState.Error).message)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `signOut transitions to NotAuthenticated`() = runTest {
        repository.setCurrentUser(
            User(uid = "uid", email = null, displayName = null, photoUrl = null)
        )

        val viewModel = AuthViewModelMvi(getCurrentUserUseCase, signInUseCase, signInWithAppleUseCase, signOutUseCase, deleteAccountUseCase)
        advanceUntilIdle()

        viewModel.uiState.test {
            // Skip to authenticated state
            val authenticated = awaitItem()
            assertTrue(authenticated is AuthUiState.Authenticated)

            viewModel.signOut()
            advanceUntilIdle()

            assertEquals(AuthUiState.NotAuthenticated, awaitItem())

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `clearError resets from Error to NotAuthenticated`() = runTest {
        val viewModel = AuthViewModelMvi(getCurrentUserUseCase, signInUseCase, signInWithAppleUseCase, signOutUseCase, deleteAccountUseCase)
        advanceUntilIdle()

        // Trigger an error
        viewModel.signInWithGoogle("")

        viewModel.uiState.test {
            val errorState = awaitItem()
            assertTrue(errorState is AuthUiState.Error)

            viewModel.clearError()
            assertEquals(AuthUiState.NotAuthenticated, awaitItem())

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `checkAuthState refreshes auth state`() = runTest {
        val viewModel = AuthViewModelMvi(getCurrentUserUseCase, signInUseCase, signInWithAppleUseCase, signOutUseCase, deleteAccountUseCase)
        advanceUntilIdle()

        // Set up a user
        val testUser = User(
            uid = "new-uid",
            email = "new@example.com",
            displayName = null,
            photoUrl = null
        )
        repository.setCurrentUser(testUser)

        viewModel.uiState.test {
            awaitItem()

            viewModel.checkAuthState()

            assertEquals(AuthUiState.Checking, awaitItem())

            advanceUntilIdle()
            val state = awaitItem()
            assertTrue(state is AuthUiState.Authenticated)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `signInWithApple transitions to Loading then Authenticated on success`() = runTest {
        val viewModel = AuthViewModelMvi(getCurrentUserUseCase, signInUseCase, signInWithAppleUseCase, signOutUseCase, deleteAccountUseCase)
        advanceUntilIdle()

        viewModel.uiState.test {
            // Skip initial states
            awaitItem()

            viewModel.signInWithApple("test-token")

            assertEquals(AuthUiState.Loading, awaitItem())

            advanceUntilIdle()
            val state = awaitItem()
            assertTrue(state is AuthUiState.Authenticated)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `signInWithApple with nonce transitions to Loading then Authenticated on success`() = runTest {
        val viewModel = AuthViewModelMvi(getCurrentUserUseCase, signInUseCase, signInWithAppleUseCase, signOutUseCase, deleteAccountUseCase)
        advanceUntilIdle()

        viewModel.uiState.test {
            // Skip initial states
            awaitItem()

            viewModel.signInWithApple("test-token", "test-nonce")

            assertEquals(AuthUiState.Loading, awaitItem())

            advanceUntilIdle()
            val state = awaitItem()
            assertTrue(state is AuthUiState.Authenticated)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `signInWithApple with auth error shows French error message`() = runTest {
        repository.setSignInFails(true, com.bikemanager.domain.common.AppError.AuthError("Auth failed"))

        val viewModel = AuthViewModelMvi(getCurrentUserUseCase, signInUseCase, signInWithAppleUseCase, signOutUseCase, deleteAccountUseCase)
        advanceUntilIdle()

        viewModel.uiState.test {
            // Skip initial state
            awaitItem()

            viewModel.signInWithApple("test-token")

            assertEquals(AuthUiState.Loading, awaitItem())

            advanceUntilIdle()
            val state = awaitItem()
            assertTrue(state is AuthUiState.Error)
            assertEquals("Erreur d'authentification. Veuillez vous reconnecter.", (state as AuthUiState.Error).message)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `signInWithApple with blank token shows French validation error`() = runTest {
        val viewModel = AuthViewModelMvi(getCurrentUserUseCase, signInUseCase, signInWithAppleUseCase, signOutUseCase, deleteAccountUseCase)
        advanceUntilIdle()

        viewModel.uiState.test {
            awaitItem()

            viewModel.signInWithApple("")
            val state = awaitItem()
            assertTrue(state is AuthUiState.Error)
            assertEquals("Identifiants invalides. Veuillez réessayer.", (state as AuthUiState.Error).message)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `deleteAccount transitions to Loading then NotAuthenticated on success`() = runTest {
        val testUser = User(uid = "uid", email = null, displayName = null, photoUrl = null)
        repository.setCurrentUser(testUser)

        val viewModel = AuthViewModelMvi(getCurrentUserUseCase, signInUseCase, signInWithAppleUseCase, signOutUseCase, deleteAccountUseCase)
        advanceUntilIdle()

        viewModel.uiState.test {
            val authenticated = awaitItem()
            assertTrue(authenticated is AuthUiState.Authenticated)

            viewModel.deleteAccount()

            assertEquals(AuthUiState.Loading, awaitItem())

            advanceUntilIdle()
            assertEquals(AuthUiState.NotAuthenticated, awaitItem())

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `deleteAccount shows error on failure`() = runTest {
        val testUser = User(uid = "uid", email = null, displayName = null, photoUrl = null)
        repository.setCurrentUser(testUser)
        repository.setDeleteAccountFails(true, com.bikemanager.domain.common.AppError.AuthError("Recent login required"))

        val viewModel = AuthViewModelMvi(getCurrentUserUseCase, signInUseCase, signInWithAppleUseCase, signOutUseCase, deleteAccountUseCase)
        advanceUntilIdle()

        viewModel.uiState.test {
            val authenticated = awaitItem()
            assertTrue(authenticated is AuthUiState.Authenticated)

            viewModel.deleteAccount()

            assertEquals(AuthUiState.Loading, awaitItem())

            advanceUntilIdle()
            val state = awaitItem()
            assertTrue(state is AuthUiState.Error)

            cancelAndIgnoreRemainingEvents()
        }
    }
}
