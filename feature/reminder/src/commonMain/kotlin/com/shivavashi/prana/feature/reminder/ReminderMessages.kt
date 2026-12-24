package com.shivavashi.prana.feature.reminder

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.shivavashi.prana.feature.reminder.generated.resources.Res
import com.shivavashi.prana.feature.reminder.generated.resources.action_undo
import com.shivavashi.prana.feature.reminder.generated.resources.error_storage
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_max
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_removed
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_unsaved
import com.shivavashi.prana.model.MAX_REMINDERS
import org.jetbrains.compose.resources.getString

/**
 * Shows the page's messages in [snackbar], and offers to bring a removed reminder back. A new one replaces the last.
 */
@Composable
internal fun ReminderMessages(state: ReminderState, snackbar: SnackbarHostState, onIntent: (ReminderIntent) -> Unit) {
    LaunchedEffect(state.removed) {
        if (state.removed == null) return@LaunchedEffect
        snackbar.currentSnackbarData?.dismiss()
        val result = snackbar.showSnackbar(
            message = getString(Res.string.reminder_removed),
            actionLabel = getString(Res.string.action_undo),
            withDismissAction = true,
            // With a button it would otherwise stay until it is tapped.
            duration = SnackbarDuration.Long,
        )
        onIntent(if (result == SnackbarResult.ActionPerformed) ReminderIntent.Undo else ReminderIntent.ClearUndo)
    }
    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbar.currentSnackbarData?.dismiss()
        snackbar.showSnackbar(message.text())
        // Only now: clearing it earlier would take the message away.
        onIntent(ReminderIntent.MessageShown)
    }
}

private suspend fun ReminderMessage.text(): String = when (this) {
    ReminderMessage.SAVE_FAILED -> getString(Res.string.error_storage)
    ReminderMessage.LIMIT -> getString(Res.string.reminder_max, MAX_REMINDERS.toString())
    ReminderMessage.UNSAVED -> getString(Res.string.reminder_unsaved)
}
