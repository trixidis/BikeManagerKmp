package com.bikemanager.domain.usecase.maintenance

import com.bikemanager.domain.common.Result
import com.bikemanager.fake.FakeClock
import com.bikemanager.fake.FakeMaintenanceRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AddDoneMaintenanceUseCaseTest {
    private val repository = FakeMaintenanceRepository()
    private val clock = FakeClock(now = 42L)
    private val useCase = AddDoneMaintenanceUseCase(AddMaintenanceUseCase(repository), clock)

    @Test
    fun `adds a done maintenance dated now`() = runTest {
        assertTrue(useCase("bike1", "Pneu avant", 12000f) is Result.Success)

        val maintenance = repository.getCurrentMaintenances().single()
        assertTrue(maintenance.isDone)
        assertEquals(12000f, maintenance.value)
        assertEquals(42L, maintenance.date)
        assertEquals("bike1", maintenance.bikeId)
    }

    @Test
    fun `rejects a blank name`() = runTest {
        assertTrue(useCase("bike1", " ", 1f) is Result.Failure)
        assertTrue(repository.getCurrentMaintenances().isEmpty())
    }
}
