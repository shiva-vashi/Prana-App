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
import com.shivavashi.prana.feature.counter.generated.resources.Res
import com.shivavashi.prana.feature.counter.generated.resources.action_cancel
import com.shivavashi.prana.feature.counter.generated.resources.action_save
import com.shivavashi.prana.feature.counter.generated.resources.settings_click_sound
import com.shivavashi.prana.feature.counter.generated.resources.settings_default_value
import com.shivavashi.prana.feature.counter.generated.resources.settings_defaults_hint
import com.shivavashi.prana.feature.counter.generated.resources.settings_goal_or_none
import com.shivavashi.prana.feature.counter.generated.resources.settings_goal_required
import com.shivavashi.prana.feature.counter.generated.resources.settings_haptics
import com.shivavashi.prana.feature.counter.generated.resources.settings_keep_screen_on
import com.shivavashi.prana.feature.counter.generated.resources.settings_off
import com.shivavashi.prana.feature.counter.generated.resources.settings_on
import com.shivavashi.prana.feature.counter.generated.resources.settings_open_groups
import com.shivavashi.prana.feature.counter.generated.resources.settings_theme
import com.shivavashi.prana.feature.counter.generated.resources.settings_title
import com.shivavashi.prana.feature.counter.generated.resources.settings_view
import com.shivavashi.prana.feature.counter.generated.resources.settings_volume_keys
import com.shivavashi.prana.feature.counter.generated.resources.theme_dark
import com.shivavashi.prana.feature.counter.generated.resources.theme_light
import com.shivavashi.prana.feature.counter.generated.resources.theme_system
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.CounterViewMode
import com.shivavashi.prana.model.ThemeMode
import org.jetbrains.compose.resources.stringResource

/**
 * Global defaults (view, click sound, haptics), screen and volume key behaviour,
 * and the theme. [onSave] gets [settings] with the changes.
 */
@Composable
internal fun GlobalSettingsDialog(
    settings: CounterSettings,
    onSave: (CounterSettings) -> Unit,
    onDismiss: () -> Unit,
    showVolumeKeys: Boolean = volumeKeysSupported,
) {
    var view by remember { mutableStateOf(settings.defaultView) }
    var sound by remember { mutableStateOf(settings.sound) }
    var haptics by remember { mutableStateOf(settings.haptics) }
    var keepScreenOn by remember { mutableStateOf(settings.keepScreenOn) }
    var volumeKeys by remember { mutableStateOf(settings.volumeKeys) }
    var theme by remember { mutableStateOf(settings.theme) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.settings_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(Res.string.settings_defaults_hint), style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(12.dp))
                ChoiceRow(
                    label = stringResource(Res.string.settings_view),
                    options = CounterViewMode.entries.map { it to it.label },
                    selected = view,
                    onSelect = { view = it },
                )
                SwitchRow(stringResource(Res.string.settings_click_sound), sound, TestTags.SOUND_SWITCH) { sound = it }
                SwitchRow(stringResource(Res.string.settings_haptics), haptics, TestTags.HAPTICS_SWITCH) {
                    haptics = it
                }
                SwitchRow(
                    stringResource(Res.string.settings_keep_screen_on),
                    keepScreenOn,
                    TestTags.KEEP_SCREEN_ON_SWITCH,
                ) { keepScreenOn = it }
                if (showVolumeKeys) {
                    SwitchRow(
                        stringResource(Res.string.settings_volume_keys),
                        volumeKeys,
                        TestTags.VOLUME_KEYS_SWITCH,
                    ) { volumeKeys = it }
                }
                Spacer(Modifier.height(8.dp))
                ChoiceRow(
                    label = stringResource(Res.string.settings_theme),
                    options = listOf(
                        ThemeMode.SYSTEM to stringResource(Res.string.theme_system),
                        ThemeMode.LIGHT to stringResource(Res.string.theme_light),
                        ThemeMode.DARK to stringResource(Res.string.theme_dark),
                    ),
                    selected = theme,
                    onSelect = { theme = it },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        settings.copy(
                            defaultView = view,
                            sound = sound,
                            haptics = haptics,
                            keepScreenOn = keepScreenOn,
                            volumeKeys = volumeKeys,
                            theme = theme,
                        ),
                    )
                },
                modifier = Modifier.testTag(TestTags.CONFIRM),
            ) {
                Text(stringResource(Res.string.action_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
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
    val on = stringResource(Res.string.settings_on)
    val off = stringResource(Res.string.settings_off)
    val onOff = { value: Boolean -> if (value) on else off }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(count.title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (onOpenGroups != null) {
                    TextButton(onClick = onOpenGroups, modifier = Modifier.testTag(TestTags.OPEN_GROUPS)) {
                        Text(stringResource(Res.string.settings_open_groups))
                    }
                }
                NumberField(
                    value = goal,
                    onValueChange = { goal = it },
                    label = stringResource(Res.string.settings_goal_or_none),
                    tag = TestTags.GOAL_FIELD,
                )
                if (missingGoal) {
                    Text(
                        stringResource(Res.string.settings_goal_required),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.testTag(TestTags.GOAL_REQUIRED),
                    )
                }
                Spacer(Modifier.height(12.dp))
                ChoiceRow(
                    label = stringResource(Res.string.settings_view),
                    options =
                    listOf<Pair<CounterViewMode?, String>>(
                        null to stringResource(Res.string.settings_default_value, globals.defaultView.label),
                    ) +
                        CounterViewMode.entries.map { it to it.label },
                    selected = view,
                    onSelect = { view = it },
                )
                ChoiceRow(
                    label = stringResource(Res.string.settings_click_sound),
                    options = listOf(
                        null to stringResource(Res.string.settings_default_value, onOff(globals.sound)),
                        true to on,
                        false to off,
                    ),
                    selected = sound,
                    onSelect = { sound = it },
                )
                ChoiceRow(
                    label = stringResource(Res.string.settings_haptics),
                    options = listOf(
                        null to stringResource(Res.string.settings_default_value, onOff(globals.haptics)),
                        true to on,
                        false to off,
                    ),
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
            ) { Text(stringResource(Res.string.action_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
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
internal fun SwitchRow(label: String, checked: Boolean, tag: String, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange, modifier = Modifier.testTag(tag))
    }
}
