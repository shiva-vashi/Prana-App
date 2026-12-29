package com.shivavashi.prana.feature.counter.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.flow.WhilePageIsOpen
import com.shivavashi.prana.domain.usecase.CountStats
import com.shivavashi.prana.domain.usecase.CountsUseCases
import com.shivavashi.prana.domain.usecase.CurrentDay
import com.shivavashi.prana.domain.usecase.countStats
import com.shivavashi.prana.model.DayTotal
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.LocalDate

data class AllInsightsState(
    val isLoading: Boolean = true,
    val total: Long = 0,
    /** The part of [total] that came from an older backup, which had no days for it. */
    val withoutDays: Long = 0,
    /** Computed over the whole history, not only the [days] drawn. */
    val stats: CountStats = CountStats(),
    /** The days drawn, oldest first; empty when there is no history. */
    val days: List<DayTotal> = emptyList(),
    val today: LocalDate? = null,
    /** How many counts can be brought back. */
    val deletedCounts: Int = 0,
)

/** The insights of all counts together, deleted ones included. */
class AllInsightsViewModel(counts: CountsUseCases, currentDay: CurrentDay) : ViewModel() {

    val state: StateFlow<AllInsightsState> =
        combine(counts.observeAllJapa(), counts.observeDeleted(), currentDay.day) { all, deleted, date ->
            val stats = countStats(all.days, date)
            AllInsightsState(
                isLoading = false,
                total = all.total,
                withoutDays = all.total - all.days.sumOf { it.amount.toLong() },
                stats = stats,
                days = drawnDays(all.days, stats, date),
                today = date,
                deletedCounts = deleted.size,
            )
        }
            .stateIn(viewModelScope, WhilePageIsOpen, AllInsightsState())
}
