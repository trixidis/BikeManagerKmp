package com.bikemanager.di

import com.bikemanager.data.auth.AppleSignInGatewayImpl
import com.bikemanager.domain.auth.AppleSignInGateway
import com.bikemanager.data.export.MaintenanceHistoryExporterImpl
import com.bikemanager.data.invoice.InvoiceRepositoryImpl
import com.bikemanager.data.notification.NotificationSchedulerImpl
import com.bikemanager.domain.export.MaintenanceHistoryExporter
import com.bikemanager.domain.invoice.InvoiceRepository
import com.bikemanager.domain.notification.NotificationScheduler
import com.bikemanager.domain.notification.ReminderSettings
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.Platform
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Module iOS pour les dépendances platform-specific.
 */
@OptIn(ExperimentalNativeApi::class)
actual val platformModule: Module = module {
    single { ReminderSettings.forBuild(isDebugBuild = Platform.isDebugBinary) }
    single<NotificationScheduler> { NotificationSchedulerImpl() }
    single<MaintenanceHistoryExporter> { MaintenanceHistoryExporterImpl() }
    single<InvoiceRepository> { InvoiceRepositoryImpl() }
    single<AppleSignInGateway> { AppleSignInGatewayImpl() }
}
