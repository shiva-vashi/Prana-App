package com.shivavashi.prana.feature.sankalpa

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.ChoiceBar
import com.shivavashi.prana.designsystem.DayPicker
import com.shivavashi.prana.designsystem.NumberField
import com.shivavashi.prana.designsystem.PranaTextField
import com.shivavashi.prana.designsystem.RowGroup
import com.shivavashi.prana.designsystem.SectionHeader
import com.shivavashi.prana.designsystem.SmallHint
import com.shivavashi.prana.designsystem.WeekdayButtons
import com.shivavashi.prana.designsystem.formatCount
import com.shivavashi.prana.designsystem.formatDay
import com.shivavashi.prana.designsystem.formatDays
import com.shivavashi.prana.feature.sankalpa.generated.resources.Res
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_amount
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_choose_day
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_counts_japa
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_counts_japa_sub
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_first_day
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_last_day
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_last_day_error
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_month_any
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_month_day
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_month_header
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_month_hint
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_month_set
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_number_error
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_rhythm_date
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_rhythm_day
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_rhythm_month
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_rhythm_week
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_target_header
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_target_number
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_target_once
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_unit
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_unit_hint
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_weekdays_header
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_pace
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_today
import com.shivavashi.prana.model.MAX_VOW_DATE_DAYS
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.stringResource

/** How often, and what only that choice needs. */
@Composable
internal fun RhythmFields(terms: VowTerms, onChange: (VowTerms) -> Unit) {
    ChoiceBar(
        RhythmChoice.entries,
        terms.choice,
        onSelect = { onChange(terms.copy(choice = it)) },
        tag = { SankalpaTags.RHYTHM_PREFIX + it },
    ) { stringResource(it.label()) }
    when (terms.choice) {
        RhythmChoice.DAY -> Unit
        RhythmChoice.WEEK -> {
            SectionHeader(stringResource(Res.string.new_weekdays_header))
            WeekdayButtons(
                terms.weekdays,
                onToggle = {
                    val days = if (it in terms.weekdays) terms.weekdays - it else terms.weekdays + it
                    onChange(terms.copy(weekdays = days))
                },
                tag = { SankalpaTags.WEEKDAY_PREFIX + it },
            )
        }
        RhythmChoice.MONTH -> MonthFields(terms, onChange)
        RhythmChoice.DATE -> TargetFields(terms, onChange)
    }
}

fun RhythmChoice.label() = when (this) {
    RhythmChoice.DAY -> Res.string.new_rhythm_day
    RhythmChoice.WEEK -> Res.string.new_rhythm_week
    RhythmChoice.MONTH -> Res.string.new_rhythm_month
    RhythmChoice.DATE -> Res.string.new_rhythm_date
}

@Composable
fun MonthFields(terms: VowTerms, onChange: (VowTerms) -> Unit) {
    SectionHeader(stringResource(Res.string.new_month_header))
    ChoiceBar(
        listOf(false, true),
        terms.hasMonthDay,
        onSelect = { onChange(terms.copy(hasMonthDay = it)) },
        tag = { SankalpaTags.MONTH_PREFIX + it },
    ) { stringResource(if (it) Res.string.new_month_set else Res.string.new_month_any) }
    if (!terms.hasMonthDay) return
    NumberField(
        value = terms.monthDay,
        onValueChange = { onChange(terms.copy(monthDay = it)) },
        label = stringResource(Res.string.new_month_day),
        // An empty field hasn't been filled in yet.
        error = stringResource(Res.string.new_number_error, MAX_MONTH_DAY.toString())
            .takeIf { terms.monthDay.isNotEmpty() && terms.monthDayNumber == null },
        modifier = Modifier.testTag(SankalpaTags.MONTH_DAY),
    )
    SmallHint(stringResource(Res.string.new_month_hint))
}

