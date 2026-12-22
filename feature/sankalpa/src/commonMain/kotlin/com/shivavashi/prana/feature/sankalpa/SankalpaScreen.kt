@file:OptIn(ExperimentalMaterial3Api::class)
@file:Suppress("TooManyFunctions") // small composables for one screen

package com.shivavashi.prana.feature.sankalpa

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.device.rememberShareText
import com.shivavashi.prana.designsystem.formatDay
import com.shivavashi.prana.feature.sankalpa.generated.resources.Res
import com.shivavashi.prana.feature.sankalpa.generated.resources.action_back
import com.shivavashi.prana.feature.sankalpa.generated.resources.action_cancel
import com.shivavashi.prana.feature.sankalpa.generated.resources.error_storage
import com.shivavashi.prana.feature.sankalpa.generated.resources.sankalpa_empty
import com.shivavashi.prana.feature.sankalpa.generated.resources.sankalpa_new
import com.shivavashi.prana.feature.sankalpa.generated.resources.sankalpa_past
import com.shivavashi.prana.feature.sankalpa.generated.resources.sankalpa_title
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_completed
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_dates
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_day
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_end
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_end_body
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_end_title
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_ended
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_finished
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_kept_missed
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_last_day
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_remove
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_remove_body
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_remove_completed_body
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_remove_title
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_restart_rule
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_restarts
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_share
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_share_text
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_terms
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_today
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_today_kept
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_yesterday
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_yesterday_hide
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_yesterday_kept
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_yesterday_show
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowStatus
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Stable tags for UI tests. */
object SankalpaTags {
    const val LIST = "sankalpa_list"
    const val NEW = "sankalpa_new"
    const val CONFIRM = "sankalpa_confirm"

    // Followed by the vow's id.
    const val VOW_PREFIX = "sankalpa_vow_"
    const val YESTERDAY_PREFIX = "sankalpa_yesterday_"
    const val END_PREFIX = "sankalpa_end_"
    const val SHARE_PREFIX = "sankalpa_share_"
    const val REMOVE_PREFIX = "sankalpa_remove_"

    /** The checkbox of the action at [position] on [day]. */
    fun tick(vowId: Long, day: LocalDate, position: Int) = "sankalpa_tick_${vowId}_${day}_$position"

    // The new sankalpa page.
    const val FORM = "sankalpa_form"
    const val NAME = "sankalpa_name"

    // Followed by the field's index.
    const val ACTION_PREFIX = "sankalpa_action_"
    const val ADD_ACTION = "sankalpa_add_action"
    const val LENGTH_PREFIX = "sankalpa_length_"
    const val LENGTH = "sankalpa_length"
    const val INTENTION = "sankalpa_intention"
    const val RESTART = "sankalpa_restart"
    const val BEGIN = "sankalpa_begin"
}

/** Active vows first, then completed and ended ones. */
@Composable
fun SankalpaScreen(
    state: SankalpaState,
    onIntent: (SankalpaIntent) -> Unit,
    onNewVow: () -> Unit,
    onBack: () -> Unit,
) {
    var ending by remember { mutableStateOf<Vow?>(null) }
    var removing by remember { mutableStateOf<Vow?>(null) }
    val snackbars = remember { SnackbarHostState() }
    val errorText = stringResource(Res.string.error_storage)
    LaunchedEffect(state.hasError) {
        if (state.hasError) {
            snackbars.showSnackbar(errorText)
            onIntent(SankalpaIntent.DismissError)
        }
    }
    Scaffold(
        topBar = { SankalpaTopBar(stringResource(Res.string.sankalpa_title), onBack) },
        snackbarHost = { SnackbarHost(snackbars) },
        bottomBar = {
            Button(
                onClick = onNewVow,
                modifier = Modifier
                    .navigationBarsPadding()
                    .fillMaxWidth()
                    .padding(16.dp)
                    .testTag(SankalpaTags.NEW),
            ) { Text(stringResource(Res.string.sankalpa_new)) }
        },
    ) { padding ->
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            modifier = Modifier.fillMaxSize().padding(padding).testTag(SankalpaTags.LIST),
        ) {
            if (!state.isLoading && state.active.isEmpty()) {
                item {
                    Text(stringResource(Res.string.sankalpa_empty), Modifier.padding(vertical = 16.dp))
                }
            }
            items(state.active, key = { it.vow.id }) { active ->
                ActiveVowCard(
                    active,
                    onSetDone = { day, position, isDone ->
                        onIntent(SankalpaIntent.SetDone(active.vow, day, position, isDone))
                    },
                    onEnd = { ending = active.vow },
                )
            }
            if (state.closed.isNotEmpty()) {
                item {
                    Text(
                        stringResource(Res.string.sankalpa_past),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(top = 8.dp).semantics { heading() },
                    )
                }
            }
            items(state.closed, key = { it.id }) { vow ->
                ClosedVowCard(vow, onRemove = { removing = vow })
            }
        }
    }
    ending?.let { vow ->
        ConfirmDialog(
            title = stringResource(Res.string.vow_end_title),
            body = stringResource(Res.string.vow_end_body),
            action = stringResource(Res.string.vow_end),
            onConfirm = { onIntent(SankalpaIntent.End(vow)) },
            onDismiss = { ending = null },
        )
    }
    removing?.let { vow ->
        ConfirmDialog(
            title = stringResource(Res.string.vow_remove_title),
            body = stringResource(
                if (vow.status == VowStatus.COMPLETED) {
                    Res.string.vow_remove_completed_body
                } else {
                    Res.string.vow_remove_body
                },
            ),
            action = stringResource(Res.string.vow_remove),
            onConfirm = { onIntent(SankalpaIntent.Remove(vow.id)) },
            onDismiss = { removing = null },
        )
    }
}

