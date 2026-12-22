package com.shivavashi.prana.feature.breath

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** Where a session is at any moment, worked out from the elapsed time alone. */
class BreathPatternTest {

    private fun phases(pattern: BreathPattern) =
        (0 until pattern.cycle.inWholeSeconds).map { pattern.momentAt(it.seconds).phase }.distinctRuns()

    private fun <T> List<T>.distinctRuns() =
        fold(emptyList<T>()) { runs, item -> if (runs.lastOrNull() == item) runs else runs + item }

    @Test
    fun patterns_goThroughTheirPhasesInOrder() {
        assertEquals(listOf(BreathPhase.INHALE, BreathPhase.EXHALE), phases(BreathPattern.EVEN))
        assertEquals(
            listOf(BreathPhase.INHALE, BreathPhase.HOLD, BreathPhase.EXHALE, BreathPhase.HOLD),
            phases(BreathPattern.BOX),
        )
        assertEquals(listOf(BreathPhase.INHALE, BreathPhase.CHANT), phases(BreathPattern.OM))
    }

    @Test
    fun cycles_areAsLongAsTheirSteps() {
        assertEquals(listOf(8.seconds, 16.seconds, 14.seconds), BreathPattern.entries.map { it.cycle })
    }

    @Test
    fun secondsLeft_countDownFromTheWholePhaseToOne() {
        val left = listOf(0, 999, 1_000, 3_000, 3_999).map {
            BreathPattern.EVEN.momentAt(it.milliseconds).secondsLeft
        }
        assertEquals(listOf(4, 4, 3, 1, 1), left)
    }

    @Test
    fun phaseBoundary_belongsToTheNextPhase() {
        val moment = BreathPattern.OM.momentAt(4.seconds)
        assertEquals(BreathMoment(BreathPhase.CHANT, secondsLeft = 10, fullness = 1f, phaseNumber = 1), moment)
    }

    @Test
    fun fullness_growsHoldsAndShrinks() {
        val fullness = listOf(0, 2, 6, 10, 14).map { BreathPattern.BOX.momentAt(it.seconds).fullness }
        assertEquals(listOf(0f, 0.5f, 1f, 0.5f, 0f), fullness)
    }

    @Test
    fun phaseNumber_keepsCountingOverCycles() {
        assertEquals(4, BreathPattern.BOX.momentAt(16.seconds).phaseNumber)
        assertEquals(BreathPhase.INHALE, BreathPattern.BOX.momentAt(16.seconds).phase)
    }

    @Test
    fun sessionLength_endsWithAWholeBreath() {
        assertEquals(184.seconds, BreathPattern.EVEN.sessionLength(3)) // 180 s is 22.5 breaths
        assertEquals(192.seconds, BreathPattern.BOX.sessionLength(3))
        BreathPattern.entries.forEach { pattern ->
            SESSION_MINUTES.forEach { minutes ->
                val length = pattern.sessionLength(minutes)
                assertEquals(0, length.inWholeSeconds % pattern.cycle.inWholeSeconds)
                assertEquals(true, length >= minutes.minutes && length < minutes.minutes + pattern.cycle)
            }
        }
    }

    @Test
    fun clock_roundsUpSoZeroIsTheEnd() {
        assertEquals("3:04", formatClock(184.seconds))
        assertEquals("0:01", formatClock(1.milliseconds))
        assertEquals("0:00", formatClock(Duration.ZERO))
    }
}
