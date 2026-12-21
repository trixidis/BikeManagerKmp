package com.bikemanager.data.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import bikemanager.shared.generated.resources.Res
import bikemanager.shared.generated.resources.reminder_channel_description
import bikemanager.shared.generated.resources.reminder_channel_name
import bikemanager.shared.generated.resources.reminder_notification_body
import bikemanager.shared.generated.resources.reminder_notification_title
import com.bikemanager.domain.notification.MaintenanceReminder
import io.github.aakira.napier.Napier
import org.jetbrains.compose.resources.getString

/**
 * Affiche la notification Android d'un rappel de maintenance.
 */
class MaintenanceReminderNotifier(
    private val context: Context
) {
    private val notificationManager: NotificationManager
        get() = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    suspend fun show(reminder: MaintenanceReminder) {
        ensureChannel()

        val notificationId = reminder.maintenanceId.hashCode()
        val intent = Intent(Intent.ACTION_VIEW, reminder.toDeepLink()).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(getString(Res.string.reminder_notification_title))
            .setContentText(getString(Res.string.reminder_notification_body, reminder.maintenanceName))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        notificationManager.notify(notificationId, notification)
        Napier.d { "Rappel affiché : ${reminder.maintenanceId}" }
    }

    /** Idempotent : Android ignore la création d'un canal qui existe déjà. */
    private suspend fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(Res.string.reminder_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = getString(Res.string.reminder_channel_description)
        }
        notificationManager.createNotificationChannel(channel)
    }

    /**
     * Deep link lu par `MainActivity.parseDeepLink`. Uri.Builder encode les paramètres :
     * un nom de moto contenant `&`, `=` ou des espaces ne casse plus le lien.
     */
    private fun MaintenanceReminder.toDeepLink(): Uri = Uri.Builder()
        .scheme("bikemanager")
        .authority("maintenance")
        .appendQueryParameter("bikeId", bikeId)
        .appendQueryParameter("bikeName", bikeName)
        .appendQueryParameter("countingMethod", countingMethod.name)
        .appendQueryParameter("openTab", "todo")
        .build()

    private companion object {
        const val CHANNEL_ID = "maintenance_reminders"
    }
}
