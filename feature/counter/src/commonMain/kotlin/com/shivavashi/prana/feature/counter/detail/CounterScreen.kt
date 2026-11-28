@file:OptIn(ExperimentalMaterial3Api::class)
@file:Suppress("TooManyFunctions") // small composables for one screen

package com.shivavashi.prana.feature.counter.detail

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.feature.counter.message
import com.shivavashi.prana.feature.counter.ui.ConfirmResetDialog
import com.shivavashi.prana.feature.counter.ui.CountSettingsDialog
import com.shivavashi.prana.feature.counter.ui.CountGroupsDialog
import com.shivavashi.prana.feature.counter.ui.EditDoneDialog
import com.shivavashi.prana.feature.counter.ui.GroupDialog
import com.shivavashi.prana.feature.counter.ui.japaLine
import com.shivavashi.prana.feature.counter.ui.statusColor
import com.shivavashi.prana.feature.counter.ui.statusLine
import com.shivavashi.prana.feature.counter.ui.TestTags
import com.shivavashi.prana.feature.counter.ui.formatCount
import com.shivavashi.prana.feature.counter.ui.rememberHaptics
import com.shivavashi.prana.feature.counter.ui.rememberTapFeedback
import com.shivavashi.prana.model.CounterViewMode
import com.shivavashi.prana.model.GroupProgress
import com.shivavashi.prana.model.JapaCount

/** One count's counter, laid out per its effective view (Big Plus / Big Minus / Classic). */
@Composable
fun CounterScreen(
    state: CounterState,
    onIntent: (CounterIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.error) {
        val error = state.error ?: return@LaunchedEffect
        snackbar.showSnackbar(error.message)
        onIntent(CounterIntent.DismissError)
    }
    val count = state.count

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag(TestTags.BACK).semantics { contentDescription = "Back" },
                    ) { Text("←", style = MaterialTheme.typography.titleLarge) }
                },
                title = { Text(count?.title.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                actions = {
                    if (count != null) {
                        if (!count.isCompleted) {
                            IconButton(
                                onClick = { onIntent(CounterIntent.OpenDialog(CounterDialog.ConfirmReset)) },
                                modifier = Modifier.semantics { contentDescription = "Reset to 0" },
                            ) { Text("↺", style = MaterialTheme.typography.titleLarge) }
                        }
                        IconButton(
                            onClick = { onIntent(CounterIntent.OpenDialog(CounterDialog.Settings)) },
                            modifier = Modifier
                                .testTag(TestTags.SETTINGS)
                                .semantics { contentDescription = "Settings" },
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
        "✓ Completed · this count is locked",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.tertiary,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).testTag(TestTags.LOCKED),
    )
}

@Composable
private fun CounterBody(count: JapaCount, state: CounterState, onIntent: (CounterIntent) -> Unit) {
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

@Composable
private fun CounterDialogs(count: JapaCount, state: CounterState, onIntent: (CounterIntent) -> Unit) {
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
private fun GoalReachedPulse(count: JapaCount, enabled: Boolean) {
    val haptics = rememberHaptics()
    var previous by remember(count.id) { mutableStateOf<Boolean?>(null) }
    val reached = count.isGoalReached
    LaunchedEffect(reached) {
        if (enabled && previous == false && reached) haptics.goalReached()
        previous = reached
    }
}

/**
 * Big Plus / Big Minus: a dominant pad and a small opposite button.
 * Big Plus: the pad adds one. Big Minus: the pad also records one japa, but the
 * number shown is what's left (goal − done), going negative past the goal.
 */
@Composable
private fun BigButtonLayout(count: JapaCount, state: CounterState, onIntent: (CounterIntent) -> Unit, minus: Boolean) {
    val feedback = rememberTapFeedback(state.sound, state.haptics)
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
        // Compact header: count + goal on the left, the small opposite button on the right.
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            CountHeader(
                count,
                countDown = minus,
                onEdit = { onIntent(CounterIntent.OpenDialog(CounterDialog.EditCount)) },
                compact = true,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(12.dp))
            OutlinedButton(
                onClick = {
                    feedback()
                    onIntent(CounterIntent.Decrement)
                },
                enabled = count.done > 0 && !count.isCompleted,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .size(width = 64.dp, height = 48.dp)
                    .testTag(TestTags.SMALL_BUTTON)
                    .semantics { contentDescription = "Undo one" },
            ) { Text(if (minus) "+" else "−", style = MaterialTheme.typography.titleLarge) }
        }
        Spacer(Modifier.height(8.dp))
        BigPad(
            symbol = if (minus) "−" else "+",
            description = if (minus) "Count one down" else "Add one",
            reached = count.isGoalReached,
            enabled = !count.isCompleted,
            onTap = {
                feedback()
                onIntent(CounterIntent.Increment)
            },
            modifier = Modifier.weight(1f).fillMaxWidth(),
        )
    }
}

@Composable
private fun ClassicLayout(count: JapaCount, state: CounterState, onIntent: (CounterIntent) -> Unit) {
    val feedback = rememberTapFeedback(state.sound, state.haptics)
    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            CountHeader(
                count,
                countDown = false,
                onEdit = { onIntent(CounterIntent.OpenDialog(CounterDialog.EditCount)) },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = {
                    feedback()
                    onIntent(CounterIntent.Decrement)
                },
                enabled = count.done > 0 && !count.isCompleted,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(112.dp)
                    .testTag(TestTags.MINUS)
                    .semantics { contentDescription = "Remove one" },
            ) { Text("−", style = MaterialTheme.typography.displayMedium) }
            Button(
                onClick = {
                    feedback()
                    onIntent(CounterIntent.Increment)
                },
                enabled = !count.isCompleted,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(112.dp)
                    .testTag(TestTags.PLUS)
                    .semantics { contentDescription = "Add one" },
            ) { Text("+", style = MaterialTheme.typography.displayMedium) }
        }
        Spacer(Modifier.height(16.dp))
    }
}

