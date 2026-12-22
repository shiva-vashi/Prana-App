package com.shivavashi.prana.feature.counter.more

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shivavashi.prana.feature.counter.common.GlobalSettingsFields
import com.shivavashi.prana.feature.counter.common.volumeKeysSupported
import com.shivavashi.prana.feature.counter.generated.resources.Res
import com.shivavashi.prana.feature.counter.generated.resources.error_storage
import com.shivavashi.prana.feature.counter.generated.resources.more_backup
import com.shivavashi.prana.feature.counter.generated.resources.more_backup_sub
import com.shivavashi.prana.feature.counter.generated.resources.more_reminder_sub
import com.shivavashi.prana.feature.counter.generated.resources.more_widget
import com.shivavashi.prana.feature.counter.generated.resources.more_widget_sub
import com.shivavashi.prana.feature.counter.generated.resources.reminder_title
import com.shivavashi.prana.feature.counter.generated.resources.settings_title
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Every app-wide setting in one place, and the way to the pages that have settings of their own. */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    hasWidget: Boolean,
    onOpen: (MoreDestination) -> Unit,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.saveFailed) {
        if (state.saveFailed) {
            snackbar.showSnackbar(getString(Res.string.error_storage))
            viewModel.onIntent(SettingsIntent.MessageShown)
        }
    }
    PageScaffold(title = stringResource(Res.string.settings_title), onBack = onBack, snackbar = snackbar) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 12.dp)) {
            Column(Modifier.padding(horizontal = 20.dp)) {
                state.settings?.let { settings ->
                    GlobalSettingsFields(settings, volumeKeysSupported) {
                        viewModel.onIntent(SettingsIntent.Change(it))
                    }
                }
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            MoreRow(
                "⏰",
                stringResource(Res.string.reminder_title),
                stringResource(Res.string.more_reminder_sub),
                MoreTags.REMINDER,
            ) { onOpen(MoreDestination.Reminder) }
            if (hasWidget) {
                MoreRow(
                    "🪷",
                    stringResource(Res.string.more_widget),
                    stringResource(Res.string.more_widget_sub),
                    MoreTags.WIDGET,
                ) { onOpen(MoreDestination.Widget) }
            }
            MoreRow(
                "💾",
                stringResource(Res.string.more_backup),
                stringResource(Res.string.more_backup_sub),
                MoreTags.BACKUP,
            ) { onOpen(MoreDestination.Backup) }
        }
    }
}
