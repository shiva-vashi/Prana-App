package com.shivavashi.prana.feature.counter

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Stateless counter screen (Section 7): a bottom nav bar switches between three
 * full-screen views — a big Add button, a big Remove button, and History. It
 * renders [CounterState] and emits [CounterIntent]s; no business logic here.
 */
@Composable
fun CounterScreen(state: CounterState, onIntent: (CounterIntent) -> Unit, modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier,
        bottomBar = {
            CounterNavBar(
                selected = state.selectedView,
                onSelect = { onIntent(CounterIntent.SelectView(it)) },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (state.selectedView) {
                CounterView.ADD -> BigButtonView(
                    symbol = "+",
                    count = state.todayCount,
                    target = state.dailyTarget,
                    enabled = state.canIncrement,
                    disabledLabel = "Target reached ✓",
                    description = "Increase count",
                    tag = TestTags.INCREMENT,
                    onTap = { onIntent(CounterIntent.Increment) },
                )
                CounterView.REMOVE -> BigButtonView(
                    symbol = "−",
                    count = state.todayCount,
                    target = state.dailyTarget,
                    enabled = state.canDecrement,
                    disabledLabel = "At zero",
                    description = "Decrease count",
                    tag = TestTags.DECREMENT,
                    onTap = { onIntent(CounterIntent.Decrement) },
                )
                CounterView.HISTORY -> HistoryView(state = state, onIntent = onIntent)
            }
        }

        if (state.showResetConfirm) {
            ResetConfirmDialog(onIntent)
        }
        if (state.showSettings) {
            GoalSettingsDialog(state = state, onIntent = onIntent)
        }
        if (state.showEditCount) {
            EditCountDialog(state = state, onIntent = onIntent)
        }
    }
}

@Composable
private fun CounterNavBar(selected: CounterView, onSelect: (CounterView) -> Unit) {
    NavigationBar {
        NavigationBarItem(
            selected = selected == CounterView.ADD,
            onClick = { onSelect(CounterView.ADD) },
            icon = { Text("+", style = MaterialTheme.typography.titleLarge) },
            label = { Text("Add") },
            modifier = Modifier.testTag(TestTags.NAV_ADD),
        )
        NavigationBarItem(
            selected = selected == CounterView.REMOVE,
            onClick = { onSelect(CounterView.REMOVE) },
            icon = { Text("−", style = MaterialTheme.typography.titleLarge) },
            label = { Text("Remove") },
            modifier = Modifier.testTag(TestTags.NAV_REMOVE),
        )
        NavigationBarItem(
            selected = selected == CounterView.HISTORY,
            onClick = { onSelect(CounterView.HISTORY) },
            icon = { Text("☰", style = MaterialTheme.typography.titleLarge) },
            label = { Text("History") },
            modifier = Modifier.testTag(TestTags.NAV_HISTORY),
        )
    }
}

/**
 * A full-screen tappable panel. Tapping anywhere emits [intent], so the whole
 * view is one big target — the dominant +/− style. Dims and stops at the limit.
 */
@Composable
private fun BigButtonView(
    symbol: String,
    count: Int,
    target: Int,
    enabled: Boolean,
    disabledLabel: String,
    description: String,
    tag: String,
    onTap: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(targetValue = if (pressed && enabled) 0.97f else 1f, label = "press")
    Surface(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onTap()
        },
        enabled = enabled,
        interactionSource = interaction,
        shape = RoundedCornerShape(28.dp),
        color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics { contentDescription = description }
            .testTag(tag),
    ) {
        val contentColor = if (enabled) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Text(
                text = symbol,
                style = MaterialTheme.typography.displayLarge,
                color = contentColor.copy(alpha = 0.25f),
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 24.dp),
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AnimatedContent(
                    targetState = count,
                    transitionSpec = { (scaleIn() + fadeIn()) togetherWith (scaleOut() + fadeOut()) },
                    label = "count",
                ) { value ->
                    Text(
                        text = value.toString(),
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.Bold,
                        color = contentColor,
                        modifier = Modifier
                            .semantics {
                                liveRegion = LiveRegionMode.Polite
                                contentDescription = "$value of $target"
                            }
                            .testTag(TestTags.COUNT),
                    )
                }
                Text(
                    text = if (enabled) "of $target" else disabledLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = contentColor,
                )
            }
        }
    }
}

