package com.shivavashi.prana.feature.sankalpa

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.shivavashi.prana.designsystem.SmallHint
import com.shivavashi.prana.designsystem.SystemBackHandler
import com.shivavashi.prana.feature.sankalpa.generated.resources.Res
import com.shivavashi.prana.feature.sankalpa.generated.resources.action_save
import com.shivavashi.prana.feature.sankalpa.generated.resources.edit_again
import com.shivavashi.prana.feature.sankalpa.generated.resources.edit_again_number
import com.shivavashi.prana.feature.sankalpa.generated.resources.edit_number_error
import com.shivavashi.prana.feature.sankalpa.generated.resources.error_storage
import com.shivavashi.prana.feature.sankalpa.generated.resources.form_done
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_action
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_action_add
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_action_hint
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_action_hint_other
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_action_remove
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_actions_header
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_begin
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_days
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_intention
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_intention_hint
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_length
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_length_header
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_length_months
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_length_weeks
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_months
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_name
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_name_hint
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_number_error
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_restart
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_restart_other
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_restart_sub
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_restart_sub_other
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_rhythm_header
import com.shivavashi.prana.feature.sankalpa.generated.resources.new_weeks
import com.shivavashi.prana.feature.sankalpa.generated.resources.sankalpa_edit
import com.shivavashi.prana.feature.sankalpa.generated.resources.sankalpa_new
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/** Making or editing a vow: its name, why, what to do, and how often and how long. The last two have a page each. */
@Composable
fun NewVowScreen(state: NewVowState, onIntent: (NewVowIntent) -> Unit, onBack: () -> Unit, today: LocalDate) {
    var part by rememberSaveable { mutableStateOf<FormPart?>(null) }
    val scroll = rememberScrollState()
    when (part) {
        null -> MainPage(state, today, onIntent, onBack, scroll) { part = it }
        FormPart.ACTIONS -> ActionsPage(state, onIntent) { part = null }
        FormPart.TERMS -> TermsPage(state, today, onIntent) { part = null }
    }
}

enum class FormPart { ACTIONS, TERMS }

@Composable
fun MainPage(
    state: NewVowState,
    today: LocalDate,
    onIntent: (NewVowIntent) -> Unit,
    onBack: () -> Unit,
    scroll: ScrollState,
    onOpen: (FormPart) -> Unit,
) {
    FormPage(
        title = stringResource(if (state.isEditing) Res.string.sankalpa_edit else Res.string.sankalpa_new),
        onBack = onBack,
        scroll = scroll,
        bottom = {
            if (state.hasError) SaveError()
            PrimaryButton(
                onClick = { onIntent(NewVowIntent.Begin) },
                enabled = state.canBegin(today),
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).testTag(SankalpaTags.BEGIN),
            ) {
                val beginsNow = !state.isEditing && state.startDay(today) == today
                Text(stringResource(if (beginsNow) Res.string.new_begin else Res.string.action_save))
            }
        },
    ) {
        // Until the vow is read there is nothing to edit.
        if (state.isEditing && state.original == null) return@FormPage
        NameField(state, onIntent)
        IntentionField(state, onIntent)
        // A number has no actions.
        if (!state.terms.isNumber) {
            FormRow(
                title = stringResource(Res.string.new_actions_header),
                summary = actionsSummary(state.actions),
                tag = SankalpaTags.ACTIONS,
            ) { onOpen(FormPart.ACTIONS) }
        }
        FormRow(
            title = stringResource(Res.string.new_rhythm_header),
            summary = rhythmSummary(state, today),
            tag = SankalpaTags.RHYTHM,
        ) { onOpen(FormPart.TERMS) }
        BeginsAgainHint(state, today)
    }
}

/** What to do. What is typed is kept however the page is left. */
@Composable
internal fun ActionsPage(state: NewVowState, onIntent: (NewVowIntent) -> Unit, onBack: () -> Unit) = PartPage(
    title = stringResource(Res.string.new_actions_header),
    onBack = onBack,
    actions = { if (state.canAddAction) AddActionButton { onIntent(NewVowIntent.AddAction) } },
) { ActionFields(state, onIntent) }

/** How often, how long and from when. What is chosen is kept however the page is left. */
@Composable
internal fun TermsPage(state: NewVowState, today: LocalDate, onIntent: (NewVowIntent) -> Unit, onBack: () -> Unit) =
    PartPage(stringResource(Res.string.new_rhythm_header), onBack) {
        val onTerms = { terms: VowTerms -> onIntent(NewVowIntent.ChangeTerms(terms)) }
        val hasLength = state.terms.choice != RhythmChoice.DATE
        RhythmFields(state.terms, onTerms)
        if (hasLength) LengthChoice(state, today, onIntent)
        DayRows(state.terms, today, onTerms, state.startDay(today), state.original?.total ?: 0)
        if (hasLength) RowGroup({ RestartSwitch(state, onIntent) })
        BeginsAgainHint(state, today)
    }

/** What happens to the result so far, if saving begins the vow again. */
@Composable
fun BeginsAgainHint(state: NewVowState, today: LocalDate) {
    if (!state.beginsAgain(today)) return
    val isNumber = state.original?.target != null
    SmallHint(stringResource(if (isNumber) Res.string.edit_again_number else Res.string.edit_again))
}

