package com.shivavashi.prana.feature.shortcuts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.Hint
import com.shivavashi.prana.designsystem.MessageEffect
import com.shivavashi.prana.designsystem.OrderItem
import com.shivavashi.prana.designsystem.OrderList
import com.shivavashi.prana.designsystem.PageScaffold
import com.shivavashi.prana.designsystem.SectionHeader
import com.shivavashi.prana.designsystem.shortcut.AppShortcut
import com.shivavashi.prana.designsystem.shortcut.text
import com.shivavashi.prana.feature.shortcuts.generated.resources.Res
import com.shivavashi.prana.feature.shortcuts.generated.resources.error_storage
import com.shivavashi.prana.feature.shortcuts.generated.resources.shortcuts_hint
import com.shivavashi.prana.feature.shortcuts.generated.resources.shortcuts_more
import com.shivavashi.prana.feature.shortcuts.generated.resources.shortcuts_none
import com.shivavashi.prana.feature.shortcuts.generated.resources.shortcuts_order
import com.shivavashi.prana.feature.shortcuts.generated.resources.shortcuts_title
import com.shivavashi.prana.model.MAX_SHORTCUTS
import org.jetbrains.compose.resources.stringResource

/** What is on Home, to put in order, above everything that can be there. Each change is saved at once. */
@Composable
fun EditShortcutsScreen(state: ShortcutsState, onIntent: (ShortcutsIntent) -> Unit, onBack: () -> Unit) {
    val snackbar = remember { SnackbarHostState() }
    MessageEffect(Res.string.error_storage.takeIf { state.hasError }, snackbar) {
        onIntent(ShortcutsIntent.DismissError)
    }
    PageScaffold(stringResource(Res.string.shortcuts_title), onBack, snackbar) {
        if (state.isLoading) return@PageScaffold
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            modifier = Modifier.fillMaxSize().testTag(ShortcutsTags.LIST),
        ) {
            item { Hint(stringResource(Res.string.shortcuts_hint, MAX_SHORTCUTS.toString())) }
            item { SectionHeader(stringResource(Res.string.shortcuts_order)) }
            if (state.chosen.isEmpty()) item { Hint(stringResource(Res.string.shortcuts_none)) }
            item {
                OrderList(
                    state.chosen.map { OrderItem(it.id, it.icon, it.name.text()) },
                    onMove = { id, to -> onIntent(ShortcutsIntent.Move(id, to)) },
                )
            }
            state.groups.forEach { group ->
                item { SectionHeader(stringResource(group.title ?: Res.string.shortcuts_more)) }
                items(group.shortcuts) { shortcut ->
                    val isChosen = state.chosen.any { it.id == shortcut.id }
                    ChoiceRow(shortcut, isChosen, isEnabled = isChosen || !state.isFull) {
                        onIntent(ShortcutsIntent.Choose(shortcut.id, it))
                    }
                }
            }
        }
    }
}

/** The whole row is the checkbox, so screen readers say its name. */
@Composable
private fun ChoiceRow(shortcut: AppShortcut, isChosen: Boolean, isEnabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(isChosen, enabled = isEnabled, role = Role.Checkbox, onValueChange = onChange)
            .heightIn(min = 48.dp)
            .testTag(ShortcutsTags.CHOICE_PREFIX + shortcut.id),
    ) {
        Text(shortcut.icon, Modifier.clearAndSetSemantics {})
        Text(shortcut.name.text(), Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Checkbox(checked = isChosen, onCheckedChange = null, enabled = isEnabled)
    }
}
