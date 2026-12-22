package com.bikemanager.data.session

import dev.gitlive.firebase.auth.FirebaseAuth

/**
 * Who the data belongs to: the repositories read `users/{uid}/…`.
 * Internal to the data layer, so repositories do not depend on [com.bikemanager.domain.repository.AuthRepository].
 */
fun interface UserSession {
    /** The signed-in user's id, or null when nobody is signed in. */
    fun uidOrNull(): String?
}

class FirebaseUserSession(private val auth: FirebaseAuth) : UserSession {
    override fun uidOrNull(): String? = auth.currentUser?.uid
}
