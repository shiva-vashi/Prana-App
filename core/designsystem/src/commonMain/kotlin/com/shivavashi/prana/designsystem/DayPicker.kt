@file:OptIn(ExperimentalMaterial3Api::class)

package com.shivavashi.prana.designsystem

import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import com.shivavashi.prana.designsystem.generated.resources.Res
import com.shivavashi.prana.designsystem.generated.resources.action_cancel
import com.shivavashi.prana.designsystem.generated.resources.action_ok
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/** A calendar to pick one day, only one of [allowed] if that is given. */
@Composable
fun DayPicker(
    initial: LocalDate?,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    allowed: ClosedRange<LocalDate>? = null,
) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial?.atStartOfDayIn(TimeZone.UTC)?.toEpochMilliseconds(),
        yearRange = allowed?.let { it.start.year..it.endInclusive.year } ?: DatePickerDefaults.YearRange,
        selectableDates = allowed?.let(::DaysIn) ?: DatePickerDefaults.AllDates,
    )
    val picked = state.selectedDateMillis?.toDay()
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            // Typed dates can be any.
            TextButton(
                onClick = { picked?.let(onPick) },
                enabled = picked != null && (allowed == null || picked in allowed),
            ) { Text(stringResource(Res.string.action_ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    ) { DatePicker(state) }
}

private class DaysIn(private val days: ClosedRange<LocalDate>) : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis.toDay() in days
    override fun isSelectableYear(year: Int) = year in days.start.year..days.endInclusive.year
}

private fun Long.toDay(): LocalDate = Instant.fromEpochMilliseconds(this).toLocalDateTime(TimeZone.UTC).date
