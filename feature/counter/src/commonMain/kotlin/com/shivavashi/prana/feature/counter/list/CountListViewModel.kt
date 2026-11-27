package com.shivavashi.prana.feature.counter.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.usecase.CreateCountUseCase
import com.shivavashi.prana.domain.usecase.DeleteCountUseCase
import com.shivavashi.prana.domain.usecase.ObserveCounterSettingsUseCase
import com.shivavashi.prana.domain.usecase.ObserveSortedCountsUseCase
import com.shivavashi.prana.domain.usecase.RenameCountUseCase
import com.shivavashi.prana.domain.usecase.ResetCountUseCase
import com.shivavashi.prana.domain.usecase.RestoreCountUseCase
import com.shivavashi.prana.domain.usecase.UpdateCountSettingsUseCase
import com.shivavashi.prana.domain.usecase.UpdateCounterSettingsUseCase
import com.shivavashi.prana.feature.counter.toUiError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** MVI holder for the count list: sorted counts, dialogs, delete + undo. */
@Suppress("LongParameterList")
class CountListViewModel(
    observeCounts: ObserveSortedCountsUseCase,
    observeSettings: ObserveCounterSettingsUseCase,
    private val create: CreateCountUseCase,
    private val rename: RenameCountUseCase,
    private val reset: ResetCountUseCase,
    private val updateCountSettings: UpdateCountSettingsUseCase,
    private val updateSettings: UpdateCounterSettingsUseCase,
    private val delete: DeleteCountUseCase,
    private val restore: RestoreCountUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(CountListState())
    val state: StateFlow<CountListState> = _state.asStateFlow()

    init {
        combine(observeCounts(), observeSettings()) { counts, settings -> counts to settings }
            .onEach { (counts, settings) ->
                _state.update { it.copy(counts = counts, settings = settings, isLoading = false) }
            }
            .launchIn(viewModelScope)
    }

    fun onIntent(intent: CountListIntent) {
        when (intent) {
            is CountListIntent.OpenDialog -> _state.update { it.copy(dialog = intent.dialog) }
            CountListIntent.DismissDialog -> closeDialog()
            is CountListIntent.Create -> {
                closeDialog()
                runWrite { create(intent.title, intent.goal) }
            }
            is CountListIntent.Rename -> {
                closeDialog()
                runWrite { rename(intent.id, intent.title) }
            }
            is CountListIntent.ConfirmReset -> {
                closeDialog()
                runWrite { reset(intent.id) }
            }
            is CountListIntent.SaveCountSettings -> {
                closeDialog()
                runWrite { updateCountSettings(intent.id, intent.goal, intent.view, intent.sound, intent.haptics) }
            }
            is CountListIntent.SaveGlobalSettings -> {
                closeDialog()
                val current = _state.value.settings
                runWrite {
                    updateSettings(
                        current.copy(defaultView = intent.defaultView, sound = intent.sound, haptics = intent.haptics),
                    )
                }
            }
            is CountListIntent.SetSort -> {
                val current = _state.value.settings
                runWrite { updateSettings(current.copy(sort = intent.sort)) }
            }
            is CountListIntent.Delete -> {
                _state.update { it.copy(lastDeleted = intent.count) }
                runWrite { delete(intent.count.id) }
            }
            CountListIntent.UndoDelete -> {
                val deleted = _state.value.lastDeleted ?: return
                _state.update { it.copy(lastDeleted = null) }
                runWrite { restore(deleted) }
            }
            CountListIntent.ClearDeleted -> _state.update { it.copy(lastDeleted = null) }
            CountListIntent.DismissError -> _state.update { it.copy(error = null) }
        }
    }

    private fun closeDialog() = _state.update { it.copy(dialog = null) }

    private fun runWrite(action: suspend () -> Outcome<*>) {
        viewModelScope.launch {
            val outcome = action()
            if (outcome is Outcome.Failure) _state.update { it.copy(error = outcome.error.toUiError()) }
        }
    }
}
