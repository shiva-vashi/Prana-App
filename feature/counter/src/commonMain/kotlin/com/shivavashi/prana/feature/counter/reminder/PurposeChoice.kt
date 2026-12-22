package com.shivavashi.prana.feature.counter.reminder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.formatCount
import com.shivavashi.prana.domain.usecase.ReminderItem
import com.shivavashi.prana.domain.usecase.VowDays
import com.shivavashi.prana.feature.counter.generated.resources.Res
import com.shivavashi.prana.feature.counter.generated.resources.action_cancel
import com.shivavashi.prana.feature.counter.generated.resources.reminder_for
import com.shivavashi.prana.feature.counter.generated.resources.reminder_for_any
import com.shivavashi.prana.feature.counter.generated.resources.reminder_for_ended
import com.shivavashi.prana.feature.counter.generated.resources.reminder_for_title
import com.shivavashi.prana.feature.counter.generated.resources.reminder_for_vow
import com.shivavashi.prana.feature.counter.generated.resources.reminder_vow_repeats
import com.shivavashi.prana.feature.counter.generated.resources.reminder_vow_skips
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PurposeChoice(item: ReminderItem, state: ReminderState, onIntent: (ReminderIntent) -> Unit) {
    var isChoosing by rememberSaveable { mutableStateOf(false) }
    val vow = item.vow
    val purpose = when {
        item.isOver -> stringResource(Res.string.reminder_for_ended)
        vow != null -> vowName(vow)
        else -> stringResource(Res.string.reminder_for_any)
    }
    TextButton(
        onClick = { isChoosing = true },
        modifier = Modifier.testTag(ReminderTags.PURPOSE_PREFIX + item.reminder.id),
    ) { Text(stringResource(Res.string.reminder_for, purpose)) }
    if (isChoosing) {
        PurposeDialog(
            vowId = item.reminder.vowId,
            state = state,
            onChoose = {
                isChoosing = false
                onIntent(ReminderIntent.SetVow(item.reminder.id, it))
            },
            onDismiss = { isChoosing = false },
        )
    }
}

@Composable
private fun vowName(vow: VowDays) =
    stringResource(Res.string.reminder_for_vow, vow.title, formatCount(vow.vow.dailyAmount))

@Composable
private fun PurposeDialog(vowId: Long?, state: ReminderState, onChoose: (Long?) -> Unit, onDismiss: () -> Unit) {
    val note = if (state.skipsKeptDays) Res.string.reminder_vow_skips else Res.string.reminder_vow_repeats
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.reminder_for_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Column(Modifier.selectableGroup()) {
                    PurposeRow(stringResource(Res.string.reminder_for_any), vowId == null) { onChoose(null) }
                    state.vows.forEach { vow ->
                        PurposeRow(vowName(vow), vowId == vow.vow.id) { onChoose(vow.vow.id) }
                    }
                }
                Text(stringResource(note), style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}

@Composable
private fun PurposeRow(label: String, isSelected: Boolean, onSelect: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onSelect)
            .padding(vertical = 12.dp),
    ) {
        RadioButton(selected = isSelected, onClick = null)
        Text(label)
    }
}
