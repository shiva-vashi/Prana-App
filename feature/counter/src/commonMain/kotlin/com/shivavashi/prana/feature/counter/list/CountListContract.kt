package com.shivavashi.prana.feature.counter.list

import com.shivavashi.prana.domain.usecase.CountListOverview
import com.shivavashi.prana.feature.counter.common.UiError
import com.shivavashi.prana.feature.counter.common.Undoable
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.CountGroup
import com.shivavashi.prana.model.CountSettings
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.GroupInput
import com.shivavashi.prana.model.GroupProgress
import com.shivavashi.prana.model.SharedGroup
import com.shivavashi.prana.model.SortOption

/** Which dialog the list or a group's page is showing, if any. */
sealed interface ListDialog {
    data object GlobalSettings : ListDialog
    data class Rename(val count: Count) : PageDialog
    data class ConfirmReset(val count: Count) : PageDialog
    data class ConfirmDelete(val count: Count) : PageDialog
    data class CountSettings(val count: Count) : PageDialog
    data class CountGroups(val count: Count) : GroupListDialog

    /** New group, optionally pre-enrolling counts (e.g. from a count's Groups dialog). */
    data class NewGroup(val countIds: Set<Long> = emptySet()) : GroupListDialog
    data class EditGroup(val groupId: Long) : GroupListDialog
    data class ResetGroup(val group: CountGroup) : GroupListDialog
    data class DeleteGroup(val group: CountGroup) : GroupListDialog

    /** Asks whether to add the group of a tapped link. */
    data class AddSharedGroup(val group: SharedGroup) : ListDialog
}

/** The dialogs that a group's page opens too. */
sealed interface PageDialog : ListDialog

/** Those of them about groups. */
sealed interface GroupListDialog : PageDialog

data class CountListState(
    val overview: CountListOverview = CountListOverview(emptyList(), emptyList(), emptyList(), emptyList()),
    val settings: CounterSettings = CounterSettings(),
    val isLoading: Boolean = true,
    val dialog: ListDialog? = null,
    /** The last delete or reset, kept so the snackbar can undo it. */
    val undoable: Undoable? = null,
    val error: UiError? = null,
    /** A just-created count to open; cleared once opened. */
    val openCountId: Long? = null,
    /** A one-off message for the snackbar (e.g. an import result). */
    val notice: ListNotice? = null,
) {
    /** Every count, sorted. */
    val counts: List<Count> get() = overview.all

    /** Active then finished groups. */
    val allGroups: List<GroupProgress> get() = overview.groups + overview.completed

    /** Ungrouped counts still below their target (or without one). */
    val activeCounts: List<Count> get() = overview.ungrouped.filterNot { it.isDone }

    /** Ungrouped counts that reached their target. */
    val completedCounts: List<Count> get() = overview.ungrouped.filter { it.isDone }

    fun group(id: Long): GroupProgress? = allGroups.firstOrNull { it.group.id == id }
}

/** A count is done once it reaches its target (or was locked as completed). */
val Count.isDone: Boolean get() = isGoalReached || isCompleted

sealed interface CountListIntent {
    data class OpenDialog(val dialog: ListDialog) : PageIntent
    data object DismissDialog : PageIntent

    /** The list is on screen again: counts that reached their goal become completed (locked). */
    data object Shown : CountListIntent

    /**
     * Creates a count with defaults (date title; in a group, the group's daily pace as goal)
     * and opens it. With [groupId] it is enrolled in that group right away.
     */
    data class NewCount(val groupId: Long? = null) : CountListIntent
    data object CountOpened : CountListIntent

    /** A share link was tapped: asks whether to add its group. */
    data class OpenGroupLink(val text: String) : CountListIntent

    /** The user agreed to add the group of a link. */
    data class AddSharedGroup(val group: SharedGroup) : CountListIntent
    data object NoticeShown : CountListIntent
    data class Rename(val id: Long, val title: String) : CountChange
    data class ConfirmReset(val count: Count) : PageIntent
    data class SaveCountSettings(val id: Long, val settings: CountSettings) : CountChange

    /** Saves everything in [settings] except the sort, which the list changes itself. */
    data class SaveGlobalSettings(val settings: CounterSettings) : CountListIntent
    data class SetSort(val sort: SortOption) : CountListIntent
    data class Delete(val count: Count) : PageIntent
    data object Undo : PageIntent
    data object ClearUndo : PageIntent
    data object DismissError : PageIntent

    /** Create when [id] is null, otherwise edit. */
    data class SaveGroup(val id: Long?, val input: GroupInput) : GroupChange
    data class ConfirmResetGroup(val id: Long) : GroupChange
    data class DeleteGroup(val id: Long, val deleteCounts: Boolean) : GroupChange
    data class SaveCountGroups(val countId: Long, val groupIds: Set<Long>) : GroupChange
}

/** What the list and a group's page have in common; [PageChanges] carries it out. */
sealed interface PageIntent :
    CountListIntent,
    GroupIntent

/** A dialog's answer that changes one count and nothing else on the page; [CountActions] carries it out. */
sealed interface CountChange : PageIntent

/** The same for groups and what is in them; [GroupActions] carries it out. */
sealed interface GroupChange : PageIntent

/** One-off snackbar messages; the screen turns them into text. */
sealed interface ListNotice {
    data class GroupAdded(val name: String) : ListNotice

    data class GroupExists(val name: String) : ListNotice

    data object NotALink : ListNotice
}
