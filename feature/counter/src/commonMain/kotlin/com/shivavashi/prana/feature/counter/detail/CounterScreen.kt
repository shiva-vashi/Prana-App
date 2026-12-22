@file:OptIn(ExperimentalMaterial3Api::class)
@file:Suppress("TooManyFunctions") // small composables for one screen

package com.shivavashi.prana.feature.counter.detail

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shivavashi.prana.feature.counter.common.ConfirmResetDialog
import com.shivavashi.prana.feature.counter.common.CountSettingsDialog
import com.shivavashi.prana.feature.counter.common.EditDoneDialog
import com.shivavashi.prana.feature.counter.common.KeepScreenOn
import com.shivavashi.prana.feature.counter.common.TestTags
import com.shivavashi.prana.feature.counter.common.VolumeKeysEffect
import com.shivavashi.prana.feature.counter.common.message
import com.shivavashi.prana.feature.counter.common.rememberHaptics
import com.shivavashi.prana.feature.counter.common.rememberTapFeedback
import com.shivavashi.prana.feature.counter.generated.resources.Res
import com.shivavashi.prana.feature.counter.generated.resources.action_back
import com.shivavashi.prana.feature.counter.generated.resources.counter_locked
import com.shivavashi.prana.feature.counter.generated.resources.counter_reset
import com.shivavashi.prana.feature.counter.generated.resources.group_action_insights
import com.shivavashi.prana.feature.counter.generated.resources.settings_title
import com.shivavashi.prana.feature.counter.groups.CountGroupsDialog
import com.shivavashi.prana.feature.counter.groups.GroupDialog
import com.shivavashi.prana.feature.counter.groups.japaLine
import com.shivavashi.prana.feature.counter.groups.statusColor
import com.shivavashi.prana.feature.counter.groups.statusLine
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.CounterViewMode
import com.shivavashi.prana.model.GroupProgress
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/** One count's counter, laid out per its effective view (Big Plus / Big Minus / Classic). */
@Composable
fun CounterScreen(
    state: CounterState,
    onIntent: (CounterIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenInsights: () -> Unit = {},
) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.error) {
        val error = state.error ?: return@LaunchedEffect
        snackbar.showSnackbar(getString(error.message))
        onIntent(CounterIntent.DismissError)
    }
    val count = state.count

    Scaffold(
        modifier = modifier,
        topBar = {
            val backLabel = stringResource(Res.string.action_back)
            val resetLabel = stringResource(Res.string.counter_reset)
            val settingsLabel = stringResource(Res.string.settings_title)
            val insightsLabel = stringResource(Res.string.group_action_insights)
            // Two lines of the title must fit, also with a large phone font size.
            val titleStyle = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp, lineHeight = 22.sp)
            val titleHeight = with(LocalDensity.current) { titleStyle.lineHeight.toDp() } * 2 + 16.dp
            TopAppBar(
                expandedHeight = maxOf(TopAppBarDefaults.TopAppBarExpandedHeight, titleHeight),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag(TestTags.BACK).semantics { contentDescription = backLabel },
                    ) { Text("←", style = MaterialTheme.typography.titleLarge) }
                },
                title = {
                    Text(
                        count?.title.orEmpty(),
                        style = titleStyle,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag(TestTags.COUNTER_TITLE),
                    )
                },
                actions = {
                    if (count != null) {
                        IconButton(
                            onClick = onOpenInsights,
                            modifier = Modifier.semantics { contentDescription = insightsLabel },
                        ) { Text("📊", style = MaterialTheme.typography.titleMedium) }
                        if (!count.isCompleted) {
                            IconButton(
                                onClick = { onIntent(CounterIntent.OpenDialog(CounterDialog.ConfirmReset)) },
                                modifier = Modifier.semantics { contentDescription = resetLabel },
                            ) { Text("↺", style = MaterialTheme.typography.titleLarge) }
                        }
                        IconButton(
                            onClick = { onIntent(CounterIntent.OpenDialog(CounterDialog.Settings)) },
                            modifier = Modifier
                                .testTag(TestTags.SETTINGS)
                                .semantics { contentDescription = settingsLabel },
                        ) { Text("⚙", style = MaterialTheme.typography.titleLarge) }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (count != null) {
            GoalReachedPulse(count, enabled = state.haptics)
            GroupsCompletedPulse(state.memberGroups, enabled = state.haptics)
            MalaCompletedPulse(state.malaPulses, enabled = state.haptics)
            KeepScreenOn(state.keepsScreenOn)
            VolumeKeyCounting(count, state, onIntent)
            Column(Modifier.fillMaxSize().padding(padding)) {
                GroupLines(state.memberGroups)
                if (count.isCompleted) CompletedBanner()
                Box(Modifier.weight(1f)) { CounterBody(count, state, onIntent) }
            }
        }
    }

    if (count != null) CounterDialogs(count, state, onIntent)
}

