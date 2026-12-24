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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.OrderItem
import com.shivavashi.prana.designsystem.OrderList
import com.shivavashi.prana.designsystem.PageIcon
import com.shivavashi.prana.designsystem.PageIcons
import com.shivavashi.prana.designsystem.PageScaffold
import com.shivavashi.prana.designsystem.PrimaryButton
import com.shivavashi.prana.designsystem.RoundCheck
import com.shivavashi.prana.designsystem.RowGroup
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
 * ticked to save. A section that Home's shortcuts, with these [homeIds], already open says so while they are ticked.
 */
@Composable
internal fun WidgetSettingsScreen(
    initial: WidgetChoice,
    homeIds: Set<String>,
    onSave: (WidgetChoice) -> Unit,
    onCancel: () -> Unit,
) {
    var chosen by rememberSaveable { mutableStateOf(initial.sections) }
    var hasHomeShortcuts by rememberSaveable { mutableStateOf(initial.hasHomeShortcuts) }
    val choice = WidgetChoice(chosen, hasHomeShortcuts)
    val covered = if (hasHomeShortcuts) Shortcut.entries.filter { it.isCoveredBy(homeIds) } else emptyList()
    PageScaffold(stringResource(R.string.widget_settings_title), onBack = onCancel) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Text(stringResource(R.string.widget_settings_hint), Modifier.padding(vertical = 8.dp))
            val home = stringResource(R.string.widget_home_shortcuts)
            RowGroup({
                ChoiceRow(PageIcons.Shortcuts, home, WidgetTags.HOME_SHORTCUTS, hasHomeShortcuts) {
                    hasHomeShortcuts = it
                }
            })
            SmallHint(
                stringResource(R.string.widget_home_shortcuts_hint),
                Modifier.padding(start = 16.dp, top = 6.dp, end = 16.dp, bottom = 16.dp),
            )
            val sections = Shortcut.entries.map<_, @Composable () -> Unit> { shortcut ->
                {
                    val tag = WidgetTags.shortcut(shortcut)
                    val note = if (shortcut in covered) stringResource(R.string.widget_already_in_home) else null
                    ChoiceRow(shortcut.icon, stringResource(shortcut.label), tag, shortcut in chosen, note) { checked ->
                        chosen = if (checked) chosen + shortcut else chosen - shortcut
                    }
                }
            }
            RowGroup(sections)
            if (chosen.size > 1) {
                SectionHeader(stringResource(R.string.widget_order))
                if (chosen.any { it in covered }) SmallHint(stringResource(R.string.widget_order_covered))
                OrderList(
                    chosen.map { OrderItem(it.name, it.icon, stringResource(it.label)) },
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
                PrimaryButton(
                    onClick = { onSave(choice) },
                    enabled = !choice.isEmpty,
                    modifier = Modifier.testTag(WidgetTags.SAVE),
                ) { Text(stringResource(R.string.widget_save)) }
            }
        }
    }
}

/** The whole row is the checkbox, so screen readers say its name and the [note] under it. */
@Composable
private fun ChoiceRow(
    icon: ImageVector,
    name: String,
    tag: String,
    checked: Boolean,
    note: String? = null,
    onChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(checked, role = Role.Checkbox, onValueChange = onChange)
            .testTag(tag)
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp),
    ) {
        PageIcon(icon)
        Column(Modifier.weight(1f)) {
            Text(name)
            if (note != null) SmallHint(note)
        }
        RoundCheck(checked)
    }
}
