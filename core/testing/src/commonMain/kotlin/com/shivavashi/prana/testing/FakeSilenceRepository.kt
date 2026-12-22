package com.shivavashi.prana.testing

import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.SilenceRepository
import com.shivavashi.prana.model.SilenceSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/** In-memory [SilenceRepository]; tests can also set [sessions] directly, newest first. */
class FakeSilenceRepository : SilenceRepository {

    var failWrites: Boolean = false
    val sessions = MutableStateFlow(emptyList<SilenceSession>())

    override fun observeSessions(): Flow<List<SilenceSession>> = sessions

    override suspend fun start(startedAt: Instant, day: LocalDate, plannedSeconds: Int): Outcome<Unit> = write {
        if (sessions.value.all { it.isSaved }) {
            val id = (sessions.value.maxOfOrNull { it.id } ?: 0) + 1
            sessions.value = listOf(SilenceSession(id, startedAt, day, plannedSeconds)) + sessions.value
        }
    }

    override suspend fun addTap(id: Long, second: Int): Outcome<Unit> =
        change(id) { if (it.isRunning) it.copy(taps = it.taps + second) else it }

    override suspend fun end(id: Long, actualSeconds: Int): Outcome<Unit> =
        change(id) { if (it.isRunning) it.copy(actualSeconds = actualSeconds) else it }

    override suspend fun save(id: Long, thoughts: Int, attempts: Int, note: String): Outcome<Unit> =
        change(id) { if (it.isRunning) it else it.copy(thoughts = thoughts, attempts = attempts, note = note) }

    override suspend fun delete(id: Long): Outcome<Unit> = write {
        sessions.value = sessions.value.filterNot { it.id == id }
    }

    private fun change(id: Long, change: (SilenceSession) -> SilenceSession) = write {
        sessions.value = sessions.value.map { if (it.id == id) change(it) else it }
    }

    private inline fun write(block: () -> Unit): Outcome<Unit> {
        if (failWrites) return Outcome.Failure(AppError.Storage())
        block()
        return Outcome.Success(Unit)
    }
}
