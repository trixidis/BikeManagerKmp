package com.bikemanager.fake

import com.bikemanager.domain.common.Result
import com.bikemanager.domain.notification.MaintenanceReminder
import com.bikemanager.domain.notification.NotificationScheduler
import kotlin.time.Duration

class FakeNotificationScheduler : NotificationScheduler {
    private val scheduled = mutableMapOf<String, Pair<MaintenanceReminder, Duration>>()

    override suspend fun scheduleReminder(reminder: MaintenanceReminder, delay: Duration): Result<Unit> {
        scheduled[reminder.maintenanceId] = reminder to delay
        return Result.Success(Unit)
    }

    override suspend fun cancelReminder(maintenanceId: String): Result<Unit> {
        scheduled.remove(maintenanceId)
        return Result.Success(Unit)
    }

    override suspend fun cancelAllReminders(): Result<Unit> {
        scheduled.clear()
        return Result.Success(Unit)
    }

    fun isScheduled(maintenanceId: String): Boolean = maintenanceId in scheduled

    fun scheduledReminder(maintenanceId: String): MaintenanceReminder? = scheduled[maintenanceId]?.first

    fun scheduledDelay(maintenanceId: String): Duration? = scheduled[maintenanceId]?.second
}
