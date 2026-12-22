package com.shivavashi.prana.feature.breath

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** Where a session is at any moment, worked out from the elapsed time alone. */
class BreathPatternTest {

    private fun phases(pattern: BreathPattern): List<BreathPhase> {
        val rhythm = pattern.rhythm()
        return (0 until rhythm.cycle.inWholeSeconds).map { rhythm.momentAt(it.seconds).phase }.distinctRuns()
    }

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
        assertEquals(listOf(8.seconds, 16.seconds, 14.seconds), BreathPattern.entries.map { it.rhythm().cycle })
    }

    @Test
    fun boxSeconds_setEverySideOfTheBoxOnly() {
        BOX_SECONDS.forEach { seconds ->
            assertEquals(List(4) { seconds }, BreathPattern.BOX.rhythm(seconds).steps.map { it.seconds })
        }
        assertEquals(BreathPattern.EVEN.rhythm(), BreathPattern.EVEN.rhythm(6))
        assertEquals(BreathPattern.OM.rhythm(), BreathPattern.OM.rhythm(6))
    }

    @Test
    fun secondsLeft_countDownFromTheWholePhaseToOne() {
        val left = listOf(0, 999, 1_000, 3_000, 3_999).map {
            BreathPattern.EVEN.rhythm().momentAt(it.milliseconds).secondsLeft
        }
        assertEquals(listOf(4, 4, 3, 1, 1), left)
    }

    @Test
    fun phaseBoundary_belongsToTheNextPhase() {
        val moment = BreathPattern.OM.rhythm().momentAt(4.seconds)
        assertEquals(BreathMoment(BreathPhase.CHANT, secondsLeft = 10, fullness = 1f, phaseNumber = 1), moment)
    }

    @Test
    fun fullness_growsHoldsAndShrinks() {
        val fullness = listOf(0, 2, 6, 10, 14).map { BreathPattern.BOX.rhythm().momentAt(it.seconds).fullness }
        assertEquals(listOf(0f, 0.5f, 1f, 0.5f, 0f), fullness)
    }

    @Test
    fun phaseNumber_keepsCountingOverCycles() {
        assertEquals(4, BreathPattern.BOX.rhythm().momentAt(16.seconds).phaseNumber)
        assertEquals(BreathPhase.INHALE, BreathPattern.BOX.rhythm().momentAt(16.seconds).phase)
    }

    @Test
    fun sessionLength_endsWithAWholeBreath() {
        assertEquals(184.seconds, BreathPattern.EVEN.rhythm().sessionLength(3)) // 180 s is 22.5 breaths
        assertEquals(192.seconds, BreathPattern.BOX.rhythm().sessionLength(3))
        BreathPattern.entries.map { it.rhythm() }.forEach { rhythm ->
            SESSION_MINUTES.forEach { minutes ->
                val length = rhythm.sessionLength(minutes)
                assertEquals(0, length.inWholeSeconds % rhythm.cycle.inWholeSeconds)
                assertEquals(true, length >= minutes.minutes && length < minutes.minutes + rhythm.cycle)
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
