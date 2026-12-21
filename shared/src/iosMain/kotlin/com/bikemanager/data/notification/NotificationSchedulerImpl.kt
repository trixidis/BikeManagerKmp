package com.bikemanager.data.notification

import bikemanager.shared.generated.resources.Res
import bikemanager.shared.generated.resources.reminder_notification_body
import bikemanager.shared.generated.resources.reminder_notification_title
import com.bikemanager.data.error.ErrorHandler
import com.bikemanager.domain.notification.MaintenanceReminder
import com.bikemanager.domain.notification.NotificationScheduler
import io.github.aakira.napier.Napier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import org.jetbrains.compose.resources.getString
import platform.Foundation.NSError
import platform.UserNotifications.*
import kotlin.coroutines.resume
import kotlin.time.Duration
import kotlin.time.DurationUnit
import com.bikemanager.domain.common.Result as DomainResult

/**
 * Implémentation iOS de [NotificationScheduler] utilisant UNUserNotificationCenter.
 * Les clés de userInfo sont lues par `iosApp/NotificationDelegate.swift`.
 */
class NotificationSchedulerImpl(
    private val errorHandler: ErrorHandler,
) : NotificationScheduler {

    private val notificationCenter = UNUserNotificationCenter.currentNotificationCenter()

    override suspend fun scheduleReminder(
        reminder: MaintenanceReminder,
        delay: Duration
    ): DomainResult<Unit> = try {
        // Demander les permissions (si pas déjà accordées)
        val isAuthorized = requestAuthorization()
        if (!isAuthorized) {
            Napier.w { "Permissions de notification refusées" }
            return DomainResult.Success(Unit) // Fonctionnement silencieux
        }

        val title = getString(Res.string.reminder_notification_title)
        val body = getString(Res.string.reminder_notification_body, reminder.maintenanceName)
        val content = UNMutableNotificationContent().apply {
            setTitle(title)
            setBody(body)
            setSound(UNNotificationSound.defaultSound())
            setUserInfo(
                mapOf(
                    "bikeId" to reminder.bikeId,
                    "bikeName" to reminder.bikeName,
                    "countingMethod" to reminder.countingMethod.name,
                    "openTab" to "todo"
                )
            )
        }

        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(
            timeInterval = delay.toDouble(DurationUnit.SECONDS),
            repeats = false
        )

        val request = UNNotificationRequest.requestWithIdentifier(
            identifier = reminder.maintenanceId,
            content = content,
            trigger = trigger
        )

        suspendCancellableCoroutine { continuation ->
            notificationCenter.addNotificationRequest(request) { error: NSError? ->
                if (error != null) {
                    Napier.e { "Erreur lors de la planification du rappel : ${error.localizedDescription}" }
                    continuation.resume(DomainResult.Failure(errorHandler.handle(Exception(error.localizedDescription))))
                } else {
                    Napier.d { "Rappel planifié : ${reminder.maintenanceId}, délai : $delay" }
                    continuation.resume(DomainResult.Success(Unit))
                }
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Napier.e("Erreur lors de la planification du rappel", e)
        DomainResult.Failure(errorHandler.handle(e))
    }

    override suspend fun cancelReminder(notificationId: String): DomainResult<Unit> = try {
        notificationCenter.removePendingNotificationRequestsWithIdentifiers(listOf(notificationId))
        Napier.d { "Notification annulée : $notificationId" }
        DomainResult.Success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Napier.e("Erreur lors de l'annulation de la notification", e)
        DomainResult.Failure(errorHandler.handle(e))
    }

    override suspend fun cancelAllReminders(): DomainResult<Unit> = try {
        notificationCenter.removeAllPendingNotificationRequests()
        Napier.d { "Toutes les notifications annulées" }
        DomainResult.Success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Napier.e("Erreur lors de l'annulation des notifications", e)
        DomainResult.Failure(errorHandler.handle(e))
    }

    /**
     * Demande les permissions de notification.
     * @return true si autorisé, false sinon
     */
    private suspend fun requestAuthorization(): Boolean = suspendCancellableCoroutine { continuation ->
        notificationCenter.requestAuthorizationWithOptions(
            options = UNAuthorizationOptionAlert or UNAuthorizationOptionSound or UNAuthorizationOptionBadge
        ) { granted, error ->
            if (error != null) {
                Napier.w { "Erreur lors de la demande de permission : ${error.localizedDescription}" }
                continuation.resume(false)
            } else {
                continuation.resume(granted)
            }
        }
    }
}
