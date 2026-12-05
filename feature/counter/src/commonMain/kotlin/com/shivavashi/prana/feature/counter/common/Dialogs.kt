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
import com.shivavashi.prana.model.CounterViewMode

internal val CounterViewMode.label: String
    get() = when (this) {
        CounterViewMode.BIG_PLUS -> "Big Plus"
        CounterViewMode.BIG_MINUS -> "Big Minus"
        CounterViewMode.CLASSIC -> "Classic"
    }

/** Title + optional goal, for creating a count. */
@Composable
internal fun NewCountDialog(
    onCreate: (title: String, goal: Int?) -> Unit,
    onDismiss: () -> Unit,
    heading: String = "New count",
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
                    label = { Text("Title") },
                    modifier = Modifier.fillMaxWidth().testTag(TestTags.TITLE_FIELD),
                )
                Spacer(Modifier.height(8.dp))
                NumberField(
                    value = goal,
                    onValueChange = { goal = it },
                    label = "Goal (optional)",
                    tag = TestTags.GOAL_FIELD,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onCreate(title.text.trim(), goal.toIntOrNull()) },
                enabled = title.text.isNotBlank(),
                modifier = Modifier.testTag(TestTags.CONFIRM),
            ) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
internal fun RenameDialog(current: String, onRename: (String) -> Unit, onDismiss: () -> Unit) {
    var title by remember { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename") },
        text = {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(MAX_TITLE) },
                singleLine = true,
                label = { Text("Title") },
                modifier = Modifier.fillMaxWidth().testTag(TestTags.TITLE_FIELD),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onRename(title.trim()) },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag(TestTags.CONFIRM),
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** Set the number done directly. */
@Composable
internal fun EditDoneDialog(current: Int, onSave: (Int) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(current.toString()) }
    val parsed = text.toIntOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set count") },
        text = {
            NumberField(
                value = text,
                onValueChange = { text = it },
                label = "Japa done",
                tag = TestTags.DONE_FIELD,
            )
        },
        confirmButton = {
            TextButton(
                onClick = { parsed?.let(onSave) },
                enabled = parsed != null,
                modifier = Modifier.testTag(TestTags.CONFIRM),
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
internal fun ConfirmResetDialog(title: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reset “$title” to 0?") },
        text = { Text("The count goes back to zero. Its goal and settings stay.") },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag(TestTags.CONFIRM)) { Text("Reset") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
internal fun ConfirmDeleteDialog(title: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete “$title”?") },
        text = { Text("The count and its total are removed, including from its groups.") },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag(TestTags.CONFIRM)) {
                Text("Delete", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
internal fun NumberField(value: String, onValueChange: (String) -> Unit, label: String, tag: String) {
    OutlinedTextField(
        value = value,
        onValueChange = { input -> onValueChange(input.filter { it.isDigit() }.take(MAX_DIGITS)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth().testTag(tag),
    )
}

private const val MAX_TITLE = 60
private const val MAX_DIGITS = 7
