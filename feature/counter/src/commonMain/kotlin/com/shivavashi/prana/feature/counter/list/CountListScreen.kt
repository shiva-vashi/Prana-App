@file:OptIn(ExperimentalMaterial3Api::class)

package com.shivavashi.prana.feature.counter.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.LargePageTopBar
import com.shivavashi.prana.designsystem.MessageEffect
import com.shivavashi.prana.designsystem.PageIcon
import com.shivavashi.prana.designsystem.PageIcons
import com.shivavashi.prana.designsystem.PranaIcons
import com.shivavashi.prana.designsystem.device.rememberShareText
import com.shivavashi.prana.feature.counter.common.TestTags
import com.shivavashi.prana.feature.counter.common.UiError
import com.shivavashi.prana.feature.counter.common.UndoEffect
import com.shivavashi.prana.feature.counter.common.Undoable
import com.shivavashi.prana.feature.counter.common.message
import com.shivavashi.prana.feature.counter.generated.resources.Res
import com.shivavashi.prana.feature.counter.generated.resources.all_insights_title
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

/** The insights pages the list leads to; [all] is the one of all counts together. */
class OpenInsights(val group: (Long) -> Unit = {}, val count: (Long) -> Unit = {}, val all: () -> Unit = {})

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
    LaunchedEffect(state.openCountId) {
        val id = state.openCountId ?: return@LaunchedEffect
        onIntent(CountListIntent.CountOpened)
        onOpenCount(id)
    }
    PageEffects(state.undoable, state.error, onIntent, snackbar)
    LaunchedEffect(state.notice) {
        val notice = state.notice ?: return@LaunchedEffect
        // Clear only after it's shown: clearing first restarts this effect and cancels the snackbar.
        snackbar.showSnackbar(notice.text())
        onIntent(CountListIntent.NoticeShown)
    }
    val onGroupAction = groupActionHandler(onIntent, onOpenInsights.group, share) {
        onIntent(CountListIntent.NewCount(it))
    }

    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            val settingsLabel = stringResource(Res.string.settings_title)
            val moreLabel = stringResource(Res.string.list_more)
            val insightsLabel = stringResource(Res.string.all_insights_title)
            LargePageTopBar(
                title = stringResource(Res.string.list_title),
                scroll = scroll,
                onBack = onBack,
                backTag = TestTags.BACK,
                actions = {
                    IconButton(
                        // A deleted count can be brought back there, so a pending Undo must not outlive it.
                        onClick = {
                            onIntent(CountListIntent.ClearUndo)
                            onOpenInsights.all()
                        },
                        modifier = Modifier.testTag(TestTags.ALL_INSIGHTS)
                            .semantics { contentDescription = insightsLabel },
                    ) { PageIcon(PageIcons.Insights) }
                    SortMenu(sort = state.settings.sort, onSort = { onIntent(CountListIntent.SetSort(it)) })
                    IconButton(
                        onClick = { onIntent(CountListIntent.OpenDialog(ListDialog.GlobalSettings)) },
                        modifier = Modifier.testTag(TestTags.SETTINGS).semantics { contentDescription = settingsLabel },
                    ) { Icon(PranaIcons.Settings, contentDescription = null) }
                    IconButton(
                        // A restore there replaces everything, so a pending Undo must not outlive it.
                        onClick = {
                            onIntent(CountListIntent.ClearUndo)
                            onOpenMore()
                        },
                        modifier = Modifier.testTag(TestTags.MORE).semantics { contentDescription = moreLabel },
                    ) { Icon(PranaIcons.Bars, contentDescription = null) }
                    AddMenu(
                        onNewCount = { onIntent(CountListIntent.NewCount()) },
                        onNewGroup = { onIntent(CountListIntent.OpenDialog(ListDialog.NewGroup())) },
                    )
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (!state.isLoading && state.counts.isEmpty() && state.allGroups.isEmpty()) {
            EmptyState(Modifier.padding(padding))
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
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

/** Offers to undo a delete or a reset and shows errors, on the list and on a group's page. */
@Composable
internal fun PageEffects(
    undoable: Undoable?,
    error: UiError?,
    onIntent: (PageIntent) -> Unit,
    snackbar: SnackbarHostState,
) {
    UndoEffect(undoable, snackbar) { isUndone ->
        onIntent(if (isUndone) CountListIntent.Undo else CountListIntent.ClearUndo)
    }
    MessageEffect(error?.message, snackbar) { onIntent(CountListIntent.DismissError) }
}

@Composable
fun EmptyState(modifier: Modifier = Modifier) {
    Box(contentAlignment = Alignment.Center, modifier = modifier.fillMaxSize().padding(32.dp)) {
        Text(
            stringResource(Res.string.list_empty),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

suspend fun ListNotice.text(): String = when (this) {
    is ListNotice.GroupAdded -> getString(Res.string.notice_group_added, name)
    is ListNotice.GroupExists -> getString(Res.string.notice_group_exists, name)
    ListNotice.NotALink -> getString(Res.string.notice_not_a_link)
}
