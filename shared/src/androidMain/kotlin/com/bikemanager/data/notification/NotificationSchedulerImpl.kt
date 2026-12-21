package com.bikemanager.data.notification

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.bikemanager.data.error.ErrorHandler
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
    context: Context,
    private val errorHandler: ErrorHandler,
) : NotificationScheduler {

    private val workManager = WorkManager.getInstance(context)

    override suspend fun scheduleReminder(
        reminder: MaintenanceReminder,
        delay: Duration
    ): Result<Unit> = errorHandler.catching("planification du rappel ${reminder.maintenanceId}") {
        val workRequest = OneTimeWorkRequestBuilder<MaintenanceNotificationWorker>()
            .setInitialDelay(delay.toJavaDuration())
            .setInputData(ReminderWorkData.write(reminder))
            .addTag(reminder.maintenanceId)
            .addTag(REMINDER_TAG)
            .build()

        workManager.enqueueUniqueWork(reminder.maintenanceId, ExistingWorkPolicy.REPLACE, workRequest)
        Napier.d { "Rappel planifié : ${reminder.maintenanceId}, délai : $delay" }
    }

    override suspend fun cancelReminder(maintenanceId: String): Result<Unit> =
        errorHandler.catching("annulation du rappel $maintenanceId") {
            workManager.cancelUniqueWork(maintenanceId)
            Napier.d { "Rappel annulé : $maintenanceId" }
        }

    override suspend fun cancelAllReminders(): Result<Unit> =
        errorHandler.catching("annulation de tous les rappels") {
            workManager.cancelAllWorkByTag(REMINDER_TAG)
            Napier.d { "Tous les rappels annulés" }
        }

    private companion object {
        /** Posé sur chaque rappel pour pouvoir tous les annuler (les rappels planifiés avant ce tag n'en ont pas). */
        const val REMINDER_TAG = "maintenance_reminder"
    }
}
