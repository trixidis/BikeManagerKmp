package com.bikemanager.android

import android.app.Application
import android.os.StrictMode
import androidx.work.Configuration
import androidx.work.WorkManager
import com.bikemanager.data.local.DatabaseDriverFactory
import com.bikemanager.di.sharedModule
import com.mmk.kmpauth.google.GoogleAuthCredentials
import com.mmk.kmpauth.google.GoogleAuthProvider
import io.github.aakira.napier.DebugAntilog
import io.github.aakira.napier.Napier
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.androidx.workmanager.koin.workManagerFactory
import org.koin.core.context.startKoin
import org.koin.dsl.module

class BikeManagerApp : Application() {
    override fun onCreate() {
        super.onCreate()

        if (BuildConfig.DEBUG) {
            Napier.base(DebugAntilog())

            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder()
                    .detectDiskReads()
                    .detectDiskWrites()
                    .detectNetwork()
                    .penaltyLog() // log dans Logcat
                    //.penaltyDeath() // optionnel : crash pour forcer la correction
                    .build()
            )

            StrictMode.setVmPolicy(
                StrictMode.VmPolicy.Builder()
                    .detectLeakedClosableObjects()
                    .detectActivityLeaks()
                    .penaltyLog()
                    .build()
            )
        }

        // Initialize KMPAuth Google Sign-In with build-specific Web Client ID
        // Debug → Dev Firebase, Release → Prod Firebase
        GoogleAuthProvider.create(credentials = GoogleAuthCredentials(serverId = BuildConfig.WEB_CLIENT_ID))

        startKoin {
            androidLogger()
            androidContext(this@BikeManagerApp)
            workManagerFactory()
            modules(
                androidModule,
                sharedModule
            )
        }
    }
}

/**
 * Android-specific Koin module.
 * Only provides platform-specific dependencies.
 * All Firebase/Auth logic is now in shared module using GitLive SDK.
 */
val androidModule = module {
    // Database Driver Factory (platform-specific)
    single { DatabaseDriverFactory(get()) }
}
