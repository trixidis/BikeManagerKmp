package com.bikemanager.presentation.error

import com.bikemanager.domain.common.AppError
import kotlin.test.Test
import kotlin.test.assertEquals

class UiErrorTest {
    @Test
    fun `each app error has its own ui error`() {
        assertEquals(UiError.NETWORK, AppError.NetworkError("offline").toUiError())
        assertEquals(UiError.AUTH, AppError.AuthError("expired").toUiError())
        assertEquals(UiError.DATABASE, AppError.DatabaseError("write").toUiError())
        assertEquals(UiError.VALIDATION, AppError.ValidationError("name").toUiError())
        assertEquals(UiError.UNKNOWN, AppError.UnknownError("?").toUiError())
    }
}
