package com.shivavashi.prana.domain.repository

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.model.JapaSession
import kotlinx.coroutines.flow.Flow

/**
 * The counter's data boundary. The interface lives in :core:domain; the
 * implementation (SQLDelight) lives in :core:data, so nothing above the
 * repository knows how data is stored (Section 8).
 */
interface CounterRepository {
    /** Today's session, emitting a fresh value on every change. */
    fun observeToday(): Flow<JapaSession>

    /** All recorded days, newest first. */
    fun observeHistory(): Flow<List<JapaSession>>

    /** Increments today's count by one. */
    suspend fun increment(): Outcome<Unit>

    /** Resets today's count to zero. */
    suspend fun reset(): Outcome<Unit>
}
