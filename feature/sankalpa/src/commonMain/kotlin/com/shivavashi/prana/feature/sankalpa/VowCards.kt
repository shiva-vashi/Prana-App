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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.PranaIcons
import com.shivavashi.prana.designsystem.PrimaryButton
import com.shivavashi.prana.designsystem.SmallHint
import com.shivavashi.prana.designsystem.device.rememberShareText
import com.shivavashi.prana.designsystem.formatDay
import com.shivavashi.prana.feature.sankalpa.generated.resources.Res
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_completed
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_dates
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_done_on
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_earlier
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_edit
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_end
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_ended
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_finished
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_kept_missed
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_last_day
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_remove
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_restart_rule
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_restart_rule_other
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_restarts
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_share
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowRhythm
import com.shivavashi.prana.model.VowStatus
import com.shivavashi.prana.model.turnCount
import org.jetbrains.compose.resources.stringResource

/** The name of a vow, [status] beside it and [below] under it. Tapping them opens or closes [content]. */
@Composable
fun VowCard(
    vow: Vow,
    status: String,
    isOpenAtFirst: Boolean = false,
    below: @Composable ColumnScope.(isOpen: Boolean) -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    var isOpen by rememberSaveable { mutableStateOf(isOpenAtFirst) }
    val toggle = { isOpen = !isOpen }
    // Screen readers say from this action whether the card is open.
    val action: () -> Boolean = {
        toggle()
        true
    }
    Card(Modifier.fillMaxWidth().testTag(SankalpaTags.VOW_PREFIX + vow.id)) {
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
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
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(vow.name, Modifier.weight(1f).alignByBaseline(), style = MaterialTheme.typography.titleMedium)
                SmallHint(status, Modifier.alignByBaseline())
            }
            below(isOpen)
        }
        if (isOpen) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            ) {
                if (vow.intention.isNotEmpty()) {
                    Text(vow.intention, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic)
                }
                HorizontalDivider()
                content()
            }
        }
    }
}

/** One row with how far the vow is. The open card has the terms and the result so far; ticking is in Today. */
@Composable
internal fun ActiveVowCard(
    active: ActiveVow,
    isOpenAtFirst: Boolean,
    onIntent: (SankalpaIntent) -> Unit,
    onEdit: () -> Unit,
) {
    val (vow, progress, today) = active
    val lastDay = stringResource(Res.string.vow_last_day, formatDay(progress.lastDay))
    val isOnce = vow.rhythm is VowRhythm.Once && vow.target == null
    VowCard(
        vow,
        status = statusText(active),
        isOpenAtFirst = isOpenAtFirst,
        below = { isOpen ->
            when {
                isOpen -> Unit
                isOnce -> SmallHint(lastDay)
                vow.target != null -> ShareBar(vow.share.toFloat())
                vow.hasStarted(today) -> ShareBar(progress.number / vow.length.toFloat())
            }
            if (progress.isSettled) SmallHint(stringResource(Res.string.vow_finished))
        },
    ) {
        if (vow.target != null) {
            NumberDetails(active, onIntent)
        } else {
            if (vow.rhythm !is VowRhythm.Daily && !isOnce) Text(termsText(vow))
            vow.actions.forEach { Text("• $it") }
        }
        if (vow.rhythm !is VowRhythm.Once) {
            HorizontalDivider()
            DayMarks(progress, vow.turnCount, Modifier.fillMaxWidth())
            SmallHint(resultText(vow.restartOnMiss, progress.keptTurns, progress.missedTurns))
            if (vow.restartOnMiss) {
                val isDaily = vow.rhythm is VowRhythm.Daily
                SmallHint(
                    stringResource(if (isDaily) Res.string.vow_restart_rule else Res.string.vow_restart_rule_other),
                )
            }
        }
        EarlierResult(vow)
        SmallHint(lastDay)
        HorizontalDivider()
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            EditButton(vow, onEdit)
            EndButton(active, onIntent)
        }
    }
}

