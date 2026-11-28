package com.shivavashi.prana.feature.counter

import com.shivavashi.prana.feature.counter.ui.defaultCountTitle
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
    @Test
    fun lastDaysFillsGapsAndHidesNegativeNets() {
        val today = LocalDate(2026, 11, 28)
        val days = GroupInsightsViewModel.lastDays(
            listOf(
                DayTotal(LocalDate(2026, 11, 1), 500),
                DayTotal(LocalDate(2026, 11, 27), -3),
                DayTotal(today, 108),
            ),
            today,
        )
        assertEquals(14, days.size)
        assertEquals(LocalDate(2026, 11, 15), days.first().day)
        assertEquals(listOf(0, 108), days.takeLast(2).map { it.amount })
        assertEquals(108, days.sumOf { it.amount })
    }
}
