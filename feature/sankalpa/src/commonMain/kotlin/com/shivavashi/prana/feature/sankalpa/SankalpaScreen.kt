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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.device.rememberShareText
import com.shivavashi.prana.designsystem.formatCount
import com.shivavashi.prana.designsystem.formatDay
import com.shivavashi.prana.domain.usecase.VowDays
import com.shivavashi.prana.feature.sankalpa.generated.resources.Res
import com.shivavashi.prana.feature.sankalpa.generated.resources.action_back
import com.shivavashi.prana.feature.sankalpa.generated.resources.action_cancel
import com.shivavashi.prana.feature.sankalpa.generated.resources.error_storage
import com.shivavashi.prana.feature.sankalpa.generated.resources.sankalpa_empty
import com.shivavashi.prana.feature.sankalpa.generated.resources.sankalpa_new
import com.shivavashi.prana.feature.sankalpa.generated.resources.sankalpa_past
import com.shivavashi.prana.feature.sankalpa.generated.resources.sankalpa_title
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_completed
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_count_now
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_dates
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_day
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_deleted_count
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_empty_group
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_end
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_end_body
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_end_title
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_ended
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_group
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_kept_missed
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_last_day
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_locked_count
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_locked_group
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
import com.shivavashi.prana.model.VowStatus
import org.jetbrains.compose.resources.stringResource

/** Stable tags for UI tests. */
object SankalpaTags {
    const val LIST = "sankalpa_list"
    const val NEW = "sankalpa_new"
    const val CONFIRM = "sankalpa_confirm"

    // Followed by the vow's id.
    const val VOW_PREFIX = "sankalpa_vow_"
    const val COUNT_PREFIX = "sankalpa_count_"
    const val END_PREFIX = "sankalpa_end_"
    const val SHARE_PREFIX = "sankalpa_share_"
    const val REMOVE_PREFIX = "sankalpa_remove_"

    // The new sankalpa page.
    const val FORM = "sankalpa_form"
    const val CHOICE_PREFIX = "sankalpa_choice_"
    const val GROUP_CHOICE_PREFIX = "sankalpa_group_choice_"
    const val LENGTH_PREFIX = "sankalpa_length_"
    const val LENGTH = "sankalpa_length"
    const val AMOUNT = "sankalpa_amount"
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
    onOpenCount: (Long) -> Unit,
    onOpenGroup: (Long) -> Unit,
    onBack: () -> Unit,
) {
    var ending by remember { mutableStateOf<VowDays?>(null) }
    var removing by remember { mutableStateOf<VowDays?>(null) }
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
            items(state.active, key = { it.item.vow.id }) { active ->
                ActiveVowCard(
                    active,
                    onCount = { active.item.vow.run { groupId?.let(onOpenGroup) ?: onOpenCount(countId) } },
                    onEnd = { ending = active.item },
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
            items(state.closed, key = { it.vow.id }) { item ->
                ClosedVowCard(item, onRemove = { removing = item })
            }
        }
    }
    ending?.let { item ->
        ConfirmDialog(
            title = stringResource(Res.string.vow_end_title),
            body = stringResource(Res.string.vow_end_body),
            action = stringResource(Res.string.vow_end),
            onConfirm = { onIntent(SankalpaIntent.End(item)) },
            onDismiss = { ending = null },
        )
    }
    removing?.let { item ->
        ConfirmDialog(
            title = stringResource(Res.string.vow_remove_title),
            body = stringResource(
                if (item.vow.status == VowStatus.COMPLETED) {
                    Res.string.vow_remove_completed_body
                } else {
                    Res.string.vow_remove_body
                },
            ),
            action = stringResource(Res.string.vow_remove),
            onConfirm = { onIntent(SankalpaIntent.Remove(item.vow.id)) },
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
private fun VowCard(item: VowDays, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth().testTag(SankalpaTags.VOW_PREFIX + item.vow.id)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                item.title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            if (item.vow.intention.isNotEmpty()) {
                Text(item.vow.intention, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic)
            }
            content()
        }
    }
}

@Composable
private fun ActiveVowCard(active: ActiveVow, onCount: () -> Unit, onEnd: () -> Unit) {
    val vow = active.item.vow
    val progress = active.progress
    val isForGroup = vow.groupId != null
    VowCard(active.item) {
        if (isForGroup) SmallText(stringResource(Res.string.vow_group))
        Text(
            stringResource(Res.string.vow_day, progress.dayNumber.toString(), vow.lengthDays.toString()),
            style = MaterialTheme.typography.headlineSmall,
        )
        DayMarks(progress, vow.lengthDays, Modifier.fillMaxWidth())
        val today = if (progress.isTodayKept) Res.string.vow_today_kept else Res.string.vow_today
        Text(stringResource(today, formatCount(progress.todayAmount), formatCount(vow.dailyAmount)))
        LinearProgressIndicator(
            progress = { (progress.todayAmount.toFloat() / vow.dailyAmount).coerceIn(0f, 1f) },
            // The line above says the same.
            modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
        )
        SmallText(resultText(vow.restartOnMiss, progress.keptDays, progress.missedDays))
        if (vow.restartOnMiss) SmallText(stringResource(Res.string.vow_restart_rule))
        SmallText(stringResource(Res.string.vow_last_day, formatDay(progress.lastDay)))
        if (active.item.counts.isEmpty()) {
            Notice(stringResource(if (isForGroup) Res.string.vow_empty_group else Res.string.vow_deleted_count))
        } else if (!active.item.canBeCounted) {
            Notice(stringResource(if (isForGroup) Res.string.vow_locked_group else Res.string.vow_locked_count))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (active.item.canBeCounted) {
                Button(
                    onClick = onCount,
                    modifier = Modifier.testTag(SankalpaTags.COUNT_PREFIX + vow.id),
                ) { Text(stringResource(Res.string.vow_count_now)) }
            }
            TextButton(onClick = onEnd, modifier = Modifier.testTag(SankalpaTags.END_PREFIX + vow.id)) {
                Text(stringResource(Res.string.vow_end))
            }
        }
    }
}

@Composable
private fun ClosedVowCard(item: VowDays, onRemove: () -> Unit) {
    val vow = item.vow
    val isCompleted = vow.status == VowStatus.COMPLETED
    VowCard(item) {
        Text(
            stringResource(if (isCompleted) Res.string.vow_completed else Res.string.vow_ended),
            style = MaterialTheme.typography.titleLarge,
        )
        Text(stringResource(Res.string.vow_terms, formatCount(vow.dailyAmount), vow.lengthDays.toString()))
        SmallText(resultText(vow.restartOnMiss, vow.keptDays, vow.missedDays))
        vow.closedDay?.let {
            SmallText(stringResource(Res.string.vow_dates, formatDay(vow.startDay), formatDay(it)))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (isCompleted) {
                val share = rememberShareText()
                // The intention is private, so it isn't shared.
                val text = stringResource(
                    Res.string.vow_share_text,
                    item.title,
                    formatCount(vow.dailyAmount),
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
private fun Notice(text: String) =
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)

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
