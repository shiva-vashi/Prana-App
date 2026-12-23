package com.shivavashi.prana.feature.counter.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.common.flow.whilePageIsOpen
import com.shivavashi.prana.domain.usecase.AdjustCountUseCase
import com.shivavashi.prana.domain.usecase.ObserveCountDetailUseCase
import com.shivavashi.prana.domain.usecase.ResetCountUseCase
import com.shivavashi.prana.domain.usecase.SetDoneUseCase
import com.shivavashi.prana.domain.usecase.UndoResetCountUseCase
import com.shivavashi.prana.domain.usecase.UpdateCountSettingsUseCase
import com.shivavashi.prana.feature.counter.common.Undoable
import com.shivavashi.prana.feature.counter.common.toUiError
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.CountChange
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * MVI holder for one count's counter screen, and for which of its dialogs is open. [CountGroupsViewModel] saves the
 * count's groups. An open dialog comes back after the system closed the app; of what was typed, only the group form
 * keeps it.
 */
class CounterViewModel(
    private val countId: Long,
    observeDetail: ObserveCountDetailUseCase,
    private val adjust: AdjustCountUseCase,
    private val setDone: SetDoneUseCase,
    private val reset: ResetCountUseCase,
    private val undoReset: UndoResetCountUseCase,
    private val updateCountSettings: UpdateCountSettingsUseCase,
    private val saved: SavedStateHandle,
) : ViewModel() {

    private val _state = MutableStateFlow(
        CounterState(dialog = CounterDialog.entries.find { it.name == saved.get<String>(DIALOG) }),
    )

    private val stored = observeDetail(countId)

    val state: StateFlow<CounterState> = _state.whilePageIsOpen(viewModelScope, flow<Nothing> { showStored() })

    /** Keeps [_state] at what is stored. */
    private suspend fun showStored() {
        var isFirst = true
        stored.collect { (count, settings, groups) ->
            _state.update {
                val next = it.copy(
                    count = count,
                    settings = settings,
                    groups = groups,
                    isLoading = false,
                    isMissing = count == null,
                    visits = it.visits + if (isFirst) 1 else 0,
                )
                // Back to the normal counter, which says why, once this count can't be counted.
                next.copy(isEyesClosed = next.isEyesClosed && next.canCountEyesClosed)
            }
            isFirst = false
        }
    }

    fun onIntent(intent: CounterIntent) {
        when (intent) {
            CounterIntent.Increment -> runWrite { countUp() }
            CounterIntent.Decrement -> runWrite { adjust(countId, -1) }
            CounterIntent.OpenEyesClosed -> _state.update { it.copy(isEyesClosed = it.canCountEyesClosed) }
            CounterIntent.CloseEyesClosed -> _state.update { it.copy(isEyesClosed = false) }
            is CounterIntent.OpenDialog -> show(intent.dialog)
            CounterIntent.DismissDialog -> closeDialog()
            is CounterChange -> {
                closeDialog()
                save(intent)
            }
            CounterIntent.UndoReset -> undoLastReset()
            CounterIntent.ClearUndo -> _state.update { it.copy(undoable = null) }
            CounterIntent.DismissError -> _state.update { it.copy(error = null) }
        }
    }

    private fun save(change: CounterChange) = when (change) {
        is CounterIntent.SaveDone -> runWrite { setDone(countId, change.done) }
        CounterIntent.ConfirmReset -> runWrite { resetOffering(_state.value.count) }
        is CounterIntent.SaveSettings -> runWrite { updateCountSettings(countId, change.settings) }
    }

    /** Counts one more. Only this can pulse, by what the tap itself changed: not an edit, an undo or a reset. */
    private suspend fun countUp(): Outcome<CountChange?> {
        val outcome = adjust(countId, 1)
        if (outcome is Outcome.Success) outcome.value?.let(::pulseFor)
        return outcome
    }

    private fun pulseFor(tap: CountChange) = _state.update {
        it.copy(
            malaPulses = it.malaPulses + if (tap.completesMala(countId, it.groups)) 1 else 0,
            quarterPulses = it.quarterPulses + if (tap.completesQuarter(countId, it.groups)) 1 else 0,
        )
    }

    private fun undoLastReset() {
        val count = _state.value.undoable?.count ?: return
        _state.update { it.copy(undoable = null) }
        runWrite { undoReset(countId, count.done) }
    }

    /** Resets the count, and once that is saved offers to undo it back to [before]. */
    private suspend fun resetOffering(before: Count?): Outcome<Unit> {
        val outcome = reset(countId)
        if (outcome is Outcome.Success && before != null && before.done > 0) {
            _state.update { it.copy(undoable = Undoable.Reset(before)) }
        }
        return outcome
    }

    private fun closeDialog() = show(null)

    private fun show(dialog: CounterDialog?) {
        saved[DIALOG] = dialog?.name
        _state.update { it.copy(dialog = dialog) }
    }

    private fun runWrite(action: suspend () -> Outcome<*>) {
        viewModelScope.launch {
            val outcome = action()
            if (outcome is Outcome.Failure) _state.update { it.copy(error = outcome.error.toUiError()) }
        }
    }
}

private const val DIALOG = "dialog"
