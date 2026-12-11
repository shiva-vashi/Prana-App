@file:OptIn(ExperimentalMaterial3Api::class)
@file:Suppress("TooManyFunctions") // small composables for the group UI

package com.shivavashi.prana.feature.counter.groups

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.domain.usecase.GroupInput
import com.shivavashi.prana.feature.counter.common.PranaOutlinedButton
import com.shivavashi.prana.feature.counter.common.TestTags
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.CountGroup
import com.shivavashi.prana.model.GroupProgress
import com.shivavashi.prana.model.GroupShare
import com.shivavashi.prana.model.SharedGroup
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** Create (group == null) or edit a group, including which counts it holds. */
@Composable
internal fun GroupDialog(
    group: CountGroup?,
    memberIds: Set<Long>,
    allCounts: List<Count>,
    onSave: (GroupInput) -> Unit,
    onDismiss: () -> Unit,
    existingNames: List<String> = emptyList(),
    readClipboard: () -> String? = rememberClipboardReader(),
) {
    var name by remember { mutableStateOf(group?.name.orEmpty()) }
    var description by remember { mutableStateOf(group?.description.orEmpty()) }
    var target by remember { mutableStateOf(group?.target?.toString().orEmpty()) }
    var date by remember { mutableStateOf(group?.targetDate) }
    var members by remember { mutableStateOf(memberIds) }
    var pickingDate by remember { mutableStateOf(false) }
    val targetValue = target.toIntOrNull()?.takeIf { it > 0 }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (group == null) "New group" else "Edit group") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (group == null) {
                    ImportFromLink(readClipboard, existingNames) { shared ->
                        name = shared.name
                        description = shared.description.orEmpty()
                        target = shared.target.toString()
                        date = shared.targetDate
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(MAX_NAME) },
                    singleLine = true,
                    label = { Text("Name") },
                    modifier = Modifier.fillMaxWidth().testTag(TestTags.GROUP_NAME),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(MAX_DESCRIPTION) },
                    singleLine = true,
                    label = { Text("Description (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = target,
                    onValueChange = { input -> target = input.filter { it.isDigit() }.take(MAX_TARGET_DIGITS) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text("Target count") },
                    modifier = Modifier.fillMaxWidth().testTag(TestTags.GROUP_TARGET),
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PranaOutlinedButton(onClick = { pickingDate = true }, modifier = Modifier.weight(1f)) {
                        Text(date?.let { "Target date: ${formatDate(it)}" } ?: "Target date (optional)")
                    }
                    if (date != null) TextButton(onClick = { date = null }) { Text("Clear") }
                }
                if (allCounts.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text("Counts", style = MaterialTheme.typography.labelLarge)
                    allCounts.forEach { count ->
                        CheckRow(
                            checked = count.id in members,
                            title = count.title,
                            subtitle = null,
                            onToggle = { checked -> members = if (checked) members + count.id else members - count.id },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    targetValue?.let { onSave(GroupInput(name, description, it, date, members)) }
                },
                enabled = name.isNotBlank() && targetValue != null && (group != null || name.isNewAmong(existingNames)),
                modifier = Modifier.testTag(TestTags.CONFIRM),
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )

    if (pickingDate) {
        TargetDatePicker(
            initial = date,
            onPick = {
                date = it
                pickingDate = false
            },
            onDismiss = { pickingDate = false },
        )
    }
}

@Composable
private fun TargetDatePicker(initial: LocalDate?, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val initialMillis = initial?.atStartOfDayIn(TimeZone.UTC)?.toEpochMilliseconds()
    val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedDateMillis?.let { ms ->
                        onPick(Instant.fromEpochMilliseconds(ms).toLocalDateTime(TimeZone.UTC).date)
                    }
                },
                enabled = state.selectedDateMillis != null,
            ) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    ) { DatePicker(state) }
}