@Composable
private fun HistoryView(state: CounterState, onIntent: (CounterIntent) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(16.dp))
        Text("Japa", style = MaterialTheme.typography.titleMedium)

        TextButton(
            onClick = { onIntent(CounterIntent.OpenSettings) },
            modifier = Modifier.testTag(TestTags.SETTINGS),
        ) {
            Text("Daily target ${state.dailyTarget} · ${state.totalDays} days")
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = state.todayCount.toString(),
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .clickable { onIntent(CounterIntent.EditCount) }
                .semantics {
                    liveRegion = LiveRegionMode.Polite
                    contentDescription = "${state.todayCount} of ${state.dailyTarget}. Tap to edit."
                }
                .testTag(TestTags.COUNT),
        )
        Text(
            text = if (state.isDailyTargetReached) "Target reached ✓" else "of ${state.dailyTarget}",
            style = MaterialTheme.typography.bodyMedium,
            color = if (state.isDailyTargetReached) {
                MaterialTheme.colorScheme.secondary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )

        Spacer(Modifier.height(24.dp))
        DaysProgress(daysCompleted = state.daysCompleted, totalDays = state.totalDays)

        Spacer(Modifier.height(8.dp))
        TextButton(
            onClick = { onIntent(CounterIntent.Reset) },
            modifier = Modifier.testTag(TestTags.RESET),
        ) {
            Text("Reset today")
        }

        state.error?.let { error ->
            val message = when (error) {
                UiError.Storage -> "Couldn't save — please try again."
                UiError.Unknown -> "Something went wrong."
            }
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(8.dp).testTag(TestTags.ERROR),
            )
        }

        Spacer(Modifier.height(8.dp))
        Text("History", style = MaterialTheme.typography.titleSmall, modifier = Modifier.fillMaxWidth())
        Column(modifier = Modifier.fillMaxWidth().testTag(TestTags.HISTORY)) {
            state.history.forEach { session ->
                Text(
                    text = "${session.date}  —  ${session.count}",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun DaysProgress(daysCompleted: Int, totalDays: Int) {
    val fraction = if (totalDays > 0) (daysCompleted.toFloat() / totalDays).coerceIn(0f, 1f) else 0f
    val animated by animateFloatAsState(targetValue = fraction, label = "days")
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "$daysCompleted of $totalDays days complete",
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { animated },
            modifier = Modifier.fillMaxWidth().testTag(TestTags.DAYS_PROGRESS),
        )
    }
}

@Composable
private fun ResetConfirmDialog(onIntent: (CounterIntent) -> Unit) {
    AlertDialog(
        onDismissRequest = { onIntent(CounterIntent.DismissReset) },
        title = { Text("Reset today's count?") },
        text = { Text("This sets today's japa count back to zero.") },
        confirmButton = {
            TextButton(
                onClick = { onIntent(CounterIntent.ConfirmReset) },
                modifier = Modifier.testTag(TestTags.CONFIRM_RESET),
            ) { Text("Reset") }
        },
        dismissButton = {
            TextButton(onClick = { onIntent(CounterIntent.DismissReset) }) { Text("Cancel") }
        },
    )
}

@Composable
private fun GoalSettingsDialog(state: CounterState, onIntent: (CounterIntent) -> Unit) {
    var target by remember { mutableIntStateOf(state.dailyTarget) }
    var days by remember { mutableIntStateOf(state.totalDays) }
    AlertDialog(
        onDismissRequest = { onIntent(CounterIntent.DismissSettings) },
        title = { Text("Set your goal") },
        text = {
            Column {
                Text("Daily target: $target")
                Slider(
                    value = target.toFloat(),
                    onValueChange = { target = it.roundToInt() },
                    valueRange = MIN_TARGET..MAX_TARGET,
                )
                Spacer(Modifier.height(8.dp))
                Text("Number of days: $days")
                Slider(
                    value = days.toFloat(),
                    onValueChange = { days = it.roundToInt() },
                    valueRange = MIN_DAYS..MAX_DAYS,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onIntent(CounterIntent.SaveGoal(target, days)) },
                modifier = Modifier.testTag(TestTags.SAVE_GOAL),
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = { onIntent(CounterIntent.DismissSettings) }) { Text("Cancel") }
        },
    )
}

@Composable
private fun EditCountDialog(state: CounterState, onIntent: (CounterIntent) -> Unit) {
    var text by remember { mutableStateOf(state.todayCount.toString()) }
    val parsed = text.toIntOrNull()
    AlertDialog(
        onDismissRequest = { onIntent(CounterIntent.DismissEditCount) },
        title = { Text("Set count") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { input -> text = input.filter { it.isDigit() }.take(MAX_COUNT_DIGITS) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                label = { Text("Count (0…${state.dailyTarget})") },
                modifier = Modifier.testTag(TestTags.EDIT_COUNT_FIELD),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { parsed?.let { onIntent(CounterIntent.SaveCount(it)) } },
                enabled = parsed != null,
                modifier = Modifier.testTag(TestTags.SAVE_COUNT),
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = { onIntent(CounterIntent.DismissEditCount) }) { Text("Cancel") }
        },
    )
}

private const val MIN_TARGET = 1f
private const val MAX_TARGET = 1080f
private const val MIN_DAYS = 1f
private const val MAX_DAYS = 108f
private const val MAX_COUNT_DIGITS = 5

/** Stable tags for UI tests. */
object TestTags {
    const val COUNT = "counter_count"
    const val INCREMENT = "counter_increment"
    const val DECREMENT = "counter_decrement"
    const val RESET = "counter_reset"
    const val CONFIRM_RESET = "counter_confirm_reset"
    const val SETTINGS = "counter_settings"
    const val SAVE_GOAL = "counter_save_goal"
    const val EDIT_COUNT_FIELD = "counter_edit_count_field"
    const val SAVE_COUNT = "counter_save_count"
    const val DAYS_PROGRESS = "counter_days_progress"
    const val HISTORY = "counter_history"
    const val ERROR = "counter_error"
    const val NAV_ADD = "counter_nav_add"
    const val NAV_REMOVE = "counter_nav_remove"
    const val NAV_HISTORY = "counter_nav_history"
}
