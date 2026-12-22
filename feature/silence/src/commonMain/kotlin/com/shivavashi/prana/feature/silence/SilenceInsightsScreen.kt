@file:OptIn(ExperimentalMaterial3Api::class)

package com.shivavashi.prana.feature.silence

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.formatCount
import com.shivavashi.prana.designsystem.formatDay
import com.shivavashi.prana.domain.usecase.SilenceMetric
import com.shivavashi.prana.domain.usecase.SilenceRange
import com.shivavashi.prana.domain.usecase.SilenceStats
import com.shivavashi.prana.feature.silence.generated.resources.Res
import com.shivavashi.prana.feature.silence.generated.resources.action_back
import com.shivavashi.prana.feature.silence.generated.resources.action_delete
import com.shivavashi.prana.feature.silence.generated.resources.action_save
import com.shivavashi.prana.feature.silence.generated.resources.silence_days
import com.shivavashi.prana.feature.silence.generated.resources.silence_delete_body
import com.shivavashi.prana.feature.silence.generated.resources.silence_delete_title
import com.shivavashi.prana.feature.silence.generated.resources.silence_edit_title
import com.shivavashi.prana.feature.silence.generated.resources.silence_empty
import com.shivavashi.prana.feature.silence.generated.resources.silence_error
import com.shivavashi.prana.feature.silence.generated.resources.silence_history
import com.shivavashi.prana.feature.silence.generated.resources.silence_insights
import com.shivavashi.prana.feature.silence.generated.resources.silence_metric_attempts
import com.shivavashi.prana.feature.silence.generated.resources.silence_metric_minutes
import com.shivavashi.prana.feature.silence.generated.resources.silence_metric_thoughts
import com.shivavashi.prana.feature.silence.generated.resources.silence_range
import com.shivavashi.prana.feature.silence.generated.resources.silence_row_counts
import com.shivavashi.prana.feature.silence.generated.resources.silence_row_time
import com.shivavashi.prana.feature.silence.generated.resources.silence_stat_earlier
import com.shivavashi.prana.feature.silence.generated.resources.silence_stat_longest
import com.shivavashi.prana.feature.silence.generated.resources.silence_stat_quiet
import com.shivavashi.prana.feature.silence.generated.resources.silence_stat_recent
import com.shivavashi.prana.feature.silence.generated.resources.silence_stat_sessions
import com.shivavashi.prana.feature.silence.generated.resources.silence_stat_streak
import com.shivavashi.prana.model.SilenceSession
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.seconds

private val SilenceMetric.label: StringResource
    get() = when (this) {
        SilenceMetric.THOUGHTS -> Res.string.silence_metric_thoughts
        SilenceMetric.ATTEMPTS -> Res.string.silence_metric_attempts
        SilenceMetric.MINUTES -> Res.string.silence_metric_minutes
    }

/** The graph over up to 360 days, what it adds up to, and every saved sitting. */
@Composable
fun SilenceInsightsScreen(state: SilenceInsightsState, onIntent: (SilenceInsightsIntent) -> Unit, onBack: () -> Unit) {
    var editing by remember { mutableStateOf<SilenceSession?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val error = stringResource(Res.string.silence_error)
    LaunchedEffect(state.hasError) {
        if (state.hasError) {
            snackbar.showSnackbar(error)
            onIntent(SilenceInsightsIntent.DismissError)
        }
    }
    val backLabel = stringResource(Res.string.action_back)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.silence_insights)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.semantics { contentDescription = backLabel }) {
                        Text("←", style = MaterialTheme.typography.titleLarge)
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (state.isLoading) return@Scaffold
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().padding(padding).testTag(SilenceTags.INSIGHTS_LIST),
        ) {
            if (state.sessions.isEmpty()) {
                item { Hint(stringResource(Res.string.silence_empty)) }
                return@LazyColumn
            }
            item {
                Choices(SilenceRange.entries, state.range, SilenceTags.RANGE_PREFIX, {
                    stringResource(Res.string.silence_range, it.days.toString())
                }) { onIntent(SilenceInsightsIntent.ChooseRange(it)) }
            }
            item {
                Choices(SilenceMetric.entries, state.metric, SilenceTags.METRIC_PREFIX, {
                    stringResource(it.label)
                }) { onIntent(SilenceInsightsIntent.ChooseMetric(it)) }
            }
            item { SilenceChart(state.points, state.metric) }
            item { Stats(state.stats) }
            item {
                Text(
                    stringResource(Res.string.silence_history),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp).semantics { heading() },
                )
            }
            items(state.sessions, key = { it.id }) { session -> SessionRow(session) { editing = session } }
        }
    }
    editing?.let { session ->
        EditDialog(session, onIntent, onClose = { editing = null })
    }
}