@Composable
fun EditButton(vow: Vow, onEdit: () -> Unit) = PrimaryButton(
    onClick = onEdit,
    modifier = Modifier.testTag(SankalpaTags.EDIT_PREFIX + vow.id),
) { Text(stringResource(Res.string.vow_edit)) }

/** What was kept and missed before an edit began the vow again. */
@Composable
fun EarlierResult(vow: Vow) {
    val (kept, missed) = vow.past.earlierKept to vow.past.earlierMissed
    if (kept + missed > 0) SmallHint(stringResource(Res.string.vow_earlier, kept.toString(), missed.toString()))
}

/** Before its first day there is nothing to end, so it is removed. */
@Composable
fun EndButton(active: ActiveVow, onIntent: (SankalpaIntent) -> Unit) {
    val (vow, _, today) = active
    if (vow.hasStarted(today)) {
        RedButton(
            stringResource(Res.string.vow_end),
            onClick = { onIntent(SankalpaIntent.End(vow.id)) },
            modifier = Modifier.testTag(SankalpaTags.END_PREFIX + vow.id),
        )
    } else {
        RemoveButton(vow) { onIntent(SankalpaIntent.Remove(vow.id)) }
    }
}

/** How much of the vow has passed or is reached. The text near it says the same, so screen readers skip this. */
@Composable
internal fun ShareBar(share: Float) = LinearProgressIndicator(
    progress = { share },
    trackColor = MaterialTheme.colorScheme.surfaceVariant,
    gapSize = 0.dp,
    drawStopIndicator = {},
    modifier = Modifier.fillMaxWidth().padding(top = 4.dp).clearAndSetSemantics {},
)

/** How it ended and when. The open card has its terms and result. */
@Composable
internal fun ClosedVowCard(vow: Vow, onRemove: () -> Unit) {
    val isCompleted = vow.status == VowStatus.COMPLETED
    VowCard(
        vow,
        status = stringResource(if (isCompleted) Res.string.vow_completed else Res.string.vow_ended),
        below = {
            vow.closedDay?.let {
                val isDoneOnce = isCompleted && vow.rhythm is VowRhythm.Once
                SmallHint(
                    if (isDoneOnce) {
                        stringResource(Res.string.vow_done_on, formatDay(it))
                    } else {
                        stringResource(Res.string.vow_dates, formatDay(vow.startDay), formatDay(it))
                    },
                )
            }
            if (vow.target != null) SmallHint(amountText(vow))
        },
    ) {
        Text(termsText(vow))
        if (vow.target == null) vow.actions.forEach { Text("• $it") } else Text("• ${targetText(vow)}")
        if (vow.rhythm !is VowRhythm.Once) SmallHint(resultText(vow.restartOnMiss, vow.keptTurns, vow.missedTurns))
        EarlierResult(vow)
        HorizontalDivider()
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            if (isCompleted) ShareButton(vow)
            RemoveButton(vow, onRemove)
        }
    }
}

@Composable
fun ShareButton(vow: Vow) {
    val share = rememberShareText()
    val text = shareText(vow)
    PrimaryButton(onClick = { share(text) }, modifier = Modifier.testTag(SankalpaTags.SHARE_PREFIX + vow.id)) {
        Text(stringResource(Res.string.vow_share))
    }
}

@Composable
fun RemoveButton(vow: Vow, onRemove: () -> Unit) = RedButton(
    stringResource(Res.string.vow_remove),
    onClick = onRemove,
    modifier = Modifier.testTag(SankalpaTags.REMOVE_PREFIX + vow.id),
    hasBin = true,
)

@Composable
fun RedButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, hasBin: Boolean = false) {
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
fun resultText(restartOnMiss: Boolean, kept: Int, missed: Int): String = if (restartOnMiss) {
    stringResource(Res.string.vow_restarts, missed.toString())
} else {
    stringResource(Res.string.vow_kept_missed, kept.toString(), missed.toString())
}
