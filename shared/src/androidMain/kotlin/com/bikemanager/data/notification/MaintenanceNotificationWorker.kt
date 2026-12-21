package com.bikemanager.data.notification

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.bikemanager.domain.usecase.notification.ShouldDeliverMaintenanceReminderUseCase
import io.github.aakira.napier.Napier
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Point d'entrée WorkManager d'un rappel planifié par [NotificationSchedulerImpl].
 * Ne fait qu'orchestrer : la règle métier est dans le use case, l'affichage dans [MaintenanceReminderNotifier].
 *
 * WorkManager instancie lui-même les workers, d'où l'injection Koin par [KoinComponent].
 */
class MaintenanceNotificationWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params), KoinComponent {

    private val shouldDeliverReminder: ShouldDeliverMaintenanceReminderUseCase by inject()
    private val notifier: MaintenanceReminderNotifier by inject()

    override suspend fun doWork(): Result {
        val reminder = ReminderWorkData.read(inputData)
        if (reminder == null) {
            Napier.w { "Données de rappel manquantes, annulation" }
            return Result.failure()
        }

        if (shouldDeliverReminder(reminder)) {
            notifier.show(reminder)
        } else {
            Napier.w { "Rappel ${reminder.maintenanceId} ignoré : la moto ${reminder.bikeId} n'existe plus" }
        }
        // Succès dans tous les cas : un rappel ignoré ne doit pas être rejoué.
        return Result.success()
    }
}
