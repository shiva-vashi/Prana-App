package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.MAX_VOW_AMOUNT
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.locksBeforeVowEnds
import com.shivavashi.prana.model.vowProgress
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

/** A vow's progress, worked out from its days alone. */
class VowProgressTest {

    private val start = LocalDate(2026, 12, 1)
    private val vow = Vow(1, 1, "Gayatri", "", dailyAmount = 108, lengthDays = 21, startDay = start, false)

    private fun day(number: Int) = start.plus(number - 1, DateTimeUnit.DAY)

    /** The amounts of day 1, 2, 3 and so on. */
    private fun amounts(vararg perDay: Int) = perDay.withIndex().associate { (i, amount) -> day(i + 1) to amount }

    private fun fullDays(count: Int) = amounts(*IntArray(count) { 108 })

    @Test
    fun firstDay_isDayOneAndPending() {
        val progress = vowProgress(vow, amounts(54), day(1))
        assertEquals(emptyList(), progress.marks)
        assertEquals(1, progress.dayNumber)
        assertEquals(54, progress.todayAmount)
        assertFalse(progress.isTodayKept)
        assertEquals(LocalDate(2026, 12, 21), progress.lastDay)
    }

    @Test
    fun today_isKeptOnceTheAmountIsReachedButNeverMissedBeforeItEnds() {
        val before = vowProgress(vow, amounts(108, 107), day(2))
        assertEquals(listOf(true), before.marks)
        assertEquals(0, before.missedDays)
        assertEquals(2, before.dayNumber)

        val after = vowProgress(vow, amounts(108, 108), day(2))
        assertEquals(listOf(true, true), after.marks)
        assertEquals(2, after.dayNumber)
        assertTrue(after.isTodayKept)

        assertEquals(listOf(true, false), vowProgress(vow, amounts(108, 107), day(3)).marks)
    }

    @Test
    fun missedDays_areMarkedAndTheVowGoesOn() {
        val progress = vowProgress(vow, amounts(108, 0, 200, -5), day(5))
        assertEquals(listOf(true, false, true, false), progress.marks)
        assertEquals(2, progress.keptDays)
        assertEquals(2, progress.missedDays)
        assertEquals(5, progress.dayNumber)
        assertEquals(day(21), progress.lastDay)
    }

    @Test
    fun restartRule_startsAgainTheDayAfterAMiss() {
        val progress = vowProgress(vow.copy(restartOnMiss = true), amounts(108, 108, 0, 108), day(5))
        assertEquals(listOf(true), progress.marks)
        assertEquals(1, progress.missedDays)
        assertEquals(2, progress.dayNumber)
        assertEquals(day(24), progress.lastDay)
    }

    @Test
    fun restartRule_afterMissingYesterdayTodayIsDayOne() {
        val progress = vowProgress(vow.copy(restartOnMiss = true), amounts(108, 0), day(3))
        assertEquals(1, progress.dayNumber)
        assertEquals(day(23), progress.lastDay)
    }

    @Test
    fun lastDay_finishesWhenKept() {
        assertFalse(vowProgress(vow, fullDays(20), day(21)).isFinished)
        val done = vowProgress(vow, fullDays(21), day(21))
        assertTrue(done.isFinished)
        assertEquals(21, done.keptDays)
        assertEquals(21, done.dayNumber)
    }

    @Test
    fun lastDay_finishesWithAMissOnceItHasPassed() {
        val done = vowProgress(vow, fullDays(20), day(22))
        assertTrue(done.isFinished)
        assertEquals(20, done.keptDays)
        assertEquals(1, done.missedDays)
    }

    @Test
    fun afterTheEnd_laterDaysChangeNothing() {
        val done = vowProgress(vow, fullDays(30), day(40))
        assertEquals(21, done.marks.size)
        assertEquals(day(21), done.lastDay)
        assertEquals(21, done.dayNumber)
    }

    @Test
    fun travellingWest_givesTheSameDayAgain() {
        // Kept nothing on day 3, flew west, and it is day 3 once more... or even before the start.
        assertEquals(listOf(true, true), vowProgress(vow, fullDays(2), day(3)).marks)
        val early = vowProgress(vow, amounts(108), start.plus(-1, DateTimeUnit.DAY))
        assertEquals(1, early.dayNumber)
        assertFalse(early.isTodayKept)
        assertEquals(emptyList(), early.marks)
    }

    @Test
    fun goal_mustHoldTheWholeVow() {
        val count = Count(1, "A", done = 100, goal = 100 + 108 * 21, startedAt = Instant.fromEpochMilliseconds(0))
        assertFalse(locksBeforeVowEnds(listOf(count), 108, 21))
        assertTrue(locksBeforeVowEnds(listOf(count), 109, 21))
        assertTrue(locksBeforeVowEnds(listOf(count), MAX_VOW_AMOUNT, 108)) // no overflow
        assertFalse(locksBeforeVowEnds(listOf(count.copy(goal = null)), 108, 108))
        // A group's counts add up, and one without a goal never runs out.
        assertFalse(locksBeforeVowEnds(listOf(count, count), 216, 21))
        assertTrue(locksBeforeVowEnds(listOf(count, count), 217, 21))
        assertFalse(locksBeforeVowEnds(listOf(count, count.copy(goal = null)), 1_000, 21))
    }
}
