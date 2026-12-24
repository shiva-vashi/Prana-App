package com.shivavashi.prana.feature.sankalpa

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.PranaIcons
import com.shivavashi.prana.designsystem.SmallHint
import com.shivavashi.prana.designsystem.formatDay
import com.shivavashi.prana.designsystem.formatWeekdays
import com.shivavashi.prana.feature.sankalpa.generated.resources.Res
import com.shivavashi.prana.feature.sankalpa.generated.resources.form_by
import com.shivavashi.prana.feature.sankalpa.generated.resources.form_every_day
import com.shivavashi.prana.feature.sankalpa.generated.resources.form_month_any
import com.shivavashi.prana.feature.sankalpa.generated.resources.form_month_day
import com.shivavashi.prana.feature.sankalpa.generated.resources.form_unfinished
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_days
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_months
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_weeks
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_starts
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowRhythm
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.stringResource

/**
 * Opens a part of the form. It has the [title] and the [summary] of what is chosen, or without one that something is
 * missing.
 */
@Composable
internal fun FormRow(title: String, summary: String?, tag: String, onOpen: () -> Unit) {
    val focus = LocalFocusManager.current
    Card(Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) {
                    // A field of the page would open the keyboard again when the part closes.
                    focus.clearFocus()
                    onOpen()
                }
                .testTag(tag)
                .heightIn(min = 56.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                Summary(summary)
            }
            Icon(PranaIcons.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun Summary(summary: String?) {
    if (summary != null) {
        SmallHint(summary)
    } else {
        ErrorText(stringResource(Res.string.form_unfinished))
    }
}

@Composable
internal fun ErrorText(text: String) =
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)

/** The actions so far, or null without any. */
internal fun actionsSummary(actions: List<String>): String? =
    actions.filter { it.isNotBlank() }.joinToString { it.trim() }.ifEmpty { null }

/** "Mon, Thu · 16 weeks", and when it starts if that isn't today; null while something is missing. */
@Composable
internal fun rhythmSummary(state: NewVowState, today: LocalDate): String? {
    // The name and the actions are other parts of the form.
    val vow = state.copy(name = "-", actions = listOf("-")).toVow(today) ?: return null
    val start = if (vow.startDay > today) stringResource(Res.string.vow_starts, formatDay(vow.startDay)) else null
    return (rhythmParts(vow) + start).filterNotNull().joinToString(" · ")
}

@Composable
private fun rhythmParts(vow: Vow): List<String> {
    val length = vow.length.toString()
    return when (val rhythm = vow.rhythm) {
        VowRhythm.Daily -> listOf(
            stringResource(Res.string.form_every_day),
            stringResource(Res.string.new_days, length),
        )
        is VowRhythm.Weekly -> listOf(formatWeekdays(rhythm.days), stringResource(Res.string.new_weeks, length))
        is VowRhythm.Monthly -> listOf(
            rhythm.day?.let { stringResource(Res.string.form_month_day, it.toString()) }
                ?: stringResource(Res.string.form_month_any),
            stringResource(Res.string.new_months, length),
        )
        is VowRhythm.Once -> {
            val lastDay = formatDay(vow.startDay.plus(vow.length - 1, DateTimeUnit.DAY))
            listOfNotNull(targetText(vow).takeIf { vow.target != null }, stringResource(Res.string.form_by, lastDay))
        }
    }
}
