package com.shivavashi.prana.designsystem

import kotlinx.datetime.LocalDate
import kotlinx.datetime.format
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.Padding
import kotlinx.datetime.format.char
import kotlin.math.absoluteValue

/** 1080 -> "1,080", -5 -> "−5". */
fun formatCount(value: Int): String = formatCount(value.toLong())

fun formatCount(value: Long): String {
    val digits = value.absoluteValue.toString()
    val grouped = digits.reversed().chunked(GROUP).joinToString(",").reversed()
    return if (value < 0) "−$grouped" else grouped
}

/** "3 Nov 2026". */
fun formatDay(day: LocalDate): String = day.format(dayFormat)

private val dayFormat = LocalDate.Format {
    day(Padding.NONE)
    char(' ')
    monthName(MonthNames.ENGLISH_ABBREVIATED)
    char(' ')
    year()
}

private const val GROUP = 3
