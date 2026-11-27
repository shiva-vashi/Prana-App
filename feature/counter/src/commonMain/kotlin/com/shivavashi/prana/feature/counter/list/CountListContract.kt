package com.shivavashi.prana.feature.counter.list

import com.shivavashi.prana.feature.counter.UiError
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.CounterViewMode
import com.shivavashi.prana.model.JapaCount
import com.shivavashi.prana.model.SortOption

/** Which dialog the list screen is showing, if any. */
sealed interface ListDialog {
    data object NewCount : ListDialog
    data object GlobalSettings : ListDialog
    data class Rename(val count: JapaCount) : ListDialog
    data class ConfirmReset(val count: JapaCount) : ListDialog
    data class CountSettings(val count: JapaCount) : ListDialog
}

data class CountListState(
    val counts: List<JapaCount> = emptyList(),
    val settings: CounterSettings = CounterSettings(),
    val isLoading: Boolean = true,
    val dialog: ListDialog? = null,
    /** Just-deleted count, kept so the snackbar can undo it. */
    val lastDeleted: JapaCount? = null,
    val error: UiError? = null,
)

sealed interface CountListIntent {
    data class OpenDialog(val dialog: ListDialog) : CountListIntent
    data object DismissDialog : CountListIntent
    data class Create(val title: String, val goal: Int?) : CountListIntent
    data class Rename(val id: Long, val title: String) : CountListIntent
    data class ConfirmReset(val id: Long) : CountListIntent
    data class SaveCountSettings(
        val id: Long,
        val goal: Int?,
        val view: CounterViewMode?,
        val sound: Boolean?,
        val haptics: Boolean?,
    ) : CountListIntent
    data class SaveGlobalSettings(
        val defaultView: CounterViewMode,
        val sound: Boolean,
        val haptics: Boolean,
    ) : CountListIntent
    data class SetSort(val sort: SortOption) : CountListIntent
    data class Delete(val count: JapaCount) : CountListIntent
    data object UndoDelete : CountListIntent
    data object ClearDeleted : CountListIntent
    data object DismissError : CountListIntent
}
