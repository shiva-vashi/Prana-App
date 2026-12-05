@file:OptIn(ExperimentalMaterial3Api::class)

package com.shivavashi.prana.feature.counter.common

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.CounterViewMode
import com.shivavashi.prana.model.ThemeMode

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
    count: Count,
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
