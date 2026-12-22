package com.bikemanager.presentation.maintenances

import com.bikemanager.domain.model.ShareableFiles
import com.bikemanager.presentation.error.UiError
import app.cash.turbine.test
import com.bikemanager.domain.common.Result
import com.bikemanager.domain.export.MaintenanceHistoryExporter
import com.bikemanager.domain.model.CountingMethod
import com.bikemanager.domain.model.Bike
import com.bikemanager.domain.model.Maintenance
import com.bikemanager.domain.usecase.bike.GetBikeUseCase
import com.bikemanager.domain.usecase.invoice.DeleteInvoiceUseCase
import com.bikemanager.domain.usecase.maintenance.AddDoneMaintenanceUseCase
import com.bikemanager.domain.usecase.maintenance.AddMaintenanceUseCase
import com.bikemanager.domain.usecase.maintenance.AddTodoMaintenanceUseCase
import com.bikemanager.domain.usecase.maintenance.DeleteMaintenanceUseCase
import com.bikemanager.domain.usecase.maintenance.ExportMaintenanceHistoryUseCase
import com.bikemanager.domain.usecase.maintenance.GetMaintenancesUseCase
import com.bikemanager.domain.usecase.maintenance.MarkMaintenanceDoneUseCase
import com.bikemanager.domain.usecase.notification.ScheduleMaintenanceReminderUseCase
import com.bikemanager.fake.FakeBikeRepository
import com.bikemanager.fake.FakeClock
import com.bikemanager.fake.FakeErrorReporter
import com.bikemanager.fake.FakeInvoiceRepository
import com.bikemanager.fake.FakeMaintenanceRepository
import com.bikemanager.fake.FakeNotificationScheduler
import com.bikemanager.domain.notification.ReminderSettings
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
import kotlin.test.assertFalse
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class MaintenancesViewModelTest {
    private lateinit var maintenanceRepository: FakeMaintenanceRepository
    private lateinit var bikeRepository: FakeBikeRepository
    private lateinit var getMaintenancesUseCase: GetMaintenancesUseCase
    private lateinit var addMaintenanceUseCase: AddMaintenanceUseCase
    private lateinit var markMaintenanceDoneUseCase: MarkMaintenanceDoneUseCase
    private lateinit var deleteMaintenanceUseCase: DeleteMaintenanceUseCase
    private lateinit var scheduleReminderUseCase: ScheduleMaintenanceReminderUseCase
    private lateinit var notificationScheduler: FakeNotificationScheduler
    private val clock = FakeClock()
    private val testDispatcher = StandardTestDispatcher()
    private val bikeId = "bike1"
    private val invoiceRepository = FakeInvoiceRepository()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        maintenanceRepository = FakeMaintenanceRepository()
        bikeRepository = FakeBikeRepository()
        // The ViewModel emits BikeDeleted when its bike is missing, so the bike must exist
        bikeRepository.setBikes(listOf(Bike(id = bikeId, name = "Test Bike")))
        getMaintenancesUseCase = GetMaintenancesUseCase(maintenanceRepository)
        addMaintenanceUseCase = AddMaintenanceUseCase(maintenanceRepository)
        notificationScheduler = FakeNotificationScheduler()
        markMaintenanceDoneUseCase = MarkMaintenanceDoneUseCase(maintenanceRepository, notificationScheduler, clock)
        deleteMaintenanceUseCase = DeleteMaintenanceUseCase(maintenanceRepository, notificationScheduler)
        scheduleReminderUseCase = ScheduleMaintenanceReminderUseCase(notificationScheduler, ReminderSettings.Production)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): MaintenancesViewModelMvi {
        return MaintenancesViewModelMvi(
            bikeId = bikeId,
            getMaintenancesUseCase = getMaintenancesUseCase,
            getBikeUseCase = GetBikeUseCase(bikeRepository),
            addDoneMaintenanceUseCase = AddDoneMaintenanceUseCase(addMaintenanceUseCase, clock),
            addTodoMaintenanceUseCase = AddTodoMaintenanceUseCase(addMaintenanceUseCase, bikeRepository, scheduleReminderUseCase),
            restoreMaintenanceUseCase = addMaintenanceUseCase,
            markMaintenanceDoneUseCase = markMaintenanceDoneUseCase,
            deleteMaintenanceUseCase = deleteMaintenanceUseCase,
            deleteInvoiceUseCase = DeleteInvoiceUseCase(invoiceRepository),
            exportMaintenanceHistoryUseCase = ExportMaintenanceHistoryUseCase(NoOpExporter),
            errorReporter = FakeErrorReporter()
        )
    }

    @Test
    fun `initial state is Loading then Success with empty lists`() = runTest {
        val viewModel = createViewModel()

        viewModel.uiState.test {
            assertEquals(MaintenancesUiState.Loading, awaitItem())

            advanceUntilIdle()
            val successState = awaitItem()
            assertTrue(successState is MaintenancesUiState.Success)
            val success = successState as MaintenancesUiState.Success
            assertTrue(success.doneMaintenances.isEmpty())
            assertTrue(success.todoMaintenances.isEmpty())

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `initial state shows done and todo maintenances`() = runTest {
        maintenanceRepository.setMaintenances(
            listOf(
                Maintenance(id = "m1", name = "Done 1", isDone = true, bikeId = bikeId),
                Maintenance(id = "m2", name = "Todo 1", isDone = false, bikeId = bikeId)
            )
        )

        val viewModel = createViewModel()

        viewModel.uiState.test {
            assertEquals(MaintenancesUiState.Loading, awaitItem())

            advanceUntilIdle()
            val successState = awaitItem()
            assertTrue(successState is MaintenancesUiState.Success)
            val success = successState as MaintenancesUiState.Success
            assertEquals(1, success.doneMaintenances.size)
            assertEquals(1, success.todoMaintenances.size)
            assertEquals("Done 1", success.doneMaintenances[0].name)
            assertEquals("Todo 1", success.todoMaintenances[0].name)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `addDoneMaintenance adds maintenance to repository`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.addDoneMaintenance(name = "Oil Change", value = 5000f)
        advanceUntilIdle()

        val maintenances = maintenanceRepository.getCurrentMaintenances()
        assertEquals(1, maintenances.size)
        assertEquals("Oil Change", maintenances[0].name)
        assertEquals(5000f, maintenances[0].value)
        assertTrue(maintenances[0].isDone)
    }

    @Test
    fun `addDoneMaintenance with blank name does nothing`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.addDoneMaintenance(name = "", value = 5000f)
        advanceUntilIdle()

        assertTrue(maintenanceRepository.getCurrentMaintenances().isEmpty())
    }

    @Test
    fun `addDoneMaintenance with negative value does nothing`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.addDoneMaintenance(name = "Test", value = -1f)
        advanceUntilIdle()

        assertTrue(maintenanceRepository.getCurrentMaintenances().isEmpty())
    }

    @Test
    fun `addTodoMaintenance adds todo maintenance to repository`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.addTodoMaintenance(name = "Future Check")
        advanceUntilIdle()

        val maintenances = maintenanceRepository.getCurrentMaintenances()
        assertEquals(1, maintenances.size)
        assertEquals("Future Check", maintenances[0].name)
        assertTrue(!maintenances[0].isDone)
    }

    @Test
    fun `addTodoMaintenance with blank name does nothing`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.addTodoMaintenance(name = "   ")
        advanceUntilIdle()

        assertTrue(maintenanceRepository.getCurrentMaintenances().isEmpty())
    }

    @Test
    fun `markMaintenanceDone marks maintenance as done`() = runTest {
        maintenanceRepository.setMaintenances(
            listOf(Maintenance(id = "m1", name = "Todo", isDone = false, bikeId = bikeId))
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.markMaintenanceDone(maintenanceId = "m1", value = 3000f)
        advanceUntilIdle()

        val maintenances = maintenanceRepository.getCurrentMaintenances()
        assertTrue(maintenances[0].isDone)
        assertEquals(3000f, maintenances[0].value)
    }

    @Test
    fun `markMaintenanceDone with negative value does nothing`() = runTest {
        maintenanceRepository.setMaintenances(
            listOf(Maintenance(id = "m1", name = "Todo", isDone = false, bikeId = bikeId))
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.markMaintenanceDone(maintenanceId = "m1", value = -1f)
        advanceUntilIdle()

        val maintenances = maintenanceRepository.getCurrentMaintenances()
        assertTrue(!maintenances[0].isDone)
    }

    @Test
    fun `deleteMaintenance removes maintenance from repository and emits ShowUndoSnackbar event`() = runTest {
        val maintenance = Maintenance(id = "m1", name = "To Delete", isDone = true, bikeId = bikeId)
        maintenanceRepository.setMaintenances(listOf(maintenance))

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.events.test {
            viewModel.deleteMaintenance(maintenance)
            advanceUntilIdle()

            val event = awaitItem()
            assertTrue(event is MaintenanceEvent.ShowUndoSnackbar)
            assertEquals(maintenance, (event as MaintenanceEvent.ShowUndoSnackbar).maintenance)

            assertTrue(maintenanceRepository.getCurrentMaintenances().isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `undoDelete restores deleted maintenance`() = runTest {
        val maintenance = Maintenance(
            id = "m1",
            name = "To Delete",
            value = 5000f,
            date = 1700000000000L,
            isDone = true,
            bikeId = bikeId
        )
        maintenanceRepository.setMaintenances(listOf(maintenance))

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.deleteMaintenance(maintenance)
        advanceUntilIdle()
        assertTrue(maintenanceRepository.getCurrentMaintenances().isEmpty())

        viewModel.undoDelete()
        advanceUntilIdle()

        val restored = maintenanceRepository.getCurrentMaintenances()
        assertEquals(1, restored.size)
        assertEquals("To Delete", restored[0].name)
        assertEquals(5000f, restored[0].value)
    }

    @Test
    fun `undoDelete does nothing when no maintenance was deleted`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        // Should not throw
        viewModel.undoDelete()
        advanceUntilIdle()

        assertTrue(maintenanceRepository.getCurrentMaintenances().isEmpty())
    }

    @Test
    fun `maintenances are filtered by bikeId`() = runTest {
        maintenanceRepository.setMaintenances(
            listOf(
                Maintenance(id = "m1", name = "Bike 1 Done", isDone = true, bikeId = "bike1"),
                Maintenance(id = "m2", name = "Bike 2 Done", isDone = true, bikeId = "bike2"),
                Maintenance(id = "m3", name = "Bike 1 Todo", isDone = false, bikeId = "bike1")
            )
        )

        val viewModel = createViewModel() // bikeId = "bike1"
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertTrue(state is MaintenancesUiState.Success)
            val success = state as MaintenancesUiState.Success
            assertEquals(1, success.doneMaintenances.size)
            assertEquals(1, success.todoMaintenances.size)
            assertEquals("Bike 1 Done", success.doneMaintenances[0].name)
            assertEquals("Bike 1 Todo", success.todoMaintenances[0].name)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `observeMaintenances with database error shows French error message`() = runTest {
        maintenanceRepository.setGetByBikeIdFails(true, com.bikemanager.domain.common.AppError.DatabaseError("Database failed"))

        val viewModel = createViewModel()

        viewModel.uiState.test {
            assertEquals(MaintenancesUiState.Loading, awaitItem())

            advanceUntilIdle()
            val errorState = awaitItem()
            assertTrue(errorState is MaintenancesUiState.Error)
            assertEquals(UiError.DATABASE, (errorState as MaintenancesUiState.Error).error)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `addDoneMaintenance with database error emits ShowError event with French message`() = runTest {
        maintenanceRepository.setAddFails(true, com.bikemanager.domain.common.AppError.DatabaseError("Add failed"))

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.events.test {
            viewModel.addDoneMaintenance(name = "Oil Change", value = 5000f)
            advanceUntilIdle()

            val event = awaitItem()
            assertTrue(event is MaintenanceEvent.ShowError)
            assertEquals(UiError.DATABASE, (event as MaintenanceEvent.ShowError).error)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `addTodoMaintenance with database error emits ShowError event with French message`() = runTest {
        maintenanceRepository.setAddFails(true, com.bikemanager.domain.common.AppError.DatabaseError("Add failed"))

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.events.test {
            viewModel.addTodoMaintenance(name = "Future Check")
            advanceUntilIdle()

            val event = awaitItem()
            assertTrue(event is MaintenanceEvent.ShowError)
            assertEquals(UiError.DATABASE, (event as MaintenanceEvent.ShowError).error)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `markMaintenanceDone with database error emits ShowError event with French message`() = runTest {
        maintenanceRepository.setMaintenances(
            listOf(Maintenance(id = "m1", name = "Todo", isDone = false, bikeId = bikeId))
        )
        maintenanceRepository.setMarkDoneFails(true, com.bikemanager.domain.common.AppError.DatabaseError("Mark done failed"))

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.events.test {
            viewModel.markMaintenanceDone(maintenanceId = "m1", value = 3000f)
            advanceUntilIdle()

            val event = awaitItem()
            assertTrue(event is MaintenanceEvent.ShowError)
            assertEquals(UiError.DATABASE, (event as MaintenanceEvent.ShowError).error)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `deleteMaintenance with database error emits ShowError event with French message`() = runTest {
        val maintenance = Maintenance(id = "m1", name = "To Delete", isDone = true, bikeId = bikeId)
        maintenanceRepository.setMaintenances(listOf(maintenance))
        maintenanceRepository.setDeleteFails(true, com.bikemanager.domain.common.AppError.DatabaseError("Delete failed"))

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.events.test {
            viewModel.deleteMaintenance(maintenance)
            advanceUntilIdle()

            val event = awaitItem()
            assertTrue(event is MaintenanceEvent.ShowError)
            assertEquals(UiError.DATABASE, (event as MaintenanceEvent.ShowError).error)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `confirmed deletion deletes the stored invoice`() = runTest {
        val maintenance = Maintenance(id = "m1", name = "Vidange", value = 1000f, date = 1L, isDone = true, bikeId = bikeId)
        invoiceRepository.invoices["m1"] = listOf(byteArrayOf(1))
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onDeletionConfirmed(maintenance)
        advanceUntilIdle()

        assertFalse(invoiceRepository.invoices.containsKey("m1"))
    }

    @Test
    fun `export asks the ui to share the pdf`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.events.test {
            viewModel.exportMaintenanceHistory()
            advanceUntilIdle()
            val event = assertIs<MaintenanceEvent.HistoryExported>(awaitItem())
            assertEquals(NoOpExporter.pdf, event.files)
        }
    }
}

private object NoOpExporter : MaintenanceHistoryExporter {
    val pdf = ShareableFiles(listOf("/cache/exports/entretiens.pdf"), "application/pdf")

    override suspend fun export(
        bikeName: String,
        countingMethod: CountingMethod,
        maintenances: List<Maintenance>
    ): Result<ShareableFiles> = Result.Success(pdf)
}
