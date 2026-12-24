package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowRhythm
import com.shivavashi.prana.model.VowTarget
import com.shivavashi.prana.model.VowTurn
import com.shivavashi.prana.model.turnCount
import com.shivavashi.prana.model.vowProgress
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The progress of vows that aren't daily. */
class VowRhythmTest {

    /** A Thursday. */
    private val start = LocalDate(2026, 12, 24)

    private fun vow(rhythm: VowRhythm, length: Int, start: LocalDate = this.start, vararg done: LocalDate) =
        Vow(1, "V", "", listOf("A"), length, start, false, done = done.associateWith { setOf(0) }, rhythm = rhythm)

    private fun december(day: Int) = LocalDate(2026, 12, day)

    private fun january(day: Int) = LocalDate(2027, 1, day)

    @Test
    fun weekly_asksOnlyOnItsDays() {
        val vow = vow(VowRhythm.Weekly(setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY)), length = 2, done = arrayOf(start))
        assertEquals(4, vow.turnCount)
        assertTrue(vowProgress(vow, start).isTodayKept)

        val friday = vowProgress(vow, december(25))
        assertNull(friday.todayTurn)
        assertEquals(listOf(december(24)), friday.openTurns.map { it.first })
        assertEquals(listOf(true), friday.marks)
        // Monday the 28th still belongs to the first week, which began on a Thursday.
        assertEquals(1, friday.number)
        assertEquals(january(4), friday.lastDay)

        val nextWeek = vowProgress(vow, december(31))
        assertEquals(listOf(true, false), nextWeek.marks)
        assertEquals(2, nextWeek.number)
        assertTrue(vowProgress(vow, january(6)).isSettled)
    }

    @Test
    fun weekly_canStartAgainAfterAMiss() {
        val vow = vow(VowRhythm.Weekly(setOf(DayOfWeek.THURSDAY)), length = 3, done = arrayOf(start))
            .copy(restartOnMiss = true)
        val missed = vowProgress(vow, january(1))
        assertEquals(emptyList(), missed.marks)
        assertEquals(1, missed.missedDays)
        assertEquals(1, missed.number)
        assertEquals(january(21), missed.lastDay)
        // It can still be ticked the day after.
        assertEquals(listOf(december(31)), missed.openTurns.map { it.first })
    }

    @Test
    fun anyDayOfTheMonth_isOpenToItsEndAndOneDayLonger() {
        val vow = vow(VowRhythm.Monthly(day = null), length = 3)
        val first = vowProgress(vow, december(28))
        assertEquals(VowTurn(start, december(31)), first.todayTurn)
        assertFalse(first.isTodayKept)
        assertEquals(LocalDate(2027, 2, 28), first.lastDay)

        val late = vowProgress(vow, january(1))
        assertEquals(listOf(january(1), start), late.openTurns.map { it.first })
        assertEquals(2, late.number)
        assertEquals(listOf(january(1)), vowProgress(vow, january(2)).openTurns.map { it.first })
    }

    @Test
    fun anyDayOfTheMonth_staysKeptForTheRestOfIt() {
        val progress =
            vowProgress(vow(VowRhythm.Monthly(day = null), length = 3, done = arrayOf(december(26))), december(30))
        assertTrue(progress.isTodayKept)
        assertEquals(1, progress.number)
        assertEquals(listOf(true), progress.marks)
    }

    @Test
    fun aSetDayOfTheMonth_fallsOnTheLastDayOfAShorterOne() {
        val vow = vow(VowRhythm.Monthly(day = 31), length = 3)
        assertEquals(december(31), vowProgress(vow, december(31)).todayTurn?.first)
        assertEquals(LocalDate(2027, 2, 28), vowProgress(vow, january(5)).lastDay)
        assertEquals(LocalDate(2027, 2, 28), vowProgress(vow, LocalDate(2027, 2, 28)).todayTurn?.first)
    }

    @Test
    fun aSetDayThatHasPassed_beginsNextMonth() {
        val vow = vow(VowRhythm.Monthly(day = 15), length = 2)
        assertNull(vowProgress(vow, december(24)).todayTurn)
        assertEquals(january(15), vowProgress(vow, january(15)).todayTurn?.first)
        assertEquals(LocalDate(2027, 2, 15), vowProgress(vow, start).lastDay)
    }

    @Test
    fun once_isDoneWithTheFirstTick() {
        val vow = vow(VowRhythm.Once(), length = 73)
        val open = vowProgress(vow, january(1))
        assertEquals(VowTurn(start, LocalDate(2027, 3, 6)), open.todayTurn)
        assertFalse(open.isFinished)
        assertNull(vow.reachedDay)

        val done = vow.copy(done = mapOf(january(2) to setOf(0)))
        assertTrue(vowProgress(done, january(3)).isSettled)
        assertEquals(january(2), done.reachedDay)
    }

    @Test
    fun once_needsEveryActionButNotOnTheSameDay() {
        val vow = vow(VowRhythm.Once(), length = 9).copy(actions = listOf("A", "B"), done = mapOf(start to setOf(1)))
        assertFalse(vowProgress(vow, december(26)).isFinished)
        val both = vow.copy(done = vow.done + (december(26) to setOf(0)))
        assertTrue(vowProgress(both, december(26)).isFinished)
        assertEquals(december(26), both.reachedDay)
    }

    @Test
    fun aNumber_isReachedByWhatIsAddedAndCounted() {
        val vow = vow(VowRhythm.Once(VowTarget(100, countsJapa = true)), length = 10)
            .copy(amounts = mapOf(start to 40), japa = mapOf(start to 30L, december(25) to 29L))
        assertEquals(99, vow.total)
        assertFalse(vowProgress(vow, december(25)).isFinished)
        assertNull(vow.reachedDay)
        val reached = vow.copy(japa = vow.japa + (december(26) to 1L))
        assertTrue(vowProgress(reached, december(26)).isSettled)
        assertEquals(december(26), reached.reachedDay)
        assertEquals(0, vow.copy(amounts = emptyMap(), japa = mapOf(start to -7L)).total)
    }

    @Test
    fun aLaterStart_asksForNothingYet() {
        listOf(VowRhythm.Daily, VowRhythm.Monthly(null), VowRhythm.Once()).forEach { rhythm ->
            val progress = vowProgress(vow(rhythm, length = 9, start = january(1)), start)
            assertEquals(emptyList(), progress.openTurns)
            assertEquals(1, progress.number)
            assertFalse(progress.isTodayKept || progress.isFinished)
        }
    }
}
