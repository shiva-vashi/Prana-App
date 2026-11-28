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
import kotlinx.datetime.minus

data class GroupInsightsState(
    val isLoading: Boolean = true,
    val progress: GroupProgress? = null,
    /** The last [DAYS_SHOWN] days, oldest first, with 0 for days without japa. */
    val days: List<DayTotal> = emptyList(),
    /** First day with recorded japa, if any. */
    val firstRecorded: LocalDate? = null,
) {
    val isMissing: Boolean get() = !isLoading && progress == null
}

/** One group's insights: japa per count and per day. */
class GroupInsightsViewModel(
    groupId: Long,
    observe: ObserveGroupInsightsUseCase,
    today: TodayProvider,
) : ViewModel() {

    val state: StateFlow<GroupInsightsState> = observe(groupId)
        .map { insights ->
            GroupInsightsState(
                isLoading = false,
                progress = insights.progress,
                days = lastDays(insights.days, today.today()),
                firstRecorded = insights.days.firstOrNull { it.amount != 0 }?.day,
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), GroupInsightsState())

    companion object {
        const val DAYS_SHOWN = 14
        private const val STOP_TIMEOUT_MS = 5_000L

        /** The [DAYS_SHOWN] days ending [today], net totals never below zero. */
        fun lastDays(recorded: List<DayTotal>, today: LocalDate): List<DayTotal> {
            val byDay = recorded.associate { it.day to it.amount }
            return (DAYS_SHOWN - 1 downTo 0).map { back ->
                val day = today.minus(DatePeriod(days = back))
                DayTotal(day, (byDay[day] ?: 0).coerceAtLeast(0))
            }
        }
    }
}
