@file:OptIn(ExperimentalMaterial3Api::class)

package com.shivavashi.prana.feature.counter.detail

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shivavashi.prana.designsystem.BackButton
import com.shivavashi.prana.designsystem.MessageEffect
import com.shivavashi.prana.designsystem.PageIcon
import com.shivavashi.prana.designsystem.PageIcons
import com.shivavashi.prana.designsystem.PranaIcons
import com.shivavashi.prana.designsystem.device.KeepScreenOn
import com.shivavashi.prana.designsystem.device.rememberTapFeedback
import com.shivavashi.prana.feature.counter.common.ConfirmResetDialog
import com.shivavashi.prana.feature.counter.common.CountSettingsDialog
import com.shivavashi.prana.feature.counter.common.EditDoneDialog
import com.shivavashi.prana.feature.counter.common.TestTags
import com.shivavashi.prana.feature.counter.common.UndoEffect
import com.shivavashi.prana.feature.counter.common.VolumeKeysEffect
import com.shivavashi.prana.feature.counter.common.message
import com.shivavashi.prana.feature.counter.generated.resources.Res
import com.shivavashi.prana.feature.counter.generated.resources.counter_locked
import com.shivavashi.prana.feature.counter.generated.resources.counter_reset
import com.shivavashi.prana.feature.counter.generated.resources.eyes_closed_open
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
import org.jetbrains.compose.resources.stringResource

/**
 * One count's counter, laid out per its effective view (Big Plus / Big Minus / Classic).
 * [onGroupsIntent] gets the changes to the count's groups, after [onIntent] has closed their dialog.
 */
@Composable
fun CounterScreen(
    state: CounterState,
    onIntent: (CounterIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenInsights: () -> Unit = {},
    groupsState: CountGroupsState = CountGroupsState(),
    onGroupsIntent: (CountGroupsIntent) -> Unit = {},
) {
    val snackbar = remember { SnackbarHostState() }
    // One message, also when both have an error.
    MessageEffect((state.error ?: groupsState.error)?.message, snackbar) {
        onIntent(CounterIntent.DismissError)
        onGroupsIntent(CountGroupsIntent.DismissError)
    }
    UndoEffect(state.undoable, snackbar) { isUndone ->
        onIntent(if (isUndone) CounterIntent.UndoReset else CounterIntent.ClearUndo)
    }
    val count = state.count
    if (count != null) {
        val feedback = rememberTapFeedback(state.sound, state.haptics)
        val onAdd = {
            feedback()
            onIntent(CounterIntent.Increment)
        }
        val onUndo = {
            // Nothing to undo at 0, like the disabled undo button.
            if (count.done > 0) {
                feedback()
                onIntent(CounterIntent.Decrement)
            }
        }
        CountingPulses(count, state)
        KeepScreenOn(state.keepsScreenOn)
        VolumeKeysEffect(enabled = state.countsWithVolumeKeys, onUp = onAdd, onDown = onUndo)
        if (state.isEyesClosed) {
            EyesClosedCounter(
                count = count,
                countDown = state.view == CounterViewMode.BIG_MINUS,
                onAdd = onAdd,
                onUndo = onUndo,
                onLeave = { onIntent(CounterIntent.CloseEyesClosed) },
                snackbar = snackbar,
                modifier = modifier,
            )
            return
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            val resetLabel = stringResource(Res.string.counter_reset)
            val settingsLabel = stringResource(Res.string.settings_title)
            val insightsLabel = stringResource(Res.string.group_action_insights)
            // Two lines of the title must fit, also with a large phone font size.
            val titleStyle = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp, lineHeight = 22.sp)
            val titleHeight = with(LocalDensity.current) { titleStyle.lineHeight.toDp() } * 2 + 16.dp
            TopAppBar(
                expandedHeight = maxOf(TopAppBarDefaults.TopAppBarExpandedHeight, titleHeight),
                navigationIcon = { BackButton(onBack, Modifier.testTag(TestTags.BACK)) },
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
                        ) { PageIcon(PageIcons.Insights) }
                        if (!count.isCompleted) {
                            IconButton(
                                onClick = { onIntent(CounterIntent.OpenDialog(CounterDialog.ConfirmReset)) },
                                modifier = Modifier.semantics { contentDescription = resetLabel },
                            ) { Icon(PranaIcons.Reset, contentDescription = null) }
                        }
                        IconButton(
                            onClick = { onIntent(CounterIntent.OpenDialog(CounterDialog.Settings)) },
                            modifier = Modifier
                                .testTag(TestTags.SETTINGS)
                                .semantics { contentDescription = settingsLabel },
                        ) { Icon(PranaIcons.Settings, contentDescription = null) }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (count != null) {
            Column(Modifier.fillMaxSize().padding(padding)) {
                GroupLines(state.memberGroups)
                if (count.isCompleted) CompletedBanner()
                Box(Modifier.weight(1f)) { CounterBody(count, state, onIntent) }
                if (state.canCountEyesClosed) {
                    TextButton(
                        onClick = { onIntent(CounterIntent.OpenEyesClosed) },
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(bottom = 8.dp)
                            .testTag(TestTags.EYES_CLOSED_OPEN),
                    ) { Text(stringResource(Res.string.eyes_closed_open)) }
                }
            }
        }
    }

    if (count != null) CounterDialogs(count, state, onIntent, onGroupsIntent)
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

@Composable
private fun CounterDialogs(
    count: Count,
    state: CounterState,
    onIntent: (CounterIntent) -> Unit,
    onGroupsIntent: (CountGroupsIntent) -> Unit,
) {
    val dismiss = { onIntent(CounterIntent.DismissDialog) }
    val saveGroups = { change: CountGroupsIntent ->
        dismiss()
        onGroupsIntent(change)
    }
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
            onSave = { onIntent(CounterIntent.SaveSettings(it)) },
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
            onSave = { saveGroups(CountGroupsIntent.SaveGroups(it)) },
            onNewGroup = { onIntent(CounterIntent.OpenDialog(CounterDialog.NewGroup)) },
            onDismiss = dismiss,
        )
        CounterDialog.NewGroup -> GroupDialog(
            group = null,
            memberIds = setOf(count.id),
            allCounts = listOf(count),
            existingNames = state.groups.map { it.group.name },
            onSave = { saveGroups(CountGroupsIntent.CreateGroup(it)) },
            onDismiss = dismiss,
        )
    }
}
