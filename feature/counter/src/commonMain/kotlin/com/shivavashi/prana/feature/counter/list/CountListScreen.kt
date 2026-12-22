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
import com.shivavashi.prana.feature.counter.generated.resources.Res
import com.shivavashi.prana.feature.counter.generated.resources.action_back
import com.shivavashi.prana.feature.counter.generated.resources.action_undo
import com.shivavashi.prana.feature.counter.generated.resources.list_deleted
import com.shivavashi.prana.feature.counter.generated.resources.list_empty
import com.shivavashi.prana.feature.counter.generated.resources.list_more
import com.shivavashi.prana.feature.counter.generated.resources.list_section_active
import com.shivavashi.prana.feature.counter.generated.resources.list_section_completed
import com.shivavashi.prana.feature.counter.generated.resources.list_title
import com.shivavashi.prana.feature.counter.generated.resources.notice_group_added
import com.shivavashi.prana.feature.counter.generated.resources.notice_group_exists
import com.shivavashi.prana.feature.counter.generated.resources.notice_not_a_link
import com.shivavashi.prana.feature.counter.generated.resources.settings_title
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.GroupProgress
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/** The two insights pages the list leads to. */
class OpenInsights(val group: (Long) -> Unit = {}, val count: (Long) -> Unit = {})

/** The master page: groups and ungrouped counts, split into Active and Completed. */
@Composable
fun CountListScreen(
    state: CountListState,
    onIntent: (CountListIntent) -> Unit,
    onOpenCount: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onOpenMore: () -> Unit = {},
    onOpenInsights: OpenInsights = OpenInsights(),
    onOpenGroup: (Long) -> Unit = {},
    onBack: (() -> Unit)? = null,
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
            message = getString(Res.string.list_deleted, deleted.title),
            actionLabel = getString(Res.string.action_undo),
            withDismissAction = true,
        )
        val undo = result == SnackbarResult.ActionPerformed
        onIntent(if (undo) CountListIntent.UndoDelete else CountListIntent.ClearDeleted)
    }
    OneOffEffects(state, onIntent, onOpenCount, snackbar)
    val onGroupAction = groupActionHandler(onIntent, onOpenInsights.group, share)
    LaunchedEffect(state.error) {
        val error = state.error ?: return@LaunchedEffect
        snackbar.showSnackbar(getString(error.message))
        onIntent(CountListIntent.DismissError)
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            val settingsLabel = stringResource(Res.string.settings_title)
            val moreLabel = stringResource(Res.string.list_more)
            val backLabel = stringResource(Res.string.action_back)
            TopAppBar(
                title = { Text(stringResource(Res.string.list_title)) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag(TestTags.BACK).semantics { contentDescription = backLabel },
                        ) { Text("←", style = MaterialTheme.typography.titleLarge) }
                    }
                },
                actions = {
                    SortMenu(sort = state.settings.sort, onSort = { onIntent(CountListIntent.SetSort(it)) })
                    IconButton(
                        onClick = { onIntent(CountListIntent.OpenDialog(ListDialog.GlobalSettings)) },
                        modifier = Modifier.testTag(TestTags.SETTINGS).semantics { contentDescription = settingsLabel },
                    ) { Text("⚙", style = MaterialTheme.typography.titleLarge) }
                    IconButton(
                        // A restore there replaces everything, so a pending Undo must not outlive it.
                        onClick = {
                            onIntent(CountListIntent.ClearDeleted)
                            onOpenMore()
                        },
                        modifier = Modifier.testTag(TestTags.MORE).semantics { contentDescription = moreLabel },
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
                    CountItem(count, onIntent, onOpenCount, onOpenInsights.count)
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
                            stringResource(Res.string.list_section_active, active),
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
                        SectionToggle(stringResource(Res.string.list_section_completed, completed), showCompleted, {
                            showCompleted =
                                !showCompleted
                        })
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
        snackbar.showSnackbar(notice.text())
        onIntent(CountListIntent.NoticeShown)
    }
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    Box(contentAlignment = Alignment.Center, modifier = modifier.fillMaxSize().padding(32.dp)) {
        Text(
            stringResource(Res.string.list_empty),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private suspend fun ListNotice.text(): String = when (this) {
    is ListNotice.GroupAdded -> getString(Res.string.notice_group_added, name)
    is ListNotice.GroupExists -> getString(Res.string.notice_group_exists, name)
    ListNotice.NotALink -> getString(Res.string.notice_not_a_link)
}
