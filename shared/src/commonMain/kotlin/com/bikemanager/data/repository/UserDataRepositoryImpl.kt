package com.bikemanager.data.repository

import com.bikemanager.data.error.ErrorHandler
import com.bikemanager.data.session.UserSession
import com.bikemanager.domain.common.AppError
import com.bikemanager.domain.common.Result
import com.bikemanager.domain.repository.UserDataRepository
import dev.gitlive.firebase.database.FirebaseDatabase
import io.github.aakira.napier.Napier
import kotlinx.coroutines.withTimeout

/** Firebase implementation: the user's data is the `users/{uid}` node. */
class UserDataRepositoryImpl(
    private val session: UserSession,
    private val database: FirebaseDatabase,
    private val errorHandler: ErrorHandler,
) : UserDataRepository {

    override suspend fun deleteAllUserData(): Result<Unit> {
        val uid = session.uidOrNull() ?: return Result.Failure(AppError.AuthError("User not authenticated"))
        return errorHandler.catching("deleting user data") {
            withTimeout(15_000L) {
                Napier.d { "Deleting all data for user: $uid" }
                database.reference("users").child(uid).removeValue()
            }
        }
    }
}
