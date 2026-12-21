package com.bikemanager.data.notification

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.bikemanager.domain.common.ErrorHandler
import com.bikemanager.domain.common.Result
import com.bikemanager.domain.notification.MaintenanceReminder
import com.bikemanager.domain.notification.NotificationScheduler
import io.github.aakira.napier.Napier
import kotlin.time.Duration
import kotlin.time.toJavaDuration

/**
 * Implémentation Android de [NotificationScheduler] : un travail WorkManager unique par maintenance,
 * exécuté par [MaintenanceNotificationWorker].
 */
class NotificationSchedulerImpl(
    context: Context
) : NotificationScheduler {

    private val workManager = WorkManager.getInstance(context)

    override suspend fun scheduleReminder(
        reminder: MaintenanceReminder,
        delay: Duration
    ): Result<Unit> = ErrorHandler.catching("planification du rappel ${reminder.maintenanceId}") {
        val workRequest = OneTimeWorkRequestBuilder<MaintenanceNotificationWorker>()
            .setInitialDelay(delay.toJavaDuration())
            .setInputData(ReminderWorkData.write(reminder))
            .addTag(reminder.maintenanceId)
            .build()

        workManager.enqueueUniqueWork(reminder.maintenanceId, ExistingWorkPolicy.REPLACE, workRequest)
        Napier.d { "Rappel planifié : ${reminder.maintenanceId}, délai : $delay" }
    }

    override suspend fun cancelReminder(maintenanceId: String): Result<Unit> =
        ErrorHandler.catching("annulation du rappel $maintenanceId") {
            workManager.cancelUniqueWork(maintenanceId)
            Napier.d { "Rappel annulé : $maintenanceId" }
        }
}
