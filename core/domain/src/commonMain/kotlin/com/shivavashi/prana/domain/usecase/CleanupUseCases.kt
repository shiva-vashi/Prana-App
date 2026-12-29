package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.CleanupRepository
import com.shivavashi.prana.model.CleanupAmounts
import com.shivavashi.prana.model.CleanupPart
import kotlinx.coroutines.flow.Flow

/** Erasing the app's data, all of it or in parts. */
class CleanupUseCases(private val repository: CleanupRepository) {

    fun observeAmounts(): Flow<CleanupAmounts> = repository.observeAmounts()

    suspend fun erase(parts: Set<CleanupPart>): Outcome<Unit> = repository.erase(parts)
}
