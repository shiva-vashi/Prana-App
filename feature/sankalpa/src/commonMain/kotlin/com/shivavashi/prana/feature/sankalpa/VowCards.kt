package com.shivavashi.prana.feature.sankalpa

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.PranaIcons
import com.shivavashi.prana.designsystem.PrimaryButton
import com.shivavashi.prana.designsystem.RoundCheck
import com.shivavashi.prana.designsystem.SmallHint
import com.shivavashi.prana.designsystem.device.rememberShareText
import com.shivavashi.prana.designsystem.formatDay
import com.shivavashi.prana.feature.sankalpa.generated.resources.Res
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_completed
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_dates
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_day
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_end
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_ended
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_finished
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_kept_missed
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_last_day
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_remove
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
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_yesterday_unfinished
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowStatus
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The name and [summary] of a vow. Tapping them opens or closes the card; [content] is told which. */
@Composable
private fun VowCard(
    vow: Vow,
    summary: @Composable (isOpen: Boolean) -> String,
    content: @Composable ColumnScope.(isOpen: Boolean) -> Unit,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val toggle = { isOpen = !isOpen }
    // Screen readers say from this action whether the card is open.
    val action: () -> Boolean = {
        toggle()
        true
    }
    Card(Modifier.fillMaxWidth().testTag(SankalpaTags.VOW_PREFIX + vow.id)) {
        Column(
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = toggle)
                .semantics {
                    heading()
                    if (isOpen) collapse(action = action) else expand(action = action)
                }
                .testTag(SankalpaTags.HEADER_PREFIX + vow.id)
                .heightIn(min = 64.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Text(vow.name, style = MaterialTheme.typography.titleMedium)
            SmallHint(summary(isOpen))
        }
        content(isOpen)
    }
}

/** What an open card shows below a line. */
@Composable
private fun Details(vow: Vow, content: @Composable ColumnScope.() -> Unit) {
    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (vow.intention.isNotEmpty()) {
            Text(vow.intention, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic)
        }
        content()
    }
}

/** Today's actions until they are all ticked. The rest, and ticking them off again, is in the open card. */
@Composable
internal fun ActiveVowCard(active: ActiveVow, onIntent: (SankalpaIntent) -> Unit) {
    val (vow, progress, today) = active
    val day = stringResource(Res.string.vow_day, progress.dayNumber.toString(), vow.lengthDays.toString())
    val kept = stringResource(Res.string.vow_today_kept)
    val onSetDone = { on: LocalDate, position: Int, isDone: Boolean ->
        onIntent(SankalpaIntent.SetDone(vow, on, position, isDone))
    }
    VowCard(vow, summary = { isOpen -> if (progress.isTodayKept && !isOpen) "$day · $kept" else day }) { isOpen ->
        if (today in progress.openDays && (isOpen || !progress.isTodayKept)) {
            DayActions(vow, today, Res.string.vow_today, Res.string.vow_today_kept, onSetDone)
        }
        Yesterday(active, isOpen, onSetDone)
        if (progress.isSettled) {
            Text(stringResource(Res.string.vow_finished), Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp))
        }
        if (isOpen) {
            Details(vow) {
                DayMarks(progress, vow.lengthDays, Modifier.fillMaxWidth())
                SmallHint(resultText(vow.restartOnMiss, progress.keptDays, progress.missedDays))
                if (vow.restartOnMiss) SmallHint(stringResource(Res.string.vow_restart_rule))
                SmallHint(stringResource(Res.string.vow_last_day, formatDay(progress.lastDay)))
                RedButton(
                    stringResource(Res.string.vow_end),
                    onClick = { onIntent(SankalpaIntent.End(vow.id)) },
                    modifier = Modifier.testTag(SankalpaTags.END_PREFIX + vow.id),
                )
            }
        }
    }
}

/**
 * Yesterday's actions behind a button, for when they were done but not ticked. The button is always there while
 * one is missing, and otherwise only in the open card.
 */
