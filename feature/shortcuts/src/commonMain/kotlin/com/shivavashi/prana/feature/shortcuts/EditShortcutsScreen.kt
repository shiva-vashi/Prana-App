package com.shivavashi.prana.feature.shortcuts

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.Hint
import com.shivavashi.prana.designsystem.MessageEffect
import com.shivavashi.prana.designsystem.OrderItem
import com.shivavashi.prana.designsystem.OrderList
import com.shivavashi.prana.designsystem.PageIcon
import com.shivavashi.prana.designsystem.PageScaffold
import com.shivavashi.prana.designsystem.PranaIcons
import com.shivavashi.prana.designsystem.RoundCheck
import com.shivavashi.prana.designsystem.RowGroup
import com.shivavashi.prana.designsystem.SectionHeader
import com.shivavashi.prana.designsystem.shortcut.AppShortcut
import com.shivavashi.prana.designsystem.shortcut.text
import com.shivavashi.prana.feature.shortcuts.generated.resources.Res
import com.shivavashi.prana.feature.shortcuts.generated.resources.error_storage
import com.shivavashi.prana.feature.shortcuts.generated.resources.shortcuts_add
import com.shivavashi.prana.feature.shortcuts.generated.resources.shortcuts_full
import com.shivavashi.prana.feature.shortcuts.generated.resources.shortcuts_group_chosen
import com.shivavashi.prana.feature.shortcuts.generated.resources.shortcuts_group_closed
import com.shivavashi.prana.feature.shortcuts.generated.resources.shortcuts_group_none
import com.shivavashi.prana.feature.shortcuts.generated.resources.shortcuts_group_open
import com.shivavashi.prana.feature.shortcuts.generated.resources.shortcuts_more
import com.shivavashi.prana.feature.shortcuts.generated.resources.shortcuts_none
import com.shivavashi.prana.feature.shortcuts.generated.resources.shortcuts_order
import com.shivavashi.prana.feature.shortcuts.generated.resources.shortcuts_title
import com.shivavashi.prana.model.MAX_SHORTCUTS
import org.jetbrains.compose.resources.stringResource

/**
 * What is on Home, to put in order, above everything that can be there, in groups that start closed. Each change is
 * saved at once.
 */
@Composable
fun EditShortcutsScreen(state: ShortcutsState, onIntent: (ShortcutsIntent) -> Unit, onBack: () -> Unit) {
    val snackbar = remember { SnackbarHostState() }
    MessageEffect(Res.string.error_storage.takeIf { state.hasError }, snackbar) {
        onIntent(ShortcutsIntent.DismissError)
    }
    var open by rememberSaveable { mutableStateOf(emptyList<String>()) }
    PageScaffold(stringResource(Res.string.shortcuts_title), onBack, snackbar) {
        if (state.isLoading) return@PageScaffold
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().testTag(ShortcutsTags.LIST),
        ) {
            item {
                val chosen = state.chosen.size.toString()
                SectionHeader(stringResource(Res.string.shortcuts_order, chosen, MAX_SHORTCUTS.toString()))
            }
            if (state.chosen.isEmpty()) item { Hint(stringResource(Res.string.shortcuts_none)) }
            item {
                OrderList(
                    state.chosen.map { OrderItem(it.id, it.icon, it.name.text()) },
                    onMove = { id, to -> onIntent(ShortcutsIntent.Move(id, to)) },
                    onRemove = { onIntent(ShortcutsIntent.Choose(it, isChosen = false)) },
                )
            }
            item { SectionHeader(stringResource(Res.string.shortcuts_add)) }
            if (state.isFull) item { Hint(stringResource(Res.string.shortcuts_full)) }
            items(state.groups, key = { it.key }) { group ->
                val isOpen = group.key in open
                val header: @Composable () -> Unit = {
                    GroupHeader(group, group.shortcuts.count { it in state.chosen }, isOpen) {
                        open = if (isOpen) open - group.key else open + group.key
                    }
                }
                val choices = group.shortcuts.takeIf { isOpen }.orEmpty().map<_, @Composable () -> Unit> { shortcut ->
                    {
                        val isChosen = state.chosen.any { it.id == shortcut.id }
                        ChoiceRow(shortcut, isChosen, isEnabled = isChosen || !state.isFull) {
                            onIntent(ShortcutsIntent.Choose(shortcut.id, it))
                        }
                    }
                }
                RowGroup(listOf(header) + choices)
            }
        }
    }
}

/** Opens and closes a group. Screen readers say which it is instead of the arrow. */
@Composable
private fun GroupHeader(group: ShortcutGroup, chosen: Int, isOpen: Boolean, onToggle: () -> Unit) {
    val title = stringResource(group.title ?: Res.string.shortcuts_more)
    val state = stringResource(if (isOpen) Res.string.shortcuts_group_open else Res.string.shortcuts_group_closed)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onToggle)
            .semantics {
                heading()
                stateDescription = state
            }
            .testTag(ShortcutsTags.GROUP_PREFIX + group.key)
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp),
    ) {
        Icon(if (isOpen) PranaIcons.ChevronDown else PranaIcons.ChevronRight, contentDescription = null)
        Text(
            if (chosen == 0) {
                stringResource(Res.string.shortcuts_group_none, title)
            } else {
                stringResource(Res.string.shortcuts_group_chosen, title, chosen.toString())
            },
            style = MaterialTheme.typography.titleMedium,
        )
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
            .testTag(ShortcutsTags.CHOICE_PREFIX + shortcut.id)
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp),
    ) {
        PageIcon(shortcut.icon)
        Text(shortcut.name.text(), Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        RoundCheck(isChosen, isEnabled = isEnabled)
    }
}
