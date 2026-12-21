package com.bikemanager.domain.usecase.maintenance

import com.bikemanager.domain.common.Result
import com.bikemanager.domain.model.Maintenance
import com.bikemanager.domain.repository.BikeRepository
import com.bikemanager.domain.usecase.notification.ScheduleMaintenanceReminderUseCase
import io.github.aakira.napier.Napier

/**
 * Adds a maintenance to do and schedules its reminder.
 *
 * The reminder is best effort: when the bike cannot be read or the reminder cannot be scheduled,
 * the maintenance is still added and the failure is only logged.
 * @return the id of the new maintenance
 */
class AddTodoMaintenanceUseCase(
    private val addMaintenance: AddMaintenanceUseCase,
    private val bikeRepository: BikeRepository,
    private val scheduleReminder: ScheduleMaintenanceReminderUseCase,
) {
    suspend operator fun invoke(bikeId: String, name: String): Result<String> {
        val result = addMaintenance(
            Maintenance(name = name, value = -1f, date = 0, isDone = false, bikeId = bikeId)
        )
        if (result is Result.Success) scheduleReminderFor(result.value, name, bikeId)
        return result
    }

    private suspend fun scheduleReminderFor(maintenanceId: String, name: String, bikeId: String) {
        val bike = (bikeRepository.getBikeById(bikeId) as? Result.Success)?.value
        if (bike == null) {
            Napier.w { "Bike $bikeId unavailable, no reminder for maintenance $maintenanceId" }
            return
        }
        val scheduled = scheduleReminder(
            maintenanceId = maintenanceId,
            maintenanceName = name,
            bikeId = bikeId,
            bikeName = bike.name,
            countingMethod = bike.countingMethod
        )
        if (scheduled is Result.Failure) {
            Napier.w { "Could not schedule reminder $maintenanceId: ${scheduled.error.message}" }
        }
    }
}
