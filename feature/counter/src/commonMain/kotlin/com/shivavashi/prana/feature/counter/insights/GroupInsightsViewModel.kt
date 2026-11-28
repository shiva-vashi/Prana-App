package com.shivavashi.prana.feature.counter.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.domain.usecase.ObserveGroupInsightsUseCase
import com.shivavashi.prana.domain.usecase.TodayProvider
import com.shivavashi.prana.model.DayTotal
import com.shivavashi.prana.model.GroupProgress
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

data class GroupInsightsState(
    val isLoading: Boolean = true,
    val progress: GroupProgress? = null,
    /** Every day from the group's start to its target date (or today), oldest first; 0 without japa. */
    val days: List<DayTotal> = emptyList(),
    val today: LocalDate? = null,
) {
    val isMissing: Boolean get() = !isLoading && progress == null
}

/** One group's insights: japa per day and each count's share. */
class GroupInsightsViewModel(
    groupId: Long,
    observe: ObserveGroupInsightsUseCase,
    today: TodayProvider,
) : ViewModel() {

    val state: StateFlow<GroupInsightsState> = observe(groupId)
        .map { insights ->
            val date = today.today()
            val group = insights.progress?.group
            GroupInsightsState(
                isLoading = false,
                progress = insights.progress,
                days = if (group == null) {
                    emptyList()
                } else {
                    dayRange(
                        recorded = insights.days,
                        today = date,
                        start = group.createdAt.toLocalDateTime(TimeZone.currentSystemDefault()).date,
                        end = group.targetDate,
                    )
                },
                today = date,
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), GroupInsightsState())

    companion object {
        /** Longest range drawn; older days drop off the start. */
        const val MAX_DAYS = 60
        private const val STOP_TIMEOUT_MS = 5_000L

        /**
         * Days from [start] (or the first recorded day, if earlier) to [end] — or today when there's no
         * target date or it has passed. At most [MAX_DAYS], keeping the days around today. Net totals
         * never go below zero.
         */
        fun dayRange(recorded: List<DayTotal>, today: LocalDate, start: LocalDate, end: LocalDate?): List<DayTotal> {
            val byDay = recorded.associate { it.day to it.amount }
            val first = minOf(start, recorded.minOfOrNull { it.day } ?: start, today)
            val last = maxOf(end ?: today, today)
            var from = first
            if (from.daysUntil(last) >= MAX_DAYS) {
                from = maxOf(first, today.minus(DatePeriod(days = MAX_DAYS / 2)))
            }
            val to = minOf(last, from.plus(DatePeriod(days = MAX_DAYS - 1)))
            return (0..from.daysUntil(to)).map { offset ->
                val day = from.plus(DatePeriod(days = offset))
                DayTotal(day, (byDay[day] ?: 0).coerceAtLeast(0))
            }
        }
    }
}
