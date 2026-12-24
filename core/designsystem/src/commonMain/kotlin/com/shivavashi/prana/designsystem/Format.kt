package com.shivavashi.prana.designsystem

import androidx.compose.runtime.Composable
import com.shivavashi.prana.designsystem.generated.resources.Res
import com.shivavashi.prana.designsystem.generated.resources.date_day
import com.shivavashi.prana.designsystem.generated.resources.days_count
import com.shivavashi.prana.designsystem.generated.resources.month_1
import com.shivavashi.prana.designsystem.generated.resources.month_10
import com.shivavashi.prana.designsystem.generated.resources.month_11
import com.shivavashi.prana.designsystem.generated.resources.month_12
import com.shivavashi.prana.designsystem.generated.resources.month_2
import com.shivavashi.prana.designsystem.generated.resources.month_3
import com.shivavashi.prana.designsystem.generated.resources.month_4
import com.shivavashi.prana.designsystem.generated.resources.month_5
import com.shivavashi.prana.designsystem.generated.resources.month_6
import com.shivavashi.prana.designsystem.generated.resources.month_7
import com.shivavashi.prana.designsystem.generated.resources.month_8
import com.shivavashi.prana.designsystem.generated.resources.month_9
import com.shivavashi.prana.designsystem.generated.resources.time_am
import com.shivavashi.prana.designsystem.generated.resources.time_pm
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.absoluteValue
import kotlin.math.ceil
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** 1080 -> "1,080", -5 -> "−5". */
fun formatCount(value: Int): String = formatCount(value.toLong())

fun formatCount(value: Long): String {
    val digits = value.absoluteValue.toString()
    val grouped = digits.reversed().chunked(GROUP).joinToString(",").reversed()
    return if (value < 0) "−$grouped" else grouped
}

/** [part] of [whole] as "53%", rounded down so that 100% means done. A Float would turn some into one less. */
fun formatPercent(part: Long, whole: Int): String =
    "${(part * PERCENT / whole.coerceAtLeast(1)).coerceAtMost(PERCENT)}%"

/** "1 day" or "1,080 days", in the app's language. */
@Composable
fun formatDays(count: Int): String = pluralStringResource(Res.plurals.days_count, count, formatCount(count))

/** "3 Nov 2026", in the app's language. */
@Composable
fun formatDay(day: LocalDate): String =
    stringResource(Res.string.date_day, day.day.toString(), formatMonth(day.month), day.year.toString())

/** "Nov", in the app's language. */
@Composable
fun formatMonth(month: Month): String = stringResource(months[month.ordinal])

/** "4:05", rounded up so it reaches 0:00 only at the end. */
fun formatClock(time: Duration): String {
    val total = ceil(time / 1.seconds).toInt()
    return "${total / SECONDS}:${(total % SECONDS).toString().padStart(2, '0')}"
}

/** "18:05" or "6:05 PM"; midnight is "12:00 AM". */
@Composable
fun formatTime(time: LocalTime, is24Hour: Boolean): String {
    val minute = time.minute.toString().padStart(2, '0')
    if (is24Hour) return "${time.hour.toString().padStart(2, '0')}:$minute"
    val hour = (time.hour + HALF_DAY - 1) % HALF_DAY + 1
    return stringResource(if (time.hour < HALF_DAY) Res.string.time_am else Res.string.time_pm, "$hour:$minute")
}

private val months = listOf(
    Res.string.month_1,
    Res.string.month_2,
    Res.string.month_3,
    Res.string.month_4,
    Res.string.month_5,
    Res.string.month_6,
    Res.string.month_7,
    Res.string.month_8,
    Res.string.month_9,
    Res.string.month_10,
    Res.string.month_11,
    Res.string.month_12,
)

private const val GROUP = 3
private const val PERCENT = 100L
private const val SECONDS = 60
private const val HALF_DAY = 12
