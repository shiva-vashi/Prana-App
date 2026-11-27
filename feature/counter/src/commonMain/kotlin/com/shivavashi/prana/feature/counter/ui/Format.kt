package com.shivavashi.prana.feature.counter.ui

import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.Padding
import kotlinx.datetime.toLocalDateTime
import kotlin.math.absoluteValue

/** 1080 -> "1,080", -5 -> "−5". */
internal fun formatCount(value: Int): String {
    val digits = value.absoluteValue.toString()
    val grouped = digits.reversed().chunked(GROUP).joinToString(",").reversed()
    return if (value < 0) "−$grouped" else grouped
}

private val startedFormat = LocalDate.Format {
    dayOfMonth(Padding.NONE)
    chars(" ")
    monthName(MonthNames.ENGLISH_ABBREVIATED)
    chars(" ")
    year()
}

/** "Started 3 Nov 2026". */
internal fun formatStarted(instant: Instant, zone: TimeZone = TimeZone.currentSystemDefault()): String =
    "Started " + instant.toLocalDateTime(zone).date.format(startedFormat)

private const val GROUP = 3
