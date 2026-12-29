package com.shivavashi.prana.testing

import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.CleanupRepository
import com.shivavashi.prana.model.CleanupAmounts
import com.shivavashi.prana.model.CleanupPart
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** Remembers what it was asked to erase; set [amounts] to what there is. */
class FakeCleanupRepository : CleanupRepository {

    var failWrites: Boolean = false
    val amounts = MutableStateFlow(CleanupAmounts())

    /** Null until something is erased. */
    var erased: Set<CleanupPart>? = null
        private set

    override fun observeAmounts(): Flow<CleanupAmounts> = amounts

    override suspend fun erase(parts: Set<CleanupPart>): Outcome<Unit> {
        if (failWrites) return Outcome.Failure(AppError.Storage())
        erased = parts
        return Outcome.Success(Unit)
    }
}
