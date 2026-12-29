package com.shivavashi.prana.feature.backup.cleanup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shivavashi.prana.designsystem.ConfirmDialog
import com.shivavashi.prana.designsystem.MessageEffect
import com.shivavashi.prana.designsystem.PageScaffold
import com.shivavashi.prana.designsystem.PrimaryButton
import com.shivavashi.prana.designsystem.RoundCheck
import com.shivavashi.prana.designsystem.RowGroup
import com.shivavashi.prana.designsystem.SecondaryButton
import com.shivavashi.prana.designsystem.SmallHint
import com.shivavashi.prana.designsystem.formatCount
import com.shivavashi.prana.designsystem.formatDays
import com.shivavashi.prana.feature.backup.generated.resources.Res
import com.shivavashi.prana.feature.backup.generated.resources.backup_counts
import com.shivavashi.prana.feature.backup.generated.resources.backup_groups
import com.shivavashi.prana.feature.backup.generated.resources.cleanup_android
import com.shivavashi.prana.feature.backup.generated.resources.cleanup_back_up
import com.shivavashi.prana.feature.backup.generated.resources.cleanup_confirm_body
import com.shivavashi.prana.feature.backup.generated.resources.cleanup_confirm_erase
import com.shivavashi.prana.feature.backup.generated.resources.cleanup_confirm_title
import com.shivavashi.prana.feature.backup.generated.resources.cleanup_counts
import com.shivavashi.prana.feature.backup.generated.resources.cleanup_counts_sub
import com.shivavashi.prana.feature.backup.generated.resources.cleanup_deleted
import com.shivavashi.prana.feature.backup.generated.resources.cleanup_deleted_sub
import com.shivavashi.prana.feature.backup.generated.resources.cleanup_erase
import com.shivavashi.prana.feature.backup.generated.resources.cleanup_erased
import com.shivavashi.prana.feature.backup.generated.resources.cleanup_everything
import com.shivavashi.prana.feature.backup.generated.resources.cleanup_everything_sub
import com.shivavashi.prana.feature.backup.generated.resources.cleanup_failed
import com.shivavashi.prana.feature.backup.generated.resources.cleanup_history
import com.shivavashi.prana.feature.backup.generated.resources.cleanup_history_sub
import com.shivavashi.prana.feature.backup.generated.resources.cleanup_intro
import com.shivavashi.prana.feature.backup.generated.resources.cleanup_lotus
import com.shivavashi.prana.feature.backup.generated.resources.cleanup_lotus_sub
import com.shivavashi.prana.feature.backup.generated.resources.cleanup_pond_japa
import com.shivavashi.prana.feature.backup.generated.resources.cleanup_reminder_count
import com.shivavashi.prana.feature.backup.generated.resources.cleanup_reminders
import com.shivavashi.prana.feature.backup.generated.resources.cleanup_reminders_sub
import com.shivavashi.prana.feature.backup.generated.resources.cleanup_sankalpas
import com.shivavashi.prana.feature.backup.generated.resources.cleanup_sankalpas_sub
import com.shivavashi.prana.feature.backup.generated.resources.cleanup_settings
import com.shivavashi.prana.feature.backup.generated.resources.cleanup_settings_sub
import com.shivavashi.prana.feature.backup.generated.resources.cleanup_silence
import com.shivavashi.prana.feature.backup.generated.resources.cleanup_silence_count
import com.shivavashi.prana.feature.backup.generated.resources.cleanup_silence_sub
import com.shivavashi.prana.feature.backup.generated.resources.cleanup_title
import com.shivavashi.prana.feature.backup.generated.resources.cleanup_two
import com.shivavashi.prana.feature.backup.generated.resources.cleanup_vow_count
import com.shivavashi.prana.model.CleanupAmounts
import com.shivavashi.prana.model.CleanupPart
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** The "Clean up data" page, reached from More. */
@Composable
fun CleanupScreen(onBackUp: () -> Unit, onBack: () -> Unit, viewModel: CleanupViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CleanupContent(state, viewModel::onIntent, onBackUp = onBackUp, onBack = onBack)
}

@Composable
fun CleanupContent(state: CleanupState, onIntent: (CleanupIntent) -> Unit, onBackUp: () -> Unit, onBack: () -> Unit) {
    val snackbar = remember { SnackbarHostState() }
    MessageEffect(state.message?.text, snackbar) { onIntent(CleanupIntent.MessageShown) }
    PageScaffold(title = stringResource(Res.string.cleanup_title), onBack = onBack, snackbar = snackbar) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize().testTag(CleanupTags.LIST),
        ) {
            item { Text(stringResource(Res.string.cleanup_intro), style = MaterialTheme.typography.bodyMedium) }
            item {
                SecondaryButton(
                    onClick = onBackUp,
                    enabled = !state.isBusy,
                    modifier = Modifier.fillMaxWidth().testTag(CleanupTags.BACK_UP),
                ) { Text(stringResource(Res.string.cleanup_back_up)) }
            }
            item { Everything(state, onIntent) }
            item { Parts(state, onIntent) }
            item { SmallHint(stringResource(Res.string.cleanup_android)) }
            item {
                PrimaryButton(
                    onClick = { onIntent(CleanupIntent.Ask) },
                    enabled = state.canErase,
                    modifier = Modifier.fillMaxWidth().testTag(CleanupTags.ERASE),
                ) { Text(stringResource(Res.string.cleanup_erase)) }
            }
        }
    }
    if (state.isAsking) ConfirmEraseDialog(state, onIntent)
}

