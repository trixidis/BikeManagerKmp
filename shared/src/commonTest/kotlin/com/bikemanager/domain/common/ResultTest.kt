package com.bikemanager.domain.common

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ResultTest {

    // ========== Result.Success Tests ==========

    @Test
    fun `Success creates result with value`() {
        val result = Result.Success("test value")

        assertEquals("test value", result.value)
        assertTrue(result.isSuccess)
        assertFalse(result.isFailure)
    }

    @Test
    fun `Success with null value is valid`() {
        val result = Result.Success<String?>(null)

        assertNull(result.value)
        assertTrue(result.isSuccess)
    }

    // ========== Result.Failure Tests ==========

    @Test
    fun `Failure creates result with error`() {
        val error = AppError.UnknownError("test error")
        val result = Result.Failure(error)

        assertEquals(error, result.error)
        assertFalse(result.isSuccess)
        assertTrue(result.isFailure)
    }

    @Test
    fun `Failure with AppError is valid`() {
        val error = AppError.ValidationError("Invalid input")
        val result = Result.Failure(error)

        assertEquals(error, result.error)
        assertIs<AppError.ValidationError>(result.error)
    }

    // ========== getOrNull Tests ==========

    @Test
    fun `getOrNull returns value for Success`() {
        val result: Result<String> = Result.Success("test")

        assertEquals("test", result.getOrNull())
    }

    @Test
    fun `getOrNull returns null for Failure`() {
        val result: Result<String> = Result.Failure(AppError.UnknownError("error"))

        assertNull(result.getOrNull())
    }

    // ========== getOrElse Tests ==========

    @Test
    fun `getOrElse returns value for Success`() {
        val result: Result<String> = Result.Success("test")

        val value = result.getOrElse { "default" }

        assertEquals("test", value)
    }

    @Test
    fun `getOrElse returns default for Failure`() {
        val error = AppError.UnknownError("error")
        val result: Result<String> = Result.Failure(error)

        val value = result.getOrElse { "default: ${it.message}" }

        assertEquals("default: error", value)
    }

    // ========== getOrThrow Tests ==========

    @Test
    fun `getOrThrow returns value for Success`() {
        val result: Result<String> = Result.Success("test")

        assertEquals("test", result.getOrThrow())
    }

    @Test
    fun `getOrThrow throws error for Failure`() {
        val error = AppError.UnknownError("test error")
        val result: Result<String> = Result.Failure(error)

        val thrown = assertFailsWith<AppError.UnknownError> {
            result.getOrThrow()
        }
        assertEquals("test error", thrown.message)
    }

    // ========== map Tests ==========

    @Test
    fun `map transforms Success value`() {
        val result: Result<Int> = Result.Success(5)

        val mapped = result.map { it * 2 }

        assertTrue(mapped.isSuccess)
        assertEquals(10, mapped.getOrNull())
    }

    @Test
    fun `map returns unchanged Failure`() {
        val error = AppError.UnknownError("test error")
        val result: Result<Int> = Result.Failure(error)

        val mapped = result.map { it * 2 }

        assertTrue(mapped.isFailure)
        assertIs<Result.Failure>(mapped)
        assertEquals(error, (mapped as Result.Failure).error)
    }

    @Test
    fun `map can change result type`() {
        val result: Result<Int> = Result.Success(42)

        val mapped: Result<String> = result.map { "Number: $it" }

        assertEquals("Number: 42", mapped.getOrNull())
    }

    // ========== flatMap Tests ==========

    @Test
    fun `flatMap transforms Success to Success`() {
        val result: Result<Int> = Result.Success(5)

        val flatMapped = result.flatMap { Result.Success(it * 2) }

        assertTrue(flatMapped.isSuccess)
        assertEquals(10, flatMapped.getOrNull())
    }

    @Test
    fun `flatMap transforms Success to Failure`() {
        val result: Result<Int> = Result.Success(5)

        val flatMapped = result.flatMap {
            Result.Failure(AppError.UnknownError("error"))
        }

        assertTrue(flatMapped.isFailure)
    }

    @Test
    fun `flatMap returns unchanged Failure`() {
        val error = AppError.UnknownError("test error")
        val result: Result<Int> = Result.Failure(error)

        val flatMapped = result.flatMap { Result.Success(it * 2) }

        assertTrue(flatMapped.isFailure)
        assertEquals(error, (flatMapped as Result.Failure).error)
    }

    // ========== fold Tests ==========

    @Test
    fun `fold calls onSuccess for Success`() {
        val result: Result<Int> = Result.Success(5)

        val value = result.fold(
            onSuccess = { it * 2 },
            onFailure = { -1 }
        )

        assertEquals(10, value)
    }

    @Test
    fun `fold calls onFailure for Failure`() {
        val error = AppError.UnknownError("error message")
        val result: Result<Int> = Result.Failure(error)

        val value = result.fold(
            onSuccess = { it * 2 },
            onFailure = { it.message ?: "unknown" }
        )

        assertEquals("error message", value)
    }

    // ========== onSuccess Tests ==========

    @Test
    fun `onSuccess executes action for Success`() {
        val result: Result<String> = Result.Success("test")
        var executed = false

        val returned = result.onSuccess { executed = true }

        assertTrue(executed)
        assertEquals(result, returned)
    }

    @Test
    fun `onSuccess does not execute action for Failure`() {
        val result: Result<String> = Result.Failure(AppError.UnknownError("error"))
        var executed = false

        val returned = result.onSuccess { executed = true }

        assertFalse(executed)
        assertEquals(result, returned)
    }

    // ========== onFailure Tests ==========

    @Test
    fun `onFailure executes action for Failure`() {
        val error = AppError.UnknownError("test")
        val result: Result<String> = Result.Failure(error)
        var capturedError: AppError? = null

        val returned = result.onFailure { capturedError = it }

        assertEquals(error, capturedError)
        assertEquals(result, returned)
    }

    @Test
    fun `onFailure does not execute action for Success`() {
        val result: Result<String> = Result.Success("test")
        var executed = false

        val returned = result.onFailure { executed = true }

        assertFalse(executed)
        assertEquals(result, returned)
    }

    @Test
    fun `onSuccess and onFailure can be chained`() {
        var successCalled = false
        var failureCalled = false

        Result.Success("test")
            .onSuccess { successCalled = true }
            .onFailure { failureCalled = true }

        assertTrue(successCalled)
        assertFalse(failureCalled)
    }
}
