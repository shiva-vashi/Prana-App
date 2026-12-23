@file:OptIn(ExperimentalMaterial3Api::class)

package com.shivavashi.prana.feature.counter.list

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.PranaIcons
import com.shivavashi.prana.feature.counter.common.TestTags
import com.shivavashi.prana.feature.counter.generated.resources.Res
import com.shivavashi.prana.feature.counter.generated.resources.count_new_title
import com.shivavashi.prana.feature.counter.generated.resources.list_add
import com.shivavashi.prana.feature.counter.generated.resources.list_group_options
import com.shivavashi.prana.feature.counter.generated.resources.list_new_group
import com.shivavashi.prana.feature.counter.generated.resources.list_sort
import com.shivavashi.prana.feature.counter.generated.resources.sort_ascending
import com.shivavashi.prana.feature.counter.generated.resources.sort_descending
import com.shivavashi.prana.feature.counter.generated.resources.sort_japa_count
import com.shivavashi.prana.feature.counter.generated.resources.sort_started
import com.shivavashi.prana.feature.counter.generated.resources.sort_title
import com.shivavashi.prana.feature.counter.groups.GroupHeaderContent
import com.shivavashi.prana.model.GroupProgress
import com.shivavashi.prana.model.SortField
import com.shivavashi.prana.model.SortOption
import org.jetbrains.compose.resources.stringResource

/** A group on the master page: summary only; tap opens the group page. */
@Composable
internal fun GroupCard(progress: GroupProgress, onOpen: () -> Unit, onMenu: (GroupAction) -> Unit) {
    Card(
        onClick = onOpen,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.fillMaxWidth().testTag(TestTags.GROUP_HEADER),
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp),
        ) {
            GroupHeaderContent(progress, Modifier.weight(1f))
            GroupMenu(onMenu = onMenu)
        }
    }
}

@Composable
internal fun GroupMenu(actions: List<GroupAction> = GroupAction.entries, onMenu: (GroupAction) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val menuLabel = stringResource(Res.string.list_group_options)
    Box {
        IconButton(
            onClick = { open = true },
            modifier = Modifier.testTag(TestTags.GROUP_MENU).semantics { contentDescription = menuLabel },
        ) { Icon(PranaIcons.More, contentDescription = null) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            actions.forEach { action ->
                DropdownMenuItem(
                    text = { Text(stringResource(action.label)) },
                    onClick = {
                        open = false
                        onMenu(action)
                    },
                )
            }
        }
    }
}

@Composable
internal fun SectionToggle(label: String, expanded: Boolean, onToggle: () -> Unit, tag: String = TestTags.COMPLETED) {
    // Screen readers say from this action whether the section is open.
    val action: () -> Boolean = {
        onToggle()
        true
    }
    TextButton(
        onClick = onToggle,
        modifier = Modifier.testTag(tag).semantics {
            if (expanded) collapse(action = action) else expand(action = action)
        },
    ) {
        Icon(
            if (expanded) PranaIcons.ChevronDown else PranaIcons.ChevronRight,
            contentDescription = null,
            Modifier.size(18.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
internal fun AddMenuFab(onNewCount: () -> Unit, onNewGroup: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    val addLabel = stringResource(Res.string.list_add)
    Box {
        FloatingActionButton(
            onClick = { open = true },
            modifier = Modifier.testTag(TestTags.NEW_COUNT).semantics { contentDescription = addLabel },
        ) { Icon(PranaIcons.Add, contentDescription = null) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.count_new_title)) },
                onClick = {
                    open = false
                    onNewCount()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.list_new_group)) },
                onClick = {
                    open = false
                    onNewGroup()
                },
                modifier = Modifier.testTag(TestTags.NEW_GROUP),
            )
        }
    }
}

@Composable
internal fun SortMenu(sort: SortOption, onSort: (SortOption) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { open = true }, modifier = Modifier.testTag(TestTags.SORT)) {
            Icon(PranaIcons.Sort, contentDescription = null, Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(Res.string.list_sort))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            SortField.entries.forEach { field ->
                val isCurrent = field == sort.field
                DropdownMenuItem(
                    text = {
                        Text(field.label, fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal)
                    },
                    trailingIcon = if (isCurrent) ({ DirectionIcon(sort.descending) }) else null,
                    onClick = {
                        // Picking the current field flips direction; a new field starts at its natural order.
                        onSort(
                            if (isCurrent) {
                                sort.copy(descending = !sort.descending)
                            } else {
                                SortOption(
                                    field,
                                    field.defaultDescending,
                                )
                            },
                        )
                        open = false
                    },
                )
            }
        }
    }
}

@Composable
private fun DirectionIcon(isDescending: Boolean) = Icon(
    if (isDescending) PranaIcons.ArrowDown else PranaIcons.ArrowUp,
    contentDescription = stringResource(if (isDescending) Res.string.sort_descending else Res.string.sort_ascending),
    Modifier.size(18.dp),
)

private val SortField.label: String
    @Composable get() = stringResource(
        when (this) {
            SortField.COUNT -> Res.string.sort_japa_count
            SortField.STARTED -> Res.string.sort_started
            SortField.TITLE -> Res.string.sort_title
        },
    )

private val SortField.defaultDescending: Boolean get() = this != SortField.TITLE
