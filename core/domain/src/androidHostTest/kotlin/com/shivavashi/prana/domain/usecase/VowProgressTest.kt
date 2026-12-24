package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.vowProgress
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** A vow's progress, worked out from its ticks alone. */
class VowProgressTest {

    private val start = LocalDate(2026, 12, 1)
    private val vow = Vow(1, "Morning", "", listOf("Lamp", "Shloka"), length = 21, startDay = start, false)
    private val all = setOf(0, 1)

    private fun day(number: Int) = start.plus(number - 1, DateTimeUnit.DAY)

    /** The vow with the ticks of day 1, 2, 3 and so on. */
    private fun ticked(vararg perDay: Set<Int>, vow: Vow = this.vow) =
        vow.copy(done = perDay.withIndex().associate { (i, ticks) -> day(i + 1) to ticks })

    private fun fullDays(count: Int) = ticked(*Array(count) { all })

    @Test
    fun firstDay_isDayOneAndPending() {
        val progress = vowProgress(ticked(setOf(1)), day(1))
        assertEquals(emptyList(), progress.marks)
        assertEquals(1, progress.number)
        assertFalse(progress.isTodayKept)
        assertEquals(LocalDate(2026, 12, 21), progress.lastDay)
        assertEquals(listOf(day(1)), progress.openTurns.map { it.first })
    }

    @Test
    fun today_isKeptOnceEverythingIsTickedButNeverMissedBeforeItEnds() {
        val before = vowProgress(ticked(all, setOf(0)), day(2))
        assertEquals(listOf(true), before.marks)
        assertEquals(0, before.missedTurns)
        assertEquals(2, before.number)

        val after = vowProgress(ticked(all, all), day(2))
        assertEquals(listOf(true, true), after.marks)
        assertEquals(2, after.number)
        assertTrue(after.isTodayKept)

        assertEquals(listOf(true, false), vowProgress(ticked(all, setOf(0)), day(3)).marks)
    }

    @Test
    fun missedDays_areMarkedAndTheVowGoesOn() {
        val progress = vowProgress(ticked(all, emptySet(), all, setOf(1)), day(5))
        assertEquals(listOf(true, false, true, false), progress.marks)
        assertEquals(2, progress.keptTurns)
        assertEquals(2, progress.missedTurns)
        assertEquals(5, progress.number)
        assertEquals(day(21), progress.lastDay)
        assertEquals(listOf(day(5), day(4)), progress.openTurns.map { it.first })
    }

    @Test
    fun restartRule_startsAgainTheDayAfterAMiss() {
        val restarting = vow.copy(restartOnMiss = true)
        val progress = vowProgress(ticked(all, all, emptySet(), all, vow = restarting), day(5))
        assertEquals(listOf(true), progress.marks)
        assertEquals(1, progress.missedTurns)
        assertEquals(2, progress.number)
        assertEquals(day(24), progress.lastDay)
    }

    @Test
    fun restartRule_tickingYesterdayLateUndoesTheRestart() {
        val restarting = vow.copy(restartOnMiss = true)
        val missed = vowProgress(ticked(all, setOf(0), vow = restarting), day(3))
        assertEquals(1, missed.number)
        assertEquals(day(23), missed.lastDay)
        assertEquals(listOf(day(3), day(2)), missed.openTurns.map { it.first })

        val ticked = vowProgress(ticked(all, all, vow = restarting), day(3))
        assertEquals(3, ticked.number)
        assertEquals(0, ticked.missedTurns)
    }

    @Test
    fun lastDay_finishesWhenKept() {
        assertFalse(vowProgress(fullDays(20), day(21)).isFinished)
        val done = vowProgress(fullDays(21), day(21))
        assertTrue(done.isFinished)
        assertTrue(done.isSettled)
        assertEquals(21, done.keptTurns)
        assertEquals(21, done.number)
    }

    @Test
    fun finished_isNotSettledWhileAMissedDayCanStillBeTicked() {
        // Day 20 was missed, and is yesterday.
        val secondToLast = ticked(*Array(21) { if (it == 19) emptySet() else all })
        val onLastDay = vowProgress(secondToLast, day(21))
        assertTrue(onLastDay.isFinished)
        assertFalse(onLastDay.isSettled)
        assertTrue(vowProgress(secondToLast, day(22)).isSettled)

        // Day 21 was missed, and is yesterday.
        val afterwards = vowProgress(fullDays(20), day(22))
        assertTrue(afterwards.isFinished)
        assertFalse(afterwards.isSettled)
        assertEquals(listOf(day(21)), afterwards.openTurns.map { it.first })
        assertEquals(listOf(20, 1), listOf(afterwards.keptTurns, afterwards.missedTurns))
        assertTrue(vowProgress(fullDays(20), day(23)).isSettled)
    }

    @Test
    fun afterTheEnd_laterDaysChangeNothing() {
        val done = vowProgress(fullDays(30), day(40))
        assertEquals(21, done.marks.size)
        assertEquals(day(21), done.lastDay)
        assertEquals(21, done.number)
        assertEquals(emptyList(), done.openTurns)
    }

    @Test
    fun travellingWest_givesTheSameDayAgain() {
        // Kept nothing on day 3, flew west, and it is day 3 once more... or even before the start.
        assertEquals(listOf(true, true), vowProgress(fullDays(2), day(3)).marks)
        val early = vowProgress(fullDays(1), start.plus(-1, DateTimeUnit.DAY))
        assertEquals(1, early.number)
        assertFalse(early.isTodayKept)
        assertEquals(emptyList(), early.marks)
    }
}
