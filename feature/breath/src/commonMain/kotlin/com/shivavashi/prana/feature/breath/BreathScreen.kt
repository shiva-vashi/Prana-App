@file:OptIn(ExperimentalMaterial3Api::class)
@file:Suppress("TooManyFunctions") // small composables for one screen

package com.shivavashi.prana.feature.breath

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.device.KeepScreenOn
import com.shivavashi.prana.designsystem.device.rememberHaptics
import com.shivavashi.prana.designsystem.device.rememberReduceMotion
import com.shivavashi.prana.feature.breath.generated.resources.Res
import com.shivavashi.prana.feature.breath.generated.resources.action_back
import com.shivavashi.prana.feature.breath.generated.resources.breath_box
import com.shivavashi.prana.feature.breath.generated.resources.breath_box_seconds_error
import com.shivavashi.prana.feature.breath.generated.resources.breath_box_seconds_label
import com.shivavashi.prana.feature.breath.generated.resources.breath_box_sub
import com.shivavashi.prana.feature.breath.generated.resources.breath_chant
import com.shivavashi.prana.feature.breath.generated.resources.breath_dizzy
import com.shivavashi.prana.feature.breath.generated.resources.breath_done
import com.shivavashi.prana.feature.breath.generated.resources.breath_even
import com.shivavashi.prana.feature.breath.generated.resources.breath_even_sub
import com.shivavashi.prana.feature.breath.generated.resources.breath_exhale
import com.shivavashi.prana.feature.breath.generated.resources.breath_finished
import com.shivavashi.prana.feature.breath.generated.resources.breath_finished_sub
import com.shivavashi.prana.feature.breath.generated.resources.breath_hold
import com.shivavashi.prana.feature.breath.generated.resources.breath_inhale
import com.shivavashi.prana.feature.breath.generated.resources.breath_length_header
import com.shivavashi.prana.feature.breath.generated.resources.breath_minutes
import com.shivavashi.prana.feature.breath.generated.resources.breath_minutes_error
import com.shivavashi.prana.feature.breath.generated.resources.breath_minutes_label
import com.shivavashi.prana.feature.breath.generated.resources.breath_om
import com.shivavashi.prana.feature.breath.generated.resources.breath_om_sub
import com.shivavashi.prana.feature.breath.generated.resources.breath_pattern_header
import com.shivavashi.prana.feature.breath.generated.resources.breath_pause
import com.shivavashi.prana.feature.breath.generated.resources.breath_paused
import com.shivavashi.prana.feature.breath.generated.resources.breath_resume
import com.shivavashi.prana.feature.breath.generated.resources.breath_start
import com.shivavashi.prana.feature.breath.generated.resources.breath_stop
import com.shivavashi.prana.feature.breath.generated.resources.breath_time_left
import com.shivavashi.prana.feature.breath.generated.resources.breath_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.ceil
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** Stable tags for UI tests. */
object BreathTags {
    const val START = "breath_start"
    const val PAUSE = "breath_pause"
    const val STOP = "breath_stop"
    const val PHASE = "breath_phase"
    const val SECONDS = "breath_seconds"
    const val TIME_LEFT = "breath_time_left"
    const val FINISHED = "breath_finished"
    const val PATTERN_PREFIX = "breath_pattern_"
    const val BOX_SECONDS = "breath_box_seconds"
    const val MINUTES = "breath_minutes"
    const val MINUTES_PREFIX = "breath_minutes_"
}

private val BreathPattern.label: StringResource
    get() = when (this) {
        BreathPattern.EVEN -> Res.string.breath_even
        BreathPattern.BOX -> Res.string.breath_box
        BreathPattern.OM -> Res.string.breath_om
    }

private val BreathPattern.explanation: StringResource
    get() = when (this) {
        BreathPattern.EVEN -> Res.string.breath_even_sub
        BreathPattern.BOX -> Res.string.breath_box_sub
        BreathPattern.OM -> Res.string.breath_om_sub
    }

