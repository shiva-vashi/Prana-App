package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.model.DayTotal
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The streak maths behind a count's insights. */
class CountStatsTest {

    private val today = LocalDate(2026, 12, 21)

    private fun day(date: String, amount: Int = 108) = DayTotal(LocalDate.parse(date), amount)

    @Test
    fun noHistory_isAllZero() {
        val stats = countStats(emptyList(), today)
        assertEquals(CountStats(), stats)
        assertNull(stats.since)
    }

    @Test
    fun todayOnly_startsAStreakOfOne() {
        val stats = countStats(listOf(day("2026-12-21", 54)), today)
        assertEquals(CountStats(54, 1, 1, day("2026-12-21", 54), 54, today), stats)
    }

    @Test
    fun yesterdayOnly_keepsTheStreakStanding() {
        val stats = countStats(listOf(day("2026-12-20"), day("2026-12-21", 0)), today)
        assertEquals(0, stats.today)
        assertEquals(1, stats.currentStreak)
    }

    @Test
    fun aMissedDay_endsTheCurrentStreakButKeepsTheLongest() {
        val days = listOf(day("2026-12-10"), day("2026-12-11"), day("2026-12-12"), day("2026-12-19"))
        val stats = countStats(days, today)
        assertEquals(0, stats.currentStreak)
        assertEquals(3, stats.longestStreak)
    }

    @Test
    fun aGapInTheMiddle_splitsStreaks() {
        val days = listOf(day("2026-12-17"), day("2026-12-18"), day("2026-12-20"), day("2026-12-21"))
        val stats = countStats(days.reversed(), today)
        assertEquals(2, stats.currentStreak)
        assertEquals(2, stats.longestStreak)
        assertEquals(LocalDate(2026, 12, 17), stats.since)
    }

    @Test
    fun streaks_runAcrossMonthAndYearBoundaries() {
        val days = listOf(day("2026-11-30"), day("2026-12-01"), day("2026-12-31"), day("2027-01-01"))
        val stats = countStats(days, LocalDate(2027, 1, 1))
        assertEquals(2, stats.currentStreak)
        assertEquals(2, stats.longestStreak)
    }

    @Test
    fun negativeAndZeroDays_areNotActive() {
        val days = listOf(day("2026-12-18", 0), day("2026-12-19", 100), day("2026-12-20", -5), day("2026-12-21", -3))
        val stats = countStats(days, today)
        assertEquals(CountStats(0, 0, 1, day("2026-12-19", 100), 100, LocalDate(2026, 12, 19)), stats)
    }

    @Test
    fun bestDayIsTheLatestOfATie_andTheAverageSkipsIdleDays() {
        val days = listOf(day("2026-12-01", 200), day("2026-12-05", 0), day("2026-12-09", 200), day("2026-12-21", 101))
        val stats = countStats(days, today)
        assertEquals(day("2026-12-09", 200), stats.bestDay)
        assertEquals(167, stats.activeAverage)
    }

    @Test
    fun daysAfterToday_fromTravellingWestKeepTheStreak() {
        val days = listOf(day("2026-12-20"), day("2026-12-21"), day("2026-12-22", 10))
        val stats = countStats(days, today)
        assertEquals(108, stats.today)
        assertEquals(3, stats.currentStreak)
    }
}
