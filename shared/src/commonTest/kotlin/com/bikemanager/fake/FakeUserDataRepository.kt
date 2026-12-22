package com.bikemanager.fake

import com.bikemanager.domain.common.AppError
import com.bikemanager.domain.common.Result
import com.bikemanager.domain.repository.UserDataRepository

class FakeUserDataRepository : UserDataRepository {
    var deleteCount = 0
        private set
    var shouldFail = false

    override suspend fun deleteAllUserData(): Result<Unit> {
        if (shouldFail) return Result.Failure(AppError.DatabaseError("Delete user data failed"))
        deleteCount++
        return Result.Success(Unit)
    }
}
