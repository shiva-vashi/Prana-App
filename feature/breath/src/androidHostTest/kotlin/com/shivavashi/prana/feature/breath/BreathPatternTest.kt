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
        assertEquals(
            listOf(
                BreathPhase.INHALE,
                BreathPhase.CHANT_A,
                BreathPhase.CHANT_U,
                BreathPhase.CHANT_M,
                BreathPhase.REST,
            ),
            phases(BreathPattern.OM),
        )
    }

    @Test
    fun cycles_areAsLongAsTheirSteps() {
        assertEquals(listOf(8.seconds, 16.seconds, 22.seconds), BreathPattern.entries.map { it.rhythm().cycle })
    }

    @Test
    fun boxSeconds_setEverySideOfTheBoxOnly() {
        BOX_SECONDS.forEach { seconds ->
            assertEquals(List(4) { seconds.seconds }, BreathPattern.BOX.rhythm(seconds).steps.map { it.length })
        }
        assertEquals(BreathPattern.EVEN.rhythm(), BreathPattern.EVEN.rhythm(6))
        assertEquals(BreathPattern.OM.rhythm(), BreathPattern.OM.rhythm(6))
    }

    @Test
    fun omSeconds_areDividedSoEachSoundIsTwiceTheOneBefore() {
        assertEquals(
            listOf(4.seconds, 3.seconds, 6.seconds, 12.seconds, 4.seconds),
            BreathPattern.OM.rhythm(omSeconds = 21).steps.map { it.length },
        )
        OM_SECONDS.forEach { total ->
            val rhythm = BreathPattern.OM.rhythm(omSeconds = total)
            val (a, u, m) = rhythm.steps.drop(1).map { it.length / 1.seconds }
            assertEquals((4 + total + 4).seconds, rhythm.cycle)
            assertEquals(a * 2, u, 0.000001)
            assertEquals(u * 2, m, 0.000001)
        }
        assertEquals(BreathPattern.EVEN.rhythm(), BreathPattern.EVEN.rhythm(omSeconds = 21))
        assertEquals(BreathPattern.BOX.rhythm(), BreathPattern.BOX.rhythm(omSeconds = 21))
    }

    @Test
    fun chant_emptiesTheLungsEvenlyOverAllThreeSounds() {
        val rhythm = BreathPattern.OM.rhythm()
        (0..13).forEach { second ->
            assertEquals(1f - second / 14f, rhythm.momentAt((4 + second).seconds).fullness, 0.0001f)
        }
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
        assertEquals(BreathMoment(BreathPhase.CHANT_A, secondsLeft = 2, fullness = 1f, phaseNumber = 1), moment)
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
        assertEquals(184.seconds, BreathPattern.EVEN.rhythm().sessionLength(3.0)) // 180 s is 22.5 breaths
        assertEquals(192.seconds, BreathPattern.BOX.rhythm().sessionLength(3.0))
        assertEquals(22.seconds, BreathPattern.OM.rhythm().sessionLength(MIN_SESSION_MINUTES))
        assertEquals(66.seconds, BreathPattern.OM.rhythm().sessionLength(1.1)) // exactly 3 breaths
        BreathPattern.entries.map { it.rhythm() }.forEach { rhythm ->
            SESSION_MINUTES.forEach { minutes ->
                val length = rhythm.sessionLength(minutes.toDouble())
                assertEquals(0, length.inWholeSeconds % rhythm.cycle.inWholeSeconds)
                assertEquals(true, length >= minutes.minutes && length < minutes.minutes + rhythm.cycle)
            }
        }
    }

    @Test
    fun rest_keepsTheLungsEmptyUntilTheNextOm() {
        val rhythm = BreathPattern.OM.rhythm()
        assertEquals(
            BreathMoment(BreathPhase.REST, secondsLeft = 4, fullness = 0f, phaseNumber = 4),
            rhythm.momentAt(18.seconds),
        )
        assertEquals(0f, rhythm.momentAt(21.seconds).fullness)
        assertEquals(BreathPhase.INHALE, rhythm.momentAt(22.seconds).phase)
    }

    @Test
    fun chanted_fillsOneSoundAfterTheOther() {
        val rhythm = BreathPattern.OM.rhythm()
        val sounds = rhythm.steps.filter { it.phase.isChant }
        fun filled(second: Int) = sounds.map { chanted(it, rhythm.momentAt(second.seconds)) }
        listOf(
            2 to listOf(0f, 0f, 0f), // breathing in
            5 to listOf(0.5f, 0f, 0f),
            8 to listOf(1f, 0.5f, 0f),
            14 to listOf(1f, 1f, 0.5f),
            19 to listOf(0f, 0f, 0f), // resting
        ).forEach { (second, expected) ->
            expected.zip(filled(second)).forEach { (want, got) -> assertEquals(want, got, 0.0001f, "at $second") }
        }
    }

    @Test
    fun clock_roundsUpSoZeroIsTheEnd() {
        assertEquals("3:04", formatClock(184.seconds))
        assertEquals("0:01", formatClock(1.milliseconds))
        assertEquals("0:00", formatClock(Duration.ZERO))
    }
}
