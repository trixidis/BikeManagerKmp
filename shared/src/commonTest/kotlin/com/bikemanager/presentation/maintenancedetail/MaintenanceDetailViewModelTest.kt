package com.bikemanager.presentation.maintenancedetail

import app.cash.turbine.test
import com.bikemanager.domain.usecase.invoice.DeleteInvoiceUseCase
import com.bikemanager.domain.usecase.invoice.GetInvoicePagesUseCase
import com.bikemanager.domain.usecase.invoice.SaveInvoiceUseCase
import com.bikemanager.domain.usecase.invoice.PrepareInvoiceSharingUseCase
import com.bikemanager.fake.FakeErrorReporter
import com.bikemanager.fake.FakeInvoiceRepository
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
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class MaintenanceDetailViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeInvoiceRepository
    private val maintenanceId = "m1"
    private val page1 = byteArrayOf(1, 2, 3)
    private val page2 = byteArrayOf(4, 5)

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = FakeInvoiceRepository()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() = MaintenanceDetailViewModel(
        maintenanceId = maintenanceId,
        getInvoicePagesUseCase = GetInvoicePagesUseCase(repository),
        saveInvoiceUseCase = SaveInvoiceUseCase(repository),
        deleteInvoiceUseCase = DeleteInvoiceUseCase(repository),
        prepareInvoiceSharingUseCase = PrepareInvoiceSharingUseCase(repository),
        errorReporter = FakeErrorReporter()
    )

    @Test
    fun `starts loading then shows no invoice`() = runTest {
        val viewModel = createViewModel()
        assertEquals(InvoiceState.Loading, viewModel.uiState.value.invoice)
        advanceUntilIdle()
        assertEquals(InvoiceState.None, viewModel.uiState.value.invoice)
    }

    @Test
    fun `loads existing invoice pages`() = runTest {
        repository.invoices[maintenanceId] = listOf(page1, page2)
        val viewModel = createViewModel()
        advanceUntilIdle()
        val invoice = assertIs<InvoiceState.Attached>(viewModel.uiState.value.invoice)
        assertEquals(2, invoice.pages.size)
        assertContentEquals(page1, invoice.pages[0])
    }

    @Test
    fun `load failure falls back to no invoice and emits error`() = runTest {
        repository.shouldFail = true
        val viewModel = createViewModel()
        viewModel.events.test {
            advanceUntilIdle()
            assertIs<MaintenanceDetailEvent.ShowError>(awaitItem())
        }
        assertEquals(InvoiceState.None, viewModel.uiState.value.invoice)
    }

    @Test
    fun `captured pages are saved and shown`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.events.test {
            viewModel.onPagesCaptured(listOf(page1, page2))
            assertTrue(viewModel.uiState.value.isSaving)
            advanceUntilIdle()
            assertEquals(MaintenanceDetailEvent.InvoiceSaved, awaitItem())
        }
        assertFalse(viewModel.uiState.value.isSaving)
        assertIs<InvoiceState.Attached>(viewModel.uiState.value.invoice)
        assertEquals(2, repository.invoices[maintenanceId]?.size)
    }

    @Test
    fun `captured pages replace the previous invoice`() = runTest {
        repository.invoices[maintenanceId] = listOf(page1, page2)
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onPagesCaptured(listOf(page2))
        advanceUntilIdle()
        assertEquals(1, repository.invoices[maintenanceId]?.size)
        val invoice = assertIs<InvoiceState.Attached>(viewModel.uiState.value.invoice)
        assertContentEquals(page2, invoice.pages.single())
    }

    @Test
    fun `empty capture is ignored`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onPagesCaptured(emptyList())
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isSaving)
        assertEquals(InvoiceState.None, viewModel.uiState.value.invoice)
    }

    @Test
    fun `save failure keeps previous state and emits error`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        repository.shouldFail = true
        viewModel.events.test {
            viewModel.onPagesCaptured(listOf(page1))
            advanceUntilIdle()
            assertIs<MaintenanceDetailEvent.ShowError>(awaitItem())
        }
        assertFalse(viewModel.uiState.value.isSaving)
        assertEquals(InvoiceState.None, viewModel.uiState.value.invoice)
    }

    @Test
    fun `delete removes the invoice`() = runTest {
        repository.invoices[maintenanceId] = listOf(page1)
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.events.test {
            viewModel.deleteInvoice()
            advanceUntilIdle()
            assertEquals(MaintenanceDetailEvent.InvoiceDeleted, awaitItem())
        }
        assertEquals(InvoiceState.None, viewModel.uiState.value.invoice)
        assertFalse(repository.invoices.containsKey(maintenanceId))
    }

    @Test
    fun `share asks the ui to share the prepared files`() = runTest {
        repository.invoices[maintenanceId] = listOf(page1)
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.events.test {
            viewModel.shareInvoice("Vidange")
            advanceUntilIdle()
            val event = assertIs<MaintenanceDetailEvent.ShareInvoice>(awaitItem())
            assertEquals("Vidange", event.title)
            assertEquals("image/jpeg", event.files.mimeType)
            assertEquals(1, event.files.paths.size)
        }
        assertEquals(listOf("Vidange"), repository.sharedTitles)
    }

    @Test
    fun `share without invoice shows an error`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.events.test {
            viewModel.shareInvoice("Vidange")
            advanceUntilIdle()
            assertIs<MaintenanceDetailEvent.ShowError>(awaitItem())
        }
    }

    @Test
    fun `scanner error emits error event`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.events.test {
            viewModel.onScannerError(IllegalStateException("boom"))
            assertIs<MaintenanceDetailEvent.ShowError>(awaitItem())
        }
    }
}
