import java.util.Properties
import groovy.json.JsonSlurper

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose.compiler)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
}

/**
 * Extracts the Web Client ID (OAuth client_type: 3) from a google-services.json file.
 */
fun getWebClientId(buildType: String): String {
    val googleServicesFile = file("src/$buildType/google-services.json")
    if (!googleServicesFile.exists()) {
        return "MISSING_GOOGLE_SERVICES_JSON"
    }

    val json = JsonSlurper().parseText(googleServicesFile.readText()) as Map<*, *>
    val clients = json["client"] as? List<*> ?: return "NO_CLIENT_FOUND"

    for (client in clients) {
        val clientMap = client as? Map<*, *> ?: continue
        val oauthClients = clientMap["oauth_client"] as? List<*> ?: continue

        for (oauth in oauthClients) {
            val oauthMap = oauth as? Map<*, *> ?: continue
            if (oauthMap["client_type"] == 3) {
                return oauthMap["client_id"] as? String ?: continue
            }
        }
    }
    return "WEB_CLIENT_ID_NOT_FOUND"
}

android {
    namespace = "com.bikemanager.android"
    compileSdk {
        version = release(37) {
            minorApiLevel = 0
        }
    }

    defaultConfig {
        applicationId = "com.bikemanager.android"
        minSdk = 24
        targetSdk = 37
        // La version vient de version.txt, mis à jour par release-please (voir docs/RELEASE.md).
        // versionCode = MAJEUR * 10000 + MINEUR * 100 + PATCH (1.5.0 -> 10500) : il augmente
        // automatiquement à chaque version, sans rien modifier à la main.
        val appVersion = rootProject.file("version.txt").readText().trim()
        val (major, minor, patch) = appVersion.split(".").map { it.toInt() }
        require(minor < 100 && patch < 100) { "version.txt : mineur et patch doivent rester < 100 ($appVersion)" }
        versionCode = major * 10000 + minor * 100 + patch
        // La CI peut suffixer le versionName (ex: "1.5.0-ci.42+abc1234") pour
        // identifier facilement le build installé sur le téléphone.
        val ciVersionSuffix = (project.findProperty("ciVersionSuffix") as String?).orEmpty()
        versionName = "$appVersion$ciVersionSuffix"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        create("release") {
            val keystorePropertiesFile = rootProject.file("keystore.properties")
            if (keystorePropertiesFile.exists()) {
                val keystoreProperties = Properties()
                keystoreProperties.load(keystorePropertiesFile.inputStream())

                storeFile = file(keystoreProperties["storeFile"] as String)
                storePassword = keystoreProperties["storePassword"] as String
                keyAlias = keystoreProperties["keyAlias"] as String
                keyPassword = keystoreProperties["keyPassword"] as String
            }
        }
    }

    buildTypes {
        debug {
            // Web Client ID extracted from src/debug/google-services.json
            buildConfigField("String", "WEB_CLIENT_ID", "\"${getWebClientId("debug")}\"")
        }
        release {
            // Web Client ID extracted from src/release/google-services.json
            buildConfigField("String", "WEB_CLIENT_ID", "\"${getWebClientId("release")}\"")

            isMinifyEnabled = true
            isShrinkResources = true
            ndk { debugSymbolLevel = "FULL" }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            val releaseSigningConfig = signingConfigs.findByName("release")
            if (releaseSigningConfig?.storeFile != null) {
                signingConfig = releaseSigningConfig
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(project(":shared"))

    // AndroidX Core
    implementation(libs.androidx.core)
    implementation(libs.androidx.lifecycle.runtime)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.activity.compose)

    // Compose
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.navigation)
    debugImplementation(libs.compose.ui.tooling)

    // Koin
    implementation(libs.koin.android)
    implementation(libs.koin.compose)
    implementation("io.insert-koin:koin-androidx-workmanager:3.5.3")

    // Coil
    implementation(libs.coil.compose)

    // Firebase - Commented out as they are already in shared module via GitLive
    // implementation(platform(libs.firebase.bom))
    // implementation(libs.firebase.auth)
    // implementation(libs.firebase.database)
    implementation(libs.play.services.auth)

    // Coroutines
    implementation(libs.coroutines.android)

    // Napier
    implementation(libs.napier)

    // KMPAuth
    implementation(libs.kmpauth.google)
    implementation(libs.kmpauth.firebase)
    implementation(libs.kmpauth.uihelper)

    // WorkManager
    implementation("androidx.work:work-runtime-ktx:2.9.0")

    // Testing
    testImplementation(libs.junit)
}
