package com.bikemanager.presentation.bikes

import app.cash.turbine.test
import com.bikemanager.domain.model.Bike
import com.bikemanager.domain.model.CountingMethod
import com.bikemanager.domain.usecase.bike.AddBikeUseCase
import com.bikemanager.domain.usecase.bike.DeleteBikeUseCase
import com.bikemanager.domain.usecase.bike.GetBikesUseCase
import com.bikemanager.domain.usecase.bike.GetBikesWithUsageUseCase
import com.bikemanager.domain.usecase.bike.UpdateBikeUseCase
import com.bikemanager.fake.FakeBikeRepository
import com.bikemanager.fake.FakeErrorReporter
import com.bikemanager.fake.FakeInvoiceRepository
import com.bikemanager.fake.FakeNotificationScheduler
import com.bikemanager.fake.FakeMaintenanceRepository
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
class BikesViewModelTest {
    private lateinit var bikeRepository: FakeBikeRepository
    private lateinit var maintenanceRepository: FakeMaintenanceRepository
    private lateinit var getBikesUseCase: GetBikesUseCase
    private lateinit var addBikeUseCase: AddBikeUseCase
    private lateinit var updateBikeUseCase: UpdateBikeUseCase
    private lateinit var deleteBikeUseCase: DeleteBikeUseCase
    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        bikeRepository = FakeBikeRepository()
        maintenanceRepository = FakeMaintenanceRepository()
        getBikesUseCase = GetBikesUseCase(bikeRepository)
        addBikeUseCase = AddBikeUseCase(bikeRepository)
        updateBikeUseCase = UpdateBikeUseCase(bikeRepository)
        deleteBikeUseCase = DeleteBikeUseCase(bikeRepository, maintenanceRepository, FakeInvoiceRepository(), FakeNotificationScheduler())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is Loading then Empty when no bikes`() = runTest {
        val viewModel = BikesViewModelMvi(GetBikesWithUsageUseCase(getBikesUseCase, maintenanceRepository), addBikeUseCase, updateBikeUseCase, deleteBikeUseCase, FakeErrorReporter())

        viewModel.uiState.test {
            // Initial Loading state
            assertEquals(BikesUiState.Loading, awaitItem())

            // After loading, Empty state
            advanceUntilIdle()
            assertTrue(awaitItem() is BikesUiState.Empty)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `initial state is Loading then Success when bikes exist`() = runTest {
        val bikes = listOf(Bike(id = "bike1", name = "Test Bike"))
        bikeRepository.setBikes(bikes)

        val viewModel = BikesViewModelMvi(GetBikesWithUsageUseCase(getBikesUseCase, maintenanceRepository), addBikeUseCase, updateBikeUseCase, deleteBikeUseCase, FakeErrorReporter())

        viewModel.uiState.test {
            // Initial Loading state
            assertEquals(BikesUiState.Loading, awaitItem())

            // After loading, Success state with bikes
            advanceUntilIdle()
            val successState = awaitItem()
            assertTrue(successState is BikesUiState.Success)
            assertEquals(1, (successState as BikesUiState.Success).bikes.size)
            assertEquals("Test Bike", successState.bikes[0].name)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `addBike adds bike to repository and emits BikeAdded event`() = runTest {
        val viewModel = BikesViewModelMvi(GetBikesWithUsageUseCase(getBikesUseCase, maintenanceRepository), addBikeUseCase, updateBikeUseCase, deleteBikeUseCase, FakeErrorReporter())
        advanceUntilIdle()

        viewModel.events.test {
            viewModel.addBike("New Bike")
            advanceUntilIdle()

            val event = awaitItem()
            assertTrue(event is BikeEvent.BikeAdded)

            val bikes = bikeRepository.getCurrentBikes()
            assertEquals(1, bikes.size)
            assertEquals("New Bike", bikes[0].name)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `addBike with blank name does nothing`() = runTest {
        val viewModel = BikesViewModelMvi(GetBikesWithUsageUseCase(getBikesUseCase, maintenanceRepository), addBikeUseCase, updateBikeUseCase, deleteBikeUseCase, FakeErrorReporter())
        advanceUntilIdle()

        viewModel.addBike("")
        advanceUntilIdle()

        val bikes = bikeRepository.getCurrentBikes()
        assertTrue(bikes.isEmpty())
    }

    @Test
    fun `addBike with whitespace only does nothing`() = runTest {
        val viewModel = BikesViewModelMvi(GetBikesWithUsageUseCase(getBikesUseCase, maintenanceRepository), addBikeUseCase, updateBikeUseCase, deleteBikeUseCase, FakeErrorReporter())
        advanceUntilIdle()

        viewModel.addBike("   ")
        advanceUntilIdle()

        val bikes = bikeRepository.getCurrentBikes()
        assertTrue(bikes.isEmpty())
    }

    @Test
    fun `updateBike updates bike in repository`() = runTest {
        val initialBike = Bike(id = "bike1", name = "Old Name")
        bikeRepository.setBikes(listOf(initialBike))

        val viewModel = BikesViewModelMvi(GetBikesWithUsageUseCase(getBikesUseCase, maintenanceRepository), addBikeUseCase, updateBikeUseCase, deleteBikeUseCase, FakeErrorReporter())
        advanceUntilIdle()

        val updatedBike = initialBike.copy(name = "New Name")
        viewModel.updateBike(updatedBike)
        advanceUntilIdle()

        val bikes = bikeRepository.getCurrentBikes()
        assertEquals("New Name", bikes[0].name)
    }

    @Test
    fun `updateBikeName updates bike name when in Success state`() = runTest {
        val initialBike = Bike(id = "bike1", name = "Old Name")
        bikeRepository.setBikes(listOf(initialBike))

        val viewModel = BikesViewModelMvi(GetBikesWithUsageUseCase(getBikesUseCase, maintenanceRepository), addBikeUseCase, updateBikeUseCase, deleteBikeUseCase, FakeErrorReporter())
        advanceUntilIdle()

        viewModel.updateBikeName("bike1", "New Name")
        advanceUntilIdle()

        val bikes = bikeRepository.getCurrentBikes()
        assertEquals("New Name", bikes[0].name)
    }

    @Test
    fun `updateBikeCountingMethod updates counting method when in Success state`() = runTest {
        val initialBike = Bike(id = "bike1", name = "Bike", countingMethod = CountingMethod.KM)
        bikeRepository.setBikes(listOf(initialBike))

        val viewModel = BikesViewModelMvi(GetBikesWithUsageUseCase(getBikesUseCase, maintenanceRepository), addBikeUseCase, updateBikeUseCase, deleteBikeUseCase, FakeErrorReporter())
        advanceUntilIdle()

        viewModel.updateBikeCountingMethod("bike1", CountingMethod.HOURS)
        advanceUntilIdle()

        val bikes = bikeRepository.getCurrentBikes()
        assertEquals(CountingMethod.HOURS, bikes[0].countingMethod)
    }

    @Test
    fun `updateBikeName with invalid id does nothing`() = runTest {
        val initialBike = Bike(id = "bike1", name = "Original Name")
        bikeRepository.setBikes(listOf(initialBike))

        val viewModel = BikesViewModelMvi(GetBikesWithUsageUseCase(getBikesUseCase, maintenanceRepository), addBikeUseCase, updateBikeUseCase, deleteBikeUseCase, FakeErrorReporter())
        advanceUntilIdle()

        viewModel.updateBikeName("nonexistent", "New Name")
        advanceUntilIdle()

        val bikes = bikeRepository.getCurrentBikes()
        assertEquals("Original Name", bikes[0].name)
    }

    @Test
    fun `observeBikes with database error shows French error message in state`() = runTest {
        bikeRepository.setGetAllFails(true, com.bikemanager.domain.common.AppError.DatabaseError("Database failed"))

        val viewModel = BikesViewModelMvi(GetBikesWithUsageUseCase(getBikesUseCase, maintenanceRepository), addBikeUseCase, updateBikeUseCase, deleteBikeUseCase, FakeErrorReporter())

        viewModel.uiState.test {
            // Initial Loading state
            assertEquals(BikesUiState.Loading, awaitItem())

            advanceUntilIdle()
            val errorState = awaitItem()
            assertTrue(errorState is BikesUiState.Error)
            assertEquals("Erreur lors de la sauvegarde. Veuillez réessayer.", (errorState as BikesUiState.Error).message)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `addBike with database error emits ShowError event with French message`() = runTest {
        bikeRepository.setAddFails(true, com.bikemanager.domain.common.AppError.DatabaseError("Add failed"))

        val viewModel = BikesViewModelMvi(GetBikesWithUsageUseCase(getBikesUseCase, maintenanceRepository), addBikeUseCase, updateBikeUseCase, deleteBikeUseCase, FakeErrorReporter())
        advanceUntilIdle()

        viewModel.events.test {
            viewModel.addBike("New Bike")
            advanceUntilIdle()

            val event = awaitItem()
            assertTrue(event is BikeEvent.ShowError)
            assertEquals("Erreur lors de la sauvegarde. Veuillez réessayer.", (event as BikeEvent.ShowError).message)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `updateBike with database error emits ShowError event with French message`() = runTest {
        val initialBike = Bike(id = "bike1", name = "Old Name")
        bikeRepository.setBikes(listOf(initialBike))
        bikeRepository.setUpdateFails(true, com.bikemanager.domain.common.AppError.DatabaseError("Update failed"))

        val viewModel = BikesViewModelMvi(GetBikesWithUsageUseCase(getBikesUseCase, maintenanceRepository), addBikeUseCase, updateBikeUseCase, deleteBikeUseCase, FakeErrorReporter())
        advanceUntilIdle()

        viewModel.events.test {
            val updatedBike = initialBike.copy(name = "New Name")
            viewModel.updateBike(updatedBike)
            advanceUntilIdle()

            val event = awaitItem()
            assertTrue(event is BikeEvent.ShowError)
            assertEquals("Erreur lors de la sauvegarde. Veuillez réessayer.", (event as BikeEvent.ShowError).message)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `success state carries the current usage of each bike`() = runTest {
        bikeRepository.setBikes(listOf(Bike(id = "b1", name = "MT-07")))
        maintenanceRepository.setMaintenances(
            listOf(
                com.bikemanager.domain.model.Maintenance(id = "m1", name = "Vidange", value = 12_000f, isDone = true, bikeId = "b1"),
                com.bikemanager.domain.model.Maintenance(id = "m2", name = "Pneus", bikeId = "b1")
            )
        )
        val viewModel = BikesViewModelMvi(GetBikesWithUsageUseCase(getBikesUseCase, maintenanceRepository), addBikeUseCase, updateBikeUseCase, deleteBikeUseCase, FakeErrorReporter())

        advanceUntilIdle()

        val state = viewModel.uiState.value as BikesUiState.Success
        assertEquals(mapOf("b1" to 12_000f), state.totals)
    }
}
