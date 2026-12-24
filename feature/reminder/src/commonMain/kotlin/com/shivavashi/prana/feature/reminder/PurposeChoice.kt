package com.shivavashi.prana.feature.reminder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.PranaDialog
import com.shivavashi.prana.designsystem.Tick
import com.shivavashi.prana.domain.usecase.ReminderItem
import com.shivavashi.prana.feature.reminder.generated.resources.Res
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_for
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_for_any
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_for_ended
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_for_title
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_vow_repeats
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_vow_skips
import com.shivavashi.prana.model.Reminder
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PurposeChoice(
    draft: Reminder,
    item: ReminderItem,
    state: ReminderState,
    onIntent: (ReminderIntent) -> Unit,
) {
    var isChoosing by rememberSaveable { mutableStateOf(false) }
    TextButton(
        onClick = { isChoosing = true },
        contentPadding = PaddingValues(),
        modifier = Modifier.testTag(ReminderTags.PURPOSE_PREFIX + draft.id),
    ) { Text(purposeText(draft, item, state)) }
    if (isChoosing) {
        PurposeDialog(
            vowId = draft.vowId,
            state = state,
            onChoose = {
                isChoosing = false
                onIntent(ReminderIntent.SetVow(it))
            },
            onDismiss = { isChoosing = false },
        )
    }
}

/** What [reminder] is for. It is [item]'s, perhaps with changes. */
@Composable
internal fun purposeText(reminder: Reminder, item: ReminderItem, state: ReminderState): String {
    val vow = state.vows.find { it.id == reminder.vowId }
    val isOver = item.isOver && reminder.vowId == item.reminder.vowId
    val purpose = when {
        reminder.vowId == null -> stringResource(Res.string.reminder_for_any)
        vow == null || isOver -> stringResource(Res.string.reminder_for_ended)
        else -> vow.name
    }
    return stringResource(Res.string.reminder_for, purpose)
}

@Composable
private fun PurposeDialog(vowId: Long?, state: ReminderState, onChoose: (Long?) -> Unit, onDismiss: () -> Unit) {
    val note = if (state.skipsKeptDays) Res.string.reminder_vow_skips else Res.string.reminder_vow_repeats
    PranaDialog(stringResource(Res.string.reminder_for_title), onDismiss, confirm = null) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Column(Modifier.selectableGroup()) {
                PurposeRow(stringResource(Res.string.reminder_for_any), vowId == null) { onChoose(null) }
                state.vows.forEach { vow ->
                    PurposeRow(vow.name, vowId == vow.id) { onChoose(vow.id) }
                }
            }
            Text(stringResource(note), style = MaterialTheme.typography.bodySmall)
        }
    }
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
        Text(label, Modifier.weight(1f))
        Tick(isSelected)
    }
}
