@file:OptIn(ExperimentalMaterial3Api::class)

package com.shivavashi.prana.feature.counter.common

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.feature.counter.generated.resources.Res
import com.shivavashi.prana.feature.counter.generated.resources.action_cancel
import com.shivavashi.prana.feature.counter.generated.resources.action_create
import com.shivavashi.prana.feature.counter.generated.resources.action_delete
import com.shivavashi.prana.feature.counter.generated.resources.action_reset
import com.shivavashi.prana.feature.counter.generated.resources.action_save
import com.shivavashi.prana.feature.counter.generated.resources.count_delete_body
import com.shivavashi.prana.feature.counter.generated.resources.count_delete_title
import com.shivavashi.prana.feature.counter.generated.resources.count_field_done
import com.shivavashi.prana.feature.counter.generated.resources.count_field_goal_optional
import com.shivavashi.prana.feature.counter.generated.resources.count_field_title
import com.shivavashi.prana.feature.counter.generated.resources.count_new_title
import com.shivavashi.prana.feature.counter.generated.resources.count_rename_title
import com.shivavashi.prana.feature.counter.generated.resources.count_reset_body
import com.shivavashi.prana.feature.counter.generated.resources.count_reset_title
import com.shivavashi.prana.feature.counter.generated.resources.count_set_title
import com.shivavashi.prana.feature.counter.generated.resources.view_big_minus
import com.shivavashi.prana.feature.counter.generated.resources.view_big_plus
import com.shivavashi.prana.feature.counter.generated.resources.view_classic
import com.shivavashi.prana.model.CounterViewMode
import com.shivavashi.prana.model.typedDigits
import org.jetbrains.compose.resources.stringResource

internal val CounterViewMode.label: String
    @Composable get() = stringResource(
        when (this) {
            CounterViewMode.BIG_PLUS -> Res.string.view_big_plus
            CounterViewMode.BIG_MINUS -> Res.string.view_big_minus
            CounterViewMode.CLASSIC -> Res.string.view_classic
        },
    )

/** Title + optional goal, for creating a count. */
@Composable
internal fun NewCountDialog(
    onCreate: (title: String, goal: Int?) -> Unit,
    onDismiss: () -> Unit,
    heading: String = stringResource(Res.string.count_new_title),
    defaultTitle: String = "",
    /** Pre-filled goal, e.g. a group's daily pace; null leaves it empty (it's optional). */
    defaultGoal: Int? = null,
) {
    // Pre-filled and fully selected, so typing replaces it and "Create" accepts it.
    var title by remember {
        mutableStateOf(TextFieldValue(defaultTitle, selection = TextRange(0, defaultTitle.length)))
    }
    var goal by remember { mutableStateOf(defaultGoal?.toString().orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(heading) },
        text = {
            Column {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = if (it.text.length > MAX_TITLE) it.copy(text = it.text.take(MAX_TITLE)) else it
                    },
                    singleLine = true,
                    label = { Text(stringResource(Res.string.count_field_title)) },
                    modifier = Modifier.fillMaxWidth().testTag(TestTags.TITLE_FIELD),
                )
                Spacer(Modifier.height(8.dp))
                NumberField(
                    value = goal,
                    onValueChange = { goal = it },
                    label = stringResource(Res.string.count_field_goal_optional),
                    tag = TestTags.GOAL_FIELD,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onCreate(title.text.trim(), goal.toIntOrNull()) },
                enabled = title.text.isNotBlank(),
                modifier = Modifier.testTag(TestTags.CONFIRM),
            ) { Text(stringResource(Res.string.action_create)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}

@Composable
internal fun RenameDialog(current: String, onRename: (String) -> Unit, onDismiss: () -> Unit) {
    var title by remember { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.count_rename_title)) },
        text = {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(MAX_TITLE) },
                singleLine = true,
                label = { Text(stringResource(Res.string.count_field_title)) },
                modifier = Modifier.fillMaxWidth().testTag(TestTags.TITLE_FIELD),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onRename(title.trim()) },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag(TestTags.CONFIRM),
            ) { Text(stringResource(Res.string.action_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}

/** Set the number done directly. */
@Composable
internal fun EditDoneDialog(current: Int, onSave: (Int) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(current.toString()) }
    val parsed = text.toIntOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.count_set_title)) },
        text = {
            NumberField(
                value = text,
                onValueChange = { text = it },
                label = stringResource(Res.string.count_field_done),
                tag = TestTags.DONE_FIELD,
            )
        },
        confirmButton = {
            TextButton(
                onClick = { parsed?.let(onSave) },
                enabled = parsed != null,
                modifier = Modifier.testTag(TestTags.CONFIRM),
            ) { Text(stringResource(Res.string.action_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}

@Composable
internal fun ConfirmResetDialog(title: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.count_reset_title, title)) },
        text = { Text(stringResource(Res.string.count_reset_body)) },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag(TestTags.CONFIRM)) {
                Text(stringResource(Res.string.action_reset))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}

@Composable
internal fun ConfirmDeleteDialog(title: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.count_delete_title, title)) },
        text = { Text(stringResource(Res.string.count_delete_body)) },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag(TestTags.CONFIRM)) {
                Text(stringResource(Res.string.action_delete), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}

@Composable
internal fun NumberField(value: String, onValueChange: (String) -> Unit, label: String, tag: String) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(typedDigits(it, MAX_DIGITS)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth().testTag(tag),
    )
}

private const val MAX_TITLE = 60
private const val MAX_DIGITS = 7
