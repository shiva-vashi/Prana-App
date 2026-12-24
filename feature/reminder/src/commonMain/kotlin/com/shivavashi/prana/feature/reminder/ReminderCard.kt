@file:OptIn(ExperimentalMaterial3Api::class)

package com.shivavashi.prana.feature.reminder

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.PranaIcons
import com.shivavashi.prana.designsystem.PranaSwitch
import com.shivavashi.prana.designsystem.PrimaryButton
import com.shivavashi.prana.designsystem.SecondaryButton
import com.shivavashi.prana.designsystem.SmallHint
import com.shivavashi.prana.designsystem.formatTime
import com.shivavashi.prana.domain.usecase.ReminderItem
import com.shivavashi.prana.feature.reminder.generated.resources.Res
import com.shivavashi.prana.feature.reminder.generated.resources.action_cancel
import com.shivavashi.prana.feature.reminder.generated.resources.action_save
import com.shivavashi.prana.feature.reminder.generated.resources.day_1
import com.shivavashi.prana.feature.reminder.generated.resources.day_2
import com.shivavashi.prana.feature.reminder.generated.resources.day_3
import com.shivavashi.prana.feature.reminder.generated.resources.day_4
import com.shivavashi.prana.feature.reminder.generated.resources.day_5
import com.shivavashi.prana.feature.reminder.generated.resources.day_6
import com.shivavashi.prana.feature.reminder.generated.resources.day_7
import com.shivavashi.prana.feature.reminder.generated.resources.day_medium_1
import com.shivavashi.prana.feature.reminder.generated.resources.day_medium_2
import com.shivavashi.prana.feature.reminder.generated.resources.day_medium_3
import com.shivavashi.prana.feature.reminder.generated.resources.day_medium_4
import com.shivavashi.prana.feature.reminder.generated.resources.day_medium_5
import com.shivavashi.prana.feature.reminder.generated.resources.day_medium_6
import com.shivavashi.prana.feature.reminder.generated.resources.day_medium_7
import com.shivavashi.prana.feature.reminder.generated.resources.day_short_1
import com.shivavashi.prana.feature.reminder.generated.resources.day_short_2
import com.shivavashi.prana.feature.reminder.generated.resources.day_short_3
import com.shivavashi.prana.feature.reminder.generated.resources.day_short_4
import com.shivavashi.prana.feature.reminder.generated.resources.day_short_5
import com.shivavashi.prana.feature.reminder.generated.resources.day_short_6
import com.shivavashi.prana.feature.reminder.generated.resources.day_short_7
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_change_time
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_every_day
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_over
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_remove
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_switch
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_time
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_weekdays
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_weekends
import com.shivavashi.prana.model.Reminder
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

/** One row with the time, the days and a switch. Tapping it opens the choices below, which are saved with a button. */
@Composable
internal fun ReminderCard(item: ReminderItem, state: ReminderState, onIntent: (ReminderIntent) -> Unit) {
    val draft = state.draft?.takeIf { it.id == item.reminder.id }
    Card(Modifier.fillMaxWidth()) {
        ReminderHeader(item, state, isOpen = draft != null, onIntent)
        if (item.isOver) {
            SmallHint(
                stringResource(Res.string.reminder_over),
                Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            )
        }
        if (draft != null) {
            HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            ReminderChoices(draft, item, state, onIntent)
        }
    }
}

/** What is saved, also while there are changes below it. */
@Composable
private fun ReminderHeader(
    item: ReminderItem,
    state: ReminderState,
    isOpen: Boolean,
    onIntent: (ReminderIntent) -> Unit,
) {
    val reminder = item.reminder
    val time = timeText(reminder.time)
    val switchLabel = stringResource(Res.string.reminder_switch, time)
    val toggle = { onIntent(ReminderIntent.Toggle(reminder)) }
    // Screen readers say from this action whether the reminder is open.
    val action: () -> Boolean = {
        toggle()
        true
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .weight(1f)
                .clickable(role = Role.Button, onClick = toggle)
                .semantics { if (isOpen) collapse(action = action) else expand(action = action) }
                .testTag(ReminderTags.HEADER_PREFIX + reminder.id)
                .heightIn(min = 72.dp)
                .padding(start = 16.dp, top = 12.dp, bottom = 12.dp),
        ) {
            Text(time, style = MaterialTheme.typography.headlineSmall)
            SmallHint(daysText(reminder.days))
            if (!isOpen) {
                reminder.repeat?.let { SmallHint(timesText(reminder, it)) }
                if (reminder.vowId != null) SmallHint(purposeText(reminder, item, state))
            }
        }
        PranaSwitch(
            checked = reminder.isOn,
            onCheckedChange = { onIntent(ReminderIntent.SetOn(reminder, it)) },
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .testTag(ReminderTags.SWITCH_PREFIX + reminder.id)
                .semantics { contentDescription = switchLabel },
        )
    }
}

