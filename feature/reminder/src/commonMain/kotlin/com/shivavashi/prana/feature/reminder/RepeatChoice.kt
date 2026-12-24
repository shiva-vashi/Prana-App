@file:OptIn(ExperimentalMaterial3Api::class)

package com.shivavashi.prana.feature.reminder

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.ChoiceBar
import com.shivavashi.prana.designsystem.PranaTextField
import com.shivavashi.prana.designsystem.SmallHint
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
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Once a day, or again every so many minutes or hours up to a time. [onValid] gets whether what is typed makes sense.
 */
@Composable
internal fun RepeatChoice(
    reminder: Reminder,
    limitsRepeats: Boolean,
    onValid: (Boolean) -> Unit,
    onChange: (ReminderRepeat?) -> Unit,
) {
    SwitchRow(
        stringResource(Res.string.reminder_repeat),
        checked = reminder.repeat != null,
        tag = ReminderTags.REPEAT_PREFIX + reminder.id,
    ) { onChange(if (it) ReminderRepeat.startingAt(reminder.time) else null) }
    val repeat = reminder.repeat ?: return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(horizontal = 16.dp)) {
        EveryField(reminder.id, repeat.everyMinutes, onValid) { onChange(repeat.copy(everyMinutes = it)) }
        UntilRow(reminder, repeat.until) { onChange(repeat.copy(until = it)) }
        SmallHint(timesText(reminder, repeat))
        if (limitsRepeats) SmallHint(stringResource(Res.string.reminder_repeat_limited))
    }
}

/** "16 times a day, from 6:00 AM to 9:00 PM" */
@Composable
internal fun timesText(reminder: Reminder, repeat: ReminderRepeat): String {
    val is24Hour = rememberTimePickerState().is24hour
    val times = reminder.minutes.size
    return pluralStringResource(
        Res.plurals.reminder_times,
        times,
        times.toString(),
        formatTime(reminder.time, is24Hour),
        formatTime(repeat.until, is24Hour),
    )
}

/** A number of minutes or hours. It counts as soon as it makes sense, and until then says what would. */
@Composable
private fun EveryField(id: Long, everyMinutes: Int, onValid: (Boolean) -> Unit, onChange: (Int) -> Unit) {
    var isHours by rememberSaveable { mutableStateOf(everyMinutes % MINUTES_PER_HOUR == 0) }
    var text by rememberSaveable {
        mutableStateOf((if (isHours) everyMinutes / MINUTES_PER_HOUR else everyMinutes).toString())
    }
    fun minutes() = text.toIntOrNull()?.let { if (isHours) it * MINUTES_PER_HOUR else it }?.takeIf {
        it in
            REPEAT_MINUTES
    }
    val isError = minutes() == null
    DisposableEffect(isError) {
        onValid(!isError)
        // Without the field there is nothing wrong.
        onDispose { onValid(true) }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PranaTextField(
            value = text,
            onValueChange = { typed ->
                text = typedDigits(typed, MAX_EVERY_DIGITS)
                minutes()?.let(onChange)
            },
            label = stringResource(Res.string.reminder_every),
            isError = isError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f).testTag(ReminderTags.EVERY_PREFIX + id),
        )
        ChoiceBar(
            listOf(false, true),
            isHours,
            onSelect = {
                isHours = it
                minutes()?.let(onChange)
            },
            modifier = Modifier.weight(1f),
        ) { stringResource(if (it) Res.string.reminder_hours else Res.string.reminder_minutes) }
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
