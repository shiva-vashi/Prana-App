package com.shivavashi.prana.feature.counter.detail

import com.shivavashi.prana.feature.counter.common.UiError
import com.shivavashi.prana.model.GroupInput

/** The groups themselves are in [CounterState], because the counter shows them. */
data class CountGroupsState(val error: UiError? = null)

sealed interface CountGroupsIntent {
    /** Puts the count in these groups, and takes it out of the others. */
    data class SaveGroups(val groupIds: Set<Long>) : CountGroupsIntent

    /** Creates a group that holds the count. */
    data class CreateGroup(val input: GroupInput) : CountGroupsIntent
    data object DismissError : CountGroupsIntent
}
