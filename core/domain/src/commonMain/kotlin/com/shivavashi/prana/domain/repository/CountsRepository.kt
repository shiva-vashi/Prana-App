package com.shivavashi.prana.domain.repository

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.CounterViewMode
import com.shivavashi.prana.model.DayTotal
import kotlinx.coroutines.flow.Flow

/**
 * The data boundary for japa counts and counter settings. Interface in
 * :core:domain, SQLDelight implementation in :core:data (Section 8).
 */
@Suppress("TooManyFunctions") // one function per repository operation
interface CountsRepository {
    /** All counts, unsorted. */
    fun observeCounts(): Flow<List<Count>>

    /** One count, or null once it is deleted. */
    fun observeCount(id: Long): Flow<Count?>

    fun observeSettings(): Flow<CounterSettings>

    /** The count's net japa for each day recorded, oldest first. */
    fun observeDailyTotals(countId: Long): Flow<List<DayTotal>>

    /** Creates a count starting at 0; returns its id. */
    suspend fun create(title: String, goal: Int?): Outcome<Long>

    suspend fun rename(id: Long, title: String): Outcome<Unit>

    /** Adds [delta] to done, never going below zero. */
    suspend fun adjust(id: Long, delta: Int): Outcome<Unit>

    /** Sets done directly (clamped at zero). */
    suspend fun setDone(id: Long, done: Int): Outcome<Unit>

    /** Goal and per-count overrides; null means none / use default. */
    suspend fun updateCountSettings(
        id: Long,
        goal: Int?,
        view: CounterViewMode?,
        sound: Boolean?,
        haptics: Boolean?,
    ): Outcome<Unit>

    /** Locks every count whose goal is reached and that isn't locked yet. */
    suspend fun completeReached(): Outcome<Unit>

    suspend fun delete(id: Long): Outcome<Unit>

    /** Re-inserts a deleted count as it was (undo). */
    suspend fun restore(count: Count): Outcome<Unit>

    /**
     * Applies [change] to the settings as they are stored now. Calls take effect in the order they are made,
     * so change only the fields you mean to: the rest may have changed since you read them.
     */
    suspend fun updateSettings(change: (CounterSettings) -> CounterSettings): Outcome<Unit>
}
