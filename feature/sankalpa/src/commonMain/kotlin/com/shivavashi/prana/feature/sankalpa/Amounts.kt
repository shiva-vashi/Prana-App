package com.shivavashi.prana.feature.sankalpa

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.DialogAction
import com.shivavashi.prana.designsystem.NumberField
import com.shivavashi.prana.designsystem.PranaDialog
import com.shivavashi.prana.designsystem.SmallHint
import com.shivavashi.prana.designsystem.formatCount
import com.shivavashi.prana.designsystem.formatDay
import com.shivavashi.prana.feature.sankalpa.generated.resources.Res
import com.shivavashi.prana.feature.sankalpa.generated.resources.action_save
import com.shivavashi.prana.feature.sankalpa.generated.resources.amount_add
import com.shivavashi.prana.feature.sankalpa.generated.resources.amount_add_title
import com.shivavashi.prana.feature.sankalpa.generated.resources.amount_add_to
import com.shivavashi.prana.feature.sankalpa.generated.resources.amount_day_change
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_amount_left
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_pace
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_today
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_yesterday
import com.shivavashi.prana.model.MAX_GROUP_TARGET
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.typedDigits
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import org.jetbrains.compose.resources.stringResource

/** The targets that are a number, in the Today tab. Japa counts by itself; to the others the user adds here. */
@Composable
internal fun Numbers(vows: List<ActiveVow>, onIntent: (SankalpaIntent) -> Unit) = Card(Modifier.fillMaxWidth()) {
    vows.forEachIndexed { index, active ->
        if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(active.vow.name, style = MaterialTheme.typography.bodyLarge)
                SmallHint(amountText(active.vow))
            }
            if (active.vow.target?.countsJapa == true) {
                active.pace()?.let { SmallHint(stringResource(Res.string.vow_pace, formatCount(it))) }
            } else {
                AddButton(active, stringResource(Res.string.amount_add), onIntent)
            }
        }
    }
}

/** What is left, how much that is a day, and what was added on the days that can still be corrected. */
@Composable
internal fun NumberDetails(active: ActiveVow, onIntent: (SankalpaIntent) -> Unit) {
    val (vow, _, today) = active
    Text(amountText(vow))
    ShareBar(vow.share.toFloat())
    active.pace()?.let {
        SmallHint(stringResource(Res.string.vow_amount_left, formatCount(active.left), formatCount(it)))
    }
    if (vow.target?.countsJapa == true) return
    active.openDays().forEach { day ->
        AmountRow(
            vow,
            day,
            stringResource(
                if (day ==
                    today
                ) {
                    Res.string.vow_today
                } else {
                    Res.string.vow_yesterday
                },
            ),
            onIntent,
        )
    }
    if (active.openDays().isNotEmpty()) {
        AddButton(active, stringResource(Res.string.amount_add_title, unitText(vow)), onIntent)
    }
}

/** What is left of the target. */
private val ActiveVow.left: Long get() = ((vow.target?.amount ?: 0) - vow.total).coerceAtLeast(0)

/** How much of it a day, or null when there is nothing left or it isn't running. */
private fun ActiveVow.pace(): Long? {
    val days = today.daysUntil(progress.lastDay) + 1
    return if (left > 0 && days > 0 && today >= vow.startDay) perDay(left, days) else null
}

/** Today and yesterday, as far as they belong to the vow. */
private fun ActiveVow.openDays(): List<LocalDate> =
    listOf(today, today.minus(1, DateTimeUnit.DAY)).filter { day -> progress.openTurns.any { day in it } }

/** Adds to today, or to the last day if that was yesterday. */
@Composable
private fun AddButton(active: ActiveVow, label: String, onIntent: (SankalpaIntent) -> Unit) {
    val (vow) = active
    val day = active.openDays().firstOrNull() ?: return
    var isAdding by rememberSaveable { mutableStateOf(false) }
    val description = stringResource(Res.string.amount_add_to, vow.name)
    TextButton(
        onClick = { isAdding = true },
        contentPadding = PaddingValues(),
        modifier = Modifier
            .testTag(SankalpaTags.ADD_AMOUNT_PREFIX + vow.id)
            .semantics { contentDescription = description },
    ) { Text("+ $label") }
    if (isAdding) {
        AmountDialog(
            title = stringResource(Res.string.amount_add_title, unitText(vow)),
            unit = unitText(vow),
            confirm = stringResource(Res.string.amount_add),
            initial = null,
            onSave = { added ->
                // Both are at most the largest target, so the sum fits.
                val sum = (vow.amounts[day] ?: 0) + added
                onIntent(SankalpaIntent.SetAmount(vow, day, sum.coerceAtMost(MAX_GROUP_TARGET)))
                isAdding = false
            },
            onDismiss = { isAdding = false },
        )
    }
}

/** What was added on [day]. Tapping it corrects that. */
@Composable
private fun AmountRow(vow: Vow, day: LocalDate, label: String, onIntent: (SankalpaIntent) -> Unit) {
    var isEditing by rememberSaveable { mutableStateOf(false) }
    val amount = vow.amounts[day] ?: 0
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(Res.string.amount_day_change), role = Role.Button) {
                isEditing = true
            }
            .testTag(SankalpaTags.amountOf(vow.id, day))
            .heightIn(min = 48.dp),
    ) {
        Text(label, Modifier.weight(1f))
        Text(formatCount(amount), color = MaterialTheme.colorScheme.primary)
    }
    if (isEditing) {
        AmountDialog(
            title = formatDay(day),
            unit = unitText(vow),
            confirm = stringResource(Res.string.action_save),
            initial = amount,
            onSave = {
                onIntent(SankalpaIntent.SetAmount(vow, day, it))
                isEditing = false
            },
            onDismiss = { isEditing = false },
        )
    }
}

/** One number. Without an [initial] one it is something to add, so it can't be 0. */
@Composable
private fun AmountDialog(
    title: String,
    unit: String,
    confirm: String,
    initial: Int?,
    onSave: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var typed by rememberSaveable { mutableStateOf(initial?.toString().orEmpty()) }
    val number = typed.toIntOrNull()?.takeIf { initial != null || it > 0 }
    PranaDialog(
        title = title,
        onDismiss = onDismiss,
        confirm = DialogAction(confirm, SankalpaTags.SAVE_AMOUNT, isEnabled = number != null) {
            number?.let(onSave)
        },
    ) {
        NumberField(
            value = typed,
            onValueChange = { typed = typedDigits(it, MAX_DIGITS) },
            label = unit,
            modifier = Modifier.testTag(SankalpaTags.AMOUNT),
        )
    }
}

/** Those of [MAX_GROUP_TARGET]. */
private const val MAX_DIGITS = 8
