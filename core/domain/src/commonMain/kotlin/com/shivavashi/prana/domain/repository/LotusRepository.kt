package com.shivavashi.prana.domain.repository

import com.shivavashi.prana.common.error.Outcome
import kotlinx.coroutines.flow.Flow

/** The japa the lotus pond grows from. */
data class PondJapa(
    /** All japa ever recorded, deleted counts included. Net, so it can be negative. */
    val recorded: Long = 0,
    /** What the user added by editing the total; negative if they lowered it. */
    val added: Long = 0,
    /** The total the pond last showed; null before the first look. */
    val seen: Long? = null,
) {
    val total: Long get() = recorded + added
}

interface LotusRepository {
    fun observeJapa(): Flow<PondJapa>

    /** Makes the total [total] now; japa done later adds to it. Null goes back to what is recorded. */
    suspend fun setTotal(total: Long?): Outcome<Unit>

    /** Remembers that the pond showed [total]. */
    suspend fun markSeen(total: Long): Outcome<Unit>
}
