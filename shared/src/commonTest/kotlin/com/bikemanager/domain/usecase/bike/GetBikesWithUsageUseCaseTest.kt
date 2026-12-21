package com.bikemanager.domain.usecase.bike

import app.cash.turbine.test
import com.bikemanager.domain.common.AppError
import com.bikemanager.domain.common.Result
import com.bikemanager.domain.model.Bike
import com.bikemanager.domain.model.Maintenance
import com.bikemanager.fake.FakeBikeRepository
import com.bikemanager.fake.FakeMaintenanceRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class GetBikesWithUsageUseCaseTest {
    private lateinit var bikeRepository: FakeBikeRepository
    private lateinit var maintenanceRepository: FakeMaintenanceRepository
    private lateinit var useCase: GetBikesWithUsageUseCase

    @BeforeTest
    fun setup() {
        bikeRepository = FakeBikeRepository()
        maintenanceRepository = FakeMaintenanceRepository()
        useCase = GetBikesWithUsageUseCase(GetBikesUseCase(bikeRepository), maintenanceRepository)
    }

    @Test
    fun `gives each bike the usage of its own done maintenances`() = runTest {
        bikeRepository.setBikes(listOf(Bike(id = "b1", name = "MT-07"), Bike(id = "b2", name = "KTM")))
        maintenanceRepository.setMaintenances(
            listOf(
                Maintenance(id = "m1", name = "Vidange", value = 12_000f, isDone = true, bikeId = "b1"),
                Maintenance(id = "m2", name = "Pneus", bikeId = "b1"),
                Maintenance(id = "m3", name = "Piston", bikeId = "b2"),
            )
        )

        useCase().test {
            val value = assertIs<Result.Success<*>>(awaitItem()).value as com.bikemanager.domain.model.BikesWithUsage
            assertEquals(listOf("b1", "b2"), value.bikes.map { it.id }.sorted())
            assertEquals(mapOf("b1" to 12_000f, "b2" to 0f), value.usageByBikeId)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `updates the usage when a maintenance is done`() = runTest {
        bikeRepository.setBikes(listOf(Bike(id = "b1", name = "MT-07")))

        useCase().test {
            assertEquals(0f, usageOf(awaitItem(), "b1"))

            maintenanceRepository.setMaintenances(
                listOf(Maintenance(id = "m1", name = "Vidange", value = 3_000f, isDone = true, bikeId = "b1"))
            )
            assertEquals(3_000f, usageOf(awaitItem(), "b1"))
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `leaves out the usage of a bike whose maintenances cannot be read`() = runTest {
        bikeRepository.setBikes(listOf(Bike(id = "b1", name = "MT-07")))
        maintenanceRepository.setGetByBikeIdFails(true)

        useCase().test {
            val value = assertIs<Result.Success<*>>(awaitItem()).value as com.bikemanager.domain.model.BikesWithUsage
            assertEquals(1, value.bikes.size)
            assertEquals(emptyMap(), value.usageByBikeId)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `propagates the failure to read the bikes`() = runTest {
        bikeRepository.setGetAllFails(true, AppError.NetworkError("offline"))

        useCase().test {
            assertIs<Result.Failure>(awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    private fun usageOf(item: Result<*>, bikeId: String): Float? =
        ((item as Result.Success<*>).value as com.bikemanager.domain.model.BikesWithUsage).usageByBikeId[bikeId]
}
