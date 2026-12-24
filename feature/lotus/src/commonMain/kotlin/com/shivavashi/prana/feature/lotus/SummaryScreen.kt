package com.shivavashi.prana.feature.lotus

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.DialogAction
import com.shivavashi.prana.designsystem.Hint
import com.shivavashi.prana.designsystem.PranaDialog
import com.shivavashi.prana.designsystem.PranaTextField
import com.shivavashi.prana.designsystem.RowGroup
import com.shivavashi.prana.designsystem.SecondaryButton
import com.shivavashi.prana.designsystem.formatCount
import com.shivavashi.prana.domain.usecase.Lotus
import com.shivavashi.prana.feature.lotus.generated.resources.Res
import com.shivavashi.prana.feature.lotus.generated.resources.action_save
import com.shivavashi.prana.feature.lotus.generated.resources.edit_body
import com.shivavashi.prana.feature.lotus.generated.resources.edit_label
import com.shivavashi.prana.feature.lotus.generated.resources.edit_limit
import com.shivavashi.prana.feature.lotus.generated.resources.edit_title
import com.shivavashi.prana.feature.lotus.generated.resources.edit_undo
import com.shivavashi.prana.feature.lotus.generated.resources.pond_flower_worth
import com.shivavashi.prana.feature.lotus.generated.resources.pond_next
import com.shivavashi.prana.feature.lotus.generated.resources.pond_total
import com.shivavashi.prana.feature.lotus.generated.resources.summary_added
import com.shivavashi.prana.feature.lotus.generated.resources.summary_bloomed
import com.shivavashi.prana.feature.lotus.generated.resources.summary_diyas
import com.shivavashi.prana.feature.lotus.generated.resources.summary_diyas_count
import com.shivavashi.prana.feature.lotus.generated.resources.summary_edit
import com.shivavashi.prana.feature.lotus.generated.resources.summary_explanation
import com.shivavashi.prana.feature.lotus.generated.resources.summary_left_out
import com.shivavashi.prana.feature.lotus.generated.resources.summary_title
import com.shivavashi.prana.model.LotusGrowth
import com.shivavashi.prana.model.MAX_POND_JAPA
import com.shivavashi.prana.model.PondSection
import com.shivavashi.prana.model.typedDigits
import org.jetbrains.compose.resources.stringResource

/** The pond in numbers: for each section its flowers, and how far the next one is. */
@Composable
fun SummaryScreen(
    state: LotusState,
    onIntent: (LotusIntent) -> Unit,
    onOpenSection: (PondSection) -> Unit,
    onBack: () -> Unit,
) {
    LotusPage(stringResource(Res.string.summary_title), state.hasError, onIntent, onBack) { padding ->
        val lotus = state.lotus ?: return@LotusPage
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            Total(lotus, onIntent)
            val sections = PondSection.entries.reversed().map<_, @Composable () -> Unit> { section ->
                { SectionSummary(section, lotus.growth) { onOpenSection(section) } }
            }
            val lamps: @Composable () -> Unit = {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(stringResource(Res.string.summary_diyas), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(Res.string.summary_diyas_count, formatCount(lotus.growth.diyas)))
                }
            }
            RowGroup(sections + lamps)
            Hint(stringResource(Res.string.summary_explanation))
        }
    }
}

@Composable
private fun Total(lotus: Lotus, onIntent: (LotusIntent) -> Unit) {
    var isEditing by rememberSaveable { mutableStateOf(false) }
    Column {
        Text(
            stringResource(Res.string.pond_total, formatCount(lotus.growth.japa.coerceAtLeast(0))),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )
        when {
            lotus.added > 0 -> Hint(stringResource(Res.string.summary_added, formatCount(lotus.added)))
            lotus.added < 0 -> Hint(stringResource(Res.string.summary_left_out, formatCount(-lotus.added)))
        }
    }
    SecondaryButton(onClick = { isEditing = true }) { Text(stringResource(Res.string.summary_edit)) }
    if (isEditing) {
        EditTotalDialog(
            lotus = lotus,
            onSet = {
                isEditing = false
                onIntent(LotusIntent.SetTotal(it))
            },
            onDismiss = { isEditing = false },
        )
    }
}

@Composable
private fun SectionSummary(section: PondSection, growth: LotusGrowth, onOpen: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen).testTag(LotusTags.section(section))
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        FlowerIcon(section, growth, Modifier.size(56.dp))
        Column {
            Text(stringResource(section.label), style = MaterialTheme.typography.titleMedium)
            Hint(stringResource(Res.string.pond_flower_worth, formatCount(section.japaPerFlower)))
            Text(
                stringResource(
                    Res.string.summary_bloomed,
                    formatCount(growth.flowers(section)),
                    formatCount(growth.japaInFlowers(section)),
                ),
                modifier = Modifier.padding(top = 8.dp),
            )
            GrowthBar(section, growth, Modifier.padding(vertical = 6.dp))
            // Small enough for the longest number to stay on one line.
            Text(
                stringResource(Res.string.pond_next, formatCount(growth.japaLeft(section))),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun EditTotalDialog(lotus: Lotus, onSet: (Long?) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(lotus.growth.japa.coerceAtLeast(0).toString()) }
    val total = text.toLongOrNull()?.takeIf { it in 0..MAX_POND_JAPA }
    PranaDialog(
        title = stringResource(Res.string.edit_title),
        onDismiss = onDismiss,
        confirm = DialogAction(stringResource(Res.string.action_save), isEnabled = total != null) { onSet(total) },
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.verticalScroll(rememberScrollState()),
        ) {
            Text(stringResource(Res.string.edit_body))
            PranaTextField(
                value = text,
                onValueChange = { typed -> text = typedDigits(typed, MAX_DIGITS) },
                label = stringResource(Res.string.edit_label),
                isError = total == null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth().testTag(LotusTags.EDIT_FIELD),
            )
            Hint(stringResource(Res.string.edit_limit, formatCount(MAX_POND_JAPA)))
            if (lotus.added != 0L) {
                TextButton(onClick = { onSet(null) }) { Text(stringResource(Res.string.edit_undo)) }
            }
        }
    }
}

/** Those of [MAX_POND_JAPA]. */
private const val MAX_DIGITS = 13
