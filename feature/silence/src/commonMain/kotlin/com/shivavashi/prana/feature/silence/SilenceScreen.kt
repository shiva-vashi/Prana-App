@file:OptIn(ExperimentalMaterial3Api::class)
@file:Suppress("TooManyFunctions") // small composables for one screen

package com.shivavashi.prana.feature.silence

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.shivavashi.prana.feature.silence.generated.resources.Res
import com.shivavashi.prana.feature.silence.generated.resources.action_back
import com.shivavashi.prana.feature.silence.generated.resources.action_cancel
import com.shivavashi.prana.feature.silence.generated.resources.action_save
import com.shivavashi.prana.feature.silence.generated.resources.silence_allow
import com.shivavashi.prana.feature.silence.generated.resources.silence_close
import com.shivavashi.prana.feature.silence.generated.resources.silence_count_thought
import com.shivavashi.prana.feature.silence.generated.resources.silence_discard
import com.shivavashi.prana.feature.silence.generated.resources.silence_discard_body
import com.shivavashi.prana.feature.silence.generated.resources.silence_discard_confirm
import com.shivavashi.prana.feature.silence.generated.resources.silence_discard_title
import com.shivavashi.prana.feature.silence.generated.resources.silence_end_early
import com.shivavashi.prana.feature.silence.generated.resources.silence_error
import com.shivavashi.prana.feature.silence.generated.resources.silence_form_sat
import com.shivavashi.prana.feature.silence.generated.resources.silence_form_title
import com.shivavashi.prana.feature.silence.generated.resources.silence_insights
import com.shivavashi.prana.feature.silence.generated.resources.silence_intro
import com.shivavashi.prana.feature.silence.generated.resources.silence_length_header
import com.shivavashi.prana.feature.silence.generated.resources.silence_minutes
import com.shivavashi.prana.feature.silence.generated.resources.silence_minutes_error
import com.shivavashi.prana.feature.silence.generated.resources.silence_minutes_label
import com.shivavashi.prana.feature.silence.generated.resources.silence_note_exact
import com.shivavashi.prana.feature.silence.generated.resources.silence_note_notifications
import com.shivavashi.prana.feature.silence.generated.resources.silence_note_silent
import com.shivavashi.prana.feature.silence.generated.resources.silence_over
import com.shivavashi.prana.feature.silence.generated.resources.silence_running_hint
import com.shivavashi.prana.feature.silence.generated.resources.silence_start
import com.shivavashi.prana.feature.silence.generated.resources.silence_taps
import com.shivavashi.prana.feature.silence.generated.resources.silence_time_left
import com.shivavashi.prana.feature.silence.generated.resources.silence_title
import com.shivavashi.prana.model.MAX_SILENCE_MINUTES
import com.shivavashi.prana.model.SILENCE_MINUTES
import org.jetbrains.compose.resources.stringResource
import kotlin.math.ceil
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** Stable tags for UI tests. */
object SilenceTags {
    const val START = "silence_start"
    const val MINUTES = "silence_minutes"
    const val MINUTES_PREFIX = "silence_minutes_"
    const val INSIGHTS = "silence_insights"
    const val NOTIFICATIONS_NOTE = "silence_note_notifications"
    const val EXACT_NOTE = "silence_note_exact"
    const val TIME_LEFT = "silence_time_left"
    const val TAP_AREA = "silence_tap_area"
    const val TAPS = "silence_taps"
    const val BEADS = "silence_beads"
    const val END = "silence_end"
    const val CLOSE = "silence_close"
    const val THOUGHTS = "silence_thoughts"
    const val ATTEMPTS = "silence_attempts"

    /** Added to [THOUGHTS] and [ATTEMPTS] for their buttons. */
    const val LESS = "_less"
    const val MORE = "_more"
    const val NOTE = "silence_note"
    const val SAVE = "silence_save"
    const val DISCARD = "silence_discard"
    const val CONFIRM = "silence_confirm"
    const val INSIGHTS_LIST = "silence_insights_list"
    const val METRIC_PREFIX = "silence_metric_"
    const val RANGE_PREFIX = "silence_range_"
    const val CHART = "silence_chart"
    const val CHART_VALUE = "silence_chart_value"
    const val ROW_PREFIX = "silence_row_"
    const val DELETE = "silence_delete"
}

/** What leaves the silence page. */
class SilenceActions(
    /** Starts, after asking for the notification permission if it is missing. */
    val onStart: () -> Unit,
    val onOpenNotificationSettings: () -> Unit,
    val onInsights: () -> Unit,
    val onBack: () -> Unit,
)

