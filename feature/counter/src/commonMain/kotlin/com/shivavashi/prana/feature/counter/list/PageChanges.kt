package com.shivavashi.prana.feature.counter.list

import androidx.lifecycle.SavedStateHandle
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.feature.counter.common.UiError
import com.shivavashi.prana.feature.counter.common.Undoable
import com.shivavashi.prana.feature.counter.common.toUiError
import com.shivavashi.prana.model.Count
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What isn't stored of the list or a group's page. */
internal data class PageState(
    val dialog: ListDialog? = null,
    val undoable: Undoable? = null,
    val error: UiError? = null,
)

/**
 * What the ViewModels of the list and of a group's page have in common: the open dialog, the changes, undo after a
 * delete or a reset, and errors. [CountActions] and [GroupActions] do the saving.
 */
internal class PageChanges(
    private val scope: CoroutineScope,
    private val counts: CountActions,
    private val groups: GroupActions,
    private val saved: SavedStateHandle,
) {
    private val _state = MutableStateFlow(PageState(dialog = saved.groupForm()))
    val state: StateFlow<PageState> = _state.asStateFlow()

    fun onIntent(intent: PageIntent) {
        when (intent) {
            CountListIntent.Shown -> write { counts.completeReached() }
            is CountListIntent.OpenDialog -> show(intent.dialog)
            CountListIntent.DismissDialog -> show(null)
            is CountChange -> {
                show(null)
                write { counts.apply(intent) }
            }
            is GroupChange -> {
                show(null)
                write { groups.apply(intent) }
            }
            is CountListIntent.Delete -> {
                show(null)
                write { delete(intent.count) }
            }
            is CountListIntent.ConfirmReset -> {
                show(null)
                write { reset(intent.count) }
            }
            CountListIntent.Undo -> {
                val undoable = _state.value.undoable ?: return
                _state.update { it.copy(undoable = null) }
                write { counts.undo(undoable) }
            }
            CountListIntent.ClearUndo -> _state.update { it.copy(undoable = null) }
            CountListIntent.DismissError -> _state.update { it.copy(error = null) }
        }
    }

    /** Offers Undo only once it is saved: undoing a delete that failed would bring back an older copy of the count. */
    private suspend fun delete(count: Count): Outcome<Unit> {
        val outcome = counts.delete(count)
        if (outcome is Outcome.Success) _state.update { it.copy(undoable = Undoable.Deleted(count)) }
        return outcome
    }

    /** Offers Undo only once it is saved: undoing a reset that failed would add the japa a second time. */
    private suspend fun reset(count: Count): Outcome<Unit> {
        val outcome = counts.reset(count)
        if (outcome is Outcome.Success && count.done > 0) {
            _state.update { it.copy(undoable = Undoable.Reset(count)) }
        }
        return outcome
    }

    fun show(dialog: ListDialog?) {
        saved.setGroupForm(dialog)
        _state.update { it.copy(dialog = dialog) }
    }

    fun write(action: suspend () -> Outcome<*>) {
        scope.launch {
            val outcome = action()
            if (outcome is Outcome.Failure) _state.update { it.copy(error = outcome.error.toUiError()) }
        }
    }
}

/** A group's form that was open when the system closed the app. What was typed comes back with it. */
private fun SavedStateHandle.groupForm(): ListDialog? =
    get<LongArray>(NEW_GROUP)?.let { ListDialog.NewGroup(it.toSet()) }
        ?: get<Long>(EDITED_GROUP)?.let(ListDialog::EditGroup)

/** Remembers [dialog] if it is a group's form. The others ask little and hold whole counts, so they aren't kept. */
private fun SavedStateHandle.setGroupForm(dialog: ListDialog?) {
    this[NEW_GROUP] = (dialog as? ListDialog.NewGroup)?.countIds?.toLongArray()
    this[EDITED_GROUP] = (dialog as? ListDialog.EditGroup)?.groupId
}

private const val NEW_GROUP = "newGroupCounts"
private const val EDITED_GROUP = "editedGroup"