@Composable
fun Everything(state: CleanupState, onIntent: (CleanupIntent) -> Unit) = RowGroup(
    {
        CheckRow(
            title = stringResource(Res.string.cleanup_everything),
            amount = null,
            stays = stringResource(Res.string.cleanup_everything_sub),
            isChecked = state.isEverything,
            isEnabled = !state.isBusy,
            tag = CleanupTags.EVERYTHING,
        ) { onIntent(CleanupIntent.ChooseEverything(it)) }
    },
)

@Composable
fun Parts(state: CleanupState, onIntent: (CleanupIntent) -> Unit) = RowGroup(
    CleanupPart.entries.map { part ->
        {
            CheckRow(
                title = stringResource(part.title),
                amount = state.amounts?.let { amountOf(part, it) },
                stays = stringResource(part.stays),
                isChecked = part in state.chosen,
                isEnabled = !state.isBusy,
                tag = CleanupTags.part(part),
            ) { onIntent(CleanupIntent.Choose(part, it)) }
        }
    },
)

/** Something to tick, with how much there is of it and what [stays]. The whole row is the checkbox. */
@Composable
fun CheckRow(
    title: String,
    amount: String?,
    stays: String,
    isChecked: Boolean,
    isEnabled: Boolean,
    tag: String,
    onChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(isChecked, enabled = isEnabled, role = Role.Checkbox, onValueChange = onChange)
            .testTag(tag)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            amount?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            SmallHint(stays)
        }
        RoundCheck(isChecked, isEnabled = isEnabled)
    }
}

/** Names exactly what will go, with how much of it. */
@Composable
fun ConfirmEraseDialog(state: CleanupState, onIntent: (CleanupIntent) -> Unit) {
    val names = CleanupPart.entries.filter { it in state.chosen }.map { part ->
        val amount = state.amounts?.let { amountOf(part, it) }
        listOfNotNull(stringResource(part.title), amount?.let { "($it)" }).joinToString(" ")
    }
    ConfirmDialog(
        title = stringResource(Res.string.cleanup_confirm_title),
        body = names.joinToString("\n") + "\n\n" + stringResource(Res.string.cleanup_confirm_body),
        confirm = stringResource(Res.string.cleanup_confirm_erase),
        confirmTag = CleanupTags.CONFIRM,
        onConfirm = { onIntent(CleanupIntent.Erase) },
        onDismiss = { onIntent(CleanupIntent.Cancel) },
        isDestructive = true,
    )
}

/** Null for the settings, of which there is always the same. */
@Composable
fun amountOf(part: CleanupPart, amounts: CleanupAmounts): String? = when (part) {
    CleanupPart.COUNTS -> stringResource(
        Res.string.cleanup_two,
        number(Res.plurals.backup_counts, amounts.counts),
        number(Res.plurals.backup_groups, amounts.groups),
    )
    CleanupPart.DELETED_COUNTS -> number(Res.plurals.backup_counts, amounts.deletedCounts)
    CleanupPart.JAPA_HISTORY -> formatDays(amounts.days)
    CleanupPart.SANKALPAS -> number(Res.plurals.cleanup_vow_count, amounts.sankalpas)
    CleanupPart.SILENCE -> number(Res.plurals.cleanup_silence_count, amounts.silences)
    CleanupPart.LOTUS -> stringResource(Res.string.cleanup_pond_japa, formatCount(amounts.lotusJapa))
    CleanupPart.REMINDERS -> number(Res.plurals.cleanup_reminder_count, amounts.reminders)
    CleanupPart.SETTINGS -> null
}

@Composable
fun number(name: PluralStringResource, amount: Int): String = pluralStringResource(name, amount, amount)

val CleanupPart.title: StringResource
    get() = when (this) {
        CleanupPart.COUNTS -> Res.string.cleanup_counts
        CleanupPart.DELETED_COUNTS -> Res.string.cleanup_deleted
        CleanupPart.JAPA_HISTORY -> Res.string.cleanup_history
        CleanupPart.SANKALPAS -> Res.string.cleanup_sankalpas
        CleanupPart.SILENCE -> Res.string.cleanup_silence
        CleanupPart.LOTUS -> Res.string.cleanup_lotus
        CleanupPart.REMINDERS -> Res.string.cleanup_reminders
        CleanupPart.SETTINGS -> Res.string.cleanup_settings
    }

/** What goes with it, or what stays all the same. */
val CleanupPart.stays: StringResource
    get() = when (this) {
        CleanupPart.COUNTS -> Res.string.cleanup_counts_sub
        CleanupPart.DELETED_COUNTS -> Res.string.cleanup_deleted_sub
        CleanupPart.JAPA_HISTORY -> Res.string.cleanup_history_sub
        CleanupPart.SANKALPAS -> Res.string.cleanup_sankalpas_sub
        CleanupPart.SILENCE -> Res.string.cleanup_silence_sub
        CleanupPart.LOTUS -> Res.string.cleanup_lotus_sub
        CleanupPart.REMINDERS -> Res.string.cleanup_reminders_sub
        CleanupPart.SETTINGS -> Res.string.cleanup_settings_sub
    }

val CleanupMessage.text: StringResource
    get() = when (this) {
        CleanupMessage.ERASED -> Res.string.cleanup_erased
        CleanupMessage.FAILED -> Res.string.cleanup_failed
    }

/** Stable tags for UI tests. */
object CleanupTags {
    const val LIST = "cleanup_list"
    const val BACK_UP = "cleanup_back_up"
    const val EVERYTHING = "cleanup_everything"
    const val ERASE = "cleanup_erase"
    const val CONFIRM = "dialog_confirm"

    fun part(part: CleanupPart) = "cleanup_${part.name.lowercase()}"
}
