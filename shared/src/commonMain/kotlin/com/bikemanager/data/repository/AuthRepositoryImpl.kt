package com.bikemanager.data.repository

import com.bikemanager.data.error.ErrorHandler
import com.bikemanager.domain.common.Result
import com.bikemanager.domain.model.User
import com.bikemanager.domain.repository.AuthRepository
import com.bikemanager.domain.common.ErrorReporter
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.FirebaseUser
import dev.gitlive.firebase.auth.GoogleAuthProvider
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.database.database
import io.github.aakira.napier.Napier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeout

/**
 * Common implementation of AuthRepository using GitLive Firebase SDK.
 * Works on both Android and iOS.
 */
class AuthRepositoryImpl(
    private val errorHandler: ErrorHandler,
    private val errorReporter: ErrorReporter,
) : AuthRepository {

    private val auth = Firebase.auth

    override fun getCurrentUser(): User? {
        return auth.currentUser?.toUser()
    }

    override fun observeAuthState(): Flow<User?> {
        return auth.authStateChanged.map { firebaseUser ->
            firebaseUser?.toUser()
        }
    }

    override suspend fun signInWithGoogle(idToken: String): Result<User> {
        return errorHandler.catching("signing in with Google") {
            Napier.d { "Signing in with Google credential" }
            val credential = GoogleAuthProvider.credential(idToken, null)
            val result = auth.signInWithCredential(credential)
            val user = result.user ?: throw Exception("Sign-in failed: no user returned")
            Napier.d { "Successfully signed in: ${user.uid}" }
            errorReporter.setUserId(user.uid)
            user.toUser()
        }
    }

    override suspend fun signOut(): Result<Unit> {
        return errorHandler.catching("signing out") {
            Napier.d { "Signing out" }
            auth.signOut()
            errorReporter.setUserId("")
        }
    }

    override suspend fun deleteUserData(uid: String): Result<Unit> {
        return errorHandler.catching("deleting user data") {
            withTimeout(15_000L) {
                Napier.d { "Deleting all data for user: $uid" }
                Firebase.database.reference("users").child(uid).removeValue()
                Napier.d { "Successfully deleted user data for: $uid" }
            }
        }
    }

    override suspend fun deleteAccount(): Result<Unit> {
        return errorHandler.catching("deleting account") {
            withTimeout(15_000L) {
                Napier.d { "Deleting Firebase Auth account" }
                val user = auth.currentUser ?: throw Exception("No authenticated user")
                user.delete()
                Napier.d { "Successfully deleted Firebase Auth account" }
            }
        }
    }

    override fun isSignedIn(): Boolean {
        return auth.currentUser != null
    }

    private fun FirebaseUser.toUser(): User {
        return User(
            uid = uid,
            email = email,
            displayName = displayName,
            photoUrl = photoURL
        )
    }
}