@Composable
private fun ReminderChoices(
    draft: Reminder,
    item: ReminderItem,
    state: ReminderState,
    onIntent: (ReminderIntent) -> Unit,
) {
    var isValid by remember { mutableStateOf(true) }
    val inset = Modifier.padding(horizontal = 16.dp)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
        TimeRow(draft) { onIntent(ReminderIntent.SetTime(it)) }
        DayButtons(draft, inset) { onIntent(ReminderIntent.ToggleDay(it)) }
        RepeatChoice(draft, state.limitsRepeats, onValid = { isValid = it }) { onIntent(ReminderIntent.SetRepeat(it)) }
        // Nothing to choose from without a sankalpa.
        if (state.vows.isNotEmpty() || draft.vowId != null) {
            Box(inset) { PurposeChoice(draft, item, state, onIntent) }
        }
        TextButton(
            onClick = { onIntent(ReminderIntent.Delete(draft.id)) },
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            contentPadding = PaddingValues(),
            modifier = inset.testTag(ReminderTags.REMOVE_PREFIX + draft.id),
        ) {
            Icon(PranaIcons.Delete, contentDescription = null, Modifier.size(20.dp))
            Text(stringResource(Res.string.reminder_remove), Modifier.padding(start = 8.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = inset.padding(bottom = 8.dp)) {
            SecondaryButton(
                onClick = { onIntent(ReminderIntent.Cancel) },
                modifier = Modifier.weight(1f).testTag(ReminderTags.CANCEL),
            ) { Text(stringResource(Res.string.action_cancel), textAlign = TextAlign.Center) }
            PrimaryButton(
                onClick = { onIntent(ReminderIntent.Save) },
                enabled = isValid,
                modifier = Modifier.weight(1f).testTag(ReminderTags.SAVE),
            ) { Text(stringResource(Res.string.action_save), textAlign = TextAlign.Center) }
        }
    }
}

@Composable
private fun TimeRow(reminder: Reminder, onPick: (LocalTime) -> Unit) {
    var isPickingTime by rememberSaveable { mutableStateOf(false) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(Res.string.reminder_change_time)) { isPickingTime = true }
            .testTag(ReminderTags.TIME_PREFIX + reminder.id)
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp),
    ) {
        Text(stringResource(Res.string.reminder_time), Modifier.weight(1f))
        Text(
            timeText(reminder.time),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
    if (isPickingTime) {
        ReminderTimePicker(
            initial = reminder.time,
            onPick = {
                isPickingTime = false
                onPick(it)
            },
            onDismiss = { isPickingTime = false },
        )
    }
}

/** The picker follows the phone's 12 or 24-hour setting, so the card does too. */
@Composable
private fun timeText(time: LocalTime): String = formatTime(time, rememberTimePickerState().is24hour)

/** "Every day", "Weekdays", "Weekends" or "Mon, Wed". */
@Composable
private fun daysText(days: Set<DayOfWeek>): String = when (days) {
    DayOfWeek.entries.toSet() -> stringResource(Res.string.reminder_every_day)
    weekend -> stringResource(Res.string.reminder_weekends)
    DayOfWeek.entries.toSet() - weekend -> stringResource(Res.string.reminder_weekdays)
    else -> days.sorted().map { stringResource(mediumDayNames[it.ordinal]) }.joinToString()
}

private val weekend = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)

/** A round button with a letter for each day, Monday first. The last chosen one can't be turned off. */
@Composable
private fun DayButtons(reminder: Reminder, modifier: Modifier = Modifier, onToggle: (DayOfWeek) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = modifier.fillMaxWidth()) {
        DayOfWeek.entries.forEach { day ->
            val name = stringResource(dayNames[day.ordinal])
            val isChosen = day in reminder.days
            val colors = MaterialTheme.colorScheme
            Surface(
                checked = isChosen,
                onCheckedChange = { onToggle(day) },
                enabled = !isChosen || reminder.days.size > 1,
                shape = CircleShape,
                color = if (isChosen) colors.primary else colors.surfaceVariant,
                contentColor = if (isChosen) colors.onPrimary else colors.onSurface,
                modifier = Modifier
                    .weight(1f)
                    .wrapContentWidth()
                    .widthIn(max = 44.dp)
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .testTag("${ReminderTags.DAY_PREFIX}${reminder.id}_$day"),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.semantics { contentDescription = name }) {
                    Text(
                        stringResource(shortDayNames[day.ordinal]),
                        fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.clearAndSetSemantics {},
                    )
                }
            }
        }
    }
}

private val dayNames = listOf(
    Res.string.day_1,
    Res.string.day_2,
    Res.string.day_3,
    Res.string.day_4,
    Res.string.day_5,
    Res.string.day_6,
    Res.string.day_7,
)

private val shortDayNames = listOf(
    Res.string.day_short_1,
    Res.string.day_short_2,
    Res.string.day_short_3,
    Res.string.day_short_4,
    Res.string.day_short_5,
    Res.string.day_short_6,
    Res.string.day_short_7,
)

private val mediumDayNames = listOf(
    Res.string.day_medium_1,
    Res.string.day_medium_2,
    Res.string.day_medium_3,
    Res.string.day_medium_4,
    Res.string.day_medium_5,
    Res.string.day_medium_6,
    Res.string.day_medium_7,
)
