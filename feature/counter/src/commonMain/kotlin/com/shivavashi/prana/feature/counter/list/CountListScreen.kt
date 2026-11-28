@file:OptIn(ExperimentalMaterial3Api::class)
@file:Suppress("TooManyFunctions") // small composables for one screen

package com.shivavashi.prana.feature.counter.list

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.feature.counter.detail.goalColor
import com.shivavashi.prana.feature.counter.message
import com.shivavashi.prana.feature.counter.ui.ConfirmDeleteDialog
import com.shivavashi.prana.feature.counter.ui.ConfirmResetDialog
import com.shivavashi.prana.feature.counter.ui.CountGroupsDialog
import com.shivavashi.prana.feature.counter.ui.CountSettingsDialog
import com.shivavashi.prana.feature.counter.ui.DeleteGroupDialog
import com.shivavashi.prana.feature.counter.ui.GlobalSettingsDialog
import com.shivavashi.prana.feature.counter.ui.GroupDialog
import com.shivavashi.prana.feature.counter.ui.GroupHeaderContent
import com.shivavashi.prana.feature.counter.ui.RenameDialog
import com.shivavashi.prana.feature.counter.ui.ResetGroupDialog
import com.shivavashi.prana.feature.counter.ui.TestTags
import com.shivavashi.prana.feature.counter.ui.formatCount
import com.shivavashi.prana.feature.counter.ui.formatStarted
import com.shivavashi.prana.feature.counter.ui.rememberShareText
import com.shivavashi.prana.model.GroupProgress
import com.shivavashi.prana.model.GroupShare
import com.shivavashi.prana.model.JapaCount
import com.shivavashi.prana.model.JapaGroup
import com.shivavashi.prana.model.SharedGroup
import com.shivavashi.prana.model.SortField
import com.shivavashi.prana.model.SortOption

/** The default page: every japa count, sortable, with add / rename / reset / delete. */
@Composable
fun CountListScreen(
    state: CountListState,
    onIntent: (CountListIntent) -> Unit,
    onOpenCount: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onOpenMore: () -> Unit = {},
    onOpenInsights: (Long) -> Unit = {},
) {
    val share = rememberShareText()
    val snackbar = remember { SnackbarHostState() }
    var showCompleted by remember { mutableStateOf(false) }
    var showGroups by rememberSaveable { mutableStateOf(true) }
    var showCounts by rememberSaveable { mutableStateOf(true) }
    // Each time the list comes back on screen, lock counts that reached their goal.
    LaunchedEffect(Unit) { onIntent(CountListIntent.Shown) }
    LaunchedEffect(state.lastDeleted) {
        val deleted = state.lastDeleted ?: return@LaunchedEffect
        val result = snackbar.showSnackbar(
            message = "Deleted “${deleted.title}”",
            actionLabel = "Undo",
            withDismissAction = true,
        )
        val undo = result == SnackbarResult.ActionPerformed
        onIntent(if (undo) CountListIntent.UndoDelete else CountListIntent.ClearDeleted)
    }
    OneOffEffects(state, onIntent, onOpenCount, snackbar)
    val onGroupAction = groupActionHandler(onIntent, onOpenInsights, share)
    LaunchedEffect(state.error) {
        val error = state.error ?: return@LaunchedEffect
        snackbar.showSnackbar(error.message)
        onIntent(CountListIntent.DismissError)
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Japa Counts") },
                actions = {
                    SortMenu(sort = state.settings.sort, onSort = { onIntent(CountListIntent.SetSort(it)) })
                    IconButton(
                        onClick = { onIntent(CountListIntent.OpenDialog(ListDialog.GlobalSettings)) },
                        modifier = Modifier.testTag(TestTags.SETTINGS).semantics { contentDescription = "Settings" },
                    ) { Text("⚙", style = MaterialTheme.typography.titleLarge) }
                    IconButton(
                        onClick = onOpenMore,
                        modifier = Modifier.testTag(TestTags.MORE).semantics { contentDescription = "More" },
                    ) { Text("≡", style = MaterialTheme.typography.titleLarge) }
                },
            )
        },
        floatingActionButton = {
            AddMenuFab(
                onNewCount = { onIntent(CountListIntent.NewCount()) },
                onNewGroup = { onIntent(CountListIntent.OpenDialog(ListDialog.NewGroup())) },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (!state.isLoading && state.counts.isEmpty() && state.allGroups.isEmpty()) {
            EmptyState(Modifier.padding(padding))
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize().padding(padding).testTag(TestTags.LIST),
            ) {
                val countItem: @Composable (JapaCount) -> Unit = { count ->
                    val askDelete = { onIntent(CountListIntent.OpenDialog(ListDialog.ConfirmDelete(count))) }
                    SwipeToDeleteRow(onDelete = askDelete) {
                        CountRow(
                            count = count,
                            onOpen = { onOpenCount(count.id) },
                            onMenu = { action -> onIntent(action.toIntent(count)) },
                        )
                    }
                }
                if (state.overview.groups.isNotEmpty()) {
                    item(key = "groups") {
                        SectionToggle(
                            label = "Groups (${state.overview.groups.size})",
                            expanded = showGroups,
                            onToggle = { showGroups = !showGroups },
                            tag = TestTags.GROUPS_TOGGLE,
                        )
                    }
                    if (showGroups) groupSections(state.overview.groups, onIntent, onGroupAction, countItem)
                }
                if (state.overview.ungrouped.isNotEmpty()) {
                    item(key = "ungrouped") {
                        SectionToggle(
                            label = "Counts (${state.overview.ungrouped.size})",
                            expanded = showCounts,
                            onToggle = { showCounts = !showCounts },
                            tag = TestTags.COUNTS_TOGGLE,
                        )
                    }
                    if (showCounts) items(state.overview.ungrouped, key = { "c${it.id}" }) { countItem(it) }
                }
                if (state.overview.completed.isNotEmpty()) {
                    item(key = "completed") {
                        SectionToggle(
                            label = "Completed (${state.overview.completed.size})",
                            expanded = showCompleted,
                            onToggle = { showCompleted = !showCompleted },
                        )
                    }
                    if (showCompleted) groupSections(state.overview.completed, onIntent, onGroupAction, countItem)
                }
            }
        }
    }

    ListDialogs(state, onIntent)
}

