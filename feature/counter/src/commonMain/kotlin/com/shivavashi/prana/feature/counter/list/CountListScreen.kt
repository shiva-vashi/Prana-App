@file:OptIn(ExperimentalMaterial3Api::class)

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.feature.counter.detail.goalColor
import com.shivavashi.prana.feature.counter.message
import com.shivavashi.prana.feature.counter.ui.ConfirmResetDialog
import com.shivavashi.prana.feature.counter.ui.CountSettingsDialog
import com.shivavashi.prana.feature.counter.ui.GlobalSettingsDialog
import com.shivavashi.prana.feature.counter.ui.NewCountDialog
import com.shivavashi.prana.feature.counter.ui.RenameDialog
import com.shivavashi.prana.feature.counter.ui.TestTags
import com.shivavashi.prana.feature.counter.ui.formatCount
import com.shivavashi.prana.feature.counter.ui.formatStarted
import com.shivavashi.prana.model.JapaCount
import com.shivavashi.prana.model.SortField
import com.shivavashi.prana.model.SortOption

/** The default page: every japa count, sortable, with add / rename / reset / delete. */
@Composable
fun CountListScreen(
    state: CountListState,
    onIntent: (CountListIntent) -> Unit,
    onOpenCount: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbar = remember { SnackbarHostState() }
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
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onIntent(CountListIntent.OpenDialog(ListDialog.NewCount)) },
                modifier = Modifier.testTag(TestTags.NEW_COUNT).semantics { contentDescription = "New count" },
            ) { Text("+", style = MaterialTheme.typography.headlineMedium) }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (!state.isLoading && state.counts.isEmpty()) {
            EmptyState(Modifier.padding(padding))
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize().padding(padding).testTag(TestTags.LIST),
            ) {
                items(state.counts, key = { it.id }) { count ->
                    SwipeToDeleteRow(onDelete = { onIntent(CountListIntent.Delete(count)) }) {
                        CountRow(
                            count = count,
                            onOpen = { onOpenCount(count.id) },
                            onMenu = { action -> onIntent(action.toIntent(count)) },
                        )
                    }
                }
            }
        }
    }

    when (val dialog = state.dialog) {
        null -> Unit
        ListDialog.NewCount -> NewCountDialog(
            onCreate = { title, goal -> onIntent(CountListIntent.Create(title, goal)) },
            onDismiss = { onIntent(CountListIntent.DismissDialog) },
        )
        ListDialog.GlobalSettings -> GlobalSettingsDialog(
            settings = state.settings,
            onSave = { view, sound, haptics -> onIntent(CountListIntent.SaveGlobalSettings(view, sound, haptics)) },
            onDismiss = { onIntent(CountListIntent.DismissDialog) },
        )
        is ListDialog.Rename -> RenameDialog(
            current = dialog.count.title,
            onRename = { onIntent(CountListIntent.Rename(dialog.count.id, it)) },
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
        )
    }
}

private enum class RowAction(val label: String) {
    Rename("Rename"),
    Settings("Settings"),
    Reset("Reset to 0"),
    Delete("Delete"),
}

private fun RowAction.toIntent(count: JapaCount): CountListIntent = when (this) {
    RowAction.Rename -> CountListIntent.OpenDialog(ListDialog.Rename(count))
    RowAction.Settings -> CountListIntent.OpenDialog(ListDialog.CountSettings(count))
    RowAction.Reset -> CountListIntent.OpenDialog(ListDialog.ConfirmReset(count))
    RowAction.Delete -> CountListIntent.Delete(count)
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
                        onSort(if (isCurrent) sort.copy(descending = !sort.descending) else SortOption(
                            field,
                            field.defaultDescending,
                        ))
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
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) onDelete()
            value == SwipeToDismissBoxValue.EndToStart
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
    Card(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(count.title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(2.dp))
                val done = formatCount(count.done)
                val amount = count.goal?.let { "$done / ${formatCount(it)}" } ?: done
                val tick = if (count.isGoalReached) " ✓" else ""
                Text(
                    "$amount$tick · ${formatStarted(count.startedAt)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (count.goal != null) {
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { count.progress },
                        color = goalColor(count.isGoalReached),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            RowMenu(onMenu)
        }
    }
}

@Composable
private fun RowMenu(onMenu: (RowAction) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(
            onClick = { open = true },
            modifier = Modifier.testTag(TestTags.ROW_MENU).semantics { contentDescription = "More options" },
        ) { Text("⋮", style = MaterialTheme.typography.titleLarge) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            RowAction.entries.forEach { action ->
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
