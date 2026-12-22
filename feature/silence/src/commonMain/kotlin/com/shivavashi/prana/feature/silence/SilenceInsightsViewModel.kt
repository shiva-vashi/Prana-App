package com.shivavashi.prana.feature.silence

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.usecase.DeleteSilenceUseCase
import com.shivavashi.prana.domain.usecase.ObserveSilenceUseCase
import com.shivavashi.prana.domain.usecase.SaveSilenceUseCase
import com.shivavashi.prana.domain.usecase.SilenceMetric
import com.shivavashi.prana.domain.usecase.SilencePoint
import com.shivavashi.prana.domain.usecase.SilenceRange
import com.shivavashi.prana.domain.usecase.SilenceStats
import com.shivavashi.prana.domain.usecase.TodayProvider
import com.shivavashi.prana.domain.usecase.silencePoints
import com.shivavashi.prana.domain.usecase.silenceStats
import com.shivavashi.prana.model.SilenceSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

data class SilenceInsightsState(
    val metric: SilenceMetric = SilenceMetric.THOUGHTS,
    val range: SilenceRange = SilenceRange.YEAR,
    val points: List<SilencePoint> = emptyList(),
    val stats: SilenceStats = SilenceStats(),
    /** Saved ones, newest first. */
    val sessions: List<SilenceSession> = emptyList(),
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
)

sealed interface SilenceInsightsIntent {
    /** The page came to the front: a new day may have begun. */
    data object Shown : SilenceInsightsIntent
    data class ChooseMetric(val metric: SilenceMetric) : SilenceInsightsIntent
    data class ChooseRange(val range: SilenceRange) : SilenceInsightsIntent
    data class Edit(val id: Long, val form: SilenceForm) : SilenceInsightsIntent
    data class Delete(val id: Long) : SilenceInsightsIntent
    data object DismissError : SilenceInsightsIntent
}

class SilenceInsightsViewModel(
    observe: ObserveSilenceUseCase,
    private val save: SaveSilenceUseCase,
    private val delete: DeleteSilenceUseCase,
    private val today: TodayProvider,
) : ViewModel() {

    private data class Local(
        val today: LocalDate,
        val metric: SilenceMetric = SilenceMetric.THOUGHTS,
        val range: SilenceRange = SilenceRange.YEAR,
        val hasError: Boolean = false,
    )

    private val local = MutableStateFlow(Local(today.today()))

    val state: StateFlow<SilenceInsightsState> = combine(observe(), local) { sessions, local ->
        SilenceInsightsState(
            metric = local.metric,
            range = local.range,
            points = silencePoints(sessions, local.metric, local.range, local.today),
            stats = silenceStats(sessions, local.today),
            sessions = sessions.filter { it.isSaved },
            isLoading = false,
            hasError = local.hasError,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), SilenceInsightsState())

    fun onIntent(intent: SilenceInsightsIntent) {
        when (intent) {
            SilenceInsightsIntent.Shown -> local.update { it.copy(today = today.today()) }
            is SilenceInsightsIntent.ChooseMetric -> local.update { it.copy(metric = intent.metric) }
            is SilenceInsightsIntent.ChooseRange -> local.update { it.copy(range = intent.range) }
            is SilenceInsightsIntent.Edit -> {
                val thoughts = intent.form.thoughts ?: return
                val attempts = intent.form.attempts ?: return
                write { save(intent.id, thoughts, attempts, intent.form.note) }
            }
            is SilenceInsightsIntent.Delete -> write { delete(intent.id) }
            SilenceInsightsIntent.DismissError -> local.update { it.copy(hasError = false) }
        }
    }

    private fun write(block: suspend () -> Outcome<Unit>) {
        viewModelScope.launch { if (block() is Outcome.Failure) local.update { it.copy(hasError = true) } }
    }
}
