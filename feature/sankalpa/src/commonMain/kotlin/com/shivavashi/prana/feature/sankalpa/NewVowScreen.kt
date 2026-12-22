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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.formatCount
import com.shivavashi.prana.feature.sankalpa.generated.resources.Res
import com.shivavashi.prana.feature.sankalpa.generated.resources.error_storage
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_amount
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_begin
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_count_header
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_days
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_goal_too_small
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_group_goals_too_small
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_group_header
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_intention
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_intention_hint
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_length
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_length_header
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_no_counts
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_number_error
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_restart
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_restart_sub
import com.shivavashi.prana.feature.sankalpa.generated.resources.sankalpa_new
import com.shivavashi.prana.model.MAX_VOW_AMOUNT
import com.shivavashi.prana.model.MAX_VOW_DAYS
import com.shivavashi.prana.model.VOW_LENGTHS
import org.jetbrains.compose.resources.stringResource

/** Making a vow: which count or group, how much, how long and why. */
@Composable
fun NewVowScreen(state: NewVowState, onIntent: (NewVowIntent) -> Unit, onBack: () -> Unit) {
    Scaffold(
        topBar = { SankalpaTopBar(stringResource(Res.string.sankalpa_new), onBack) },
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
            if (!state.isLoading && state.counts.isEmpty()) {
                Text(stringResource(Res.string.new_no_counts), Modifier.padding(vertical = 16.dp))
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).testTag(SankalpaTags.FORM),
                ) {
                    SourceChoice(state, onIntent)
                    AmountField(state, onIntent)
                    LengthChoice(state, onIntent)
                    IntentionField(state, onIntent)
                    RestartSwitch(state, onIntent)
                }
                Problem(state)
                Button(
                    onClick = { onIntent(NewVowIntent.Begin) },
                    enabled = state.canBegin,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).testTag(SankalpaTags.BEGIN),
                ) { Text(stringResource(Res.string.new_begin)) }
            }
        }
    }
}

@Composable
private fun Header(text: String) = Text(
    text,
    style = MaterialTheme.typography.titleSmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = Modifier.padding(top = 8.dp).semantics { heading() },
)

@Composable
private fun SourceChoice(state: NewVowState, onIntent: (NewVowIntent) -> Unit) {
    Column(Modifier.selectableGroup()) {
        Header(stringResource(Res.string.new_count_header))
        state.counts.forEach { count ->
            SourceRow(count.title, count.id == state.countId, SankalpaTags.CHOICE_PREFIX + count.id) {
                onIntent(NewVowIntent.ChooseCount(count.id))
            }
        }
        if (state.groups.isNotEmpty()) Header(stringResource(Res.string.new_group_header))
        state.groups.forEach { (group) ->
            SourceRow(group.name, group.id == state.groupId, SankalpaTags.GROUP_CHOICE_PREFIX + group.id) {
                onIntent(NewVowIntent.ChooseGroup(group.id))
            }
        }
    }
}

@Composable
private fun SourceRow(name: String, selected: Boolean, tag: String, onSelect: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .padding(vertical = 12.dp)
            .testTag(tag),
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(name, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun AmountField(state: NewVowState, onIntent: (NewVowIntent) -> Unit) = NumberField(
    value = state.amount,
    label = stringResource(Res.string.new_amount),
    max = MAX_VOW_AMOUNT,
    isError = state.dailyAmount == null,
    modifier = Modifier.testTag(SankalpaTags.AMOUNT),
) { onIntent(NewVowIntent.ChangeAmount(it)) }

@Composable
private fun NumberField(
    value: String,
    label: String,
    max: Int,
    isError: Boolean,
    modifier: Modifier,
    onChange: (String) -> Unit,
) = OutlinedTextField(
    value = value,
    onValueChange = onChange,
    label = { Text(label) },
    isError = isError,
    supportingText = if (isError) {
        { Text(stringResource(Res.string.new_number_error, formatCount(max))) }
    } else {
        null
    },
    singleLine = true,
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    modifier = modifier.fillMaxWidth(),
)

/** Any number of days, with the traditional lengths one tap away. */
@Composable
private fun LengthChoice(state: NewVowState, onIntent: (NewVowIntent) -> Unit) {
    Header(stringResource(Res.string.new_length_header))
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        VOW_LENGTHS.forEachIndexed { index, days ->
            SegmentedButton(
                selected = days == state.lengthDays,
                onClick = { onIntent(NewVowIntent.ChangeLength(days.toString())) },
                shape = SegmentedButtonDefaults.itemShape(index, VOW_LENGTHS.size),
                modifier = Modifier.testTag(SankalpaTags.LENGTH_PREFIX + days),
            ) { Text(stringResource(Res.string.new_days, days.toString())) }
        }
    }
    NumberField(
        value = state.length,
        label = stringResource(Res.string.new_length),
        max = MAX_VOW_DAYS,
        isError = state.lengthDays == null,
        modifier = Modifier.testTag(SankalpaTags.LENGTH),
    ) { onIntent(NewVowIntent.ChangeLength(it)) }
}

@Composable
private fun IntentionField(state: NewVowState, onIntent: (NewVowIntent) -> Unit) {
    OutlinedTextField(
        value = state.intention,
        onValueChange = { onIntent(NewVowIntent.ChangeIntention(it)) },
        label = { Text(stringResource(Res.string.new_intention)) },
        supportingText = { Text(stringResource(Res.string.new_intention_hint)) },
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
            .padding(vertical = 8.dp)
            .testTag(SankalpaTags.RESTART),
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(Res.string.new_restart), style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(Res.string.new_restart_sub),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = state.restartOnMiss, onCheckedChange = null)
    }
}

/** Why the vow can't begin, or that it couldn't be saved. */
@Composable
private fun Problem(state: NewVowState) {
    val text = when {
        state.isGoalTooSmall -> stringResource(
            if (state.group == null) Res.string.new_goal_too_small else Res.string.new_group_goals_too_small,
            formatCount(state.japaLeft ?: 0),
        )
        state.hasError -> stringResource(Res.string.error_storage)
        else -> return
    }
    Text(
        text,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.padding(top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
    )
}
