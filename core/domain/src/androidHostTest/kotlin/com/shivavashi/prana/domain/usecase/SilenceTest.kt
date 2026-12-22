package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.model.MAX_SILENCE_COUNT
import com.shivavashi.prana.model.SilenceSession
import com.shivavashi.prana.testing.FakeSilenceRepository
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** The course of a sitting, and what the saved ones add up to. */
class SilenceTest {

    private val today = LocalDate(2026, 12, 22)
    private val startedAt = Instant.parse("2026-12-22T06:00:00Z")
    private var now = startedAt
    private val clock = object : Clock {
        override fun now() = this@SilenceTest.now
    }
    private val repository = FakeSilenceRepository()
    private val end = EndSilenceUseCase(repository, clock)

    private fun saved(daysAgo: Int, thoughts: Int, attempts: Int = 0, minutes: Int = 10) = SilenceSession(
        id = 0,
        startedAt = startedAt,
        day = today.minus(daysAgo, DateTimeUnit.DAY),
        plannedSeconds = minutes * 60,
        actualSeconds = minutes * 60,
        thoughts = thoughts,
        attempts = attempts,
    )

    private suspend fun start() = StartSilenceUseCase(repository, { today }, clock)(600)

    @Test
    fun end_storesTheTimeReallySat() = runTest {
        listOf(
            0.seconds to 1,
            90.seconds to 90,
            10.minutes to 600,
            3.minutes + 10.minutes to 600,
        ).forEach { (sat, expected) ->
            repository.sessions.value = emptyList()
            now = startedAt
            start()
            now += sat
            end(repository.sessions.value.single())
            assertEquals(expected, repository.sessions.value.single().actualSeconds, "after $sat")
        }
    }

    @Test
    fun remaining_neverExceedsTheLengthWhenTheClockIsSetBack() = runTest {
        start()
        val session = repository.sessions.value.single()
        assertEquals(10.minutes, session.remaining(startedAt - 60.minutes))
        assertEquals(0.seconds, session.remaining(startedAt + 60.minutes))
    }

    @Test
    fun start_doesNothingWhileAnotherSittingIsOpen() = runTest {
        start()
        start()
        assertEquals(1, repository.sessions.value.size)
    }

    @Test
    fun impossibleNumbers_areRefused() = runTest {
        val start = StartSilenceUseCase(repository, { today }, clock)
        val save = SaveSilenceUseCase(repository)
        assertFailsWith<IllegalArgumentException> { start(5) }
        assertFailsWith<IllegalArgumentException> { start(180 * 60 + 1) }
        assertFailsWith<IllegalArgumentException> { save(1, -1, 0, "") }
        assertFailsWith<IllegalArgumentException> { save(1, 0, 10_000, "") }
    }

    @Test
    fun aThought_isStoredWithItsMoment() = runTest {
        start()
        val countThought = CountThoughtUseCase(repository, clock)
        // The clock can be set back or forward meanwhile.
        listOf(0.seconds, 95.seconds, (-5).minutes, 20.minutes).forEach {
            now = startedAt + it
            countThought(repository.sessions.value.single())
        }
        assertEquals(listOf(0, 95, 0, 600), repository.sessions.value.single().taps)
        val full = repository.sessions.value.single().copy(taps = List(MAX_SILENCE_COUNT) { 0 })
        countThought(full)
        assertEquals(4, repository.sessions.value.single().taps.size)
    }

    @Test
    fun tapsPerBead_spreadTheTimeSatOverAMala() {
        val session = saved(0, thoughts = 5).copy(actualSeconds = 540, taps = listOf(0, 4, 5, 270, 540))
        val beads = session.tapsPerBead()
        assertEquals(108, beads.size)
        assertEquals(
            mapOf(0 to 2, 1 to 1, 54 to 1, 107 to 1),
            beads.withIndex().filter { it.value > 0 }.associate {
                it.index to
                    it.value
            },
        )
    }

    @Test
    fun save_trimsTheNote() = runTest {
        start()
        end(repository.sessions.value.single())
        SaveSilenceUseCase(repository)(1, 4, 2, "  calm \n")
        assertEquals("calm", repository.sessions.value.single().note)
    }

    @Test
    fun points_coverExactlyTheRange() {
        SilenceRange.entries.forEach { range ->
            val points = silencePoints(emptyList(), SilenceMetric.THOUGHTS, range, today)
            assertEquals(today.minus(range.days - 1, DateTimeUnit.DAY), points.first().from, "$range")
            assertEquals(today, points.last().to, "$range")
            points.zip(points.drop(1)).forEach { (a, b) ->
                assertEquals(a.to, b.from.minus(1, DateTimeUnit.DAY), "$range")
            }
        }
        assertEquals(30, silencePoints(emptyList(), SilenceMetric.THOUGHTS, SilenceRange.MONTH, today).size)
        assertEquals(52, silencePoints(emptyList(), SilenceMetric.THOUGHTS, SilenceRange.YEAR, today).size)
    }

    @Test
    fun points_leaveOutDaysBeyondTheRangeAndUnsavedSittings() {
        val sessions = listOf(
            saved(0, thoughts = 9).copy(thoughts = null),
            saved(359, thoughts = 6),
            saved(360, thoughts = 50),
        )
        val points = silencePoints(sessions, SilenceMetric.THOUGHTS, SilenceRange.YEAR, today)
        assertEquals(6.0, points.first().value)
        assertEquals(1, points.count { it.value != null })
    }

    @Test
    fun points_weighSittingsByTheirLength() {
        // 12 thoughts in 40 minutes.
        val sessions = listOf(saved(1, thoughts = 10, attempts = 4, minutes = 30), saved(2, thoughts = 2, minutes = 10))
        fun last(metric: SilenceMetric) = silencePoints(sessions, metric, SilenceRange.QUARTER, today).last().value
        assertEquals(3.0, last(SilenceMetric.THOUGHTS))
        assertEquals(1.0, last(SilenceMetric.ATTEMPTS))
        assertEquals(40.0 / 7, last(SilenceMetric.MINUTES))
    }

    @Test
    fun points_tellNoThoughtsFromNoSitting() {
        val points = silencePoints(listOf(saved(0, thoughts = 0)), SilenceMetric.THOUGHTS, SilenceRange.MONTH, today)
        assertEquals(0.0, points.last().value)
        assertNull(points.first().value)
    }

    @Test
    fun stats_compareTheLastThirtyDaysWithThoseBefore() {
        val stats = silenceStats(
            listOf(saved(0, 0), saved(0, 4), saved(1, 2), saved(29, 2), saved(30, 8), saved(59, 6), saved(60, 99)),
            today,
        )
        assertEquals(SilenceStats(7, 2, 2, 1, recentThoughts = 2.0, earlierThoughts = 7.0), stats)
    }

    @Test
    fun stats_areEmptyWithoutASavedSitting() =
        assertEquals(SilenceStats(), silenceStats(listOf(saved(0, 1).copy(thoughts = null)), today))
}
