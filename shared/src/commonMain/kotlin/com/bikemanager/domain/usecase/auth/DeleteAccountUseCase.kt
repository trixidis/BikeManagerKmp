package com.bikemanager.domain.usecase.auth

import com.bikemanager.domain.common.AppError
import com.bikemanager.domain.common.Result
import com.bikemanager.domain.invoice.InvoiceRepository
import com.bikemanager.domain.notification.NotificationScheduler
import com.bikemanager.domain.repository.AuthRepository
import com.bikemanager.domain.repository.UserDataRepository
import io.github.aakira.napier.Napier

/**
 * Deletes the user's account and everything it owns:
 * 1. the user's data in the database,
 * 2. the authentication account,
 * 3. on this device, every scheduled reminder and every stored invoice.
 *
 * The local cleanup only runs once the account is deleted, and its failures do not fail the deletion.
 */
class DeleteAccountUseCase(
    private val authRepository: AuthRepository,
    private val userDataRepository: UserDataRepository,
    private val invoiceRepository: InvoiceRepository,
    private val notificationScheduler: NotificationScheduler,
) {
    suspend operator fun invoke(): Result<Unit> {
        if (authRepository.getCurrentUser() == null) {
            return Result.Failure(AppError.AuthError("User not authenticated"))
        }

        val deleteDataResult = userDataRepository.deleteAllUserData()
        if (deleteDataResult is Result.Failure) return deleteDataResult

        val deleteAccountResult = authRepository.deleteAccount()
        if (deleteAccountResult is Result.Failure) return deleteAccountResult

        notificationScheduler.cancelAllReminders().logFailure("cancel reminders")
        invoiceRepository.deleteAllInvoices().logFailure("delete invoices")
        return deleteAccountResult
    }

    private fun Result<Unit>.logFailure(action: String) {
        if (this is Result.Failure) Napier.w { "Account deleted, but could not $action: ${error.message}" }
    }
}
