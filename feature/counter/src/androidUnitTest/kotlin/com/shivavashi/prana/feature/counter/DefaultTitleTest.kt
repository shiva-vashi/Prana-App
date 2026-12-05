package com.shivavashi.prana.feature.counter

import com.shivavashi.prana.feature.counter.common.defaultCountTitle
import com.shivavashi.prana.feature.counter.insights.GroupInsightsViewModel
import com.shivavashi.prana.model.DayTotal
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class DefaultTitleTest {
    private val now = LocalDateTime(2026, 11, 27, 9, 5)

    @Test
    fun usesIsoDateTimeWhenFree() = assertEquals("2026-11-27T09:05", defaultCountTitle(now, listOf("My Japa")))

    @Test
    fun appendsFirstFreeNumber() = assertEquals(
        "2026-11-27T09:05_2",
        defaultCountTitle(now, listOf("2026-11-27T09:05", "2026-11-27t09:05_1 ", "2026-11-27T09:05_3")),
    )
}

class InsightsDaysTest {
    private val today = LocalDate(2026, 11, 28)

    @Test
    fun rangeRunsFromGroupStartToTargetDate() {
        val days = GroupInsightsViewModel.dayRange(
            recorded = listOf(DayTotal(LocalDate(2026, 11, 27), -3), DayTotal(today, 108)),
            today = today,
            start = LocalDate(2026, 11, 25),
            end = LocalDate(2026, 12, 6),
        )
        assertEquals(LocalDate(2026, 11, 25), days.first().day)
        assertEquals(LocalDate(2026, 12, 6), days.last().day)
        assertEquals(12, days.size)
        assertEquals(listOf(0, 108), days.filter { it.day >= LocalDate(2026, 11, 27) }.take(2).map { it.amount })
    }

    @Test
    fun longRangesAreCappedAroundToday() {
        val days = GroupInsightsViewModel.dayRange(emptyList(), today, LocalDate(2026, 1, 1), LocalDate(2027, 12, 31))
        assertEquals(GroupInsightsViewModel.MAX_DAYS, days.size)
        assertEquals(true, today in days.map { it.day })
    }
}