/** Tick the groups one count belongs to. Finished groups aren't offered. */
@Composable
internal fun CountGroupsDialog(
    count: Count,
    groups: List<GroupProgress>,
    onSave: (Set<Long>) -> Unit,
    onNewGroup: () -> Unit,
    onDismiss: () -> Unit,
) {
    val current = groups.filter { p -> p.counts.any { it.id == count.id } }.map { it.group.id }.toSet()
    var selected by remember { mutableStateOf(current) }
    // Keep existing memberships in finished groups untouched; offer only active ones.
    val offered = groups.filterNot { it.isFinished }
    val keep = current - offered.map { it.group.id }.toSet()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Groups for “${count.title}”") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (offered.isEmpty()) {
                    Text("No active groups yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                offered.forEach { p ->
                    CheckRow(
                        checked = p.group.id in selected,
                        title = p.group.name,
                        subtitle = listOfNotNull(p.japaLine(), p.statusLine()).joinToString(" · "),
                        onToggle = { checked ->
                            selected = if (checked) selected + p.group.id else selected - p.group.id
                        },
                    )
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                TextButton(onClick = onNewGroup, modifier = Modifier.testTag(TestTags.NEW_GROUP_FROM_COUNT)) {
                    Text("+ New group…")
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(selected + keep) },
                modifier = Modifier.testTag(TestTags.CONFIRM),
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
internal fun ResetGroupDialog(group: CountGroup, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reset all in “${group.name}”?") },
        text = { Text("Every count in this group goes back to zero, and the group restarts from 0.") },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag(TestTags.CONFIRM)) { Text("Reset all") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
internal fun DeleteGroupDialog(group: CountGroup, onDelete: (deleteCounts: Boolean) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete “${group.name}”?") },
        text = { Text("Keep its counts (they stay in your list), or delete them too?") },
        confirmButton = {
            TextButton(
                onClick = { onDelete(false) },
                modifier = Modifier.testTag(TestTags.CONFIRM),
            ) { Text("Keep counts") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                TextButton(onClick = { onDelete(true) }, modifier = Modifier.testTag(TestTags.DELETE_WITH_COUNTS)) {
                    Text("Delete counts too", color = MaterialTheme.colorScheme.error)
                }
            }
        },
    )
}

@Composable
private fun CheckRow(checked: Boolean, title: String, subtitle: String?, onToggle: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onToggle(!checked) },
    ) {
        Checkbox(checked = checked, onCheckedChange = onToggle)
        Column {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            subtitle?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private const val MAX_NAME = 60
private const val MAX_DESCRIPTION = 120
private const val MAX_TARGET_DIGITS = 8

/** Reads plain text from the clipboard, if any. */
@Suppress("DEPRECATION") // LocalClipboardManager is fine for reading plain text
@Composable
private fun rememberClipboardReader(): () -> String? {
    val clipboard = LocalClipboardManager.current
    return remember(clipboard) { { clipboard.getText()?.text } }
}

private fun String.isNewAmong(names: List<String>): Boolean = names.none { it.equals(trim(), ignoreCase = true) }

/** Fills the New group form from a copied share link, or says why it can't. */
@Composable
private fun ImportFromLink(readClipboard: () -> String?, existingNames: List<String>, onImport: (SharedGroup) -> Unit) {
    var message by remember { mutableStateOf<String?>(null) }
    PranaOutlinedButton(
        onClick = {
            val shared = readClipboard()?.let(GroupShare::parse)
            message = when {
                shared == null -> "Copy a Prana group link first, then tap Import."
                !shared.name.isNewAmong(existingNames) -> "Group \u201C${shared.name}\u201D already exists."
                else -> {
                    onImport(shared)
                    "Imported \u201C${shared.name}\u201D. Add counts if you like, then Save."
                }
            }
        },
        modifier = Modifier.fillMaxWidth().testTag(TestTags.GROUP_IMPORT),
    ) { Text("Import from copied link") }
    message?.let {
        Text(
            it,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp).testTag(TestTags.GROUP_IMPORT_MESSAGE),
        )
    }
}
