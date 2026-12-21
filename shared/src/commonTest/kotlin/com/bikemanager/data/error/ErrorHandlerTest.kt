package com.bikemanager.data.error

import com.bikemanager.domain.common.AppError
import com.bikemanager.domain.common.Result
import com.bikemanager.domain.common.getOrNull
import com.bikemanager.fake.FakeErrorReporter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ErrorHandlerTest {
    private val reporter = FakeErrorReporter()
    private val errorHandler = ErrorHandler(reporter)

    // ========== handle() with Network Errors ==========

    @Test
    fun `handle converts network exception to NetworkError`() {
        val exception = Exception("Network connection failed")

        val error = errorHandler.handle(exception)

        assertIs<AppError.NetworkError>(error)
        assertEquals("Network connection failed", error.errorMessage)
        assertEquals(exception, error.cause)
    }

    @Test
    fun `handle detects network error by timeout message`() {
        val exception = Exception("Request timeout")

        val error = errorHandler.handle(exception)

        assertIs<AppError.NetworkError>(error)
    }

    @Test
    fun `handle detects network error by connection message`() {
        val exception = Exception("Connection refused")

        val error = errorHandler.handle(exception)

        assertIs<AppError.NetworkError>(error)
    }

    // ========== handle() with Auth Errors ==========

    @Test
    fun `handle converts auth exception to AuthError`() {
        val exception = Exception("Authentication failed")

        val error = errorHandler.handle(exception)

        assertIs<AppError.AuthError>(error)
        assertEquals("Authentication failed", error.errorMessage)
    }

    @Test
    fun `handle detects auth error by credential message`() {
        val exception = Exception("Invalid credentials")

        val error = errorHandler.handle(exception)

        assertIs<AppError.AuthError>(error)
    }

    @Test
    fun `handle detects auth error by token message`() {
        val exception = Exception("Invalid token")

        val error = errorHandler.handle(exception)

        assertIs<AppError.AuthError>(error)
    }

    @Test
    fun `handle detects auth error by unauthorized message`() {
        val exception = Exception("Unauthorized access")

        val error = errorHandler.handle(exception)

        assertIs<AppError.AuthError>(error)
    }

    // ========== handle() with Database Errors ==========

    @Test
    fun `handle converts database exception to DatabaseError`() {
        val exception = Exception("Database operation failed")

        val error = errorHandler.handle(exception)

        assertIs<AppError.DatabaseError>(error)
        assertEquals("Database operation failed", error.errorMessage)
    }

    @Test
    fun `handle detects database error by firestore message`() {
        val exception = Exception("Firestore operation failed")

        val error = errorHandler.handle(exception)

        assertIs<AppError.DatabaseError>(error)
    }

    @Test
    fun `handle detects database error by permission message`() {
        val exception = Exception("Permission denied")

        val error = errorHandler.handle(exception)

        assertIs<AppError.DatabaseError>(error)
    }

    // ========== handle() with Validation Errors ==========

    @Test
    fun `handle converts IllegalArgumentException to ValidationError`() {
        val exception = IllegalArgumentException("Invalid input")

        val error = errorHandler.handle(exception)

        assertIs<AppError.ValidationError>(error)
        assertEquals("Invalid input", error.errorMessage)
    }

    @Test
    fun `handle detects validation error by validation message`() {
        val exception = Exception("Validation failed")

        val error = errorHandler.handle(exception)

        assertIs<AppError.ValidationError>(error)
    }

    @Test
    fun `handle detects validation error by required message`() {
        val exception = Exception("Field is required")

        val error = errorHandler.handle(exception)

        assertIs<AppError.ValidationError>(error)
    }

    @Test
    fun `handle detects validation error by blank message`() {
        val exception = Exception("Value cannot be blank")

        val error = errorHandler.handle(exception)

        assertIs<AppError.ValidationError>(error)
    }

    // ========== handle() with Unknown Errors ==========

    @Test
    fun `handle converts unknown exception to UnknownError`() {
        val exception = Exception("Something went wrong")

        val error = errorHandler.handle(exception)

        assertIs<AppError.UnknownError>(error)
        assertEquals("Something went wrong", error.errorMessage)
    }

    @Test
    fun `handle provides default message for exception without message`() {
        val exception = Exception()

        val error = errorHandler.handle(exception)

        assertIs<AppError.UnknownError>(error)
        assertEquals("An unexpected error occurred", error.errorMessage)
    }

    // ========== handle() with context ==========

    @Test
    fun `handle accepts context parameter`() {
        val exception = Exception("Test error")

        val error = errorHandler.handle(exception, "signing in")

        assertNotNull(error)
        assertIs<AppError.UnknownError>(error)
    }

    // ========== catching() Tests ==========

    @Test
    fun `catching returns Success for successful operation`() = runTest {
        val result = errorHandler.catching {
            "success"
        }

        assertTrue(result.isSuccess)
        assertEquals("success", result.getOrNull())
    }

    @Test
    fun `catching returns Failure with AppError for exception`() = runTest {
        val result = errorHandler.catching {
            throw Exception("network error occurred")
        }

        assertTrue(result.isFailure)
        val error = (result as Result.Failure).error
        assertIs<AppError>(error)
        assertIs<AppError.NetworkError>(error)
    }

    @Test
    fun `catching converts exception to appropriate AppError type`() = runTest {
        val result = errorHandler.catching {
            throw IllegalArgumentException("Invalid input value")
        }

        assertTrue(result.isFailure)
        val error = (result as Result.Failure).error
        assertIs<AppError.ValidationError>(error)
        assertEquals("Invalid input value", error.message)
    }

    @Test
    fun `catching accepts context parameter`() = runTest {
        val result = errorHandler.catching("fetching bikes") {
            throw Exception("Database error")
        }

        assertTrue(result.isFailure)
        val error = (result as Result.Failure).error
        assertIs<AppError.DatabaseError>(error)
    }

    @Test
    fun `catching works with suspend functions`() = runTest {
        suspend fun suspendingOperation(): String {
            return "suspended result"
        }

        val result = errorHandler.catching {
            suspendingOperation()
        }

        assertTrue(result.isSuccess)
        assertEquals("suspended result", result.getOrNull())
    }

    // ========== CancellationException Tests ==========

    @Test
    fun `catching re-throws CancellationException`() = runTest {
        var cancellationExceptionThrown = false
        try {
            errorHandler.catching("testing cancellation") {
                throw CancellationException("Coroutine cancelled")
            }
        } catch (e: CancellationException) {
            cancellationExceptionThrown = true
            assertEquals("Coroutine cancelled", e.message)
        }
        assertTrue(cancellationExceptionThrown, "CancellationException should be re-thrown, not caught")
    }

    @Test
    fun `catching does not catch CancellationException`() = runTest {
        // CancellationException should propagate, not be converted to Result.Failure
        var exceptionThrown = false
        try {
            errorHandler.catching {
                throw CancellationException("Cancelled")
            }
        } catch (e: CancellationException) {
            exceptionThrown = true
        }
        assertTrue(exceptionThrown, "CancellationException should have been re-thrown")
    }

    @Test
    fun `catching handles other exceptions while preserving CancellationException behavior`() = runTest {
        // Regular exceptions are caught and wrapped in Result.Failure
        val result1 = errorHandler.catching {
            throw IllegalStateException("Regular error")
        }
        assertTrue(result1.isFailure)

        // CancellationException is re-thrown
        var cancellationExceptionThrown = false
        try {
            errorHandler.catching {
                throw CancellationException("Cancelled")
            }
        } catch (e: CancellationException) {
            cancellationExceptionThrown = true
        }
        assertTrue(cancellationExceptionThrown, "CancellationException should be re-thrown")
    }

    // ========== Reporting ==========

    @Test
    fun `handle reports technical errors with their context`() {
        val exception = Exception("Network connection failed")

        errorHandler.handle(exception, "loading bikes")

        assertEquals(listOf<Pair<Throwable, String?>>(exception to "loading bikes"), reporter.recorded)
    }

    @Test
    fun `handle does not report validation errors`() {
        errorHandler.handle(IllegalArgumentException("Name is required"))

        assertTrue(reporter.recorded.isEmpty())
    }
}