/** Opens a just-created count and shows one-off notices. */
@Composable
private fun OneOffEffects(
    state: CountListState,
    onIntent: (CountListIntent) -> Unit,
    onOpenCount: (Long) -> Unit,
    snackbar: SnackbarHostState,
) {
    LaunchedEffect(state.openCountId) {
        val id = state.openCountId ?: return@LaunchedEffect
        onIntent(CountListIntent.CountOpened)
        onOpenCount(id)
    }
    LaunchedEffect(state.notice) {
        val notice = state.notice ?: return@LaunchedEffect
        // Clear only after it's shown: clearing first restarts this effect and cancels the snackbar.
        snackbar.showSnackbar(notice)
        onIntent(CountListIntent.NoticeShown)
    }
}

/** The text sent when a group is exported: a link that opens the app and adds the group (no counts). */
internal fun shareMessage(group: JapaGroup): String {
    val link = GroupShare.webLink(SharedGroup(group.name, group.description, group.target, group.targetDate))
    return "Join my japa group \u201C${group.name}\u201D in Prana:\n$link\n\n" +
        "Tap the link to add it, or copy this message and use New group \u2192 Import from copied link."
}

@Composable
private fun ListDialogs(state: CountListState, onIntent: (CountListIntent) -> Unit) {
    when (val dialog = state.dialog) {
        null -> Unit
        ListDialog.GlobalSettings -> GlobalSettingsDialog(
            settings = state.settings,
            onSave = { view, sound, haptics, theme ->
                onIntent(CountListIntent.SaveGlobalSettings(view, sound, haptics, theme))
            },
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
        else -> Unit
    }
}

/** One header + (when expanded) member rows per group. Row keys include the group, since a count can repeat. */
private fun LazyListScope.groupSections(
    groups: List<GroupProgress>,
    onIntent: (CountListIntent) -> Unit,
    onGroupAction: (GroupAction, GroupProgress) -> Unit,
    countItem: @Composable (JapaCount) -> Unit,
) {
    groups.forEach { progress ->
        val group = progress.group
        item(key = "g${group.id}") {
            GroupHeader(
                progress = progress,
                onToggle = { onIntent(CountListIntent.SetGroupCollapsed(group.id, !group.collapsed)) },
                onMenu = { action -> onGroupAction(action, progress) },
            )
        }
        if (!group.collapsed) {
            items(progress.counts, key = { "g${group.id}c${it.id}" }) { count ->
                Box(Modifier.padding(start = 16.dp)) { countItem(count) }
            }
        }
    }
}

private fun groupActionHandler(
    onIntent: (CountListIntent) -> Unit,
    onOpenInsights: (Long) -> Unit,
    share: (String) -> Unit,
): (GroupAction, GroupProgress) -> Unit = { action, progress ->
    when (action) {
        GroupAction.Insights -> onOpenInsights(progress.group.id)
        GroupAction.Export -> share(shareMessage(progress.group))
        else -> onIntent(action.toIntent(progress))
    }
}

private fun GroupAction.toIntent(progress: GroupProgress): CountListIntent = when (this) {
    GroupAction.NewCount -> CountListIntent.NewCount(progress.group.id)
    GroupAction.Edit -> CountListIntent.OpenDialog(ListDialog.EditGroup(progress))
    GroupAction.Reset -> CountListIntent.OpenDialog(ListDialog.ResetGroup(progress.group))
    else -> CountListIntent.OpenDialog(ListDialog.DeleteGroup(progress.group))
}

private enum class GroupAction(val label: String) {
    NewCount("New count"),
    Insights("Insights"),
    Export("Export"),
    Edit("Edit"),
    Reset("Reset all to 0"),
    Delete("Delete"),
}

@Composable
private fun GroupHeader(progress: GroupProgress, onToggle: () -> Unit, onMenu: (GroupAction) -> Unit) {
    Card(
        onClick = onToggle,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.fillMaxWidth().testTag(TestTags.GROUP_HEADER),
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier.padding(start = 12.dp, top = 12.dp, bottom = 12.dp),
        ) {
            Text(
                if (progress.group.collapsed) "▸" else "▾",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(end = 8.dp),
            )
            GroupHeaderContent(progress, Modifier.weight(1f))
            GroupMenu(onMenu)
        }
    }
}

