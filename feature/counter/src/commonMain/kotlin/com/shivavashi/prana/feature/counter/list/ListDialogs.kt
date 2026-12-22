@file:OptIn(ExperimentalMaterial3Api::class)
@file:Suppress("TooManyFunctions") // small composables for one screen

package com.shivavashi.prana.feature.counter.list

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.shivavashi.prana.feature.counter.common.ConfirmDeleteDialog
import com.shivavashi.prana.feature.counter.common.ConfirmResetDialog
import com.shivavashi.prana.feature.counter.common.CountSettingsDialog
import com.shivavashi.prana.feature.counter.common.GlobalSettingsDialog
import com.shivavashi.prana.feature.counter.common.RenameDialog
import com.shivavashi.prana.feature.counter.generated.resources.Res
import com.shivavashi.prana.feature.counter.generated.resources.action_delete
import com.shivavashi.prana.feature.counter.generated.resources.group_action_edit
import com.shivavashi.prana.feature.counter.generated.resources.group_action_export
import com.shivavashi.prana.feature.counter.generated.resources.group_action_insights
import com.shivavashi.prana.feature.counter.generated.resources.group_action_new_count
import com.shivavashi.prana.feature.counter.generated.resources.group_action_reset
import com.shivavashi.prana.feature.counter.generated.resources.group_share_message
import com.shivavashi.prana.feature.counter.groups.AddSharedGroupDialog
import com.shivavashi.prana.feature.counter.groups.CountGroupsDialog
import com.shivavashi.prana.feature.counter.groups.DeleteGroupDialog
import com.shivavashi.prana.feature.counter.groups.GroupDialog
import com.shivavashi.prana.feature.counter.groups.ResetGroupDialog
import com.shivavashi.prana.model.CountGroup
import com.shivavashi.prana.model.GroupProgress
import com.shivavashi.prana.model.GroupShare
import com.shivavashi.prana.model.SharedGroup
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The text sent when a group is exported: a link that opens the app and adds the group (no counts).
 * [template] is `group_share_message`, with the name as %1$s and the link as %2$s.
 */
internal fun shareMessage(group: CountGroup, template: String): String {
    val link = GroupShare.webLink(SharedGroup(group.name, group.description, group.target, group.targetDate))
    return template.replace("%1\$s", group.name).replace("%2\$s", link)
}

@Composable
internal fun ListDialogs(state: CountListState, onIntent: (CountListIntent) -> Unit) {
    when (val dialog = state.dialog) {
        null -> Unit
        ListDialog.GlobalSettings -> GlobalSettingsDialog(
            settings = state.settings,
            onSave = { onIntent(CountListIntent.SaveGlobalSettings(it)) },
            onDismiss = { onIntent(CountListIntent.DismissDialog) },
        )
        is ListDialog.Rename -> RenameDialog(
            current = dialog.count.title,
            onRename = { onIntent(CountListIntent.Rename(dialog.count.id, it)) },
            onDismiss = { onIntent(CountListIntent.DismissDialog) },
        )
        is ListDialog.ConfirmDelete -> ConfirmDeleteDialog(
            title = dialog.count.title,
            onConfirm = { onIntent(CountListIntent.Delete(dialog.count)) },
            onDismiss = { onIntent(CountListIntent.DismissDialog) },
        )
        is ListDialog.ConfirmReset -> ConfirmResetDialog(
            title = dialog.count.title,
            onConfirm = { onIntent(CountListIntent.ConfirmReset(dialog.count.id)) },
            onDismiss = { onIntent(CountListIntent.DismissDialog) },
        )
        is ListDialog.CountSettings -> CountSettingsDialog(
            count = dialog.count,
            globals = state.settings,
            onSave = { goal, view, sound, haptics ->
                onIntent(CountListIntent.SaveCountSettings(dialog.count.id, goal, view, sound, haptics))
            },
            onDismiss = { onIntent(CountListIntent.DismissDialog) },
            onOpenGroups = { onIntent(CountListIntent.OpenDialog(ListDialog.CountGroups(dialog.count))) },
        )
        else -> GroupDialogs(dialog, state, onIntent)
    }
}

@Composable
private fun GroupDialogs(dialog: ListDialog, state: CountListState, onIntent: (CountListIntent) -> Unit) {
    val dismiss = { onIntent(CountListIntent.DismissDialog) }
    when (dialog) {
        is ListDialog.CountGroups -> CountGroupsDialog(
            count = dialog.count,
            groups = state.allGroups,
            onSave = { onIntent(CountListIntent.SaveCountGroups(dialog.count.id, it)) },
            onNewGroup = { onIntent(CountListIntent.OpenDialog(ListDialog.NewGroup(setOf(dialog.count.id)))) },
            onDismiss = dismiss,
        )
        is ListDialog.NewGroup -> GroupDialog(
            group = null,
            memberIds = dialog.countIds,
            allCounts = state.counts,
            onSave = { onIntent(CountListIntent.SaveGroup(null, it)) },
            onDismiss = dismiss,
            existingNames = state.allGroups.map { it.group.name },
        )
        is ListDialog.EditGroup -> GroupDialog(
            group = dialog.progress.group,
            memberIds = dialog.progress.counts.map { it.id }.toSet(),
            allCounts = state.counts,
            onSave = { onIntent(CountListIntent.SaveGroup(dialog.progress.group.id, it)) },
            onDismiss = dismiss,
        )
        is ListDialog.ResetGroup -> ResetGroupDialog(
            group = dialog.group,
            onConfirm = { onIntent(CountListIntent.ConfirmResetGroup(dialog.group.id)) },
            onDismiss = dismiss,
        )
        is ListDialog.DeleteGroup -> DeleteGroupDialog(
            group = dialog.group,
            onDelete = { onIntent(CountListIntent.DeleteGroup(dialog.group.id, it)) },
            onDismiss = dismiss,
        )
        is ListDialog.AddSharedGroup -> AddSharedGroupDialog(
            group = dialog.group,
            onConfirm = { onIntent(CountListIntent.AddSharedGroup(dialog.group)) },
            onDismiss = dismiss,
        )
        else -> Unit
    }
}

@Composable
internal fun groupActionHandler(
    onIntent: (CountListIntent) -> Unit,
    onOpenInsights: (Long) -> Unit,
    share: (String) -> Unit,
): (GroupAction, GroupProgress) -> Unit {
    val template = stringResource(Res.string.group_share_message)
    return { action, progress ->
        when (action) {
            GroupAction.Insights -> onOpenInsights(progress.group.id)
            GroupAction.Export -> share(shareMessage(progress.group, template))
            else -> onIntent(action.toIntent(progress))
        }
    }
}

internal fun GroupAction.toIntent(progress: GroupProgress): CountListIntent = when (this) {
    GroupAction.NewCount -> CountListIntent.NewCount(progress.group.id)
    GroupAction.Edit -> CountListIntent.OpenDialog(ListDialog.EditGroup(progress))
    GroupAction.Reset -> CountListIntent.OpenDialog(ListDialog.ResetGroup(progress.group))
    else -> CountListIntent.OpenDialog(ListDialog.DeleteGroup(progress.group))
}

internal enum class GroupAction(val label: StringResource) {
    NewCount(Res.string.group_action_new_count),
    Insights(Res.string.group_action_insights),
    Export(Res.string.group_action_export),
    Edit(Res.string.group_action_edit),
    Reset(Res.string.group_action_reset),
    Delete(Res.string.action_delete),
}