@Composable
private fun CompletedBanner() {
    Text(
        stringResource(Res.string.counter_locked),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.tertiary,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).testTag(TestTags.LOCKED),
    )
}

@Composable
private fun CounterBody(count: Count, state: CounterState, onIntent: (CounterIntent) -> Unit) {
    when {
        state.needsGoal -> NeedsGoal(onSetGoal = { onIntent(CounterIntent.OpenDialog(CounterDialog.Settings)) })
        state.view == CounterViewMode.BIG_PLUS -> BigButtonLayout(count, state, onIntent, minus = false)
        state.view == CounterViewMode.BIG_MINUS -> BigButtonLayout(count, state, onIntent, minus = true)
        else -> ClassicLayout(count, state, onIntent)
    }
}

/** Volume up adds one and volume down undoes one, with the count's own sound and haptics. */
@Composable
private fun VolumeKeyCounting(count: Count, state: CounterState, onIntent: (CounterIntent) -> Unit) {
    val feedback = rememberTapFeedback(state.sound, state.haptics)
    VolumeKeysEffect(
        enabled = state.countsWithVolumeKeys,
        onUp = {
            feedback()
            onIntent(CounterIntent.Increment)
        },
        onDown = {
            // Nothing to undo at 0, like the disabled undo button.
            if (count.done > 0) {
                feedback()
                onIntent(CounterIntent.Decrement)
            }
        },
    )
}

/** One small line per group this count is in. */
@Composable
private fun GroupLines(groups: List<GroupProgress>) {
    if (groups.isEmpty()) return
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        groups.forEach { p ->
            Text(
                listOfNotNull(p.group.name, p.japaLine(), p.statusLine()).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = statusColor(p),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Goal haptic when any of this count's groups becomes completed while counting. */
@Composable
private fun GroupsCompletedPulse(groups: List<GroupProgress>, enabled: Boolean) {
    val haptics = rememberHaptics()
    val completed = groups.filter { it.isCompleted }.map { it.group.id }.toSet()
    var previous by remember { mutableStateOf<Set<Long>?>(null) }
    LaunchedEffect(completed) {
        val before = previous
        if (enabled && before != null && (completed - before).isNotEmpty()) haptics.goalReached()
        previous = completed
    }
}

/** A long pulse each time counting completes a mala. */
@Composable
private fun MalaCompletedPulse(pulses: Int, enabled: Boolean) {
    val haptics = rememberHaptics()
    var previous by remember { mutableIntStateOf(pulses) }
    LaunchedEffect(pulses) {
        if (enabled && pulses > previous) haptics.malaCompleted()
        previous = pulses
    }
}

@Composable
private fun CounterDialogs(count: Count, state: CounterState, onIntent: (CounterIntent) -> Unit) {
    val dismiss = { onIntent(CounterIntent.DismissDialog) }
    when (state.dialog) {
        null -> Unit
        CounterDialog.EditCount -> EditDoneDialog(
            current = count.done,
            onSave = { onIntent(CounterIntent.SaveDone(it)) },
            onDismiss = dismiss,
        )
        CounterDialog.Settings -> CountSettingsDialog(
            count = count,
            globals = state.settings,
            onSave = { goal, view, sound, haptics ->
                onIntent(CounterIntent.SaveSettings(goal, view, sound, haptics))
            },
            onDismiss = dismiss,
            onOpenGroups = { onIntent(CounterIntent.OpenDialog(CounterDialog.Groups)) },
        )
        CounterDialog.ConfirmReset -> ConfirmResetDialog(
            title = count.title,
            onConfirm = { onIntent(CounterIntent.ConfirmReset) },
            onDismiss = dismiss,
        )
        CounterDialog.Groups -> CountGroupsDialog(
            count = count,
            groups = state.groups,
            onSave = { onIntent(CounterIntent.SaveGroups(it)) },
            onNewGroup = { onIntent(CounterIntent.OpenDialog(CounterDialog.NewGroup)) },
            onDismiss = dismiss,
        )
        CounterDialog.NewGroup -> GroupDialog(
            group = null,
            memberIds = setOf(count.id),
            allCounts = listOf(count),
            onSave = { onIntent(CounterIntent.CreateGroup(it)) },
            onDismiss = dismiss,
        )
    }
}

/** A stronger haptic the moment the goal is first crossed on this screen. */
@Composable
private fun GoalReachedPulse(count: Count, enabled: Boolean) {
    val haptics = rememberHaptics()
    var previous by remember(count.id) { mutableStateOf<Boolean?>(null) }
    val reached = count.isGoalReached
    LaunchedEffect(reached) {
        if (enabled && previous == false && reached) haptics.goalReached()
        previous = reached
    }
}
