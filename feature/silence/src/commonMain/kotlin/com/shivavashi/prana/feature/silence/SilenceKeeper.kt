package com.shivavashi.prana.feature.silence

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.usecase.EndSilenceUseCase
import com.shivavashi.prana.domain.usecase.ObserveSilenceUseCase
import com.shivavashi.prana.model.SilenceSession
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.map
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * Keeps the bell in step with the running silence while the app is open, on whatever page. Ending or
 * discarding a silence is enough to stop its bell. When the app isn't open, only [SilenceAlarm.schedule]
 * is left to ring it.
 */
class SilenceKeeper(
    private val observe: ObserveSilenceUseCase,
    private val end: EndSilenceUseCase,
    private val alarm: SilenceAlarm,
    private val clock: Clock,
) {
    suspend fun run() = observe().map { all -> all.firstOrNull { it.isRunning } }
        // A tapped thought changes the session too, but not when its bell rings.
        .distinctUntilChangedBy { session -> session?.let { it.id to it.endsAt } }
        .collectLatest { if (it == null) alarm.stop() else accompany(it) }

    private suspend fun accompany(session: SilenceSession) {
        if (session.remaining(clock.now()) > Duration.ZERO) {
            alarm.schedule(session.endsAt)
            // In small steps: a sleeping phone stops the delay, but not the clock.
            while (true) {
                val left = session.remaining(clock.now())
                if (left == Duration.ZERO) break
                delay(minOf(left, STEP))
            }
            alarm.ring()
            delay(RING_TIME)
        } else {
            // The app was opened after the end: the bell may still be ringing, or its time is long over.
            val left = session.endsAt + RING_TIME - clock.now()
            if (left > Duration.ZERO) {
                alarm.ring()
                delay(left)
            }
        }
        // Nobody closed it. The form waits.
        if (end(session) is Outcome.Failure) alarm.stop()
    }

    companion object {
        /** How long the bell rings before it stops by itself. */
        val RING_TIME = 1.minutes
        private val STEP = 1.seconds
    }
}