@Composable
fun TargetFields(terms: VowTerms, onChange: (VowTerms) -> Unit) {
    SectionHeader(stringResource(Res.string.new_target_header))
    ChoiceBar(
        listOf(false, true),
        terms.hasTarget,
        onSelect = { onChange(terms.copy(hasTarget = it)) },
        tag = { SankalpaTags.TARGET_PREFIX + it },
    ) { stringResource(if (it) Res.string.new_target_number else Res.string.new_target_once) }
    if (!terms.hasTarget) return
    NumberField(
        value = terms.amount,
        onValueChange = { onChange(terms.copy(amount = it)) },
        label = stringResource(Res.string.new_amount),
        modifier = Modifier.testTag(SankalpaTags.TARGET_AMOUNT),
    )
    if (!terms.countsJapa) {
        PranaTextField(
            value = terms.unit,
            onValueChange = { onChange(terms.copy(unit = it)) },
            label = stringResource(Res.string.new_unit),
            supportingText = stringResource(Res.string.new_unit_hint),
            modifier = Modifier.fillMaxWidth().testTag(SankalpaTags.UNIT),
        )
    }
    RowGroup({
        ExplainedSwitch(
            label = stringResource(Res.string.new_counts_japa),
            explanation = stringResource(Res.string.new_counts_japa_sub),
            checked = terms.countsJapa,
            tag = SankalpaTags.COUNTS_JAPA,
            onChange = { onChange(terms.copy(countsJapa = it)) },
        )
    })
}

/** The first day, and with a date the last one. Tapping one opens a calendar. */
@Composable
internal fun DayRows(
    terms: VowTerms,
    today: LocalDate,
    onChange: (VowTerms) -> Unit,
    start: LocalDate = terms.startDay(today),
    /** What there is already of the number, for a vow under way. */
    total: Long = 0,
) {
    var isPickingFirst by rememberSaveable { mutableStateOf(false) }
    var isPickingLast by rememberSaveable { mutableStateOf(false) }
    val isByDate = terms.choice == RhythmChoice.DATE
    val first = if (start == today) stringResource(Res.string.vow_today) else formatDay(start)
    val last = terms.lastDay?.let { formatDay(it) } ?: stringResource(Res.string.new_choose_day)
    RowGroup(
        { DayRow(stringResource(Res.string.new_first_day), first, SankalpaTags.FIRST_DAY) { isPickingFirst = true } },
        if (isByDate) {
            { DayRow(stringResource(Res.string.new_last_day), last, SankalpaTags.LAST_DAY) { isPickingLast = true } }
        } else {
            null
        },
    )
    // The days that are left.
    val days = if (isByDate) terms.daysFrom(maxOf(start, today)) else null
    if (days != null) {
        val amount = terms.amountNumber?.takeIf { terms.hasTarget }?.let { it - total }?.takeIf { it > 0 }
        SmallHint(
            amount?.let { stringResource(Res.string.vow_pace, formatCount(perDay(it, days))) }
                ?: formatDays(days),
        )
    }
    if (terms.isLastDayWrong(today, start)) {
        ErrorText(stringResource(Res.string.new_last_day_error, formatCount(MAX_VOW_DATE_DAYS)))
    }
    if (isPickingFirst) {
        DayPicker(
            // A day that has passed can't be chosen again.
            initial = start.takeIf { it >= today },
            allowed = today..today.plus(MAX_VOW_DATE_DAYS, DateTimeUnit.DAY),
            onPick = {
                onChange(terms.startingOn(it, today))
                isPickingFirst = false
            },
            onDismiss = { isPickingFirst = false },
        )
    }
    if (isPickingLast) {
        DayPicker(
            initial = terms.lastDay.takeIf { !terms.isLastDayWrong(today, start) },
            allowed = maxOf(start, today)..start.plus(MAX_VOW_DATE_DAYS - 1, DateTimeUnit.DAY),
            onPick = {
                onChange(terms.copy(lastDay = it))
                isPickingLast = false
            },
            onDismiss = { isPickingLast = false },
        )
    }
}

@Composable
fun DayRow(label: String, value: String, tag: String, onClick: () -> Unit) = Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    modifier = Modifier
        .fillMaxWidth()
        .clickable(role = Role.Button, onClick = onClick)
        .testTag(tag)
        .heightIn(min = 48.dp)
        .padding(horizontal = 16.dp, vertical = 10.dp),
) {
    Text(label, Modifier.weight(1f))
    Text(value, color = MaterialTheme.colorScheme.primary)
}
