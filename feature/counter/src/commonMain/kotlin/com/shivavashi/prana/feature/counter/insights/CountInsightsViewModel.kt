package com.shivavashi.prana.feature.counter.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.domain.usecase.CountStats
import com.shivavashi.prana.domain.usecase.ObserveCountInsightsUseCase
import com.shivavashi.prana.domain.usecase.TodayProvider
import com.shivavashi.prana.domain.usecase.countStats
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.DayTotal
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.LocalDate

data class CountInsightsState(
    val isLoading: Boolean = true,
    val count: Count? = null,
    /** Computed over the whole history, not only the [days] drawn. */
    val stats: CountStats = CountStats(),
    /** The days drawn, oldest first; empty when there is no history. */
    val days: List<DayTotal> = emptyList(),
    val today: LocalDate? = null,
) {
    val isMissing: Boolean get() = !isLoading && count == null
}

/** One count's insights: streaks, best day and japa per day. */
class CountInsightsViewModel(countId: Long, observe: ObserveCountInsightsUseCase, today: TodayProvider) : ViewModel() {

    val state: StateFlow<CountInsightsState> = observe(countId)
        .map { insights ->
            val date = today.today()
            val stats = countStats(insights.days, date)
            CountInsightsState(
                isLoading = false,
                count = insights.count,
                stats = stats,
                days = stats.since?.let { since ->
                    GroupInsightsViewModel.dayRange(
                        recorded = insights.days.filter { it.day >= since },
                        today = date,
                        start = since,
                        // Past today only for japa recorded there before travelling west, not for an empty row.
                        end = insights.days.filter { it.amount > 0 }.maxOf { it.day },
                    )
                }.orEmpty(),
                today = date,
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CountInsightsState())

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
