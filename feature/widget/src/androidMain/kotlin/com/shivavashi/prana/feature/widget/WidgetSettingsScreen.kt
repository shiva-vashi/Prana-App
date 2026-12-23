package com.shivavashi.prana.feature.widget

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.OrderItem
import com.shivavashi.prana.designsystem.OrderList
import com.shivavashi.prana.designsystem.PageScaffold
import com.shivavashi.prana.designsystem.SectionHeader
import com.shivavashi.prana.designsystem.SmallHint
import com.shivavashi.prana.designsystem.withMoved

internal object WidgetTags {
    const val SAVE = "widget_save"
    const val CANCEL = "widget_cancel"
    const val HOME_SHORTCUTS = "widget_home_shortcuts"
    fun shortcut(shortcut: Shortcut) = "widget_shortcut_${shortcut.name}"
}

/**
 * A checkbox for Home's shortcuts and one for each section, above the order of the sections. At least one must stay
 * ticked to save.
 */
@Composable
internal fun WidgetSettingsScreen(initial: WidgetChoice, onSave: (WidgetChoice) -> Unit, onCancel: () -> Unit) {
    var chosen by rememberSaveable { mutableStateOf(initial.sections) }
    var hasHomeShortcuts by rememberSaveable { mutableStateOf(initial.hasHomeShortcuts) }
    val choice = WidgetChoice(chosen, hasHomeShortcuts)
    PageScaffold(stringResource(R.string.widget_settings_title), onBack = onCancel) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Text(stringResource(R.string.widget_settings_hint), Modifier.padding(vertical = 8.dp))
            val home = stringResource(R.string.widget_home_shortcuts)
            ChoiceRow("⭐", home, WidgetTags.HOME_SHORTCUTS, hasHomeShortcuts) { hasHomeShortcuts = it }
            SmallHint(stringResource(R.string.widget_home_shortcuts_hint))
            Shortcut.entries.forEach { shortcut ->
                val tag = WidgetTags.shortcut(shortcut)
                ChoiceRow(shortcut.emoji, stringResource(shortcut.label), tag, shortcut in chosen) { checked ->
                    chosen = if (checked) chosen + shortcut else chosen - shortcut
                }
            }
            if (chosen.size > 1) {
                SectionHeader(stringResource(R.string.widget_order))
                OrderList(
                    chosen.map { OrderItem(it.name, it.emoji, stringResource(it.label)) },
                    onMove = { name, to -> chosen = chosen.withMoved(Shortcut.valueOf(name), to) },
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
            ) {
                TextButton(onClick = onCancel, modifier = Modifier.testTag(WidgetTags.CANCEL)) {
                    Text(stringResource(R.string.widget_cancel))
                }
                Button(
                    onClick = { onSave(choice) },
                    enabled = !choice.isEmpty,
                    modifier = Modifier.testTag(WidgetTags.SAVE),
                ) { Text(stringResource(R.string.widget_save)) }
            }
        }
    }
}

/** The whole row is the checkbox, so screen readers say its name. */
@Composable
private fun ChoiceRow(icon: String, name: String, tag: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(checked, role = Role.Checkbox, onValueChange = onChange)
            .heightIn(min = 48.dp)
            .testTag(tag),
    ) {
        Text(icon, Modifier.clearAndSetSemantics {})
        Text(name, Modifier.weight(1f))
        Checkbox(checked = checked, onCheckedChange = null)
    }
}
