package com.bikemanager.data.auth

import android.app.Activity
import android.app.Application
import android.os.Bundle

/**
 * Garde l'Activity au premier plan, pour les flux qui doivent en lancer une autre
 * (OAuth Apple). Suit le cycle de vie de l'application : rien à enregistrer dans les Activities.
 *
 * Doit être créé au démarrage de Koin (`createdAtStart`), avant la première Activity.
 */
class CurrentActivityHolder(application: Application) {

    var current: Activity? = null
        private set

    init {
        application.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityResumed(activity: Activity) {
                current = activity
            }

            override fun onActivityPaused(activity: Activity) {
                if (current === activity) current = null
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityStarted(activity: Activity) = Unit
            override fun onActivityStopped(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
    }
}