private val BreathPhase.label: StringResource
    get() = when (this) {
        BreathPhase.INHALE -> Res.string.breath_inhale
        BreathPhase.HOLD -> Res.string.breath_hold
        BreathPhase.EXHALE -> Res.string.breath_exhale
        BreathPhase.CHANT -> Res.string.breath_chant
    }

/** The breath and Om timer: choose, breathe with the circle, and a quiet end. */
@Composable
fun BreathScreen(state: BreathState, onIntent: (BreathIntent) -> Unit, onBack: () -> Unit) {
    KeepScreenOn(state.status == BreathStatus.RUNNING)
    Cues(state)
    val backLabel = stringResource(Res.string.action_back)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.breath_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.semantics { contentDescription = backLabel }) {
                        Text("←", style = MaterialTheme.typography.titleLarge)
                    }
                },
            )
        },
    ) { padding ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                // The keyboard covers the navigation bar, so its height isn't added twice.
                .consumeWindowInsets(padding)
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            when (state.status) {
                BreathStatus.SETUP -> Setup(state, onIntent)
                BreathStatus.RUNNING, BreathStatus.PAUSED -> Session(state, onIntent)
                BreathStatus.FINISHED -> Finished(onDone = { onIntent(BreathIntent.Stop) })
            }
        }
    }
}

/** A short pulse at each phase and a long one at the end, when the app's haptics are on. */
@Composable
private fun Cues(state: BreathState) {
    val haptics = rememberHaptics()
    var previous by remember { mutableIntStateOf(state.cues) }
    LaunchedEffect(state.cues) {
        if (state.haptics && state.cues > previous) {
            if (state.status == BreathStatus.FINISHED) haptics.longPulse() else haptics.shortPulse()
        }
        previous = state.cues
    }
}

@Composable
private fun ColumnScope.Setup(state: BreathState, onIntent: (BreathIntent) -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
    ) {
        Header(Res.string.breath_pattern_header)
        Column(Modifier.selectableGroup()) {
            BreathPattern.entries.forEach { pattern ->
                PatternRow(pattern, state.boxSeconds, selected = pattern == state.pattern) {
                    onIntent(BreathIntent.ChoosePattern(pattern))
                }
            }
        }
        if (state.pattern == BreathPattern.BOX) {
            NumberField(
                value = state.typedBoxSeconds,
                label = stringResource(Res.string.breath_box_seconds_label),
                error = stringResource(
                    Res.string.breath_box_seconds_error,
                    BOX_SECONDS.first.toString(),
                    BOX_SECONDS.last.toString(),
                ).takeIf { state.boxSeconds == null },
                tag = BreathTags.BOX_SECONDS,
            ) { onIntent(BreathIntent.ChangeBoxSeconds(it)) }
        }
        Header(Res.string.breath_length_header)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SESSION_MINUTES.forEachIndexed { index, minutes ->
                SegmentedButton(
                    selected = minutes == state.minutes,
                    onClick = { onIntent(BreathIntent.ChangeMinutes(minutes.toString())) },
                    shape = SegmentedButtonDefaults.itemShape(index, SESSION_MINUTES.size),
                    modifier = Modifier.testTag(BreathTags.MINUTES_PREFIX + minutes),
                ) { Text(stringResource(Res.string.breath_minutes, minutes.toString())) }
            }
        }
        NumberField(
            value = state.typedMinutes,
            label = stringResource(Res.string.breath_minutes_label),
            error = stringResource(Res.string.breath_minutes_error, MAX_SESSION_MINUTES.toString())
                .takeIf { state.minutes == null },
            tag = BreathTags.MINUTES,
        ) { onIntent(BreathIntent.ChangeMinutes(it)) }
        Spacer(Modifier.height(8.dp))
        DizzyNote()
    }
    Button(
        onClick = { onIntent(BreathIntent.Start) },
        enabled = state.canStart,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).testTag(BreathTags.START),
    ) { Text(stringResource(Res.string.breath_start)) }
}

