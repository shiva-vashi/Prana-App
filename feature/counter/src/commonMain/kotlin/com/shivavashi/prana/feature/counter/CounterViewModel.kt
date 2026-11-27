package com.shivavashi.prana.feature.counter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.usecase.IncrementCountUseCase
import com.shivavashi.prana.domain.usecase.ObserveHistoryUseCase
import com.shivavashi.prana.domain.usecase.ObserveTodayUseCase
import com.shivavashi.prana.domain.usecase.ResetCountUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * MVI holder: observes the repository into [CounterState] and turns
 * [CounterIntent]s into use-case calls. No business logic in the composable.
 */
class CounterViewModel(
    observeToday: ObserveTodayUseCase,
    observeHistory: ObserveHistoryUseCase,
    private val increment: IncrementCountUseCase,
    private val reset: ResetCountUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(CounterState())
    val state: StateFlow<CounterState> = _state.asStateFlow()

    init {
        observeToday()
            .onEach { session -> _state.update { it.copy(todayCount = session.count, isLoading = false) } }
            .launchIn(viewModelScope)
        observeHistory()
            .onEach { history -> _state.update { it.copy(history = history) } }
            .launchIn(viewModelScope)
    }

    fun onIntent(intent: CounterIntent) {
        when (intent) {
            CounterIntent.Increment -> runWrite { increment() }
            CounterIntent.Reset -> _state.update { it.copy(showResetConfirm = true) }
            CounterIntent.ConfirmReset -> {
                _state.update { it.copy(showResetConfirm = false) }
                runWrite { reset() }
            }
            CounterIntent.DismissReset -> _state.update { it.copy(showResetConfirm = false) }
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
}

private fun AppError.toUiError(): UiError = when (this) {
    is AppError.Storage -> UiError.Storage
    else -> UiError.Unknown
}
