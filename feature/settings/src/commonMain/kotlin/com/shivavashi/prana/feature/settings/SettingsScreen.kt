package com.shivavashi.prana.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shivavashi.prana.designsystem.MessageEffect
import com.shivavashi.prana.designsystem.PageIcons
import com.shivavashi.prana.designsystem.PageScaffold
import com.shivavashi.prana.designsystem.RowGroup
import com.shivavashi.prana.designsystem.SwitchRow
import com.shivavashi.prana.feature.settings.generated.resources.Res
import com.shivavashi.prana.feature.settings.generated.resources.error_storage
import com.shivavashi.prana.feature.settings.generated.resources.more_backup
import com.shivavashi.prana.feature.settings.generated.resources.more_backup_sub
import com.shivavashi.prana.feature.settings.generated.resources.more_language
import com.shivavashi.prana.feature.settings.generated.resources.more_language_sub
import com.shivavashi.prana.feature.settings.generated.resources.more_reminder_sub
import com.shivavashi.prana.feature.settings.generated.resources.reminder_title
import com.shivavashi.prana.feature.settings.generated.resources.settings_shortcuts
import com.shivavashi.prana.feature.settings.generated.resources.settings_title
import com.shivavashi.prana.model.CounterSettings
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * The app-wide settings as switches and choices, which `:feature:counter` draws for its own dialog too.
 * `onChange` gets a function that sets the one changed.
 */
typealias SettingsFields = @Composable (
    settings: CounterSettings,
    onChange: ((CounterSettings) -> CounterSettings) -> Unit,
) -> Unit

/** Every app-wide setting in one place, and the way to the pages that have settings of their own. */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpen: (MoreDestination) -> Unit,
    fields: SettingsFields,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions = rememberPlatformActions()
    val snackbar = remember { SnackbarHostState() }
    MessageEffect(Res.string.error_storage.takeIf { state.saveFailed }, snackbar) {
        viewModel.onIntent(SettingsIntent.MessageShown)
    }
    val title = stringResource(Res.string.settings_title)
    PageScaffold(title = title, onBack = onBack, snackbar = snackbar, isMain = true) {
        Column(
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        ) {
            state.settings?.let { settings ->
                Column { fields(settings) { viewModel.onIntent(SettingsIntent.Change(it)) } }
                RowGroup({
                    SwitchRow(
                        stringResource(Res.string.settings_shortcuts),
                        settings.showShortcuts,
                        MoreTags.SHORTCUTS_SWITCH,
                    ) { on -> viewModel.onIntent(SettingsIntent.Change { it.copy(showShortcuts = on) }) }
                })
            }
            RowGroup(
                languageRow(actions::openLanguageSettings).takeIf { actions.canChooseLanguage },
                {
                    MoreRow(
                        PageIcons.Reminder,
                        stringResource(Res.string.reminder_title),
                        stringResource(Res.string.more_reminder_sub),
                        MoreTags.REMINDER,
                    ) { onOpen(MoreDestination.Reminder) }
                },
                {
                    MoreRow(
                        PageIcons.Backup,
                        stringResource(Res.string.more_backup),
                        stringResource(Res.string.more_backup_sub),
                        MoreTags.BACKUP,
                    ) { onOpen(MoreDestination.Backup) }
                },
            )
        }
    }
}

private fun languageRow(onOpen: () -> Unit): @Composable () -> Unit = {
    MoreRow(
        PageIcons.Language,
        stringResource(Res.string.more_language),
        stringResource(Res.string.more_language_sub),
        MoreTags.LANGUAGE,
        onClick = onOpen,
    )
}
