@file:OptIn(ExperimentalMaterial3Api::class)

package com.shivavashi.prana.feature.counter.reminder

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.shivavashi.prana.feature.counter.common.SwitchRow
import com.shivavashi.prana.feature.counter.common.formatTime
import com.shivavashi.prana.feature.counter.generated.resources.Res
import com.shivavashi.prana.feature.counter.generated.resources.action_cancel
import com.shivavashi.prana.feature.counter.generated.resources.action_ok
import com.shivavashi.prana.feature.counter.generated.resources.error_storage
import com.shivavashi.prana.feature.counter.generated.resources.reminder_blocked
import com.shivavashi.prana.feature.counter.generated.resources.reminder_intro
import com.shivavashi.prana.feature.counter.generated.resources.reminder_late
import com.shivavashi.prana.feature.counter.generated.resources.reminder_open_settings
import com.shivavashi.prana.feature.counter.generated.resources.reminder_refused
import com.shivavashi.prana.feature.counter.generated.resources.reminder_switch
import com.shivavashi.prana.feature.counter.generated.resources.reminder_time
import com.shivavashi.prana.feature.counter.generated.resources.reminder_time_title
import com.shivavashi.prana.feature.counter.generated.resources.reminder_title
import com.shivavashi.prana.feature.counter.more.PageScaffold
import com.shivavashi.prana.model.Reminder
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** The "Daily reminder" page, reached from More. */
@Composable
fun ReminderScreen(onBack: () -> Unit, viewModel: ReminderViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsState()
    val permission = rememberNotificationPermission { viewModel.onIntent(ReminderIntent.PermissionAnswered) }
    LifecycleResumeEffect(viewModel) {
        viewModel.onIntent(ReminderIntent.Resumed)
        onPauseOrDispose {}
    }
    LaunchedEffect(state.asksPermission) {
        if (state.asksPermission) {
            viewModel.onIntent(ReminderIntent.PermissionAsked)
            permission.request()
        }
    }
    ReminderContent(state, onBack, onOpenSettings = permission::openSettings, onIntent = viewModel::onIntent)
}

@Composable
internal fun ReminderContent(
    state: ReminderState,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onIntent: (ReminderIntent) -> Unit,
) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.saveFailed) {
        if (state.saveFailed) {
            snackbar.showSnackbar(getString(Res.string.error_storage))
            onIntent(ReminderIntent.MessageShown)
        }
    }
    PageScaffold(title = stringResource(Res.string.reminder_title), onBack = onBack, snackbar = snackbar) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        ) {
            Text(stringResource(Res.string.reminder_intro), style = MaterialTheme.typography.bodyMedium)
            state.reminder?.let { ReminderControls(it, onIntent) }
            Text(
                stringResource(Res.string.reminder_late),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val isOn = state.reminder?.isOn == true
            if (!state.isAllowed && (isOn || state.wasRefused)) {
                Text(
                    stringResource(if (isOn) Res.string.reminder_blocked else Res.string.reminder_refused),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag(ReminderTags.WARNING),
                )
                OutlinedButton(onClick = onOpenSettings, modifier = Modifier.testTag(ReminderTags.OPEN_SETTINGS)) {
                    Text(stringResource(Res.string.reminder_open_settings))
                }
            }
        }
    }
}

@Composable
private fun ReminderControls(reminder: Reminder, onIntent: (ReminderIntent) -> Unit) {
    var isPickingTime by rememberSaveable { mutableStateOf(false) }
    // The picker follows the phone's 12 or 24-hour setting, so the row does too.
    val is24Hour = rememberTimePickerState().is24hour
    SwitchRow(stringResource(Res.string.reminder_switch), reminder.isOn, ReminderTags.SWITCH) {
        onIntent(ReminderIntent.SetOn(it))
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable { isPickingTime = true }.heightIn(min = 48.dp)
            .testTag(ReminderTags.TIME),
    ) {
        Text(stringResource(Res.string.reminder_time), modifier = Modifier.weight(1f))
        Text(
            formatTime(reminder.time, is24Hour),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
    if (isPickingTime) {
        ReminderTimePicker(
            initial = reminder.time,
            onPick = {
                isPickingTime = false
                onIntent(ReminderIntent.SetTime(it))
            },
            onDismiss = { isPickingTime = false },
        )
    }
}

@Composable
private fun ReminderTimePicker(initial: LocalTime, onPick: (LocalTime) -> Unit, onDismiss: () -> Unit) {
    val state = rememberTimePickerState(initialHour = initial.hour, initialMinute = initial.minute)
    TimePickerDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(Res.string.reminder_time_title),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(bottom = 16.dp),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onPick(LocalTime(state.hour, state.minute)) },
                modifier = Modifier.testTag(ReminderTags.TIME_OK),
            ) { Text(stringResource(Res.string.action_ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    ) { TimePicker(state) }
}

object ReminderTags {
    const val SWITCH = "reminder_switch"
    const val TIME = "reminder_time"
    const val TIME_OK = "reminder_time_ok"
    const val WARNING = "reminder_warning"
    const val OPEN_SETTINGS = "reminder_open_settings"
}
