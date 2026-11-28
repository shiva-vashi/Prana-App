@file:OptIn(ExperimentalMaterial3Api::class)

package com.shivavashi.prana.feature.counter.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.CounterViewMode
import com.shivavashi.prana.model.JapaCount
import com.shivavashi.prana.model.ThemeMode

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

/** Global defaults: view, click sound, haptics. */
@Composable
internal fun GlobalSettingsDialog(
    settings: CounterSettings,
    onSave: (CounterViewMode, sound: Boolean, haptics: Boolean, ThemeMode) -> Unit,
    onDismiss: () -> Unit,
) {
    var view by remember { mutableStateOf(settings.defaultView) }
    var sound by remember { mutableStateOf(settings.sound) }
    var haptics by remember { mutableStateOf(settings.haptics) }
    var theme by remember { mutableStateOf(settings.theme) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Settings") },
        text = {
            Column {
                Text("Defaults for every count that doesn't set its own.", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(12.dp))
                ChoiceRow(
                    label = "View",
                    options = CounterViewMode.entries.map { it to it.label },
                    selected = view,
                    onSelect = { view = it },
                )
                SwitchRow("Click sound", sound, TestTags.SOUND_SWITCH) { sound = it }
                SwitchRow("Haptics", haptics, TestTags.HAPTICS_SWITCH) { haptics = it }
                Spacer(Modifier.height(8.dp))
                ChoiceRow(
                    label = "Theme",
                    options = listOf(
                        ThemeMode.SYSTEM to "Phone setting",
                        ThemeMode.LIGHT to "Light",
                        ThemeMode.DARK to "Night",
                    ),
                    selected = theme,
                    onSelect = { theme = it },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(view, sound, haptics, theme) },
                modifier = Modifier.testTag(TestTags.CONFIRM),
            ) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/**
 * Per-count settings: goal, plus view / sound / haptics where null means
 * "use default". Big Minus can't be saved without a goal.
 */
@Composable
internal fun CountSettingsDialog(
    count: JapaCount,
    globals: CounterSettings,
    onSave: (goal: Int?, view: CounterViewMode?, sound: Boolean?, haptics: Boolean?) -> Unit,
    onDismiss: () -> Unit,
    onOpenGroups: (() -> Unit)? = null,
) {
    var goal by remember { mutableStateOf(count.goal?.toString() ?: "") }
    var view by remember { mutableStateOf(count.view) }
    var sound by remember { mutableStateOf(count.sound) }
    var haptics by remember { mutableStateOf(count.haptics) }
    val goalValue = goal.toIntOrNull()?.takeIf { it > 0 }
    val missingGoal = (view ?: globals.defaultView) == CounterViewMode.BIG_MINUS && goalValue == null
    val onOff = { on: Boolean -> if (on) "On" else "Off" }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(count.title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (onOpenGroups != null) {
                    TextButton(onClick = onOpenGroups, modifier = Modifier.testTag(TestTags.OPEN_GROUPS)) {
                        Text("Groups…")
                    }
                }
                NumberField(
                    value = goal,
                    onValueChange = { goal = it },
                    label = "Goal (empty = none)",
                    tag = TestTags.GOAL_FIELD,
                )
                if (missingGoal) {
                    Text(
                        "Big Minus counts down from the goal — set one.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.testTag(TestTags.GOAL_REQUIRED),
                    )
                }
                Spacer(Modifier.height(12.dp))
                ChoiceRow(
                    label = "View",
                    options = listOf<Pair<CounterViewMode?, String>>(null to "Default (${globals.defaultView.label})") +
                        CounterViewMode.entries.map { it to it.label },
                    selected = view,
                    onSelect = { view = it },
                )
                ChoiceRow(
                    label = "Click sound",
                    options = listOf(null to "Default (${onOff(globals.sound)})", true to "On", false to "Off"),
                    selected = sound,
                    onSelect = { sound = it },
                )
                ChoiceRow(
                    label = "Haptics",
                    options = listOf(null to "Default (${onOff(globals.haptics)})", true to "On", false to "Off"),
                    selected = haptics,
                    onSelect = { haptics = it },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(goalValue, view, sound, haptics) },
                enabled = !missingGoal,
                modifier = Modifier.testTag(TestTags.CONFIRM),
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun <T> ChoiceRow(label: String, options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    Text(label, style = MaterialTheme.typography.labelLarge)
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
    ) {
        options.forEach { (value, text) ->
            FilterChip(selected = value == selected, onClick = { onSelect(value) }, label = { Text(text) })
        }
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, tag: String, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange, modifier = Modifier.testTag(tag))
    }
}

@Composable
private fun NumberField(value: String, onValueChange: (String) -> Unit, label: String, tag: String) {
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

/** Stable tags for UI tests. */
object TestTags {
    const val LIST = "counts_list"
    const val NEW_COUNT = "counts_new"
    const val SORT = "counts_sort"
    const val SETTINGS = "counter_settings"
    const val MORE = "counts_more"
    const val ROW_MENU = "count_row_menu"
    const val TITLE_FIELD = "field_title"
    const val GOAL_FIELD = "field_goal"
    const val DONE_FIELD = "field_done"
    const val GOAL_REQUIRED = "goal_required"
    const val SOUND_SWITCH = "switch_sound"
    const val HAPTICS_SWITCH = "switch_haptics"
    const val CONFIRM = "dialog_confirm"
    const val COUNT = "counter_count"
    const val BIG_BUTTON = "counter_big_button"
    const val GROUP_IMPORT = "group_import"
    const val GROUP_IMPORT_MESSAGE = "group_import_message"
    const val INSIGHTS = "group_insights"
    const val LOCKED = "counter_locked"
    const val SMALL_BUTTON = "counter_small_button"
    const val PLUS = "counter_plus"
    const val MINUS = "counter_minus"
    const val SET_GOAL = "counter_set_goal"
    const val BACK = "counter_back"
    const val ERROR = "counter_error"
    const val GROUP_NAME = "field_group_name"
    const val GROUP_TARGET = "field_group_target"
    const val GROUP_HEADER = "group_header"
    const val GROUP_MENU = "group_menu"
    const val NEW_GROUP = "counts_new_group"
    const val NEW_GROUP_FROM_COUNT = "count_new_group"
    const val DELETE_WITH_COUNTS = "group_delete_counts"
    const val COMPLETED = "groups_completed"
    const val GROUPS_TOGGLE = "list_groups_toggle"
    const val COUNTS_TOGGLE = "list_counts_toggle"
    const val OPEN_GROUPS = "count_open_groups"
}
