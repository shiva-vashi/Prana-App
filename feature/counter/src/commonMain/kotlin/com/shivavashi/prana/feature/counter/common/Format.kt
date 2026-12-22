package com.shivavashi.prana.feature.counter.common

import androidx.compose.runtime.Composable
import com.shivavashi.prana.feature.counter.generated.resources.Res
import com.shivavashi.prana.feature.counter.generated.resources.count_started
import com.shivavashi.prana.feature.counter.generated.resources.time_am
import com.shivavashi.prana.feature.counter.generated.resources.time_pm
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.Padding
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.math.absoluteValue
import kotlin.time.Instant

/** 1080 -> "1,080", -5 -> "−5". */
internal fun formatCount(value: Int): String {
    val digits = value.absoluteValue.toString()
    val grouped = digits.reversed().chunked(GROUP).joinToString(",").reversed()
    return if (value < 0) "−$grouped" else grouped
}

private val startedFormat = LocalDate.Format {
    day(Padding.NONE)
    chars(" ")
    monthName(MonthNames.ENGLISH_ABBREVIATED)
    chars(" ")
    year()
}

/** "Started 3 Nov 2026". */
@Composable
internal fun formatStarted(instant: Instant, zone: TimeZone = TimeZone.currentSystemDefault()): String =
    stringResource(Res.string.count_started, instant.toLocalDateTime(zone).date.format(startedFormat))

/** "18:05" or "6:05 PM"; midnight is "12:00 AM". */
@Composable
internal fun formatTime(time: LocalTime, is24Hour: Boolean): String {
    val minute = time.minute.toString().padStart(2, '0')
    if (is24Hour) return "${time.hour.toString().padStart(2, '0')}:$minute"
    val hour = (time.hour + HALF_DAY - 1) % HALF_DAY + 1
    return stringResource(if (time.hour < HALF_DAY) Res.string.time_am else Res.string.time_pm, "$hour:$minute")
}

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

private const val GROUP = 3
private const val HALF_DAY = 12
