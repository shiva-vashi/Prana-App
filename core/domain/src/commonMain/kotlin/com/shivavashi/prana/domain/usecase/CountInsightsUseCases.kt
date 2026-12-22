package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.domain.repository.CountsRepository
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.DayTotal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

/** One count plus its japa per day; a null count once it is gone. */
data class CountInsights(val count: Count?, val days: List<DayTotal>)

class ObserveCountInsightsUseCase(private val repository: CountsRepository) {
    operator fun invoke(countId: Long): Flow<CountInsights> =
        combine(repository.observeCount(countId), repository.observeDailyTotals(countId), ::CountInsights)
}

/**
 * What a count's recorded days add up to. A day is active when its net total is above 0; only active
 * days form streaks, the best day and the average.
 */
data class CountStats(
    val today: Int = 0,
    /** Active days in a row up to today, or up to yesterday while today has nothing yet. */
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    /** The latest one when several days tie; null without an active day. */
    val bestDay: DayTotal? = null,
    val activeAverage: Int = 0,
    /** The first active day; null when there is no history. */
    val since: LocalDate? = null,
)

/**
 * The stats for [days] (any order, at most one entry a day) as of [today]. Days after [today] exist
 * after travelling west; they count like any other, so the travel doesn't break a streak.
 */
fun countStats(days: List<DayTotal>, today: LocalDate): CountStats {
    val todayAmount = days.firstOrNull { it.day == today }?.amount?.coerceAtLeast(0) ?: 0
    val active = days.filter { it.amount > 0 }.sortedBy { it.day }
    if (active.isEmpty()) return CountStats(today = todayAmount)
    var run = 0
    var longest = 0
    var previous: LocalDate? = null
    active.forEach { (day, _) ->
        run = if (previous?.daysUntil(day) == 1) run + 1 else 1
        previous = day
        longest = maxOf(longest, run)
    }
    return CountStats(
        today = todayAmount,
        // [run] is now the streak that ends on the last active day.
        currentStreak = if (active.last().day.daysUntil(today) <= 1) run else 0,
        longestStreak = longest,
        bestDay = active.asReversed().maxBy { it.amount },
        activeAverage = (active.sumOf { it.amount.toLong() } / active.size).toInt(),
        since = active.first().day,
    )
}
