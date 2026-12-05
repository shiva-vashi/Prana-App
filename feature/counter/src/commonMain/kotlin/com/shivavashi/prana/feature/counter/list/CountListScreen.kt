@file:OptIn(ExperimentalMaterial3Api::class)
@file:Suppress("TooManyFunctions") // small composables for one screen

package com.shivavashi.prana.feature.counter.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.feature.counter.common.TestTags
import com.shivavashi.prana.feature.counter.common.message
import com.shivavashi.prana.feature.counter.common.rememberShareText
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.GroupProgress

/** The master page: groups and ungrouped counts, split into Active and Completed. */
@Composable
fun CountListScreen(
    state: CountListState,
    onIntent: (CountListIntent) -> Unit,
    onOpenCount: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onOpenMore: () -> Unit = {},
    onOpenInsights: (Long) -> Unit = {},
    onOpenGroup: (Long) -> Unit = {},
) {
    val share = rememberShareText()
    val snackbar = remember { SnackbarHostState() }
    var showActive by rememberSaveable { mutableStateOf(true) }
    var showCompleted by rememberSaveable { mutableStateOf(false) }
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
                title = { Text("Japa") },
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
                val countItem: @Composable (Count) -> Unit = { count ->
                    CountItem(count, onIntent, onOpenCount)
                }
                val groupItem: @Composable (GroupProgress) -> Unit = { progress ->
                    GroupCard(
                        progress = progress,
                        onOpen = { onOpenGroup(progress.group.id) },
                        onMenu = { action -> onGroupAction(action, progress) },
                    )
                }
                val active = state.overview.groups.size + state.activeCounts.size
                if (active > 0) {
                    item(key = "active") {
                        SectionToggle(
                            "Active ($active)",
                            showActive,
                            { showActive = !showActive },
                            TestTags.ACTIVE_TOGGLE,
                        )
                    }
                    if (showActive) {
                        items(state.overview.groups, key = { "g${it.group.id}" }) { groupItem(it) }
                        items(state.activeCounts, key = { "c${it.id}" }) { countItem(it) }
                    }
                }
                val completed = state.overview.completed.size + state.completedCounts.size
                if (completed > 0) {
                    item(key = "completed") {
                        SectionToggle("Completed ($completed)", showCompleted, { showCompleted = !showCompleted })
                    }
                    if (showCompleted) {
                        items(state.overview.completed, key = { "g${it.group.id}" }) { groupItem(it) }
                        items(state.completedCounts, key = { "c${it.id}" }) { countItem(it) }
                    }
                }
            }
        }
    }

    ListDialogs(state, onIntent)
}

/** Opens a just-created count and shows one-off notices. */
@Composable
internal fun OneOffEffects(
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