/** The big number (tap to edit) plus its goal line. */
@Composable
private fun CountHeader(
    count: JapaCount,
    countDown: Boolean,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    compact: Boolean = false,
) {
    val shown = if (countDown) count.remaining ?: count.done else count.done
    val goal = count.goal
    val align = if (compact) Alignment.Start else Alignment.CenterHorizontally
    Column(horizontalAlignment = align, modifier = modifier) {
        Text(
            text = formatCount(shown),
            style = if (compact) MaterialTheme.typography.displaySmall else MaterialTheme.typography.displayLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .clickable(enabled = !count.isCompleted, onClick = onEdit)
                .semantics {
                    liveRegion = LiveRegionMode.Polite
                    contentDescription = if (countDown) "$shown left. Tap to edit." else "$shown done. Tap to edit."
                }
                .testTag(TestTags.COUNT),
        )
        Text(
            text = subline(count, countDown),
            style = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium,
            textAlign = if (compact) TextAlign.Start else TextAlign.Center,
            color = if (count.isGoalReached) {
                MaterialTheme.colorScheme.tertiary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        if (goal != null) {
            val progress by animateFloatAsState(count.progress, label = "progress")
            Spacer(Modifier.height(if (compact) 6.dp else 12.dp))
            LinearProgressIndicator(
                progress = { progress },
                color = goalColor(count.isGoalReached),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun subline(count: JapaCount, countDown: Boolean): String {
    val goal = count.goal ?: return "japa done"
    val done = formatCount(count.done)
    return when {
        countDown && count.isGoalReached -> "✓ Goal reached · $done done"
        countDown -> "left of ${formatCount(goal)} · $done done"
        count.isGoalReached -> {
            val over = count.done - goal
            "of ${formatCount(goal)}  ✓" + if (over > 0) " +${formatCount(over)} over" else " Goal reached"
        }
        else -> "of ${formatCount(goal)}"
    }
}

private val NightPadText = Color(0xFF9E9E9E)
private const val NIGHT_LUMINANCE = 0.5f
private const val DISABLED_ALPHA = 0.35f

@Composable
private fun BigPad(
    symbol: String,
    description: String,
    reached: Boolean,
    onTap: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) PRESSED_SCALE else 1f, label = "press")
    // Night mode: a black pad with grey text, so the big button doesn't glare in the dark.
    val night = MaterialTheme.colorScheme.background.luminance() < NIGHT_LUMINANCE
    Surface(
        onClick = onTap,
        enabled = enabled,
        interactionSource = interaction,
        shape = RoundedCornerShape(28.dp),
        color = when {
            night -> Color.Black
            reached -> MaterialTheme.colorScheme.tertiary
            else -> MaterialTheme.colorScheme.primary
        },
        border = if (night) {
            BorderStroke(1.dp, if (reached) MaterialTheme.colorScheme.tertiary else NightPadText.copy(alpha = 0.4f))
        } else {
            null
        },
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else DISABLED_ALPHA
            }
            .semantics { contentDescription = description }
            .testTag(TestTags.BIG_BUTTON),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                symbol,
                style = MaterialTheme.typography.displayLarge.let { it.copy(fontSize = it.fontSize * 2) },
                color = when {
                    night -> NightPadText
                    reached -> MaterialTheme.colorScheme.onTertiary
                    else -> MaterialTheme.colorScheme.onPrimary
                },
            )
        }
    }
}

@Composable
private fun NeedsGoal(onSetGoal: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize().padding(32.dp),
    ) {
        Text(
            "Big Minus counts down from a goal.",
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onSetGoal, modifier = Modifier.testTag(TestTags.SET_GOAL)) { Text("Set a goal") }
    }
}

@Composable
internal fun goalColor(reached: Boolean, completed: Boolean = false) = when {
    completed -> MaterialTheme.colorScheme.onSurfaceVariant // locked counts are plain grey
    reached -> MaterialTheme.colorScheme.tertiary
    else -> MaterialTheme.colorScheme.primary
}

private const val PRESSED_SCALE = 0.97f
