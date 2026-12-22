package com.bikemanager.domain.usecase.auth

import com.bikemanager.domain.common.Result
import com.bikemanager.domain.model.CountingMethod
import com.bikemanager.domain.model.User
import com.bikemanager.domain.notification.MaintenanceReminder
import com.bikemanager.fake.FakeAuthRepository
import com.bikemanager.fake.FakeInvoiceRepository
import com.bikemanager.fake.FakeNotificationScheduler
import com.bikemanager.fake.FakeUserDataRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days

class DeleteAccountUseCaseTest {
    private lateinit var authRepository: FakeAuthRepository
    private lateinit var userDataRepository: FakeUserDataRepository
    private lateinit var invoiceRepository: FakeInvoiceRepository
    private lateinit var scheduler: FakeNotificationScheduler
    private lateinit var useCase: DeleteAccountUseCase

    @BeforeTest
    fun setup() {
        authRepository = FakeAuthRepository()
        userDataRepository = FakeUserDataRepository()
        invoiceRepository = FakeInvoiceRepository()
        scheduler = FakeNotificationScheduler()
        useCase = DeleteAccountUseCase(authRepository, userDataRepository, invoiceRepository, scheduler)
    }

    @Test
    fun `deletes the account, every invoice and every reminder`() = runTest {
        authRepository.setCurrentUser(User("uid", "a@b.c", null, null))
        invoiceRepository.invoices["m1"] = listOf(byteArrayOf(1))
        invoiceRepository.invoices["m2"] = listOf(byteArrayOf(2))
        scheduler.scheduleReminder(reminder("m1"), 7.days)

        val result = useCase()

        assertTrue(result is Result.Success)
        assertEquals(1, userDataRepository.deleteCount)
        assertNull(authRepository.getCurrentUser())
        assertTrue(invoiceRepository.invoices.isEmpty())
        assertFalse(scheduler.isScheduled("m1"))
    }

    @Test
    fun `fails without touching local data when nobody is signed in`() = runTest {
        invoiceRepository.invoices["m1"] = listOf(byteArrayOf(1))

        val result = useCase()

        assertTrue(result is Result.Failure)
        assertTrue(invoiceRepository.invoices.containsKey("m1"))
    }

    @Test
    fun `keeps the account when its data cannot be deleted`() = runTest {
        authRepository.setCurrentUser(User("uid", "a@b.c", null, null))
        userDataRepository.shouldFail = true

        val result = useCase()

        assertTrue(result is Result.Failure)
        assertTrue(authRepository.getCurrentUser() != null)
    }

    @Test
    fun `keeps local data when the account deletion fails`() = runTest {
        authRepository.setCurrentUser(User("uid", "a@b.c", null, null))
        authRepository.setDeleteAccountFails(true)
        invoiceRepository.invoices["m1"] = listOf(byteArrayOf(1))
        scheduler.scheduleReminder(reminder("m1"), 7.days)

        val result = useCase()

        assertTrue(result is Result.Failure)
        assertTrue(invoiceRepository.invoices.containsKey("m1"))
        assertTrue(scheduler.isScheduled("m1"))
    }

    @Test
    fun `succeeds even when the invoice cleanup fails`() = runTest {
        authRepository.setCurrentUser(User("uid", "a@b.c", null, null))
        invoiceRepository.shouldFail = true

        assertTrue(useCase() is Result.Success)
    }

    private fun reminder(id: String) = MaintenanceReminder(id, "Todo", "bike1", "Bike", CountingMethod.KM)
}
