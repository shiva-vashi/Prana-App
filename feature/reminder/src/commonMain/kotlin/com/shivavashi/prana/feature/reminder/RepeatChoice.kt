@file:OptIn(ExperimentalMaterial3Api::class)

package com.shivavashi.prana.feature.reminder

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.SwitchRow
import com.shivavashi.prana.designsystem.formatTime
import com.shivavashi.prana.feature.reminder.generated.resources.Res
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_every
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_every_error
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_hours
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_minutes
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_repeat
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_repeat_limited
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_times
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_until
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_until_error
import com.shivavashi.prana.model.REPEAT_MINUTES
import com.shivavashi.prana.model.Reminder
import com.shivavashi.prana.model.ReminderRepeat
import com.shivavashi.prana.model.typedDigits
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

/** Once a day, or again every so many minutes or hours up to a time. */
@Composable
internal fun RepeatChoice(reminder: Reminder, limitsRepeats: Boolean, onChange: (ReminderRepeat?) -> Unit) {
    SwitchRow(
        stringResource(Res.string.reminder_repeat),
        checked = reminder.repeat != null,
        tag = ReminderTags.REPEAT_PREFIX + reminder.id,
    ) { onChange(if (it) ReminderRepeat.startingAt(reminder.time) else null) }
    val repeat = reminder.repeat ?: return
    EveryField(reminder.id, repeat.everyMinutes) { onChange(repeat.copy(everyMinutes = it)) }
    UntilRow(reminder, repeat.until) { onChange(repeat.copy(until = it)) }
    val is24Hour = rememberTimePickerState().is24hour
    Text(
        stringResource(
            Res.string.reminder_times,
            reminder.minutes.size.toString(),
            formatTime(reminder.time, is24Hour),
            formatTime(repeat.until, is24Hour),
        ),
        style = MaterialTheme.typography.bodySmall,
    )
    if (limitsRepeats) {
        Text(stringResource(Res.string.reminder_repeat_limited), style = MaterialTheme.typography.bodySmall)
    }
}

/** A number of minutes or hours. It is saved as soon as it makes sense, and until then says what would. */
@Composable
private fun EveryField(id: Long, everyMinutes: Int, onChange: (Int) -> Unit) {
    var isHours by rememberSaveable { mutableStateOf(everyMinutes % MINUTES_PER_HOUR == 0) }
    var text by rememberSaveable {
        mutableStateOf((if (isHours) everyMinutes / MINUTES_PER_HOUR else everyMinutes).toString())
    }
    fun minutes() = text.toIntOrNull()?.let { if (isHours) it * MINUTES_PER_HOUR else it }?.takeIf {
        it in
            REPEAT_MINUTES
    }
    val isError = minutes() == null
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = text,
            onValueChange = { typed ->
                text = typedDigits(typed, MAX_EVERY_DIGITS)
                minutes()?.let(onChange)
            },
            label = { Text(stringResource(Res.string.reminder_every)) },
            isError = isError,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f).testTag(ReminderTags.EVERY_PREFIX + id),
        )
        SingleChoiceSegmentedButtonRow {
            listOf(Res.string.reminder_minutes, Res.string.reminder_hours).forEachIndexed { index, unit ->
                SegmentedButton(
                    selected = isHours == (index == 1),
                    onClick = {
                        isHours = index == 1
                        minutes()?.let(onChange)
                    },
                    shape = SegmentedButtonDefaults.itemShape(index, 2),
                    icon = {},
                ) { Text(stringResource(unit)) }
            }
        }
    }
    if (isError) {
        ErrorText(stringResource(Res.string.reminder_every_error))
    }
}

/** The end of the hours it keeps to. A time before the first one is refused, so it can't run past midnight. */
@Composable
private fun UntilRow(reminder: Reminder, until: LocalTime, onChange: (LocalTime) -> Unit) {
    var isPickingTime by rememberSaveable { mutableStateOf(false) }
    // Another first time can make the refused one fine, so the message goes.
    var isTooEarly by rememberSaveable(reminder.time) { mutableStateOf(false) }
    val is24Hour = rememberTimePickerState().is24hour
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable { isPickingTime = true }.heightIn(min = 48.dp)
            .testTag(ReminderTags.UNTIL_PREFIX + reminder.id),
    ) {
        Text(stringResource(Res.string.reminder_until), modifier = Modifier.weight(1f))
        Text(formatTime(until, is24Hour), style = MaterialTheme.typography.titleMedium)
    }
    if (isTooEarly) ErrorText(stringResource(Res.string.reminder_until_error, formatTime(reminder.time, is24Hour)))
    if (isPickingTime) {
        ReminderTimePicker(
            initial = until,
            onPick = {
                isPickingTime = false
                isTooEarly = it < reminder.time
                if (!isTooEarly) onChange(it)
            },
            onDismiss = { isPickingTime = false },
        )
    }
}

@Composable
private fun ErrorText(text: String) =
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)

private const val MINUTES_PER_HOUR = 60
private const val MAX_EVERY_DIGITS = 3