@Composable
private fun Yesterday(
    active: ActiveVow,
    isOpen: Boolean,
    onSetDone: (day: LocalDate, position: Int, isDone: Boolean) -> Unit,
) {
    val (vow, progress, today) = active
    val yesterday = today.minus(1, DateTimeUnit.DAY)
    if (yesterday !in progress.openDays) return
    var isShown by rememberSaveable { mutableStateOf(false) }
    val isKept = vow.isKept(yesterday)
    // Also while it is shown, so that it doesn't go away under the finger with its last tick.
    if (isKept && !isOpen && !isShown) return
    val label = when {
        isShown -> Res.string.vow_yesterday_hide
        isKept -> Res.string.vow_yesterday_show
        else -> Res.string.vow_yesterday_unfinished
    }
    TextButton(
        onClick = { isShown = !isShown },
        contentPadding = PaddingValues(),
        modifier = Modifier.padding(horizontal = 16.dp).testTag(SankalpaTags.YESTERDAY_PREFIX + vow.id),
    ) { Text(stringResource(label)) }
    if (isShown) DayActions(vow, yesterday, Res.string.vow_yesterday, Res.string.vow_yesterday_kept, onSetDone)
}

@Composable
private fun DayActions(
    vow: Vow,
    day: LocalDate,
    title: StringResource,
    keptTitle: StringResource,
    onSetDone: (day: LocalDate, position: Int, isDone: Boolean) -> Unit,
) = Column(Modifier.padding(horizontal = 16.dp)) {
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
            RoundCheck(isDone)
            Text(action, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

/** How it ended and when. The open card has its terms and result. */
@Composable
internal fun ClosedVowCard(vow: Vow, onRemove: () -> Unit) {
    val isCompleted = vow.status == VowStatus.COMPLETED
    val end = stringResource(if (isCompleted) Res.string.vow_completed else Res.string.vow_ended)
    val dates = vow.closedDay?.let { stringResource(Res.string.vow_dates, formatDay(vow.startDay), formatDay(it)) }
    VowCard(vow, summary = { listOfNotNull(end, dates).joinToString(" · ") }) { isOpen ->
        if (isOpen) {
            Details(vow) {
                Text(stringResource(Res.string.vow_terms, vow.lengthDays.toString()))
                vow.actions.forEach { Text("• $it") }
                SmallHint(resultText(vow.restartOnMiss, vow.keptDays, vow.missedDays))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (isCompleted) ShareButton(vow)
                    RedButton(
                        stringResource(Res.string.vow_remove),
                        onClick = onRemove,
                        modifier = Modifier.testTag(SankalpaTags.REMOVE_PREFIX + vow.id),
                        hasBin = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun ShareButton(vow: Vow) {
    val share = rememberShareText()
    // The intention and the actions are private, so they aren't shared.
    val text = stringResource(
        Res.string.vow_share_text,
        vow.name,
        vow.lengthDays.toString(),
        vow.keptDays.toString(),
    )
    PrimaryButton(onClick = { share(text) }, modifier = Modifier.testTag(SankalpaTags.SHARE_PREFIX + vow.id)) {
        Text(stringResource(Res.string.vow_share))
    }
}

@Composable
private fun RedButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, hasBin: Boolean = false) {
    TextButton(
        onClick = onClick,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
        contentPadding = PaddingValues(),
        modifier = modifier,
    ) {
        if (hasBin) Icon(PranaIcons.Delete, contentDescription = null, Modifier.padding(end = 8.dp).size(20.dp))
        Text(label)
    }
}

/** Days kept, with days missed or, if a miss restarts the vow, how often it did. */
@Composable
private fun resultText(restartOnMiss: Boolean, kept: Int, missed: Int): String = if (restartOnMiss) {
    stringResource(Res.string.vow_restarts, missed.toString())
} else {
    stringResource(Res.string.vow_kept_missed, kept.toString(), missed.toString())
}
