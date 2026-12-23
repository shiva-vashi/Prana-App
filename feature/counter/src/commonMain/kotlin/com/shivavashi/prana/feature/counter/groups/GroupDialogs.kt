@file:OptIn(ExperimentalMaterial3Api::class)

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
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.ConfirmDialog
import com.shivavashi.prana.designsystem.formatCount
import com.shivavashi.prana.designsystem.formatDay
import com.shivavashi.prana.feature.counter.common.PranaOutlinedButton
import com.shivavashi.prana.feature.counter.common.TestTags
import com.shivavashi.prana.feature.counter.generated.resources.Res
import com.shivavashi.prana.feature.counter.generated.resources.action_cancel
import com.shivavashi.prana.feature.counter.generated.resources.action_clear
import com.shivavashi.prana.feature.counter.generated.resources.action_ok
import com.shivavashi.prana.feature.counter.generated.resources.action_save
import com.shivavashi.prana.feature.counter.generated.resources.group_counts_header
import com.shivavashi.prana.feature.counter.generated.resources.group_delete_body
import com.shivavashi.prana.feature.counter.generated.resources.group_delete_keep_counts
import com.shivavashi.prana.feature.counter.generated.resources.group_delete_title
import com.shivavashi.prana.feature.counter.generated.resources.group_delete_with_counts
import com.shivavashi.prana.feature.counter.generated.resources.group_edit_title
import com.shivavashi.prana.feature.counter.generated.resources.group_field_description
import com.shivavashi.prana.feature.counter.generated.resources.group_field_name
import com.shivavashi.prana.feature.counter.generated.resources.group_field_target
import com.shivavashi.prana.feature.counter.generated.resources.group_for_count_title
import com.shivavashi.prana.feature.counter.generated.resources.group_import_button
import com.shivavashi.prana.feature.counter.generated.resources.group_import_done
import com.shivavashi.prana.feature.counter.generated.resources.group_import_exists
import com.shivavashi.prana.feature.counter.generated.resources.group_import_no_link
import com.shivavashi.prana.feature.counter.generated.resources.group_link_body
import com.shivavashi.prana.feature.counter.generated.resources.group_link_confirm
import com.shivavashi.prana.feature.counter.generated.resources.group_link_target
import com.shivavashi.prana.feature.counter.generated.resources.group_link_title
import com.shivavashi.prana.feature.counter.generated.resources.group_new_from_count
import com.shivavashi.prana.feature.counter.generated.resources.group_new_title
import com.shivavashi.prana.feature.counter.generated.resources.group_none_active
import com.shivavashi.prana.feature.counter.generated.resources.group_reset_body
import com.shivavashi.prana.feature.counter.generated.resources.group_reset_confirm
import com.shivavashi.prana.feature.counter.generated.resources.group_reset_title
import com.shivavashi.prana.feature.counter.generated.resources.group_target_date_optional
import com.shivavashi.prana.feature.counter.generated.resources.group_target_date_value
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.CountGroup
import com.shivavashi.prana.model.GroupInput
import com.shivavashi.prana.model.GroupProgress
import com.shivavashi.prana.model.GroupShare
import com.shivavashi.prana.model.MAX_GROUP_DESCRIPTION
import com.shivavashi.prana.model.MAX_GROUP_NAME
import com.shivavashi.prana.model.MAX_GROUP_TARGET
import com.shivavashi.prana.model.SharedGroup
import com.shivavashi.prana.model.typedDigits
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/**
 * Create (group == null) or edit a group, including which counts it holds.
 * A new group can't take one of the [existingNames], in any case. What is typed survives the activity being made anew.
 */