/** A part of the form, which goes back to the rest of it. */
@Composable
fun PartPage(
    title: String,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    fields: @Composable () -> Unit,
) {
    SystemBackHandler(onBack)
    FormPage(
        title = title,
        onBack = onBack,
        actions = actions,
        bottom = {
            PrimaryButton(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).testTag(SankalpaTags.PART_DONE),
            ) { Text(stringResource(Res.string.form_done)) }
        },
        fields = fields,
    )
}

/** Fields that scroll, over a [bottom] that doesn't. */
@Composable
fun FormPage(
    title: String,
    onBack: () -> Unit,
    bottom: @Composable () -> Unit,
    scroll: ScrollState = rememberScrollState(),
    actions: @Composable RowScope.() -> Unit = {},
    fields: @Composable () -> Unit,
) {
    Scaffold(topBar = { PageTopBar(title, onBack, actions = actions) }) { padding ->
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
                modifier = Modifier.weight(1f).verticalScroll(scroll).testTag(SankalpaTags.FORM),
            ) { fields() }
            bottom()
        }
    }
}

@Composable
fun NameField(state: NewVowState, onIntent: (NewVowIntent) -> Unit) = PranaTextField(
    value = state.name,
    onValueChange = { onIntent(NewVowIntent.ChangeName(it)) },
    label = stringResource(Res.string.new_name),
    supportingText = stringResource(Res.string.new_name_hint),
    keyboardOptions = sentences,
    modifier = Modifier.fillMaxWidth().padding(top = 8.dp).testTag(SankalpaTags.NAME),
)

@Composable
fun AddActionButton(onClick: () -> Unit) {
    val label = stringResource(Res.string.new_action_add)
    IconButton(
        onClick = onClick,
        modifier = Modifier.testTag(SankalpaTags.ADD_ACTION).semantics { contentDescription = label },
    ) { Icon(PranaIcons.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
}

/** One field for each action. */
@Composable
fun ActionFields(state: NewVowState, onIntent: (NewVowIntent) -> Unit) {
    val isDaily = state.terms.choice == RhythmChoice.DAY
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
        stringResource(if (isDaily) Res.string.new_action_hint else Res.string.new_action_hint_other),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

internal val sentences = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)

/** Any number of days, weeks or months, with a few one tap away. */
@Composable
fun LengthChoice(state: NewVowState, today: LocalDate, onIntent: (NewVowIntent) -> Unit) {
    SectionHeader(stringResource(Res.string.new_length_header))
    val choice = state.terms.choice
    val (each, label) = when (choice) {
        RhythmChoice.WEEK -> Res.string.new_weeks to Res.string.new_length_weeks
        RhythmChoice.MONTH -> Res.string.new_months to Res.string.new_length_months
        else -> Res.string.new_days to Res.string.new_length
    }
    ChoiceBar(
        choice.lengths,
        choice.lengths.find { it == state.lengthNumber },
        onSelect = { onIntent(NewVowIntent.ChangeLength(it.toString())) },
        tag = { SankalpaTags.LENGTH_PREFIX + it },
    ) { stringResource(each, it.toString()) }
    NumberField(
        value = state.length,
        onValueChange = { onIntent(NewVowIntent.ChangeLength(it)) },
        label = stringResource(label),
        error = lengthError(state, today),
        modifier = Modifier.testTag(SankalpaTags.LENGTH),
    )
}

/** A vow under way also has a shortest length. */
@Composable
fun lengthError(state: NewVowState, today: LocalDate): String? {
    val shortest = state.shortestLength(today)
    val longest = state.terms.choice.maxLength.toString()
    return when {
        (state.lengthNumber ?: 0) >= shortest -> null
        shortest == 1 -> stringResource(Res.string.new_number_error, longest)
        else -> stringResource(Res.string.edit_number_error, shortest.toString(), longest)
    }
}

@Composable
fun IntentionField(state: NewVowState, onIntent: (NewVowIntent) -> Unit) {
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
fun RestartSwitch(state: NewVowState, onIntent: (NewVowIntent) -> Unit) {
    val isDaily = state.terms.choice == RhythmChoice.DAY
    ExplainedSwitch(
        label = stringResource(if (isDaily) Res.string.new_restart else Res.string.new_restart_other),
        explanation = stringResource(if (isDaily) Res.string.new_restart_sub else Res.string.new_restart_sub_other),
        checked = state.restartOnMiss,
        tag = SankalpaTags.RESTART,
        onChange = { onIntent(NewVowIntent.SetRestartOnMiss(it)) },
    )
}

@Composable
internal fun ExplainedSwitch(
    label: String,
    explanation: String,
    checked: Boolean,
    tag: String,
    onChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(checked, role = Role.Switch, onValueChange = onChange)
            .testTag(tag)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            SmallHint(explanation)
        }
        PranaSwitch(checked = checked, onCheckedChange = null)
    }
}

@Composable
fun SaveError() = Text(
    stringResource(Res.string.error_storage),
    color = MaterialTheme.colorScheme.error,
    modifier = Modifier.padding(top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
)