@Composable
private fun <T : Enum<T>> Choices(
    all: List<T>,
    chosen: T,
    tagPrefix: String,
    label: @Composable (T) -> String,
    onChoose: (T) -> Unit,
) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        all.forEachIndexed { index, choice ->
            SegmentedButton(
                selected = choice == chosen,
                onClick = { onChoose(choice) },
                shape = SegmentedButtonDefaults.itemShape(index, all.size),
                // The check mark would leave too little room for the longer labels.
                icon = {},
                modifier = Modifier.testTag(tagPrefix + choice.name),
            ) { Text(label(choice), maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}

@Composable
private fun Stats(stats: SilenceStats) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Stat(Res.string.silence_stat_sessions, formatCount(stats.sessions))
            Stat(Res.string.silence_stat_streak, days(stats.currentStreak))
            Stat(Res.string.silence_stat_longest, days(stats.longestStreak))
            Stat(Res.string.silence_stat_quiet, formatCount(stats.withoutThoughts))
            Stat(Res.string.silence_stat_recent, stats.recentThoughts?.let(::formatValue) ?: "–")
            Stat(Res.string.silence_stat_earlier, stats.earlierThoughts?.let(::formatValue) ?: "–")
        }
    }
}

@Composable
private fun days(value: Int): String = pluralStringResource(Res.plurals.silence_days, value, formatCount(value))

@Composable
private fun Stat(label: StringResource, value: String) {
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Text(stringResource(label), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
private fun SessionRow(session: SilenceSession, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth().testTag(SilenceTags.ROW_PREFIX + session.id)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth()) {
                Text(
                    formatDay(session.day),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    stringResource(
                        Res.string.silence_row_time,
                        formatTime((session.actualSeconds ?: 0).seconds),
                        formatTime(session.plannedSeconds.seconds),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Text(
                stringResource(
                    Res.string.silence_row_counts,
                    formatCount(session.thoughts ?: 0),
                    formatCount(session.attempts ?: 0),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (session.note.isNotEmpty()) Hint(session.note)
        }
    }
}

@Composable
private fun EditDialog(session: SilenceSession, onIntent: (SilenceInsightsIntent) -> Unit, onClose: () -> Unit) {
    var form by remember(session.id) { mutableStateOf(session.toForm()) }
    var isDeleting by remember(session.id) { mutableStateOf(false) }
    if (isDeleting) {
        ConfirmDialog(
            title = stringResource(Res.string.silence_delete_title),
            body = stringResource(Res.string.silence_delete_body),
            confirm = stringResource(Res.string.action_delete),
            onConfirm = {
                onIntent(SilenceInsightsIntent.Delete(session.id))
                onClose()
            },
            onDismiss = { isDeleting = false },
        )
        return
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(Res.string.silence_edit_title)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                ThoughtBeads(session)
                SilenceFormFields(form, { form = it })
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onIntent(SilenceInsightsIntent.Edit(session.id, form))
                    onClose()
                },
                enabled = form.isValid,
                modifier = Modifier.testTag(SilenceTags.SAVE),
            ) { Text(stringResource(Res.string.action_save)) }
        },
        dismissButton = {
            TextButton(onClick = { isDeleting = true }, modifier = Modifier.testTag(SilenceTags.DELETE)) {
                Text(stringResource(Res.string.action_delete))
            }
        },
    )
}
