package com.shivavashi.prana.feature.shortcuts

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shivavashi.prana.designsystem.shortcut.AppShortcut
import com.shivavashi.prana.designsystem.shortcut.text
import com.shivavashi.prana.feature.shortcuts.generated.resources.Res
import com.shivavashi.prana.feature.shortcuts.generated.resources.shortcuts_edit
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Stable tags for UI tests. Those that end in PREFIX are followed by the shortcut's id. */
object ShortcutsTags {
    const val ROW = "shortcuts_row"
    const val HOME_PREFIX = "shortcuts_home_"
    const val LIST = "shortcuts_list"
    const val CHOICE_PREFIX = "shortcuts_choice_"
    const val EARLIER_PREFIX = "shortcuts_earlier_"
    const val LATER_PREFIX = "shortcuts_later_"
}

/**
 * The user's shortcuts for the top of Home; touch and hold one to choose others ([onEdit]). Nothing without any, or
 * when they are off in Settings.
 */
@Composable
fun HomeShortcuts(onOpen: (AppShortcut) -> Unit, onEdit: () -> Unit, viewModel: ShortcutsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (state.isOnHome && state.chosen.isNotEmpty()) ShortcutRow(state.chosen, onOpen, onEdit)
}

@Composable
internal fun ShortcutRow(shortcuts: List<AppShortcut>, onOpen: (AppShortcut) -> Unit, onEdit: () -> Unit) {
    Card(Modifier.fillMaxWidth().testTag(ShortcutsTags.ROW)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp)) {
            shortcuts.forEach { ShortcutIcon(it, onClick = { onOpen(it) }, onLongClick = onEdit, Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun ShortcutIcon(shortcut: AppShortcut, onClick: () -> Unit, onLongClick: () -> Unit, modifier: Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .combinedClickable(
                role = Role.Button,
                onLongClickLabel = stringResource(Res.string.shortcuts_edit),
                onLongClick = onLongClick,
                onClick = onClick,
            )
            .padding(horizontal = 2.dp, vertical = 6.dp)
            .testTag(ShortcutsTags.HOME_PREFIX + shortcut.id),
    ) {
        // Screen readers say the name only.
        Text(shortcut.icon, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.clearAndSetSemantics {})
        Text(
            shortcut.homeName.text(),
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
