package com.shivavashi.prana.domain.repository

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.model.Reminder
import kotlinx.coroutines.flow.Flow

/** Stores the reminders on this phone. */
interface ReminderRepository {
    /** Earliest time of day first. */
    fun observe(): Flow<List<Reminder>>

    /** Adds [reminder] if its id is 0, or else changes the saved one. Returns its id. */
    suspend fun save(reminder: Reminder): Outcome<Long>

    suspend fun delete(id: Long): Outcome<Unit>
}
