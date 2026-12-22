@file:OptIn(ExperimentalMaterial3Api::class)
@file:Suppress("TooManyFunctions") // small composables for one screen

package com.shivavashi.prana.feature.counter.list

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.feature.counter.common.TestTags
import com.shivavashi.prana.feature.counter.common.formatCount
import com.shivavashi.prana.feature.counter.common.formatStarted
import com.shivavashi.prana.feature.counter.detail.goalColor
import com.shivavashi.prana.feature.counter.generated.resources.Res
import com.shivavashi.prana.feature.counter.generated.resources.action_delete
import com.shivavashi.prana.feature.counter.generated.resources.count_row_amount_goal
import com.shivavashi.prana.feature.counter.generated.resources.count_row_completed
import com.shivavashi.prana.feature.counter.generated.resources.count_row_menu
import com.shivavashi.prana.feature.counter.generated.resources.group_action_insights
import com.shivavashi.prana.feature.counter.generated.resources.row_action_groups
import com.shivavashi.prana.feature.counter.generated.resources.row_action_rename
import com.shivavashi.prana.feature.counter.generated.resources.row_action_reset
import com.shivavashi.prana.feature.counter.generated.resources.row_action_settings
import com.shivavashi.prana.model.Count
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val COMPLETED_ALPHA = 0.6f

private enum class RowAction(val label: StringResource) {
    Rename(Res.string.row_action_rename),
    Groups(Res.string.row_action_groups),
    Settings(Res.string.row_action_settings),
    Insights(Res.string.group_action_insights),
    Reset(Res.string.row_action_reset),
    Delete(Res.string.action_delete),
}

/** Null for Insights, which opens a page instead of asking the ViewModel. */
private fun RowAction.toIntent(count: Count): CountListIntent? = when (this) {
    RowAction.Insights -> null
    RowAction.Rename -> CountListIntent.OpenDialog(ListDialog.Rename(count))
    RowAction.Groups -> CountListIntent.OpenDialog(ListDialog.CountGroups(count))
    RowAction.Settings -> CountListIntent.OpenDialog(ListDialog.CountSettings(count))
    RowAction.Reset -> CountListIntent.OpenDialog(ListDialog.ConfirmReset(count))
    RowAction.Delete -> CountListIntent.OpenDialog(ListDialog.ConfirmDelete(count))
}

/** A count row with swipe-to-delete and its menu. */
@Composable
internal fun CountItem(
    count: Count,
    onIntent: (CountListIntent) -> Unit,
    onOpenCount: (Long) -> Unit,
    onOpenInsights: (Long) -> Unit,
) {
    val askDelete = { onIntent(CountListIntent.OpenDialog(ListDialog.ConfirmDelete(count))) }
    SwipeToDeleteRow(onDelete = askDelete) {
        CountRow(
            count = count,
            onOpen = { onOpenCount(count.id) },
            onMenu = { action -> action.toIntent(count)?.let(onIntent) ?: onOpenInsights(count.id) },
        )
    }
}

@Composable
private fun SwipeToDeleteRow(onDelete: () -> Unit, content: @Composable () -> Unit) {
    val state = rememberSwipeToDismissBoxState()
    val scope = rememberCoroutineScope()
    SwipeToDismissBox(
        state = state,
        enableDismissFromStartToEnd = false,
        // Swiping only asks; the row springs back and the confirm dialog does the delete.
        onDismiss = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) onDelete()
            scope.launch { state.reset() }
        },
        backgroundContent = {
            Box(
                contentAlignment = Alignment.CenterEnd,
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.errorContainer, MaterialTheme.shapes.medium)
                    .padding(end = 24.dp),
            ) { Text(stringResource(Res.string.action_delete), color = MaterialTheme.colorScheme.onErrorContainer) }
        },
    ) { content() }
}

@Composable
private fun CountRow(count: Count, onOpen: () -> Unit, onMenu: (RowAction) -> Unit) {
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
                val amount =
                    count.goal?.let { stringResource(Res.string.count_row_amount_goal, done, formatCount(it)) } ?: done
                val tick = when {
                    count.isCompleted -> " " + stringResource(Res.string.count_row_completed)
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
    val menuLabel = stringResource(Res.string.count_row_menu)
    Box {
        IconButton(
            onClick = { open = true },
            modifier = Modifier.testTag(TestTags.ROW_MENU).semantics { contentDescription = menuLabel },
        ) { Text("⋮", style = MaterialTheme.typography.titleLarge) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            // A completed count can't be reset.
            RowAction.entries.filterNot { locked && it == RowAction.Reset }.forEach { action ->
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(action.label),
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
