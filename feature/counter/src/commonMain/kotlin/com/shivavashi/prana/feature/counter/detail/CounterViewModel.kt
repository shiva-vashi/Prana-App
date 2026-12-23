package com.shivavashi.prana.feature.counter.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.common.flow.whilePageIsOpen
import com.shivavashi.prana.domain.usecase.AdjustCountUseCase
import com.shivavashi.prana.domain.usecase.ObserveCountUseCase
import com.shivavashi.prana.domain.usecase.ObserveCounterSettingsUseCase
import com.shivavashi.prana.domain.usecase.ObserveGroupProgressUseCase
import com.shivavashi.prana.domain.usecase.ResetCountUseCase
import com.shivavashi.prana.domain.usecase.SaveGroupUseCase
import com.shivavashi.prana.domain.usecase.SetDoneUseCase
import com.shivavashi.prana.domain.usecase.SetGroupsForCountUseCase
import com.shivavashi.prana.domain.usecase.UndoResetCountUseCase
import com.shivavashi.prana.domain.usecase.UpdateCountSettingsUseCase
import com.shivavashi.prana.feature.counter.common.Undoable
import com.shivavashi.prana.feature.counter.common.toUiError
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.MALA_BEADS
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * MVI holder for one count's counter screen. An open dialog comes back after the system closed the app; of what was
 * typed, only the group form keeps it.
 */
@Suppress("LongParameterList")
class CounterViewModel(
    private val countId: Long,
    observeCount: ObserveCountUseCase,
    observeSettings: ObserveCounterSettingsUseCase,
    private val adjust: AdjustCountUseCase,
    private val setDone: SetDoneUseCase,
    private val reset: ResetCountUseCase,
    private val undoReset: UndoResetCountUseCase,
    private val updateCountSettings: UpdateCountSettingsUseCase,
    observeGroups: ObserveGroupProgressUseCase,
    private val setGroups: SetGroupsForCountUseCase,
    private val saveGroup: SaveGroupUseCase,
    private val saved: SavedStateHandle,
) : ViewModel() {

    private val _state = MutableStateFlow(
        CounterState(dialog = CounterDialog.entries.find { it.name == saved.get<String>(DIALOG) }),
    )

    /** True while changes to the count come from counting, not from an edit or a reset. */
    private var isCounting = false

    private val stored = combine(observeCount(countId), observeSettings(), observeGroups(), ::Triple)

    val state: StateFlow<CounterState> = _state.whilePageIsOpen(viewModelScope, flow<Nothing> { showStored() })

    /** Keeps [_state] at what is stored. What changed since the last time this ran didn't come from counting here. */
    private suspend fun showStored() {
        isCounting = false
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
                    malaPulses = it.malaPulses + if (isCounting && it.completesMala(count)) 1 else 0,
                    quarterPulses = it.quarterPulses + if (isCounting && it.completesQuarter(count)) 1 else 0,
                )
                // Back to the normal counter, which says why, once this count can't be counted.
                next.copy(isEyesClosed = next.isEyesClosed && next.canCountEyesClosed)
            }
            isFirst = false
        }
    }

    fun onIntent(intent: CounterIntent) {
        when (intent) {
            CounterIntent.Increment -> {
                isCounting = true
                runWrite { adjust(countId, 1) }
            }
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
        is CounterIntent.SaveDone -> {
            isCounting = false
            runWrite { setDone(countId, change.done) }
        }
        CounterIntent.ConfirmReset -> {
            isCounting = false
            runWrite { resetOffering(_state.value.count) }
        }
        is CounterIntent.SaveSettings -> runWrite { updateCountSettings(countId, change.settings) }
        is CounterIntent.SaveGroups -> runWrite { setGroups(countId, change.groupIds) }
        is CounterIntent.CreateGroup ->
            runWrite { saveGroup(null, change.input.copy(countIds = change.input.countIds + countId)) }
    }

    private fun undoLastReset() {
        val count = _state.value.undoable?.count ?: return
        _state.update { it.copy(undoable = null) }
        isCounting = false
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

/**
 * Whether going from this state's count to [next] completes a mala, unless it
 * also reaches the goal or completes a group: those have their own vibration.
 */
internal fun CounterState.completesMala(next: Count?): Boolean {
    val before = count
    return before != null && next != null && next.malas > before.malas && !reachesTarget(before, next)
}

/** Like [completesMala], for a quarter of a mala: 27, 54 or 81 beads. The fourth quarter is the mala's own. */
internal fun CounterState.completesQuarter(next: Count?): Boolean {
    val before = count
    if (before == null || next == null || next.malas != before.malas) return false
    return next.beads / QUARTER_BEADS > before.beads / QUARTER_BEADS && !reachesTarget(before, next)
}

/** Whether going from [before] to [next] reaches the count's goal or completes one of its groups. */
private fun CounterState.reachesTarget(before: Count, next: Count): Boolean {
    val reachesGoal = !before.isGoalReached && next.isGoalReached
    // The groups update separately and may hold either total, so work both out here.
    val completesGroup = memberGroups.any { group ->
        val others = group.done - (group.counts.firstOrNull { it.id == next.id }?.done ?: 0)
        others + before.done < group.group.target && others + next.done >= group.group.target
    }
    return reachesGoal || completesGroup
}

private const val QUARTER_BEADS = MALA_BEADS / 4

private const val DIALOG = "dialog"
