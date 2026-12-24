package com.shivavashi.prana.feature.silence

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.PranaIcons
import com.shivavashi.prana.designsystem.PranaTextField
import com.shivavashi.prana.feature.silence.generated.resources.Res
import com.shivavashi.prana.feature.silence.generated.resources.silence_attempts
import com.shivavashi.prana.feature.silence.generated.resources.silence_count_error
import com.shivavashi.prana.feature.silence.generated.resources.silence_less
import com.shivavashi.prana.feature.silence.generated.resources.silence_more
import com.shivavashi.prana.feature.silence.generated.resources.silence_note
import com.shivavashi.prana.feature.silence.generated.resources.silence_thoughts
import com.shivavashi.prana.model.MAX_SILENCE_COUNT
import com.shivavashi.prana.model.MAX_SILENCE_NOTE
import com.shivavashi.prana.model.SilenceSession
import com.shivavashi.prana.model.typedDigits
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.stringResource

/** What the user says about a sitting. The numbers are as typed: digits only, can be empty. */
@Serializable
data class SilenceForm(val typedThoughts: String = "0", val typedAttempts: String = "0", val note: String = "") {
    val thoughts: Int? get() = typedThoughts.toIntOrNull()
    val attempts: Int? get() = typedAttempts.toIntOrNull()
    val isValid: Boolean get() = thoughts != null && attempts != null
}

internal fun SilenceSession.toForm() = SilenceForm((thoughts ?: 0).toString(), (attempts ?: 0).toString(), note)

/** The questions, on the page after a sitting and in the dialog that edits one. */
@Composable
internal fun SilenceFormFields(form: SilenceForm, onChange: (SilenceForm) -> Unit, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = modifier) {
        CountField(
            stringResource(Res.string.silence_thoughts),
            form.typedThoughts,
            SilenceTags.THOUGHTS,
        ) { onChange(form.copy(typedThoughts = it)) }
        CountField(
            stringResource(Res.string.silence_attempts),
            form.typedAttempts,
            SilenceTags.ATTEMPTS,
        ) { onChange(form.copy(typedAttempts = it)) }
        PranaTextField(
            value = form.note,
            onValueChange = { onChange(form.copy(note = it.take(MAX_SILENCE_NOTE))) },
            label = stringResource(Res.string.silence_note),
            minLines = 2,
            modifier = Modifier.fillMaxWidth().testTag(SilenceTags.NOTE),
        )
    }
}

@Composable
private fun CountField(question: String, typed: String, tag: String, onChange: (String) -> Unit) {
    val value = typed.toIntOrNull()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(question, style = MaterialTheme.typography.titleMedium)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StepButton(
                PranaIcons.Remove,
                stringResource(Res.string.silence_less, question),
                tag + SilenceTags.LESS,
                value != 0,
            ) { onChange(((value ?: 0) - 1).coerceAtLeast(0).toString()) }
            ProvideTextStyle(MaterialTheme.typography.titleLarge.copy(textAlign = TextAlign.Center)) {
                PranaTextField(
                    value = typed,
                    label = null,
                    onValueChange = { text -> onChange(typedDigits(text, COUNT_DIGITS)) },
                    isError = value == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f).semantics { contentDescription = question }.testTag(tag),
                )
            }
            StepButton(
                PranaIcons.Add,
                stringResource(Res.string.silence_more, question),
                tag + SilenceTags.MORE,
                value != MAX_SILENCE_COUNT,
            ) { onChange(((value ?: 0) + 1).toString()) }
        }
        if (value == null) {
            Text(
                stringResource(Res.string.silence_count_error, MAX_SILENCE_COUNT.toString()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun StepButton(icon: ImageVector, label: String, tag: String, enabled: Boolean, onClick: () -> Unit) {
    FilledTonalIconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.semantics { contentDescription = label }.testTag(tag),
    ) { Icon(icon, contentDescription = null) }
}

/** As many digits as [MAX_SILENCE_COUNT] has. */
private const val COUNT_DIGITS = 4
