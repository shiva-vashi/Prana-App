package com.shivavashi.prana.feature.counter.common

import androidx.compose.runtime.Composable
import com.shivavashi.prana.designsystem.formatDay
import com.shivavashi.prana.feature.counter.generated.resources.Res
import com.shivavashi.prana.feature.counter.generated.resources.count_started
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/** "Started 3 Nov 2026". */
@Composable
internal fun formatStarted(instant: Instant, zone: TimeZone = TimeZone.currentSystemDefault()): String =
    stringResource(Res.string.count_started, formatDay(instant.toLocalDateTime(zone).date))

private val titleFormat = LocalDateTime.Format {
    date(LocalDate.Formats.ISO)
    char('T')
    hour()
    char(':')
    minute()
}

/**
 * Default title for a new count: the moment it's made ("2026-11-27T14:05"), or with "_1", "_2"…
 * appended in the rare case that title is already taken (case-insensitive).
 */
internal fun defaultCountTitle(now: LocalDateTime, existing: Collection<String>): String {
    val base = now.format(titleFormat)
    val taken = existing.map { it.trim().lowercase() }.toSet()
    if (base.lowercase() !in taken) return base
    return generateSequence(1) { it + 1 }.map { "${base}_$it" }.first { it.lowercase() !in taken }
}
