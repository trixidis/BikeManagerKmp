package com.bikemanager.domain.repository

import com.bikemanager.domain.common.Result

/** Everything the signed-in user owns in the database, as a whole. */
interface UserDataRepository {
    /** Deletes all the signed-in user's data (bikes, maintenances). Fails when nobody is signed in. */
    suspend fun deleteAllUserData(): Result<Unit>
}
