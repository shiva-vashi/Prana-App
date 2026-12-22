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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.shivavashi.prana.designsystem.formatCount
import com.shivavashi.prana.domain.usecase.Lotus
import com.shivavashi.prana.feature.lotus.generated.resources.Res
import com.shivavashi.prana.feature.lotus.generated.resources.action_cancel
import com.shivavashi.prana.feature.lotus.generated.resources.action_save
import com.shivavashi.prana.feature.lotus.generated.resources.edit_body
import com.shivavashi.prana.feature.lotus.generated.resources.edit_label
import com.shivavashi.prana.feature.lotus.generated.resources.edit_limit
import com.shivavashi.prana.feature.lotus.generated.resources.edit_title
import com.shivavashi.prana.feature.lotus.generated.resources.edit_undo
import com.shivavashi.prana.feature.lotus.generated.resources.pond_growing
import com.shivavashi.prana.feature.lotus.generated.resources.pond_total
import com.shivavashi.prana.feature.lotus.generated.resources.summary_added
import com.shivavashi.prana.feature.lotus.generated.resources.summary_bloomed
import com.shivavashi.prana.feature.lotus.generated.resources.summary_diyas
import com.shivavashi.prana.feature.lotus.generated.resources.summary_diyas_count
import com.shivavashi.prana.feature.lotus.generated.resources.summary_each
import com.shivavashi.prana.feature.lotus.generated.resources.summary_edit
import com.shivavashi.prana.feature.lotus.generated.resources.summary_explanation
import com.shivavashi.prana.feature.lotus.generated.resources.summary_left_out
import com.shivavashi.prana.feature.lotus.generated.resources.summary_title
import com.shivavashi.prana.model.LotusGrowth
import com.shivavashi.prana.model.MAX_POND_JAPA
import com.shivavashi.prana.model.PondSection
import org.jetbrains.compose.resources.stringResource

/** The pond in numbers. Every japa is in exactly one row: only red also shows the flower that is growing. */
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
            PondSection.entries.reversed().forEach { section ->
                HorizontalDivider()
                SectionSummary(section, lotus.growth) { onOpenSection(section) }
            }
            HorizontalDivider()
            Column {
                Text(stringResource(Res.string.summary_diyas), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(Res.string.summary_diyas_count, formatCount(lotus.growth.diyas)))
            }
            Quiet(stringResource(Res.string.summary_explanation))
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
            lotus.added > 0 -> Quiet(stringResource(Res.string.summary_added, formatCount(lotus.added)))
            lotus.added < 0 -> Quiet(stringResource(Res.string.summary_left_out, formatCount(-lotus.added)))
        }
    }
    OutlinedButton(onClick = { isEditing = true }) { Text(stringResource(Res.string.summary_edit)) }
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
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen).testTag(LotusTags.section(section)),
    ) {
        FlowerIcon(section, Modifier.size(56.dp))
        Column {
            Text(stringResource(section.texts.title), style = MaterialTheme.typography.titleMedium)
            Quiet(stringResource(section.texts.meaning))
            Text(
                stringResource(
                    Res.string.summary_bloomed,
                    formatCount(growth.flowers(section)),
                    formatCount(growth.japaInFlowers(section)),
                ),
            )
            if (section == PondSection.RED) {
                Text(
                    stringResource(
                        Res.string.pond_growing,
                        formatCount(growth.japaTowardsNext(section)),
                        formatCount(section.japaPerFlower),
                    ),
                )
            }
            Quiet(stringResource(Res.string.summary_each, formatCount(section.japaPerFlower)))
        }
    }
}

@Composable
private fun EditTotalDialog(lotus: Lotus, onSet: (Long?) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(lotus.growth.japa.coerceAtLeast(0).toString()) }
    val total = text.toLongOrNull()?.takeIf { it in 0..MAX_POND_JAPA }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.edit_title)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                Text(stringResource(Res.string.edit_body))
                OutlinedTextField(
                    value = text,
                    onValueChange = { typed -> text = typed.filter { it in '0'..'9' }.take(MAX_DIGITS) },
                    label = { Text(stringResource(Res.string.edit_label)) },
                    isError = total == null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag(LotusTags.EDIT_FIELD),
                )
                Quiet(stringResource(Res.string.edit_limit, formatCount(MAX_POND_JAPA)))
                if (lotus.added != 0L) {
                    TextButton(onClick = { onSet(null) }) { Text(stringResource(Res.string.edit_undo)) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSet(total) }, enabled = total != null) {
                Text(stringResource(Res.string.action_save))
            }
        },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}

/** Those of [MAX_POND_JAPA]. */
private const val MAX_DIGITS = 13
