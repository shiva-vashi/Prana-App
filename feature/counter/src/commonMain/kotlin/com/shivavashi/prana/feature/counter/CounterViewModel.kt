package com.shivavashi.prana.feature.counter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.usecase.DecrementCountUseCase
import com.shivavashi.prana.domain.usecase.IncrementCountUseCase
import com.shivavashi.prana.domain.usecase.ObserveGoalUseCase
import com.shivavashi.prana.domain.usecase.ObserveHistoryUseCase
import com.shivavashi.prana.domain.usecase.ObserveTodayUseCase
import com.shivavashi.prana.domain.usecase.ResetCountUseCase
import com.shivavashi.prana.domain.usecase.SetCountUseCase
import com.shivavashi.prana.domain.usecase.SetGoalUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * MVI holder: combines today's count, the goal, and history into [CounterState]
 * and turns [CounterIntent]s into use-case calls. No business logic in the UI.
 */
class CounterViewModel(
    observeToday: ObserveTodayUseCase,
    observeHistory: ObserveHistoryUseCase,
    observeGoal: ObserveGoalUseCase,
    private val increment: IncrementCountUseCase,
    private val decrement: DecrementCountUseCase,
    private val reset: ResetCountUseCase,
    private val setCount: SetCountUseCase,
    private val setGoal: SetGoalUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(CounterState())
    val state: StateFlow<CounterState> = _state.asStateFlow()

    init {
        combine(observeToday(), observeGoal(), observeHistory()) { today, goal, history ->
            Snapshot(today.count, goal.dailyTarget, goal.totalDays, history)
        }.onEach { snapshot ->
            _state.update {
                it.copy(
                    todayCount = snapshot.todayCount,
                    dailyTarget = snapshot.dailyTarget,
                    totalDays = snapshot.totalDays,
                    daysCompleted = snapshot.history.count { day -> day.count >= snapshot.dailyTarget },
                    history = snapshot.history,
                    isLoading = false,
                )
            }
        }.launchIn(viewModelScope)
    }

    fun onIntent(intent: CounterIntent) {
        when (intent) {
            CounterIntent.Increment -> runWrite { increment() }
            CounterIntent.Decrement -> runWrite { decrement() }
            is CounterIntent.SelectView -> _state.update { it.copy(selectedView = intent.view) }
            CounterIntent.Reset -> _state.update { it.copy(showResetConfirm = true) }
            CounterIntent.ConfirmReset -> {
                _state.update { it.copy(showResetConfirm = false) }
                runWrite { reset() }
            }
            CounterIntent.DismissReset -> _state.update { it.copy(showResetConfirm = false) }
            CounterIntent.OpenSettings -> _state.update { it.copy(showSettings = true) }
            CounterIntent.DismissSettings -> _state.update { it.copy(showSettings = false) }
            is CounterIntent.SaveGoal -> {
                _state.update { it.copy(showSettings = false) }
                runWrite { setGoal(intent.dailyTarget, intent.totalDays) }
            }
            CounterIntent.EditCount -> _state.update { it.copy(showEditCount = true) }
            CounterIntent.DismissEditCount -> _state.update { it.copy(showEditCount = false) }
            is CounterIntent.SaveCount -> {
                _state.update { it.copy(showEditCount = false) }
                runWrite { setCount(intent.count) }
            }
            CounterIntent.DismissError -> _state.update { it.copy(error = null) }
        }
    }

    private fun runWrite(action: suspend () -> Outcome<Unit>) {
        viewModelScope.launch {
            when (val outcome = action()) {
                is Outcome.Success -> Unit
                is Outcome.Failure -> _state.update { it.copy(error = outcome.error.toUiError()) }
            }
        }
    }

    private data class Snapshot(
        val todayCount: Int,
        val dailyTarget: Int,
        val totalDays: Int,
        val history: List<com.shivavashi.prana.model.JapaSession>,
    )
}

private fun AppError.toUiError(): UiError = when (this) {
    is AppError.Storage -> UiError.Storage
    else -> UiError.Unknown
}