@Composable
internal fun GroupDialog(
    group: CountGroup?,
    memberIds: Set<Long>,
    allCounts: List<Count>,
    existingNames: List<String>,
    onSave: (GroupInput) -> Unit,
    onDismiss: () -> Unit,
    readClipboard: () -> String? = rememberClipboardReader(),
) {
    var name by rememberSaveable { mutableStateOf(group?.name.orEmpty()) }
    var description by rememberSaveable { mutableStateOf(group?.description.orEmpty()) }
    var target by rememberSaveable { mutableStateOf(group?.target?.toString().orEmpty()) }
    var date by rememberSaveable(stateSaver = dateSaver) { mutableStateOf(group?.targetDate) }
    var members by rememberSaveable(stateSaver = idsSaver) { mutableStateOf(memberIds) }
    var pickingDate by rememberSaveable { mutableStateOf(false) }
    val targetValue = target.toIntOrNull()?.takeIf { it > 0 }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (group ==
                        null
                    ) {
                        Res.string.group_new_title
                    } else {
                        Res.string.group_edit_title
                    },
                ),
            )
        },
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
                    onValueChange = { name = it.take(MAX_GROUP_NAME) },
                    singleLine = true,
                    label = { Text(stringResource(Res.string.group_field_name)) },
                    modifier = Modifier.fillMaxWidth().testTag(TestTags.GROUP_NAME),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(MAX_GROUP_DESCRIPTION) },
                    singleLine = true,
                    label = { Text(stringResource(Res.string.group_field_description)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = target,
                    onValueChange = { target = typedDigits(it, MAX_TARGET_DIGITS) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text(stringResource(Res.string.group_field_target)) },
                    modifier = Modifier.fillMaxWidth().testTag(TestTags.GROUP_TARGET),
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PranaOutlinedButton(onClick = { pickingDate = true }, modifier = Modifier.weight(1f)) {
                        Text(
                            date?.let { stringResource(Res.string.group_target_date_value, formatDay(it)) }
                                ?: stringResource(Res.string.group_target_date_optional),
                        )
                    }
                    if (date !=
                        null
                    ) {
                        TextButton(onClick = { date = null }) { Text(stringResource(Res.string.action_clear)) }
                    }
                }
                if (allCounts.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(Res.string.group_counts_header), style = MaterialTheme.typography.labelLarge)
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
            ) { Text(stringResource(Res.string.action_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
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

/** No date is saved as an empty text: a null would mean that nothing was saved. */
private val dateSaver = Saver<LocalDate?, String>(
    save = { it?.toString().orEmpty() },
    restore = { text -> text.takeIf { it.isNotEmpty() }?.let(LocalDate::parse) },
)

private val idsSaver = Saver<Set<Long>, LongArray>(save = { it.toLongArray() }, restore = { it.toSet() })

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
            ) { Text(stringResource(Res.string.action_ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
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
        title = { Text(stringResource(Res.string.group_for_count_title, count.title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (offered.isEmpty()) {
                    Text(
                        stringResource(Res.string.group_none_active),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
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
                    Text(stringResource(Res.string.group_new_from_count))
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(selected + keep) },
                modifier = Modifier.testTag(TestTags.CONFIRM),
            ) { Text(stringResource(Res.string.action_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}

@Composable
internal fun ResetGroupDialog(group: CountGroup, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    ConfirmDialog(
        title = stringResource(Res.string.group_reset_title, group.name),
        body = stringResource(Res.string.group_reset_body),
        confirm = stringResource(Res.string.group_reset_confirm),
        confirmTag = TestTags.CONFIRM,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

/** Asks before adding the group of a tapped link: any web page can open one. */
@Composable
internal fun AddSharedGroupDialog(group: SharedGroup, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.group_link_title, group.name)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(Res.string.group_link_body))
                Spacer(Modifier.height(8.dp))
                Text(stringResource(Res.string.group_link_target, formatCount(group.target)))
                group.targetDate?.let { Text(stringResource(Res.string.group_target_date_value, formatDay(it))) }
                group.description?.let { Text(it) }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag(TestTags.CONFIRM)) {
                Text(stringResource(Res.string.group_link_confirm))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}

@Composable
internal fun DeleteGroupDialog(group: CountGroup, onDelete: (deleteCounts: Boolean) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.group_delete_title, group.name)) },
        text = { Text(stringResource(Res.string.group_delete_body)) },
        confirmButton = {
            TextButton(
                onClick = { onDelete(false) },
                modifier = Modifier.testTag(TestTags.CONFIRM),
            ) { Text(stringResource(Res.string.group_delete_keep_counts)) }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) }
                TextButton(onClick = { onDelete(true) }, modifier = Modifier.testTag(TestTags.DELETE_WITH_COUNTS)) {
                    Text(stringResource(Res.string.group_delete_with_counts), color = MaterialTheme.colorScheme.error)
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

/** Those of [MAX_GROUP_TARGET]. */
private const val MAX_TARGET_DIGITS = 8

/** Reads plain text from the clipboard, if any. */
@Suppress("DEPRECATION") // LocalClipboardManager is fine for reading plain text
@Composable
private fun rememberClipboardReader(): () -> String? {
    val clipboard = LocalClipboardManager.current
    return remember(clipboard) { { clipboard.getText()?.text } }
}

private fun String.isNewAmong(names: List<String>): Boolean = names.none { it.equals(trim(), ignoreCase = true) }

/** What the last Import tap did; turned into text when shown. */
private sealed interface ImportResult {
    data object NoLink : ImportResult
    data class Exists(val name: String) : ImportResult
    data class Imported(val name: String) : ImportResult
}

/** Fills the New group form from a copied share link, or says why it can't. */
@Composable
private fun ImportFromLink(readClipboard: () -> String?, existingNames: List<String>, onImport: (SharedGroup) -> Unit) {
    var result by remember { mutableStateOf<ImportResult?>(null) }
    PranaOutlinedButton(
        onClick = {
            val shared = readClipboard()?.let(GroupShare::parse)
            result = when {
                shared == null -> ImportResult.NoLink
                !shared.name.isNewAmong(existingNames) -> ImportResult.Exists(shared.name)
                else -> {
                    onImport(shared)
                    ImportResult.Imported(shared.name)
                }
            }
        },
        modifier = Modifier.fillMaxWidth().testTag(TestTags.GROUP_IMPORT),
    ) { Text(stringResource(Res.string.group_import_button)) }
    result?.let {
        Text(
            when (it) {
                ImportResult.NoLink -> stringResource(Res.string.group_import_no_link)
                is ImportResult.Exists -> stringResource(Res.string.group_import_exists, it.name)
                is ImportResult.Imported -> stringResource(Res.string.group_import_done, it.name)
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp).testTag(TestTags.GROUP_IMPORT_MESSAGE),
        )
    }
}
