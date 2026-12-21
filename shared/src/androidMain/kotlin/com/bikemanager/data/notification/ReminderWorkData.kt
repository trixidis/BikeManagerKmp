package com.bikemanager.data.notification

import androidx.work.Data
import com.bikemanager.domain.model.CountingMethod
import com.bikemanager.domain.notification.MaintenanceReminder

/**
 * (Dé)sérialisation d'un [MaintenanceReminder] dans les input data WorkManager.
 * Les rappels planifiés avant l'ajout de `maintenance_name` sont ignorés (read renvoie null).
 */
internal object ReminderWorkData {
    private const val KEY_NOTIFICATION_ID = "notification_id"
    private const val KEY_MAINTENANCE_NAME = "maintenance_name"
    private const val KEY_BIKE_ID = "bike_id"
    private const val KEY_BIKE_NAME = "bike_name"
    private const val KEY_COUNTING_METHOD = "counting_method"

    fun write(reminder: MaintenanceReminder): Data = Data.Builder()
        .putString(KEY_NOTIFICATION_ID, reminder.maintenanceId)
        .putString(KEY_MAINTENANCE_NAME, reminder.maintenanceName)
        .putString(KEY_BIKE_ID, reminder.bikeId)
        .putString(KEY_BIKE_NAME, reminder.bikeName)
        .putString(KEY_COUNTING_METHOD, reminder.countingMethod.name)
        .build()

    /** @return null si les données obligatoires manquent. */
    fun read(data: Data): MaintenanceReminder? {
        val maintenanceId = data.getString(KEY_NOTIFICATION_ID) ?: return null
        val bikeId = data.getString(KEY_BIKE_ID) ?: return null
        val maintenanceName = data.getString(KEY_MAINTENANCE_NAME) ?: return null
        val countingMethod = data.getString(KEY_COUNTING_METHOD)
            ?.let { name -> CountingMethod.entries.firstOrNull { it.name == name } }
            ?: CountingMethod.KM
        return MaintenanceReminder(
            maintenanceId = maintenanceId,
            maintenanceName = maintenanceName,
            bikeId = bikeId,
            bikeName = data.getString(KEY_BIKE_NAME).orEmpty(),
            countingMethod = countingMethod,
        )
    }
}
