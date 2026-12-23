package com.shivavashi.prana.domain.repository

import com.shivavashi.prana.common.error.Outcome
import kotlinx.coroutines.flow.Flow

/** The ids of the shortcuts on Home, in order. Whether each can still be opened is for the features to say. */
interface ShortcutsRepository {
    /** Null before the first choice; empty when the user wants none. */
    fun observe(): Flow<List<String>?>

    /** Applies [change] to the ids as they are stored now. Calls take effect in the order they are made. */
    suspend fun update(change: (List<String>?) -> List<String>): Outcome<Unit>
}