/** A timed silence: choose its length, sit until the bell, then say how it went. */
@Composable
fun SilenceScreen(state: SilenceState, onIntent: (SilenceIntent) -> Unit, actions: SilenceActions) {
    val isSitting = state.status == SilenceStatus.RUNNING || state.status == SilenceStatus.RINGING
    KeepScreenOn(isSitting)
    val snackbar = remember { SnackbarHostState() }
    val error = stringResource(Res.string.silence_error)
    LaunchedEffect(state.hasError) {
        if (state.hasError) {
            snackbar.showSnackbar(error)
            onIntent(SilenceIntent.DismissError)
        }
    }
    if (isSitting) {
        Sitting(state, onIntent, snackbar)
        return
    }
    Scaffold(topBar = { TopBar(actions) }, snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                // The keyboard covers the navigation bar, so its height isn't added twice.
                .consumeWindowInsets(padding)
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            when (state.status) {
                SilenceStatus.SETUP -> Setup(state, onIntent, actions)
                SilenceStatus.FORM -> Form(state, onIntent)
                else -> Unit
            }
        }
    }
}

@Composable
private fun TopBar(actions: SilenceActions) {
    val backLabel = stringResource(Res.string.action_back)
    val insightsLabel = stringResource(Res.string.silence_insights)
    TopAppBar(
        title = { Text(stringResource(Res.string.silence_title)) },
        navigationIcon = {
            IconButton(onClick = actions.onBack, modifier = Modifier.semantics { contentDescription = backLabel }) {
                Text("←", style = MaterialTheme.typography.titleLarge)
            }
        },
        actions = {
            IconButton(
                onClick = actions.onInsights,
                modifier = Modifier.semantics { contentDescription = insightsLabel }.testTag(SilenceTags.INSIGHTS),
            ) { Text("📊", style = MaterialTheme.typography.titleLarge) }
        },
    )
}

@Composable
private fun ColumnScope.Setup(state: SilenceState, onIntent: (SilenceIntent) -> Unit, actions: SilenceActions) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
    ) {
        Text(stringResource(Res.string.silence_intro), style = MaterialTheme.typography.bodyLarge)
        Text(
            stringResource(Res.string.silence_length_header),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp).semantics { heading() },
        )
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SILENCE_MINUTES.forEachIndexed { index, minutes ->
                SegmentedButton(
                    selected = minutes * SECONDS_PER_MINUTE == state.seconds,
                    onClick = { onIntent(SilenceIntent.ChangeMinutes(minutes.toString())) },
                    shape = SegmentedButtonDefaults.itemShape(index, SILENCE_MINUTES.size),
                    modifier = Modifier.testTag(SilenceTags.MINUTES_PREFIX + minutes),
                ) { Text(stringResource(Res.string.silence_minutes, minutes.toString())) }
            }
        }
        val rangeError = stringResource(Res.string.silence_minutes_error, MAX_SILENCE_MINUTES.toString())
        OutlinedTextField(
            value = state.typedMinutes,
            onValueChange = { onIntent(SilenceIntent.ChangeMinutes(it)) },
            label = { Text(stringResource(Res.string.silence_minutes_label)) },
            isError = state.seconds == null,
            supportingText = if (state.seconds == null) ({ Text(rangeError) }) else null,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth().testTag(SilenceTags.MINUTES),
        )
        Hint(stringResource(Res.string.silence_note_silent))
        when {
            !state.isAllowed -> PermissionNote(
                stringResource(Res.string.silence_note_notifications),
                SilenceTags.NOTIFICATIONS_NOTE,
                actions.onOpenNotificationSettings,
            )
            !state.isExact -> PermissionNote(
                stringResource(Res.string.silence_note_exact),
                SilenceTags.EXACT_NOTE,
            ) { onIntent(SilenceIntent.OpenExactSettings) }
        }
    }
    Button(
        onClick = actions.onStart,
        enabled = state.seconds != null,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).testTag(SilenceTags.START),
    ) { Text(stringResource(Res.string.silence_start)) }
}

@Composable
private fun PermissionNote(text: String, tag: String, onOpen: () -> Unit) {
    Column(Modifier.testTag(tag)) {
        Hint(text)
        TextButton(onClick = onOpen) { Text(stringResource(Res.string.silence_allow)) }
    }
}

@Composable
internal fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** The countdown and its bell: near-black in every theme, so it doesn't light up a dark room. */
@Composable
private fun Sitting(state: SilenceState, onIntent: (SilenceIntent) -> Unit, snackbar: SnackbarHostState) {
    Box(Modifier.fillMaxSize().background(DarkRoom)) {
        // Behind the rest, so that End early keeps its own taps.
        if (state.status == SilenceStatus.RUNNING) ThoughtTaps(state, onIntent)
        SittingContent(state, onIntent, snackbar)
    }
}

