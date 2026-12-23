package com.shivavashi.prana.domain.repository

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.CountSettings
import com.shivavashi.prana.model.DayTotal
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/**
 * The data boundary for japa counts. Interface in
 * :core:domain, SQLDelight implementation in :core:data.
 */
interface CountsRepository {
    /** All counts, unsorted. */
    fun observeCounts(): Flow<List<Count>>

    /** One count, or null once it is deleted. */
    fun observeCount(id: Long): Flow<Count?>

    /** The count's net japa for each day recorded, oldest first. */
    fun observeDailyTotals(countId: Long): Flow<List<DayTotal>>

    /** The count that japa was last counted on, or null while there is none, or once it is deleted or locked. */
    fun observeLastCounted(): Flow<Count?>

    /** The net japa of [day] over all counts, deleted ones included. */
    fun observeTotalOf(day: LocalDate): Flow<Long>

    /** Creates a count starting at 0, in the group [groupId] if given: both or neither. Returns its id. */
    suspend fun create(title: String, goal: Int?, groupId: Long? = null): Outcome<Long>

    suspend fun rename(id: Long, title: String): Outcome<Unit>

    /** Adds [delta] to done, never going below zero. */
    suspend fun adjust(id: Long, delta: Int): Outcome<Unit>

    /** Sets done directly (clamped at zero). */
    suspend fun setDone(id: Long, done: Int): Outcome<Unit>

    /** Replaces the count's goal and overrides. */
    suspend fun updateCountSettings(id: Long, settings: CountSettings): Outcome<Unit>

    /** Locks every count whose goal is reached and that isn't locked yet. */
    suspend fun completeReached(): Outcome<Unit>

    suspend fun delete(id: Long): Outcome<Unit>

    /** Re-inserts a deleted count as it was (undo). */
    suspend fun restore(count: Count): Outcome<Unit>
}
