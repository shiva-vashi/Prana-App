package com.shivavashi.prana.feature.sankalpa

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.ChoiceBar
import com.shivavashi.prana.designsystem.NumberField
import com.shivavashi.prana.designsystem.PageTopBar
import com.shivavashi.prana.designsystem.PranaIcons
import com.shivavashi.prana.designsystem.PranaSwitch
import com.shivavashi.prana.designsystem.PranaTextField
import com.shivavashi.prana.designsystem.PrimaryButton
import com.shivavashi.prana.designsystem.RowGroup
import com.shivavashi.prana.designsystem.SectionHeader
import com.shivavashi.prana.feature.sankalpa.generated.resources.Res
import com.shivavashi.prana.feature.sankalpa.generated.resources.error_storage
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_action
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_action_add
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_action_hint
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_action_remove
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_actions_header
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_begin
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_days
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_intention
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_intention_hint
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_length
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_length_header
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_name
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_name_hint
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_number_error
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_restart
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_restart_sub
import com.shivavashi.prana.feature.sankalpa.generated.resources.sankalpa_new
import com.shivavashi.prana.model.MAX_VOW_DAYS
import com.shivavashi.prana.model.VOW_LENGTHS
import org.jetbrains.compose.resources.stringResource

/** Making a vow: its name, what to do every day, how long and why. */
@Composable
fun NewVowScreen(state: NewVowState, onIntent: (NewVowIntent) -> Unit, onBack: () -> Unit) {
    Scaffold(
        topBar = { PageTopBar(stringResource(Res.string.sankalpa_new), onBack) },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                // The keyboard covers the navigation bar, so its height isn't added twice.
                .consumeWindowInsets(padding)
                .imePadding()
                .padding(horizontal = 16.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).testTag(SankalpaTags.FORM),
            ) {
                NameField(state, onIntent)
                ActionFields(state, onIntent)
                LengthChoice(state, onIntent)
                IntentionField(state, onIntent)
                RowGroup({ RestartSwitch(state, onIntent) })
            }
            if (state.hasError) SaveError()
            PrimaryButton(
                onClick = { onIntent(NewVowIntent.Begin) },
                enabled = state.canBegin,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).testTag(SankalpaTags.BEGIN),
            ) { Text(stringResource(Res.string.new_begin)) }
        }
    }
}

@Composable
private fun NameField(state: NewVowState, onIntent: (NewVowIntent) -> Unit) = PranaTextField(
    value = state.name,
    onValueChange = { onIntent(NewVowIntent.ChangeName(it)) },
    label = stringResource(Res.string.new_name),
    supportingText = stringResource(Res.string.new_name_hint),
    keyboardOptions = sentences,
    modifier = Modifier.fillMaxWidth().padding(top = 8.dp).testTag(SankalpaTags.NAME),
)

/** One field for each action, and a button for one more. */
@Composable
private fun ActionFields(state: NewVowState, onIntent: (NewVowIntent) -> Unit) {
    SectionHeader(stringResource(Res.string.new_actions_header))
    state.actions.forEachIndexed { index, action ->
        val number = (index + 1).toString()
        Row(verticalAlignment = Alignment.CenterVertically) {
            PranaTextField(
                value = action,
                onValueChange = { onIntent(NewVowIntent.ChangeAction(index, it)) },
                label = stringResource(Res.string.new_action, number),
                keyboardOptions = sentences,
                modifier = Modifier.weight(1f).testTag(SankalpaTags.ACTION_PREFIX + index),
            )
            if (state.actions.size > 1) {
                val label = stringResource(Res.string.new_action_remove, number)
                IconButton(
                    onClick = { onIntent(NewVowIntent.RemoveAction(index)) },
                    modifier = Modifier.semantics { contentDescription = label },
                ) { Icon(PranaIcons.Close, contentDescription = null) }
            }
        }
    }
    Text(
        stringResource(Res.string.new_action_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (state.canAddAction) {
        TextButton(
            onClick = { onIntent(NewVowIntent.AddAction) },
            modifier = Modifier.testTag(SankalpaTags.ADD_ACTION),
        ) { Text(stringResource(Res.string.new_action_add)) }
    }
}

private val sentences = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)

/** Any number of days, with the traditional lengths one tap away. */
@Composable
private fun LengthChoice(state: NewVowState, onIntent: (NewVowIntent) -> Unit) {
    SectionHeader(stringResource(Res.string.new_length_header))
    ChoiceBar(
        VOW_LENGTHS,
        VOW_LENGTHS.find { it == state.lengthDays },
        onSelect = { onIntent(NewVowIntent.ChangeLength(it.toString())) },
        tag = { SankalpaTags.LENGTH_PREFIX + it },
    ) { stringResource(Res.string.new_days, it.toString()) }
    NumberField(
        value = state.length,
        onValueChange = { onIntent(NewVowIntent.ChangeLength(it)) },
        label = stringResource(Res.string.new_length),
        error = stringResource(Res.string.new_number_error, MAX_VOW_DAYS.toString())
            .takeIf { state.lengthDays == null },
        modifier = Modifier.testTag(SankalpaTags.LENGTH),
    )
}

@Composable
private fun IntentionField(state: NewVowState, onIntent: (NewVowIntent) -> Unit) {
    PranaTextField(
        value = state.intention,
        onValueChange = { onIntent(NewVowIntent.ChangeIntention(it)) },
        label = stringResource(Res.string.new_intention),
        supportingText = stringResource(Res.string.new_intention_hint),
        minLines = 1,
        modifier = Modifier.fillMaxWidth().testTag(SankalpaTags.INTENTION),
    )
}

@Composable
private fun RestartSwitch(state: NewVowState, onIntent: (NewVowIntent) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(state.restartOnMiss, role = Role.Switch) { onIntent(NewVowIntent.SetRestartOnMiss(it)) }
            .testTag(SankalpaTags.RESTART)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(Res.string.new_restart), style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(Res.string.new_restart_sub),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        PranaSwitch(checked = state.restartOnMiss, onCheckedChange = null)
    }
}

@Composable
private fun SaveError() = Text(
    stringResource(Res.string.error_storage),
    color = MaterialTheme.colorScheme.error,
    modifier = Modifier.padding(top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
)