@Composable
internal fun SankalpaTopBar(title: String, onBack: () -> Unit) {
    val backLabel = stringResource(Res.string.action_back)
    TopAppBar(
        title = { Text(title) },
        navigationIcon = {
            IconButton(onClick = onBack, modifier = Modifier.semantics { contentDescription = backLabel }) {
                Text("←", style = MaterialTheme.typography.titleLarge)
            }
        },
    )
}

@Composable
private fun VowCard(vow: Vow, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth().testTag(SankalpaTags.VOW_PREFIX + vow.id)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                vow.name,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            if (vow.intention.isNotEmpty()) {
                Text(vow.intention, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic)
            }
            content()
        }
    }
}

@Composable
private fun ActiveVowCard(
    active: ActiveVow,
    onSetDone: (day: LocalDate, position: Int, isDone: Boolean) -> Unit,
    onEnd: () -> Unit,
) {
    val (vow, progress) = active
    VowCard(vow) {
        Text(
            stringResource(Res.string.vow_day, progress.dayNumber.toString(), vow.lengthDays.toString()),
            style = MaterialTheme.typography.headlineSmall,
        )
        DayMarks(progress, vow.lengthDays, Modifier.fillMaxWidth())
        OpenDays(active, onSetDone)
        if (progress.isSettled) Text(stringResource(Res.string.vow_finished))
        SmallText(resultText(vow.restartOnMiss, progress.keptDays, progress.missedDays))
        if (vow.restartOnMiss) SmallText(stringResource(Res.string.vow_restart_rule))
        SmallText(stringResource(Res.string.vow_last_day, formatDay(progress.lastDay)))
        TextButton(onClick = onEnd, modifier = Modifier.testTag(SankalpaTags.END_PREFIX + vow.id)) {
            Text(stringResource(Res.string.vow_end))
        }
    }
}

/** Today's actions, and yesterday's behind a button, for when they were done but not ticked. */
@Composable
private fun OpenDays(active: ActiveVow, onSetDone: (day: LocalDate, position: Int, isDone: Boolean) -> Unit) {
    val (vow, progress, today) = active
    val yesterday = today.minus(1, DateTimeUnit.DAY)
    if (today in progress.openDays) {
        DayActions(vow, today, Res.string.vow_today, Res.string.vow_today_kept, onSetDone)
    }
    if (yesterday in progress.openDays) {
        var isShown by rememberSaveable { mutableStateOf(false) }
        TextButton(
            onClick = { isShown = !isShown },
            modifier = Modifier.testTag(SankalpaTags.YESTERDAY_PREFIX + vow.id),
        ) {
            Text(stringResource(if (isShown) Res.string.vow_yesterday_hide else Res.string.vow_yesterday_show))
        }
        if (isShown) {
            DayActions(vow, yesterday, Res.string.vow_yesterday, Res.string.vow_yesterday_kept, onSetDone)
        }
    }
}

@Composable
private fun DayActions(
    vow: Vow,
    day: LocalDate,
    title: StringResource,
    keptTitle: StringResource,
    onSetDone: (day: LocalDate, position: Int, isDone: Boolean) -> Unit,
) = Column {
    Text(
        stringResource(if (vow.isKept(day)) keptTitle else title),
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.semantics { heading() },
    )
    vow.actions.forEachIndexed { position, action ->
        val isDone = position in vow.done[day].orEmpty()
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(isDone, role = Role.Checkbox) { onSetDone(day, position, it) }
                .padding(vertical = 12.dp)
                .testTag(SankalpaTags.tick(vow.id, day, position)),
        ) {
            Checkbox(checked = isDone, onCheckedChange = null)
            Text(action, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun ClosedVowCard(vow: Vow, onRemove: () -> Unit) {
    val isCompleted = vow.status == VowStatus.COMPLETED
    VowCard(vow) {
        Text(
            stringResource(if (isCompleted) Res.string.vow_completed else Res.string.vow_ended),
            style = MaterialTheme.typography.titleLarge,
        )
        Text(stringResource(Res.string.vow_terms, vow.lengthDays.toString()))
        vow.actions.forEach { Text("• $it") }
        SmallText(resultText(vow.restartOnMiss, vow.keptDays, vow.missedDays))
        vow.closedDay?.let {
            SmallText(stringResource(Res.string.vow_dates, formatDay(vow.startDay), formatDay(it)))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (isCompleted) {
                val share = rememberShareText()
                // The intention and the actions are private, so they aren't shared.
                val text = stringResource(
                    Res.string.vow_share_text,
                    vow.name,
                    vow.lengthDays.toString(),
                    vow.keptDays.toString(),
                )
                Button(
                    onClick = { share(text) },
                    modifier = Modifier.testTag(SankalpaTags.SHARE_PREFIX + vow.id),
                ) { Text(stringResource(Res.string.vow_share)) }
            }
            TextButton(onClick = onRemove, modifier = Modifier.testTag(SankalpaTags.REMOVE_PREFIX + vow.id)) {
                Text(stringResource(Res.string.vow_remove))
            }
        }
    }
}

/** Days kept, with days missed or, if a miss restarts the vow, how often it did. */
@Composable
private fun resultText(restartOnMiss: Boolean, kept: Int, missed: Int): String = if (restartOnMiss) {
    stringResource(Res.string.vow_restarts, missed.toString())
} else {
    stringResource(Res.string.vow_kept_missed, kept.toString(), missed.toString())
}

@Composable
private fun SmallText(text: String) = Text(
    text,
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)

@Composable
private fun ConfirmDialog(title: String, body: String, action: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(body) },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm()
                    onDismiss()
                },
                modifier = Modifier.testTag(SankalpaTags.CONFIRM),
            ) { Text(action) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}
