package com.bikemanager.di

import com.bikemanager.data.repository.AuthRepositoryImpl
import com.bikemanager.data.repository.BikeRepositoryImpl
import com.bikemanager.data.repository.MaintenanceRepositoryImpl
import com.bikemanager.data.repository.UserDataRepositoryImpl
import com.bikemanager.data.error.ErrorReporterUserTracker
import com.bikemanager.data.session.FirebaseUserSession
import com.bikemanager.data.session.UserSession
import com.bikemanager.domain.repository.UserDataRepository
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.FirebaseAuth
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.database.database
import com.bikemanager.domain.repository.AuthRepository
import com.bikemanager.domain.repository.BikeRepository
import com.bikemanager.domain.repository.MaintenanceRepository
import com.bikemanager.domain.usecase.auth.DeleteAccountUseCase
import com.bikemanager.domain.usecase.auth.GetCurrentUserUseCase
import com.bikemanager.domain.usecase.auth.SignInUseCase
import com.bikemanager.domain.usecase.auth.SignInWithAppleUseCase
import com.bikemanager.domain.usecase.auth.SignOutUseCase
import com.bikemanager.domain.usecase.bike.AddBikeUseCase
import com.bikemanager.domain.usecase.bike.DeleteBikeUseCase
import com.bikemanager.domain.usecase.bike.GetBikeUseCase
import com.bikemanager.domain.usecase.bike.GetBikesUseCase
import com.bikemanager.domain.usecase.bike.GetBikesWithUsageUseCase
import com.bikemanager.domain.usecase.bike.UpdateBikeUseCase
import com.bikemanager.data.error.CrashlyticsErrorReporter
import com.bikemanager.data.error.ErrorHandler
import com.bikemanager.data.time.SystemClock
import com.bikemanager.domain.common.ErrorReporter
import com.bikemanager.domain.common.Clock
import com.bikemanager.domain.usecase.invoice.DeleteInvoiceUseCase
import com.bikemanager.domain.usecase.invoice.GetInvoicePagesUseCase
import com.bikemanager.domain.usecase.invoice.SaveInvoiceUseCase
import com.bikemanager.domain.usecase.invoice.PrepareInvoiceSharingUseCase
import com.bikemanager.domain.usecase.maintenance.AddDoneMaintenanceUseCase
import com.bikemanager.domain.usecase.maintenance.AddMaintenanceUseCase
import com.bikemanager.domain.usecase.maintenance.AddTodoMaintenanceUseCase
import com.bikemanager.domain.usecase.maintenance.DeleteMaintenanceUseCase
import com.bikemanager.domain.usecase.maintenance.ExportMaintenanceHistoryUseCase
import com.bikemanager.domain.usecase.maintenance.GetMaintenancesUseCase
import com.bikemanager.domain.usecase.maintenance.MarkMaintenanceDoneUseCase
import com.bikemanager.domain.usecase.notification.CancelMaintenanceReminderUseCase
import com.bikemanager.domain.usecase.notification.ScheduleMaintenanceReminderUseCase
import com.bikemanager.domain.usecase.notification.ShouldDeliverMaintenanceReminderUseCase
import com.bikemanager.presentation.auth.AuthViewModelMvi
import com.bikemanager.presentation.bikes.BikesViewModelMvi
import com.bikemanager.presentation.maintenancedetail.MaintenanceDetailViewModel
import com.bikemanager.presentation.maintenances.MaintenancesViewModelMvi
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * Shared Koin module for dependency injection.
 * Uses Firebase Realtime Database with offline persistence as single source of truth.
 * Includes platformModule for platform-specific dependencies.
 */
val sharedModule: Module = module {
    includes(platformModule)

    // Error handling and reporting (Crashlytics)
    single<ErrorReporter> { CrashlyticsErrorReporter() }
    single { ErrorHandler(get()) }
    // createdAtStart: follows the signed-in user from launch (restored session included)
    single(createdAtStart = true) { ErrorReporterUserTracker(get<FirebaseAuth>(), get()) }

    // Firebase SDK entry points, injected instead of read statically by each repository
    single { Firebase.auth }
    single { Firebase.database }
    single<UserSession> { FirebaseUserSession(get()) }

    // Repositories (Firebase with offline persistence)
    single<AuthRepository> { AuthRepositoryImpl(get(), get()) }
    single<BikeRepository> { BikeRepositoryImpl(get(), get(), get()) }
    single<MaintenanceRepository> { MaintenanceRepositoryImpl(get(), get(), get()) }
    single<UserDataRepository> { UserDataRepositoryImpl(get(), get(), get()) }
    single<Clock> { SystemClock }

    // Bike Use Cases
    factory { GetBikesUseCase(get()) }
    factory { GetBikeUseCase(get()) }
    factory { GetBikesWithUsageUseCase(get(), get()) }
    factory { AddBikeUseCase(get()) }
    factory { UpdateBikeUseCase(get()) }
    factory { DeleteBikeUseCase(get(), get(), get(), get()) }

    // Maintenance Use Cases
    factory { GetMaintenancesUseCase(get()) }
    factory { AddMaintenanceUseCase(get()) }
    factory { AddDoneMaintenanceUseCase(get(), get()) }
    factory { AddTodoMaintenanceUseCase(get(), get(), get()) }
    factory { MarkMaintenanceDoneUseCase(get(), get(), get()) }
    factory { DeleteMaintenanceUseCase(get(), get()) }
    factory { ExportMaintenanceHistoryUseCase(get()) }

    // Notification Use Cases
    factory { ScheduleMaintenanceReminderUseCase(get(), get()) }
    factory { CancelMaintenanceReminderUseCase(get()) }
    factory { ShouldDeliverMaintenanceReminderUseCase(get()) }

    // Auth Use Cases
    factory { GetCurrentUserUseCase(get()) }
    factory { SignInUseCase(get()) }
    factory { SignInWithAppleUseCase(get(), get()) }
    factory { SignOutUseCase(get()) }
    factory { DeleteAccountUseCase(get(), get(), get(), get()) }

    // Invoice Use Cases
    factory { GetInvoicePagesUseCase(get()) }
    factory { SaveInvoiceUseCase(get()) }
    factory { DeleteInvoiceUseCase(get()) }
    factory { PrepareInvoiceSharingUseCase(get()) }

    // ViewModels (MVI Pattern)
    // Scoped to their ViewModelStoreOwner (screen / navigation entry), never singletons
    viewModel { AuthViewModelMvi(get(), get(), get(), get(), get(), get()) }
    viewModel { BikesViewModelMvi(get(), get(), get(), get(), get()) }
    viewModel { (bikeId: String) ->
        MaintenancesViewModelMvi(
            bikeId = bikeId,
            getMaintenancesUseCase = get(),
            getBikeUseCase = get(),
            addDoneMaintenanceUseCase = get(),
            addTodoMaintenanceUseCase = get(),
            restoreMaintenanceUseCase = get(),
            markMaintenanceDoneUseCase = get(),
            deleteMaintenanceUseCase = get(),
            deleteInvoiceUseCase = get(),
            exportMaintenanceHistoryUseCase = get(),
            errorReporter = get()
        )
    }
    viewModel { (maintenanceId: String) ->
        MaintenanceDetailViewModel(
            maintenanceId = maintenanceId,
            getInvoicePagesUseCase = get(),
            saveInvoiceUseCase = get(),
            deleteInvoiceUseCase = get(),
            prepareInvoiceSharingUseCase = get(),
            errorReporter = get()
        )
    }
}
