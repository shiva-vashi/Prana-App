package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.model.DayTotal
import com.shivavashi.prana.model.SilenceSession
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus

enum class SilenceMetric {
    /** Per ten minutes, so that long and short sittings compare fairly; so are [ATTEMPTS]. */
    THOUGHTS,
    ATTEMPTS,

    /** Minutes of silence a day. */
    MINUTES,
}

/** How far back the graph goes, today included, and how many days each of its bars covers. */
enum class SilenceRange(val days: Int, val daysPerBar: Int) { MONTH(30, 1), QUARTER(90, 7), YEAR(360, 7) }

/** One bar of the graph: the average over its days, or null when nobody sat on any of them. */
data class SilencePoint(val from: LocalDate, val to: LocalDate, val value: Double?)

data class SilenceStats(
    val sessions: Int = 0,
    /** Days in a row with a sitting, up to today, or up to yesterday while today has none yet. */
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    /** Sittings without a single thought. */
    val withoutThoughts: Int = 0,
    /** Thoughts per ten minutes in the last 30 days, and in the 30 before; null without a sitting. */
    val recentThoughts: Double? = null,
    val earlierThoughts: Double? = null,
)

/**
 * The bars for [sessions] (saved ones only are counted), oldest first. The last bar ends today; the first
 * one is shorter when the range isn't a whole number of bars.
 */
fun silencePoints(
    sessions: List<SilenceSession>,
    metric: SilenceMetric,
    range: SilenceRange,
    today: LocalDate,
): List<SilencePoint> {
    val first = today.minus(range.days - 1, DateTimeUnit.DAY)
    val byBar = sessions.filter { it.isSaved && it.day in first..today }
        .groupBy { it.day.daysUntil(today) / range.daysPerBar }
    val bars = (range.days + range.daysPerBar - 1) / range.daysPerBar
    return (bars - 1 downTo 0).map { bar ->
        val to = today.minus(bar * range.daysPerBar, DateTimeUnit.DAY)
        val from = maxOf(first, to.minus(range.daysPerBar - 1, DateTimeUnit.DAY))
        val inBar = byBar[bar].orEmpty()
        SilencePoint(from, to, if (inBar.isEmpty()) null else inBar.average(metric, from.daysUntil(to) + 1))
    }
}

fun silenceStats(sessions: List<SilenceSession>, today: LocalDate): SilenceStats {
    val saved = sessions.filter { it.isSaved }
    val streaks = countStats(saved.groupBy { it.day }.map { (day, all) -> DayTotal(day, all.size) }, today)
    val recentFrom = today.minus(SilenceRange.MONTH.days - 1, DateTimeUnit.DAY)
    val earlierFrom = recentFrom.minus(SilenceRange.MONTH.days, DateTimeUnit.DAY)
    fun thoughtsIn(days: ClosedRange<LocalDate>) =
        saved.filter { it.day in days }.takeIf { it.isNotEmpty() }?.average(SilenceMetric.THOUGHTS, days = 1)
    return SilenceStats(
        sessions = saved.size,
        currentStreak = streaks.currentStreak,
        longestStreak = streaks.longestStreak,
        withoutThoughts = saved.count { it.thoughts == 0 },
        // Tomorrow exists after travelling west.
        recentThoughts = thoughtsIn(recentFrom..today.plus(1, DateTimeUnit.DAY)),
        earlierThoughts = thoughtsIn(earlierFrom..recentFrom.minus(1, DateTimeUnit.DAY)),
    )
}

private fun List<SilenceSession>.average(metric: SilenceMetric, days: Int): Double {
    val seconds = sumOf { it.actualSeconds ?: 0 }.coerceAtLeast(1)
    return when (metric) {
        SilenceMetric.THOUGHTS -> sumOf { it.thoughts ?: 0 } * TEN_MINUTES / seconds
        SilenceMetric.ATTEMPTS -> sumOf { it.attempts ?: 0 } * TEN_MINUTES / seconds
        SilenceMetric.MINUTES -> seconds / SECONDS_PER_MINUTE / days
    }
}

private const val TEN_MINUTES = 600.0
private const val SECONDS_PER_MINUTE = 60.0
