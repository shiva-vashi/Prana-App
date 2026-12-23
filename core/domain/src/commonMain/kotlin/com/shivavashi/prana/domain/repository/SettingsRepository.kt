package com.shivavashi.prana.domain.repository

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.model.CounterSettings
import kotlinx.coroutines.flow.Flow

/** The settings for the whole app: theme, sound, haptics, the list's sort and the defaults for each count. */
interface SettingsRepository {
    /** The settings as they are stored, or the defaults before the first change. */
    fun observe(): Flow<CounterSettings>

    /**
     * Applies [change] to the settings as they are stored now. Calls take effect in the order they are made,
     * so change only the fields you mean to: the rest may have changed since you read them.
     */
    suspend fun update(change: (CounterSettings) -> CounterSettings): Outcome<Unit>
}
