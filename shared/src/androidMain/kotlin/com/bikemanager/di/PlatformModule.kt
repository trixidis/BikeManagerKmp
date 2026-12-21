package com.bikemanager.di

import android.app.Application
import android.content.Context
import com.bikemanager.data.auth.AppleSignInGatewayImpl
import com.bikemanager.data.auth.CurrentActivityHolder
import com.bikemanager.domain.auth.AppleSignInGateway
import android.content.pm.ApplicationInfo
import com.bikemanager.data.export.MaintenanceHistoryExporterImpl
import com.bikemanager.data.invoice.InvoiceRepositoryImpl
import com.bikemanager.data.notification.MaintenanceReminderNotifier
import com.bikemanager.data.notification.NotificationSchedulerImpl
import com.bikemanager.domain.export.MaintenanceHistoryExporter
import com.bikemanager.domain.invoice.InvoiceRepository
import com.bikemanager.domain.notification.NotificationScheduler
import com.bikemanager.domain.notification.ReminderSettings
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Module Android pour les dépendances platform-specific.
 */
actual val platformModule: Module = module {
    single { ReminderSettings.forBuild(isDebugBuild = get<Context>().isDebuggable()) }
    single<NotificationScheduler> { NotificationSchedulerImpl(get(), get()) }
    single { MaintenanceReminderNotifier(get()) }
    single<MaintenanceHistoryExporter> { MaintenanceHistoryExporterImpl(get(), get()) }
    single<InvoiceRepository> { InvoiceRepositoryImpl(get(), get()) }
    // createdAtStart : doit suivre les Activities dès la première
    single(createdAtStart = true) { CurrentActivityHolder(get<Context>().applicationContext as Application) }
    single<AppleSignInGateway> { AppleSignInGatewayImpl(get()) }
}

/** Vrai pour les builds debug de l'app (le BuildConfig de androidApp n'est pas visible depuis shared). */
private fun Context.isDebuggable(): Boolean =
    (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