/** The whole screen counts a thought when tapped, with a short pulse for closed eyes if Haptics is on. */
@Composable
private fun ThoughtTaps(state: SilenceState, onIntent: (SilenceIntent) -> Unit) {
    val taps = state.session?.taps?.size ?: 0
    val haptics = rememberHaptics()
    var previous by remember { mutableIntStateOf(taps) }
    LaunchedEffect(taps) {
        if (state.haptics && taps > previous) haptics.shortPulse()
        previous = taps
    }
    val label = stringResource(Res.string.silence_count_thought)
    Box(
        Modifier
            .fillMaxSize()
            // No ripple: it would light up the dark room.
            .clickable(interactionSource = null, indication = null, role = Role.Button) {
                onIntent(SilenceIntent.CountThought)
            }
            .semantics { contentDescription = label }
            .testTag(SilenceTags.TAP_AREA),
    )
}

@Composable
private fun SittingContent(state: SilenceState, onIntent: (SilenceIntent) -> Unit, snackbar: SnackbarHostState) {
    val isRinging = state.status == SilenceStatus.RINGING
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
    ) {
        Spacer(Modifier.weight(1f))
        if (isRinging) {
            Text(
                stringResource(Res.string.silence_over),
                style = MaterialTheme.typography.headlineMedium,
                color = BrightText,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
            )
        } else {
            Text(stringResource(Res.string.silence_time_left), color = DimText)
            Text(
                formatTime(state.remaining),
                style = MaterialTheme.typography.displayLarge,
                color = DimText,
                modifier = Modifier.testTag(SilenceTags.TIME_LEFT),
            )
            val taps = state.session?.taps?.size ?: 0
            if (taps > 0) {
                Text(
                    stringResource(Res.string.silence_taps, taps.toString()),
                    color = DimText,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag(SilenceTags.TAPS),
                )
            }
        }
        Spacer(Modifier.weight(1f))
        SnackbarHost(snackbar)
        if (isRinging) {
            Button(
                onClick = { onIntent(SilenceIntent.End) },
                modifier = Modifier.fillMaxWidth().testTag(SilenceTags.CLOSE),
            ) { Text(stringResource(Res.string.silence_close)) }
        } else {
            Text(
                stringResource(Res.string.silence_running_hint),
                style = MaterialTheme.typography.bodySmall,
                color = DimText,
                textAlign = TextAlign.Center,
            )
            TextButton(
                onClick = { onIntent(SilenceIntent.End) },
                modifier = Modifier.testTag(SilenceTags.END),
            ) { Text(stringResource(Res.string.silence_end_early), color = DimText) }
        }
    }
}

@Composable
private fun ColumnScope.Form(state: SilenceState, onIntent: (SilenceIntent) -> Unit) {
    var isDiscarding by rememberSaveable { mutableStateOf(false) }
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
    ) {
        Text(
            stringResource(Res.string.silence_form_title),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() },
        )
        Hint(stringResource(Res.string.silence_form_sat, formatTime((state.session?.actualSeconds ?: 0).seconds)))
        state.session?.let { ThoughtBeads(it) }
        SilenceFormFields(state.form, onChange = { onIntent(SilenceIntent.ChangeForm(it)) })
    }
    Button(
        onClick = { onIntent(SilenceIntent.Save) },
        enabled = state.form.isValid,
        modifier = Modifier.fillMaxWidth().testTag(SilenceTags.SAVE),
    ) { Text(stringResource(Res.string.action_save)) }
    TextButton(
        onClick = { isDiscarding = true },
        modifier = Modifier.fillMaxWidth().testTag(SilenceTags.DISCARD),
    ) { Text(stringResource(Res.string.silence_discard)) }
    if (isDiscarding) {
        ConfirmDialog(
            title = stringResource(Res.string.silence_discard_title),
            body = stringResource(Res.string.silence_discard_body),
            confirm = stringResource(Res.string.silence_discard_confirm),
            onConfirm = {
                isDiscarding = false
                onIntent(SilenceIntent.Discard)
            },
            onDismiss = { isDiscarding = false },
        )
    }
}

@Composable
internal fun ConfirmDialog(
    title: String,
    body: String,
    confirm: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(body) },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag(SilenceTags.CONFIRM)) { Text(confirm) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}

/** "4:05", rounded up so it reaches 0:00 only at the end. */
internal fun formatTime(time: Duration): String {
    val total = ceil(time / 1.seconds).toInt()
    return "${total / 60}:${(total % 60).toString().padStart(2, '0')}"
}

private val DarkRoom = Color(0xFF050505)
private val DimText = Color(0xFF8A8A8A)
private val BrightText = Color(0xFFE6E6E6)