/** Shows [error] below the field when there is one. */
@Composable
private fun NumberField(value: String, label: String, error: String?, tag: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth().testTag(tag),
    )
}

@Composable
private fun Header(text: StringResource) {
    Text(
        stringResource(text),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp).semantics { heading() },
    )
}

@Composable
private fun PatternRow(pattern: BreathPattern, boxSeconds: Int?, selected: Boolean, onSelect: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .padding(vertical = 10.dp)
            .testTag(BreathTags.PATTERN_PREFIX + pattern.name),
    ) {
        RadioButton(selected = selected, onClick = null)
        Column {
            Text(stringResource(pattern.label), style = MaterialTheme.typography.bodyLarge)
            Text(
                // Only the box breath's text has a place for the number.
                stringResource(pattern.explanation, (boxSeconds ?: DEFAULT_BOX_SECONDS).toString()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DizzyNote() {
    Text(
        stringResource(Res.string.breath_dizzy),
        style = MaterialTheme.typography.bodySmall,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ColumnScope.Session(state: BreathState, onIntent: (BreathIntent) -> Unit) {
    val isPaused = state.status == BreathStatus.PAUSED
    Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) {
        BreathCircle(state.moment.fullness, Modifier.fillMaxSize())
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                stringResource(if (isPaused) Res.string.breath_paused else state.moment.phase.label),
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
                // Screen readers hear each phase, but not every second.
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag(BreathTags.PHASE),
            )
            Text(
                state.moment.secondsLeft.toString(),
                style = MaterialTheme.typography.displayMedium,
                modifier = Modifier.testTag(BreathTags.SECONDS),
            )
        }
    }
    Text(
        stringResource(Res.string.breath_time_left, formatClock(state.remaining)),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 8.dp).testTag(BreathTags.TIME_LEFT),
    )
    DizzyNote()
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    ) {
        OutlinedButton(
            onClick = { onIntent(BreathIntent.Stop) },
            modifier = Modifier.weight(1f).testTag(BreathTags.STOP),
        ) { Text(stringResource(Res.string.breath_stop)) }
        Button(
            onClick = { onIntent(if (isPaused) BreathIntent.Start else BreathIntent.Pause) },
            modifier = Modifier.weight(1f).testTag(BreathTags.PAUSE),
        ) { Text(stringResource(if (isPaused) Res.string.breath_resume else Res.string.breath_pause)) }
    }
}

/** Grows with the in-breath and shrinks with the out-breath; stays still when the phone asks for less motion. */
@Composable
private fun BreathCircle(fullness: Float, modifier: Modifier) {
    val reduceMotion = rememberReduceMotion()
    val size by animateFloatAsState(
        targetValue = if (reduceMotion) 1f else SMALLEST + (1f - SMALLEST) * fullness,
        animationSpec = tween(TICK_MS.toInt(), easing = LinearEasing),
        label = "breath",
    )
    val color = MaterialTheme.colorScheme.primary
    Canvas(modifier) {
        val full = this.size.minDimension / 2 * CIRCLE_SHARE
        drawCircle(color.copy(alpha = 0.3f), radius = full * size)
        drawCircle(color.copy(alpha = 0.5f), radius = full, style = Stroke(1.dp.toPx()))
    }
}

@Composable
private fun ColumnScope.Finished(onDone: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        modifier = Modifier.weight(1f).fillMaxWidth().testTag(BreathTags.FINISHED),
    ) {
        Text(
            stringResource(Res.string.breath_finished),
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        Text(
            stringResource(Res.string.breath_finished_sub),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Button(
        onClick = onDone,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).testTag(BreathTags.STOP),
    ) { Text(stringResource(Res.string.breath_done)) }
}

/** "4:05", rounded up so it reaches 0:00 only at the end. */
internal fun formatClock(time: Duration): String {
    val total = ceil(time / 1.seconds).toInt()
    return "${total / 60}:${(total % 60).toString().padStart(2, '0')}"
}

private const val SMALLEST = 0.4f
private const val CIRCLE_SHARE = 0.95f
