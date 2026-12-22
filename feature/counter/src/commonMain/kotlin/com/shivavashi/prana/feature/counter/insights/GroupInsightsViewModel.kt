package com.shivavashi.prana.feature.counter.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.domain.usecase.ObserveGroupInsightsUseCase
import com.shivavashi.prana.domain.usecase.TimeZoneProvider
import com.shivavashi.prana.domain.usecase.TodayProvider
import com.shivavashi.prana.model.DayTotal
import com.shivavashi.prana.model.GroupProgress
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.LocalDate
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
    timeZone: TimeZoneProvider,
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
                        start = group.createdAt.toLocalDateTime(timeZone.current()).date,
                        end = group.targetDate,
                    )
                },
                today = date,
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), GroupInsightsState())

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
