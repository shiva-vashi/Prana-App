package com.shivavashi.prana.domain.repository

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.model.Goal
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

    /** The current goal (daily target + number of days). */
    fun observeGoal(): Flow<Goal>

    /** Increments today's count by one, clamped at the daily target. */
    suspend fun increment(): Outcome<Unit>

    /** Decrements today's count by one, clamped at zero. */
    suspend fun decrement(): Outcome<Unit>

    /** Resets today's count to zero. */
    suspend fun reset(): Outcome<Unit>

    /** Sets today's count directly, clamped to 0..dailyTarget. */
    suspend fun setCount(count: Int): Outcome<Unit>

    /** Updates the goal configuration. */
    suspend fun setGoal(dailyTarget: Int, totalDays: Int): Outcome<Unit>
}
