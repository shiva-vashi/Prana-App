package com.shivavashi.prana.domain.repository

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.model.SilenceSession
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/** The user's sittings in silence. */
interface SilenceRepository {
    /** Newest first, the open one included. */
    fun observeSessions(): Flow<List<SilenceSession>>

    /** Starts a sitting; does nothing while another one is running or waits for its form. */
    suspend fun start(startedAt: Instant, day: LocalDate, plannedSeconds: Int): Outcome<Unit>

    /** Adds a thought at [second] of the running sitting [id]; does nothing once it is over. */
    suspend fun addTap(id: Long, second: Int): Outcome<Unit>

    /** Stores how long the running sitting [id] was; does nothing if it is over already. */
    suspend fun end(id: Long, actualSeconds: Int): Outcome<Unit>

    /** Stores the form of the sitting [id], for the first time or again. */
    suspend fun save(id: Long, thoughts: Int, attempts: Int, note: String): Outcome<Unit>

    suspend fun delete(id: Long): Outcome<Unit>
}
