package com.shivavashi.prana.feature.widget

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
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

/** Beside the names of [Shortcut] in the order. */
private const val HOME_ID = "HOME"

/**
 * What is on the widget, to put in order, above everything that can be there. At least one must stay ticked to save.
 * Null stands for Home's shortcuts. A section that they already open, with these [homeIds], says so while they are
 * ticked, and has no place of its own in the order.
 */
@Composable
internal fun WidgetSettingsScreen(
    initial: WidgetChoice,
    homeIds: Set<String>,
    onSave: (WidgetChoice) -> Unit,
    onCancel: () -> Unit,
) {
    var chosen by rememberSaveable { mutableStateOf(initial.toButtons()) }
    val covered = if (null in chosen) Shortcut.entries.filter { it.isCoveredBy(homeIds) } else emptyList()
    val choose = { button: Shortcut?, isChosen: Boolean ->
        chosen = if (isChosen) chosen + button else chosen - button
    }
    PageScaffold(stringResource(R.string.widget_settings_title), onBack = onCancel) {
        Column(Modifier.fillMaxSize()) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                Text(stringResource(R.string.widget_settings_hint), Modifier.padding(vertical = 8.dp))
                val shown = chosen.filterNot { it in covered }
                SectionHeader(stringResource(R.string.widget_order))
                OrderList(
                    shown.map { OrderItem(it?.name ?: HOME_ID, it.buttonIcon, it.buttonName()) },
                    onMove = { id, to -> chosen = chosen.withMovedAmong(shown, buttonOf(id), to) },
                    onRemove = { choose(buttonOf(it), false) },
                )
                if (null in chosen) {
                    SmallHint(
                        stringResource(R.string.widget_home_shortcuts_hint),
                        Modifier.padding(start = 16.dp, top = 6.dp, end = 16.dp),
                    )
                }
                SectionHeader(stringResource(R.string.widget_add))
                val choices = (listOf(null) + Shortcut.entries).map<_, @Composable () -> Unit> { button ->
                    {
                        val tag = button?.let(WidgetTags::shortcut) ?: WidgetTags.HOME_SHORTCUTS
                        val note = if (button in covered) stringResource(R.string.widget_already_in_home) else null
                        ChoiceRow(button.buttonIcon, button.buttonName(), tag, button in chosen, note) {
                            choose(button, it)
                        }
                    }
                }
                RowGroup(choices)
            }
            SaveRow(isEnabled = chosen.isNotEmpty(), onSave = { onSave(chosen.toChoice()) }, onCancel)
        }
    }
}

private fun WidgetChoice.toButtons(): List<Shortcut?> =
    if (hasHomeShortcuts) sections.take(homeShortcutsAt) + null + sections.drop(homeShortcutsAt) else sections

private fun List<Shortcut?>.toChoice() =
    WidgetChoice(filterNotNull(), hasHomeShortcuts = null in this, homeShortcutsAt = indexOf(null).coerceAtLeast(0))

/** Moves [button] to the index [to] of those that are [shown]; the others keep their places. */
private fun List<Shortcut?>.withMovedAmong(shown: List<Shortcut?>, button: Shortcut?, to: Int): List<Shortcut?> {
    val moved = shown.withMoved(button, to).iterator()
    return map { if (it in shown) moved.next() else it }
}

private fun buttonOf(id: String): Shortcut? = Shortcut.entries.find { it.name == id }

private val Shortcut?.buttonIcon: ImageVector get() = this?.icon ?: PageIcons.Shortcuts

@Composable
private fun Shortcut?.buttonName(): String = stringResource(this?.label ?: R.string.widget_home_shortcuts)

/** Stays at the bottom while the page scrolls. */
@Composable
private fun SaveRow(isEnabled: Boolean, onSave: () -> Unit, onCancel: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        TextButton(onClick = onCancel, modifier = Modifier.testTag(WidgetTags.CANCEL)) {
            Text(stringResource(R.string.widget_cancel))
        }
        PrimaryButton(onClick = onSave, enabled = isEnabled, modifier = Modifier.testTag(WidgetTags.SAVE)) {
            Text(stringResource(R.string.widget_save))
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