@Composable
private fun GroupMenu(onMenu: (GroupAction) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(
            onClick = { open = true },
            modifier = Modifier.testTag(TestTags.GROUP_MENU).semantics { contentDescription = "Group options" },
        ) { Text("⋮", style = MaterialTheme.typography.titleLarge) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            GroupAction.entries.forEach { action ->
                DropdownMenuItem(
                    text = { Text(action.label) },
                    onClick = {
                        open = false
                        onMenu(action)
                    },
                )
            }
        }
    }
}

@Composable
private fun SectionToggle(label: String, expanded: Boolean, onToggle: () -> Unit, tag: String = TestTags.COMPLETED) {
    TextButton(onClick = onToggle, modifier = Modifier.testTag(tag)) {
        Text((if (expanded) "▾ " else "▸ ") + label, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
private fun AddMenuFab(onNewCount: () -> Unit, onNewGroup: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        FloatingActionButton(
            onClick = { open = true },
            modifier = Modifier.testTag(TestTags.NEW_COUNT).semantics { contentDescription = "Add" },
        ) { Text("+", style = MaterialTheme.typography.headlineMedium) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text("New count") },
                onClick = {
                    open = false
                    onNewCount()
                },
            )
            DropdownMenuItem(
                text = { Text("New group") },
                onClick = {
                    open = false
                    onNewGroup()
                },
                modifier = Modifier.testTag(TestTags.NEW_GROUP),
            )
        }
    }
}

private const val COMPLETED_ALPHA = 0.6f

private enum class RowAction(val label: String) {
    Rename("Rename"),
    Groups("Groups…"),
    Settings("Settings"),
    Reset("Reset to 0"),
    Delete("Delete"),
}

