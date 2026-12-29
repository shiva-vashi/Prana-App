package com.shivavashi.prana.feature.counter.insights

import com.shivavashi.prana.domain.usecase.CountStats
import com.shivavashi.prana.model.DayTotal
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** Longest range drawn; older days drop off the start. */
internal const val MAX_DAYS = 60

/** The days to draw for [recorded] ones with these [stats]; none without history. */
fun drawnDays(recorded: List<DayTotal>, stats: CountStats, today: LocalDate): List<DayTotal> =
    stats.since?.let { since ->
        dayRange(
            recorded = recorded.filter { it.day >= since },
            today = today,
            start = since,
            // Past today only for japa recorded there before travelling west, not for an empty row.
            end = recorded.filter { it.amount > 0 }.maxOf { it.day },
        )
    }.orEmpty()

/**
 * Days from [start] (or the first recorded day, if earlier) to [end] — or today when there's no
 * target date or it has passed. At most [MAX_DAYS]: half of them before today, and more where
 * fewer lie ahead. Net totals never go below zero.
 */
internal fun dayRange(recorded: List<DayTotal>, today: LocalDate, start: LocalDate, end: LocalDate?): List<DayTotal> {
    val byDay = recorded.associate { it.day to it.amount }
    val first = minOf(start, recorded.minOfOrNull { it.day } ?: start, today)
    val last = maxOf(end ?: today, today)
    var from = first
    if (from.daysUntil(last) >= MAX_DAYS) {
        val half = today.minus(DatePeriod(days = MAX_DAYS / 2))
        from = maxOf(first, minOf(half, last.minus(DatePeriod(days = MAX_DAYS - 1))))
    }
    val to = minOf(last, from.plus(DatePeriod(days = MAX_DAYS - 1)))
    return (0..from.daysUntil(to)).map { offset ->
        val day = from.plus(DatePeriod(days = offset))
        DayTotal(day, (byDay[day] ?: 0).coerceAtLeast(0))
    }
}
