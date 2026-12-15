@file:OptIn(ExperimentalMaterial3Api::class)
@file:Suppress("TooManyFunctions") // small composables for the group UI

package com.shivavashi.prana.feature.counter.groups

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.feature.counter.common.formatCount
import com.shivavashi.prana.feature.counter.generated.resources.Res
import com.shivavashi.prana.feature.counter.generated.resources.days_count
import com.shivavashi.prana.feature.counter.generated.resources.group_completed
import com.shivavashi.prana.feature.counter.generated.resources.group_completed_early
import com.shivavashi.prana.feature.counter.generated.resources.group_days_left_pace
import com.shivavashi.prana.feature.counter.generated.resources.group_ended_short
import com.shivavashi.prana.feature.counter.generated.resources.group_japa_line
import com.shivavashi.prana.feature.counter.generated.resources.group_last_day
import com.shivavashi.prana.model.GroupProgress
import kotlinx.datetime.LocalDate
import kotlinx.datetime.format
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.Padding
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val dateFormat = LocalDate.Format {
    day(Padding.NONE)
    chars(" ")
    monthName(MonthNames.ENGLISH_ABBREVIATED)
    chars(" ")
    year()
}

internal fun formatDate(date: LocalDate): String = date.format(dateFormat)

/** "2,700 / 10,000 japa". */
@Composable
internal fun GroupProgress.japaLine(): String =
    stringResource(Res.string.group_japa_line, formatCount(done), formatCount(group.target))

/**
 * The days/pace line. Null when there's nothing to say (no date and not completed),
 * so groups without a target date show only japas.
 */
@Composable
internal fun GroupProgress.statusLine(): String? {
    val days = daysLeft
    return when {
        isCompleted && days != null && days > 0 -> stringResource(Res.string.group_completed_early, days(days))
        isCompleted -> stringResource(Res.string.group_completed)
        days == null -> null
        days < 0 -> stringResource(Res.string.group_ended_short, formatCount(remaining))
        days == 0 -> stringResource(Res.string.group_last_day, formatCount(remaining))
        else -> stringResource(Res.string.group_days_left_pace, days(days), formatCount(dailyPace ?: 0))
    }
}

@Composable
private fun days(n: Int): String = pluralStringResource(Res.plurals.days_count, n, formatCount(n))

@Composable
internal fun statusColor(progress: GroupProgress): Color = when {
    progress.isCompleted -> MaterialTheme.colorScheme.tertiary
    progress.isEnded -> MaterialTheme.colorScheme.error
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

/** Header block for a group in the list. */
@Composable
internal fun GroupHeaderContent(progress: GroupProgress, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            progress.group.name,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        progress.group.description?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(progress.japaLine(), style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { progress.progress },
            color = if (progress.isCompleted) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxWidth(),
        )
        progress.statusLine()?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, style = MaterialTheme.typography.bodySmall, color = statusColor(progress))
        }
    }
}
