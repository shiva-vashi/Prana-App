@file:OptIn(ExperimentalMaterial3Api::class)

package com.shivavashi.prana.feature.counter.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.feature.counter.common.TestTags
import com.shivavashi.prana.feature.counter.common.message
import com.shivavashi.prana.feature.counter.common.rememberShareText
import com.shivavashi.prana.feature.counter.generated.resources.Res
import com.shivavashi.prana.feature.counter.generated.resources.action_back
import com.shivavashi.prana.feature.counter.generated.resources.group_action_insights
import com.shivavashi.prana.feature.counter.generated.resources.group_page_new_count
import com.shivavashi.prana.feature.counter.generated.resources.list_section_active
import com.shivavashi.prana.feature.counter.generated.resources.list_section_completed
import com.shivavashi.prana.feature.counter.groups.GroupHeaderContent
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/**
 * One group's page: its summary, then its counts split into Active (below target) and
 * Completed (target reached, collapsed by default). + adds a dated count without opening it.
 */
@Composable
fun GroupScreen(
    groupId: Long,
    state: CountListState,
    onIntent: (CountListIntent) -> Unit,
    onOpenCount: (Long) -> Unit,
    onOpenInsights: OpenInsights,
    onBack: () -> Unit,
) {
    val progress = state.group(groupId)
    // Leave once the group is gone (e.g. deleted from this page).
    LaunchedEffect(progress == null, state.isLoading) { if (!state.isLoading && progress == null) onBack() }
    val share = rememberShareText()
    val snackbar = remember { SnackbarHostState() }
    var showActive by rememberSaveable { mutableStateOf(true) }
    var showCompleted by rememberSaveable { mutableStateOf(false) }
    OneOffEffects(state, onIntent, onOpenCount, snackbar)
    LaunchedEffect(state.error) {
        val error = state.error ?: return@LaunchedEffect
        snackbar.showSnackbar(getString(error.message))
        onIntent(CountListIntent.DismissError)
    }
    val onGroupAction = groupActionHandler(onIntent, onOpenInsights.group, share)

    Scaffold(
        topBar = {
            val backLabel = stringResource(Res.string.action_back)
            val insightsLabel = stringResource(Res.string.group_action_insights)
            TopAppBar(
                title = { Text(progress?.group?.name.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.semantics { contentDescription = backLabel }) {
                        Text("←", style = MaterialTheme.typography.titleLarge)
                    }
                },
                actions = {
                    if (progress != null) {
                        IconButton(
                            onClick = { onOpenInsights.group(groupId) },
                            modifier = Modifier.semantics { contentDescription = insightsLabel },
                        ) { Text("📊", style = MaterialTheme.typography.titleMedium) }
                        GroupMenu(
                            actions = PAGE_ACTIONS,
                        ) { onGroupAction(it, progress) }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        progress ?: return@Scaffold
        val (completed, active) = progress.counts.partition { it.isDone }
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize().padding(padding).testTag(TestTags.LIST),
        ) {
            item(key = "summary") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) { GroupHeaderContent(progress, Modifier.padding(16.dp)) }
            }
            item(key = "active") {
                SectionToggle(
                    stringResource(Res.string.list_section_active, active.size),
                    showActive,
                    { showActive = !showActive },
                    TestTags.ACTIVE_TOGGLE,
                )
            }
            if (showActive) {
                items(active, key = { "a${it.id}" }) { CountItem(it, onIntent, onOpenCount, onOpenInsights.count) }
                item(key = "new") {
                    TextButton(
                        onClick = { onIntent(CountListIntent.NewCount(groupId, open = false)) },
                        modifier = Modifier.testTag(TestTags.GROUP_NEW_COUNT),
                    ) { Text(stringResource(Res.string.group_page_new_count)) }
                }
            }
            if (completed.isNotEmpty()) {
                item(key = "completed") {
                    SectionToggle(stringResource(Res.string.list_section_completed, completed.size), showCompleted, {
                        showCompleted =
                            !showCompleted
                    })
                }
                if (showCompleted) {
                    items(completed, key = {
                        "d${it.id}"
                    }) { CountItem(it, onIntent, onOpenCount, onOpenInsights.count) }
                }
            }
        }
    }

    ListDialogs(state, onIntent)
}

/** The group page has its own + and Insights button, so its menu leaves those out. */
private val PAGE_ACTIONS = GroupAction.entries - GroupAction.NewCount - GroupAction.Insights
