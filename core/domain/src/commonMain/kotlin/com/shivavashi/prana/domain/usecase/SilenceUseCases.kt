package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.SilenceRepository
import com.shivavashi.prana.model.MAX_SILENCE_COUNT
import com.shivavashi.prana.model.MAX_SILENCE_MINUTES
import com.shivavashi.prana.model.MAX_SILENCE_NOTE
import com.shivavashi.prana.model.MIN_SILENCE_SECONDS
import com.shivavashi.prana.model.SilenceSession
import kotlinx.coroutines.flow.Flow
import kotlin.time.Clock

class ObserveSilenceUseCase(private val repository: SilenceRepository) {
    /** Newest first, the open one included. */
    operator fun invoke(): Flow<List<SilenceSession>> = repository.observeSessions()
}

/** Starts the countdown now, on today's local day. */
class StartSilenceUseCase(
    private val repository: SilenceRepository,
    private val today: TodayProvider,
    private val clock: Clock,
) {
    suspend operator fun invoke(seconds: Int): Outcome<Unit> {
        require(seconds in MIN_SILENCE_SECONDS..MAX_SILENCE_MINUTES * SECONDS_PER_MINUTE)
        return repository.start(clock.now(), today.today(), seconds)
    }
}

/** Counts a thought that came now, during the countdown. */
class CountThoughtUseCase(private val repository: SilenceRepository, private val clock: Clock) {
    suspend operator fun invoke(session: SilenceSession): Outcome<Unit> {
        if (session.taps.size >= MAX_SILENCE_COUNT) return Outcome.Success(Unit)
        val elapsed = (clock.now() - session.startedAt).inWholeSeconds
        return repository.addTap(session.id, elapsed.coerceIn(0, session.plannedSeconds.toLong()).toInt())
    }
}

/** Ends the countdown now: early, or in full once its time is up. The form comes next. */
class EndSilenceUseCase(private val repository: SilenceRepository, private val clock: Clock) {
    suspend operator fun invoke(session: SilenceSession): Outcome<Unit> {
        val elapsed = session.plannedSeconds - session.remaining(clock.now()).inWholeSeconds.toInt()
        return repository.end(session.id, elapsed.coerceIn(1, session.plannedSeconds))
    }
}

class SaveSilenceUseCase(private val repository: SilenceRepository) {
    suspend operator fun invoke(id: Long, thoughts: Int, attempts: Int, note: String): Outcome<Unit> {
        require(thoughts in 0..MAX_SILENCE_COUNT && attempts in 0..MAX_SILENCE_COUNT)
        return repository.save(id, thoughts, attempts, note.trim().take(MAX_SILENCE_NOTE))
    }
}

class DeleteSilenceUseCase(private val repository: SilenceRepository) {
    suspend operator fun invoke(id: Long): Outcome<Unit> = repository.delete(id)
}

private const val SECONDS_PER_MINUTE = 60
