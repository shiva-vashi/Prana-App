@file:OptIn(ExperimentalMaterial3Api::class)

package com.shivavashi.prana.feature.reminder

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shivavashi.prana.designsystem.PageIcons
import com.shivavashi.prana.designsystem.PageScaffold
import com.shivavashi.prana.designsystem.PranaIcons
import com.shivavashi.prana.designsystem.PrimaryButton
import com.shivavashi.prana.designsystem.SecondaryButton
import com.shivavashi.prana.designsystem.SmallHint
import com.shivavashi.prana.designsystem.device.rememberNotificationPermission
import com.shivavashi.prana.feature.reminder.generated.resources.Res
import com.shivavashi.prana.feature.reminder.generated.resources.action_cancel
import com.shivavashi.prana.feature.reminder.generated.resources.action_ok
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_add
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_blocked
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_intro
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_late
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_open_settings
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_refused
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_time_title
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_title
import com.shivavashi.prana.model.Reminder
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** The Reminders page, reached from More. */
@Composable
fun ReminderScreen(onBack: () -> Unit, viewModel: ReminderViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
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
    ReminderMessages(state, snackbar, onIntent)
    var isPickingTime by rememberSaveable { mutableStateOf(false) }
    val onAdd = {
        when {
            state.reminders == null -> Unit
            state.isChanged -> onIntent(ReminderIntent.Say(ReminderMessage.UNSAVED))
            !state.canAdd -> onIntent(ReminderIntent.Say(ReminderMessage.LIMIT))
            else -> isPickingTime = true
        }
    }
    PageScaffold(
        title = stringResource(Res.string.reminder_title),
        onBack = onBack,
        snackbar = snackbar,
        actions = { AddButton(onAdd) },
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        ) {
            state.reminders?.let { reminders ->
                if (reminders.isEmpty()) NoReminders(onAdd)
                reminders.forEach { item -> key(item.reminder.id) { ReminderCard(item, state, onIntent) } }
            }
            PermissionNotes(state, onOpenSettings) { onIntent(ReminderIntent.OpenExactSettings) }
        }
    }
    if (isPickingTime) {
        ReminderTimePicker(
            initial = Reminder.DEFAULT_TIME,
            onPick = {
                isPickingTime = false
                onIntent(ReminderIntent.Add(it))
            },
            onDismiss = { isPickingTime = false },
        )
    }
}

@Composable
private fun AddButton(onAdd: () -> Unit) {
    val label = stringResource(Res.string.reminder_add)
    IconButton(
        onClick = onAdd,
        modifier = Modifier.testTag(ReminderTags.ADD).semantics { contentDescription = label },
    ) { Icon(PranaIcons.Add, contentDescription = null) }
}

/** What reminders are, and a large button for the first one. */
@Composable
private fun NoReminders(onAdd: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 64.dp),
    ) {
        Image(PageIcons.Reminder, contentDescription = null, Modifier.size(56.dp))
        Text(stringResource(Res.string.reminder_intro), textAlign = TextAlign.Center)
        PrimaryButton(onClick = onAdd, modifier = Modifier.testTag(ReminderTags.ADD_FIRST)) {
            Text(stringResource(Res.string.reminder_add))
        }
    }
}

/** What keeps reminders from being shown, or from being on time. */
@Composable
private fun PermissionNotes(state: ReminderState, onOpenSettings: () -> Unit, onOpenExactSettings: () -> Unit) {
    val isOn = state.isAnyOn
    if (!state.isAllowed && (isOn || state.wasRefused)) {
        Text(
            stringResource(if (isOn) Res.string.reminder_blocked else Res.string.reminder_refused),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag(ReminderTags.WARNING),
        )
        SecondaryButton(onClick = onOpenSettings, modifier = Modifier.testTag(ReminderTags.OPEN_SETTINGS)) {
            Text(stringResource(Res.string.reminder_open_settings))
        }
    } else if (isOn && !state.isExact) {
        LateNote(onOpenExactSettings)
    }
}

/** Says that the phone can hold reminders back, and opens the settings that change it. */
@Composable
private fun LateNote(onOpen: () -> Unit) {
    Column(Modifier.testTag(ReminderTags.EXACT_NOTE)) {
        SmallHint(stringResource(Res.string.reminder_late))
        TextButton(
            onClick = onOpen,
            contentPadding = PaddingValues(),
            modifier = Modifier.testTag(ReminderTags.OPEN_EXACT_SETTINGS),
        ) { Text(stringResource(Res.string.reminder_open_settings)) }
    }
}

@Composable
internal fun ReminderTimePicker(initial: LocalTime, onPick: (LocalTime) -> Unit, onDismiss: () -> Unit) {
    val state = rememberTimePickerState(initialHour = initial.hour, initialMinute = initial.minute)
    TimePickerDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(Res.string.reminder_time_title),
                style = MaterialTheme.typography.titleMedium,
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

/** Tags that end in PREFIX are followed by the reminder's id; [DAY_PREFIX] also by `_` and the day. */
object ReminderTags {
    const val ADD = "reminder_add"
    const val ADD_FIRST = "reminder_add_first"
    const val HEADER_PREFIX = "reminder_header_"
    const val SWITCH_PREFIX = "reminder_switch_"
    const val TIME_PREFIX = "reminder_time_"
    const val DAY_PREFIX = "reminder_day_"
    const val REPEAT_PREFIX = "reminder_repeat_"
    const val EVERY_PREFIX = "reminder_every_"
    const val UNTIL_PREFIX = "reminder_until_"
    const val PURPOSE_PREFIX = "reminder_for_"
    const val REMOVE_PREFIX = "reminder_remove_"
    const val SAVE = "reminder_save"
    const val CANCEL = "reminder_cancel"
    const val TIME_OK = "reminder_time_ok"
    const val WARNING = "reminder_warning"
    const val OPEN_SETTINGS = "reminder_open_settings"
    const val EXACT_NOTE = "reminder_exact_note"
    const val OPEN_EXACT_SETTINGS = "reminder_open_exact_settings"
}