private fun RowAction.toIntent(count: JapaCount): CountListIntent = when (this) {
    RowAction.Rename -> CountListIntent.OpenDialog(ListDialog.Rename(count))
    RowAction.Groups -> CountListIntent.OpenDialog(ListDialog.CountGroups(count))
    RowAction.Settings -> CountListIntent.OpenDialog(ListDialog.CountSettings(count))
    RowAction.Reset -> CountListIntent.OpenDialog(ListDialog.ConfirmReset(count))
    RowAction.Delete -> CountListIntent.OpenDialog(ListDialog.ConfirmDelete(count))
}

@Composable
private fun SortMenu(sort: SortOption, onSort: (SortOption) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { open = true }, modifier = Modifier.testTag(TestTags.SORT)) { Text("⇅ Sort") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            SortField.entries.forEach { field ->
                val isCurrent = field == sort.field
                val arrow = if (isCurrent) (if (sort.descending) "  ↓" else "  ↑") else ""
                DropdownMenuItem(
                    text = {
                        Text(
                            field.label + arrow,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                        )
                    },
                    onClick = {
                        // Picking the current field flips direction; a new field starts at its natural order.
                        onSort(
                            if (isCurrent) {
                                sort.copy(descending = !sort.descending)
                            } else {
                                SortOption(
                                    field,
                                    field.defaultDescending,
                                )
                            },
                        )
                        open = false
                    },
                )
            }
        }
    }
}

private val SortField.label: String
    get() = when (this) {
        SortField.COUNT -> "Japa count"
        SortField.STARTED -> "Started date"
        SortField.TITLE -> "Title"
    }

private val SortField.defaultDescending: Boolean get() = this != SortField.TITLE

@Composable
private fun SwipeToDeleteRow(onDelete: () -> Unit, content: @Composable () -> Unit) {
    val state = rememberSwipeToDismissBoxState(
        // Swiping only asks; the row springs back and the confirm dialog does the delete.
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) onDelete()
            false
        },
    )
    SwipeToDismissBox(
        state = state,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                contentAlignment = Alignment.CenterEnd,
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.errorContainer, MaterialTheme.shapes.medium)
                    .padding(end = 24.dp),
            ) { Text("Delete", color = MaterialTheme.colorScheme.onErrorContainer) }
        },
    ) { content() }
}

@Composable
private fun CountRow(count: JapaCount, onOpen: () -> Unit, onMenu: (RowAction) -> Unit) {
    // The card stays opaque (a see-through card shows the red swipe-to-delete layer); only its contents fade.
    Card(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .padding(start = 16.dp, top = 12.dp, bottom = 12.dp)
                .alpha(if (count.isCompleted) COMPLETED_ALPHA else 1f),
        ) {
            Column(Modifier.weight(1f)) {
                Text(count.title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(2.dp))
                val done = formatCount(count.done)
                val amount = count.goal?.let { "$done / ${formatCount(it)}" } ?: done
                val tick = when {
                    count.isCompleted -> " ✓ Completed"
                    count.isGoalReached -> " ✓"
                    else -> ""
                }
                Text(
                    "$amount$tick · ${formatStarted(count.startedAt)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (count.goal != null) {
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { count.progress },
                        color = goalColor(count.isGoalReached, count.isCompleted),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            RowMenu(locked = count.isCompleted, onMenu = onMenu)
        }
    }
}

@Composable
private fun RowMenu(locked: Boolean, onMenu: (RowAction) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(
            onClick = { open = true },
            modifier = Modifier.testTag(TestTags.ROW_MENU).semantics { contentDescription = "More options" },
        ) { Text("⋮", style = MaterialTheme.typography.titleLarge) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            // A completed count can't be reset.
            RowAction.entries.filterNot { locked && it == RowAction.Reset }.forEach { action ->
                DropdownMenuItem(
                    text = {
                        Text(
                            action.label,
                            color = if (action == RowAction.Delete) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    },
                    onClick = {
                        open = false
                        onMenu(action)
                    },
                )
            }
        }
    }
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    Box(contentAlignment = Alignment.Center, modifier = modifier.fillMaxSize().padding(32.dp)) {
        Text(
            "No counts yet.\nTap + to start one.",
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
