package com.shivavashi.prana.domain.repository

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.model.Reminder
import kotlinx.coroutines.flow.Flow

/** Stores the daily reminder on this phone. */
interface ReminderRepository {
    /** The saved reminder; off at the default time until one is saved. */
    fun observe(): Flow<Reminder>

    suspend fun save(reminder: Reminder): Outcome<Unit>
}
