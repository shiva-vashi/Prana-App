package com.shivavashi.prana.feature.counter.list

import com.shivavashi.prana.feature.counter.common.UiError
import com.shivavashi.prana.feature.counter.common.Undoable
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.GroupProgress

data class GroupState(
    /** Null while it loads, and once the group is gone. */
    val progress: GroupProgress? = null,
    /** Every count, sorted, to choose the group's from. */
    val counts: List<Count> = emptyList(),
    /** Every group, to choose a count's from. */
    val groups: List<GroupProgress> = emptyList(),
    val settings: CounterSettings = CounterSettings(),
    val isLoading: Boolean = true,
    val dialog: PageDialog? = null,
    /** The last delete or reset, kept so the snackbar can undo it. */
    val undoable: Undoable? = null,
    val error: UiError? = null,
)

/** The group's page takes every [PageIntent] too. */
sealed interface GroupIntent {
    /** Adds a count with defaults (date title, the group's daily pace as goal) to the group, without opening it. */
    data object NewCount : GroupIntent
}
