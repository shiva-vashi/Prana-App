package com.shivavashi.prana.feature.counter.backup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shivavashi.prana.feature.counter.common.TestTags
import com.shivavashi.prana.feature.counter.generated.resources.Res
import com.shivavashi.prana.feature.counter.generated.resources.action_cancel
import com.shivavashi.prana.feature.counter.generated.resources.backup_confirm_body
import com.shivavashi.prana.feature.counter.generated.resources.backup_confirm_restore
import com.shivavashi.prana.feature.counter.generated.resources.backup_confirm_title
import com.shivavashi.prana.feature.counter.generated.resources.backup_counts
import com.shivavashi.prana.feature.counter.generated.resources.backup_groups
import com.shivavashi.prana.feature.counter.generated.resources.backup_intro
import com.shivavashi.prana.feature.counter.generated.resources.backup_invalid
import com.shivavashi.prana.feature.counter.generated.resources.backup_newer
import com.shivavashi.prana.feature.counter.generated.resources.backup_no_picker
import com.shivavashi.prana.feature.counter.generated.resources.backup_read_failed
import com.shivavashi.prana.feature.counter.generated.resources.backup_restore
import com.shivavashi.prana.feature.counter.generated.resources.backup_restore_failed
import com.shivavashi.prana.feature.counter.generated.resources.backup_restored
import com.shivavashi.prana.feature.counter.generated.resources.backup_save
import com.shivavashi.prana.feature.counter.generated.resources.backup_save_failed
import com.shivavashi.prana.feature.counter.generated.resources.backup_saved
import com.shivavashi.prana.feature.counter.generated.resources.backup_title
import com.shivavashi.prana.feature.counter.generated.resources.backup_too_large
import com.shivavashi.prana.feature.counter.more.PageScaffold
import com.shivavashi.prana.model.BackupData
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** The "Back up and restore" page, reached from More. */
@Composable
fun BackupScreen(onBack: () -> Unit, viewModel: BackupViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val picker = rememberBackupFilePicker(
        onCreate = { viewModel.onIntent(BackupIntent.Save(it)) },
        onOpen = { viewModel.onIntent(BackupIntent.Open(it)) },
        onError = { viewModel.onIntent(BackupIntent.PickerUnavailable) },
    )
    BackupContent(
        state = state,
        onBack = onBack,
        onBackUp = { picker.create(viewModel.suggestedName()) },
        onRestore = picker::open,
        onIntent = viewModel::onIntent,
    )
}

@Composable
internal fun BackupContent(
    state: BackupState,
    onBack: () -> Unit,
    onBackUp: () -> Unit,
    onRestore: () -> Unit,
    onIntent: (BackupIntent) -> Unit,
) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbar.showSnackbar(getString(message.text))
        onIntent(BackupIntent.MessageShown)
    }
    PageScaffold(title = stringResource(Res.string.backup_title), onBack = onBack, snackbar = snackbar) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        ) {
            Text(stringResource(Res.string.backup_intro), style = MaterialTheme.typography.bodyMedium)
            Button(
                onClick = onBackUp,
                enabled = !state.isBusy,
                modifier = Modifier.fillMaxWidth().testTag(TestTags.BACKUP_SAVE),
            ) { Text(stringResource(Res.string.backup_save)) }
            OutlinedButton(
                onClick = onRestore,
                enabled = !state.isBusy,
                modifier = Modifier.fillMaxWidth().testTag(TestTags.BACKUP_RESTORE),
            ) { Text(stringResource(Res.string.backup_restore)) }
            if (state.isBusy) CircularProgressIndicator(Modifier.testTag(TestTags.BACKUP_BUSY))
        }
    }
    state.pending?.let { ConfirmRestoreDialog(it, onIntent) }
}

@Composable
private fun ConfirmRestoreDialog(data: BackupData, onIntent: (BackupIntent) -> Unit) {
    val counts = pluralStringResource(Res.plurals.backup_counts, data.counts.size, data.counts.size)
    val groups = pluralStringResource(Res.plurals.backup_groups, data.groups.size, data.groups.size)
    AlertDialog(
        onDismissRequest = { onIntent(BackupIntent.CancelRestore) },
        title = { Text(stringResource(Res.string.backup_confirm_title)) },
        text = { Text(stringResource(Res.string.backup_confirm_body, counts, groups)) },
        confirmButton = {
            TextButton(
                onClick = { onIntent(BackupIntent.ConfirmRestore) },
                modifier = Modifier.testTag(TestTags.CONFIRM),
            ) { Text(stringResource(Res.string.backup_confirm_restore), color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = {
            TextButton(onClick = { onIntent(BackupIntent.CancelRestore) }) {
                Text(stringResource(Res.string.action_cancel))
            }
        },
    )
}

private val BackupMessage.text
    get() = when (this) {
        BackupMessage.SAVED -> Res.string.backup_saved
        BackupMessage.SAVE_FAILED -> Res.string.backup_save_failed
        BackupMessage.RESTORED -> Res.string.backup_restored
        BackupMessage.RESTORE_FAILED -> Res.string.backup_restore_failed
        BackupMessage.READ_FAILED -> Res.string.backup_read_failed
        BackupMessage.TOO_LARGE -> Res.string.backup_too_large
        BackupMessage.INVALID -> Res.string.backup_invalid
        BackupMessage.NEWER -> Res.string.backup_newer
        BackupMessage.NO_PICKER -> Res.string.backup_no_picker
    }
