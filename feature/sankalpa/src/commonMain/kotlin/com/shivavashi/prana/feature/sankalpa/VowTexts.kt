package com.shivavashi.prana.feature.sankalpa

import androidx.compose.runtime.Composable
import com.shivavashi.prana.designsystem.formatCount
import com.shivavashi.prana.designsystem.formatDay
import com.shivavashi.prana.designsystem.formatWeekdays
import com.shivavashi.prana.feature.sankalpa.generated.resources.Res
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_amount
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_day
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_japa
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_last_day
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_left
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_month
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_percent
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_share_kept
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_share_once
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_share_text
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_starts
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_terms
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_terms_month
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_terms_month_day
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_terms_once
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_terms_week
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_week
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowRhythm
import com.shivavashi.prana.model.turnCount
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** How far an active vow is, in its own terms: "Week 5 of 16", "72 days left" or "27%". */
@Composable
internal fun statusText(active: ActiveVow): String {
    val (vow, progress, today) = active
    if (today < vow.startDay) return stringResource(Res.string.vow_starts, formatDay(vow.startDay))
    val number = progress.number.toString()
    val length = vow.length.toString()
    return when (vow.rhythm) {
        VowRhythm.Daily -> stringResource(Res.string.vow_day, number, length)
        is VowRhythm.Weekly -> stringResource(Res.string.vow_week, number, length)
        is VowRhythm.Monthly -> stringResource(Res.string.vow_month, number, length)
        is VowRhythm.Once -> when {
            vow.target != null -> stringResource(Res.string.vow_percent, (vow.share * PERCENT).toInt().toString())
            else -> daysLeftText(today, progress.lastDay)
        }
    }
}

/** "7 days left", or on and after the last day which one that is. */
@Composable
internal fun daysLeftText(today: LocalDate, lastDay: LocalDate): String {
    val days = today.daysUntil(lastDay)
    return if (days > 0) {
        pluralStringResource(Res.plurals.vow_left, days, formatCount(days))
    } else {
        stringResource(Res.string.vow_last_day, formatDay(lastDay))
    }
}

/** What there is of the target, 0 to 1. */
internal val Vow.share: Double get() = target?.let { (total.toDouble() / it.amount).coerceAtMost(1.0) } ?: 0.0

/** "232 of 700 verses" */
@Composable
internal fun amountText(vow: Vow): String =
    stringResource(Res.string.vow_amount, formatCount(vow.total), formatCount(vow.target?.amount ?: 0), unitText(vow))

/** "700 verses" */
@Composable
internal fun targetText(vow: Vow): String = "${formatCount(vow.target?.amount ?: 0)} ${unitText(vow)}"

/** What is counted for the target: the user's word, or japa in the app's language. */
@Composable
internal fun unitText(vow: Vow): String =
    if (vow.target?.countsJapa == true) stringResource(Res.string.vow_japa) else vow.actions.first()

/** What is still to do each day to reach [amount] in that many [days], rounded up. */
internal fun perDay(amount: Long, days: Int): Long = (amount + days - 1) / days

/** How often and how long, above the actions of a closed vow. */
@Composable
internal fun termsText(vow: Vow): String {
    val length = vow.length.toString()
    return when (val rhythm = vow.rhythm) {
        VowRhythm.Daily -> stringResource(Res.string.vow_terms, length)
        is VowRhythm.Weekly -> stringResource(Res.string.vow_terms_week, length, formatWeekdays(rhythm.days))
        is VowRhythm.Monthly -> rhythm.day?.let {
            stringResource(Res.string.vow_terms_month_day, length, it.toString())
        }
            ?: stringResource(Res.string.vow_terms_month, length)
        is VowRhythm.Once -> {
            val lastDay = vow.startDay.plus(vow.length - 1, DateTimeUnit.DAY)
            stringResource(Res.string.vow_terms_once, formatDay(lastDay))
        }
    }
}

/** The intention and the actions are private, so they aren't shared. */
@Composable
internal fun shareText(vow: Vow): String = when (vow.rhythm) {
    VowRhythm.Daily ->
        stringResource(Res.string.vow_share_text, vow.name, vow.length.toString(), vow.keptDays.toString())
    is VowRhythm.Once -> stringResource(Res.string.vow_share_once, vow.name)
    else ->
        stringResource(Res.string.vow_share_kept, vow.name, vow.keptDays.toString(), vow.turnCount.toString())
}

private const val PERCENT = 100
