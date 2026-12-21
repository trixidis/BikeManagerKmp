package com.bikemanager.domain.usecase.auth

import com.bikemanager.domain.auth.AppleSignInOutcome
import com.bikemanager.domain.common.AppError
import com.bikemanager.domain.common.Result
import com.bikemanager.fake.FakeAppleSignInGateway
import com.bikemanager.fake.FakeAuthRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class SignInWithAppleUseCaseTest {
    private val authRepository = FakeAuthRepository()
    private val gateway = FakeAppleSignInGateway(authRepository)
    private val useCase = SignInWithAppleUseCase(gateway, authRepository)

    @Test
    fun `returns the signed-in user`() = runTest {
        val result = assertIs<Result.Success<*>>(useCase())

        assertEquals("apple-uid", (result.value as com.bikemanager.domain.model.User).uid)
    }

    @Test
    fun `returns null when the user cancels`() = runTest {
        gateway.result = Result.Success(AppleSignInOutcome.CANCELLED)

        assertNull(assertIs<Result.Success<*>>(useCase()).value)
    }

    @Test
    fun `propagates the gateway failure`() = runTest {
        val error = AppError.AuthError("boom")
        gateway.result = Result.Failure(error)

        assertEquals(error, assertIs<Result.Failure>(useCase()).error)
    }

    @Test
    fun `fails when the flow completes without an authenticated user`() = runTest {
        gateway.userToSignIn = null

        assertIs<AppError.AuthError>(assertIs<Result.Failure>(useCase()).error)
    }
}
