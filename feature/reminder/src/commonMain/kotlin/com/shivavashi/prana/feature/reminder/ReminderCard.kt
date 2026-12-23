@file:OptIn(ExperimentalMaterial3Api::class)

package com.shivavashi.prana.feature.reminder

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.formatTime
import com.shivavashi.prana.domain.usecase.ReminderItem
import com.shivavashi.prana.feature.reminder.generated.resources.Res
import com.shivavashi.prana.feature.reminder.generated.resources.day_1
import com.shivavashi.prana.feature.reminder.generated.resources.day_2
import com.shivavashi.prana.feature.reminder.generated.resources.day_3
import com.shivavashi.prana.feature.reminder.generated.resources.day_4
import com.shivavashi.prana.feature.reminder.generated.resources.day_5
import com.shivavashi.prana.feature.reminder.generated.resources.day_6
import com.shivavashi.prana.feature.reminder.generated.resources.day_7
import com.shivavashi.prana.feature.reminder.generated.resources.day_short_1
import com.shivavashi.prana.feature.reminder.generated.resources.day_short_2
import com.shivavashi.prana.feature.reminder.generated.resources.day_short_3
import com.shivavashi.prana.feature.reminder.generated.resources.day_short_4
import com.shivavashi.prana.feature.reminder.generated.resources.day_short_5
import com.shivavashi.prana.feature.reminder.generated.resources.day_short_6
import com.shivavashi.prana.feature.reminder.generated.resources.day_short_7
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_change_time
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_over
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_remove
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_switch
import com.shivavashi.prana.model.Reminder
import kotlinx.datetime.DayOfWeek
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ReminderCard(item: ReminderItem, state: ReminderState, onIntent: (ReminderIntent) -> Unit) {
    val id = item.reminder.id
    Card(Modifier.fillMaxWidth()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            TimeAndSwitch(item.reminder, onIntent)
            DayButtons(item.reminder) { onIntent(ReminderIntent.ToggleDay(id, it)) }
            RepeatChoice(item.reminder, state.limitsRepeats) { onIntent(ReminderIntent.SetRepeat(id, it)) }
            // Nothing to choose from without a sankalpa.
            if (state.vows.isNotEmpty() || item.reminder.vowId != null) PurposeChoice(item, state, onIntent)
            if (item.isOver) {
                Text(stringResource(Res.string.reminder_over), style = MaterialTheme.typography.bodySmall)
            }
            TextButton(
                onClick = { onIntent(ReminderIntent.Delete(id)) },
                modifier = Modifier.align(Alignment.End).testTag(ReminderTags.REMOVE_PREFIX + id),
            ) { Text(stringResource(Res.string.reminder_remove)) }
        }
    }
}

@Composable
private fun TimeAndSwitch(reminder: Reminder, onIntent: (ReminderIntent) -> Unit) {
    var isPickingTime by rememberSaveable { mutableStateOf(false) }
    // The picker follows the phone's 12 or 24-hour setting, so the card does too.
    val time = formatTime(reminder.time, rememberTimePickerState().is24hour)
    val switchLabel = stringResource(Res.string.reminder_switch, time)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .weight(1f)
                .clickable(onClickLabel = stringResource(Res.string.reminder_change_time)) { isPickingTime = true }
                .heightIn(min = 48.dp)
                .testTag(ReminderTags.TIME_PREFIX + reminder.id),
        ) { Text(time, style = MaterialTheme.typography.headlineSmall) }
        Switch(
            checked = reminder.isOn,
            onCheckedChange = { onIntent(ReminderIntent.SetOn(reminder, it)) },
            modifier = Modifier
                .testTag(ReminderTags.SWITCH_PREFIX + reminder.id)
                .semantics { contentDescription = switchLabel },
        )
    }
    if (isPickingTime) {
        ReminderTimePicker(
            initial = reminder.time,
            onPick = {
                isPickingTime = false
                onIntent(ReminderIntent.SetTime(reminder.id, it))
            },
            onDismiss = { isPickingTime = false },
        )
    }
}

/** A letter for each day, Monday first. The last chosen one can't be turned off. */
@Composable
private fun DayButtons(reminder: Reminder, onToggle: (DayOfWeek) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
        DayOfWeek.entries.forEach { day ->
            val name = stringResource(dayNames[day.ordinal])
            val isChosen = day in reminder.days
            val colors = MaterialTheme.colorScheme
            Surface(
                checked = isChosen,
                onCheckedChange = { onToggle(day) },
                enabled = !isChosen || reminder.days.size > 1,
                shape = MaterialTheme.shapes.small,
                color = if (isChosen) colors.primary else colors.surface,
                contentColor = if (isChosen) colors.onPrimary else colors.onSurface,
                border = BorderStroke(1.dp, if (isChosen) colors.primary else colors.outline),
                modifier = Modifier.weight(1f).height(48.dp).testTag("${ReminderTags.DAY_PREFIX}${reminder.id}_$day"),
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
