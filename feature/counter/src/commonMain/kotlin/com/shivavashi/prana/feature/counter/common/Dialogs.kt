@file:OptIn(ExperimentalMaterial3Api::class)

package com.shivavashi.prana.feature.counter.common

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.shivavashi.prana.designsystem.ConfirmDialog
import com.shivavashi.prana.designsystem.DialogAction
import com.shivavashi.prana.designsystem.NumberField
import com.shivavashi.prana.designsystem.PranaDialog
import com.shivavashi.prana.designsystem.PranaTextField
import com.shivavashi.prana.feature.counter.generated.resources.Res
import com.shivavashi.prana.feature.counter.generated.resources.action_delete
import com.shivavashi.prana.feature.counter.generated.resources.action_reset
import com.shivavashi.prana.feature.counter.generated.resources.action_save
import com.shivavashi.prana.feature.counter.generated.resources.count_delete_body
import com.shivavashi.prana.feature.counter.generated.resources.count_delete_title
import com.shivavashi.prana.feature.counter.generated.resources.count_field_done
import com.shivavashi.prana.feature.counter.generated.resources.count_field_title
import com.shivavashi.prana.feature.counter.generated.resources.count_rename_title
import com.shivavashi.prana.feature.counter.generated.resources.count_reset_body
import com.shivavashi.prana.feature.counter.generated.resources.count_reset_title
import com.shivavashi.prana.feature.counter.generated.resources.count_set_title
import com.shivavashi.prana.feature.counter.generated.resources.view_big_minus
import com.shivavashi.prana.feature.counter.generated.resources.view_big_plus
import com.shivavashi.prana.feature.counter.generated.resources.view_classic
import com.shivavashi.prana.model.CounterViewMode
import com.shivavashi.prana.model.MAX_GROUP_TARGET
import com.shivavashi.prana.model.typedDigits
import org.jetbrains.compose.resources.stringResource

internal val CounterViewMode.label: String
    @Composable get() = stringResource(
        when (this) {
            CounterViewMode.BIG_PLUS -> Res.string.view_big_plus
            CounterViewMode.BIG_MINUS -> Res.string.view_big_minus
            CounterViewMode.CLASSIC -> Res.string.view_classic
        },
    )

@Composable
internal fun RenameDialog(current: String, onRename: (String) -> Unit, onDismiss: () -> Unit) {
    var title by remember { mutableStateOf(current) }
    PranaDialog(
        title = stringResource(Res.string.count_rename_title),
        onDismiss = onDismiss,
        confirm = DialogAction(stringResource(Res.string.action_save), TestTags.CONFIRM, title.isNotBlank()) {
            onRename(title.trim())
        },
    ) {
        PranaTextField(
            value = title,
            onValueChange = { title = it.take(MAX_TITLE) },
            label = stringResource(Res.string.count_field_title),
            modifier = Modifier.fillMaxWidth().testTag(TestTags.TITLE_FIELD),
        )
    }
}

/** Set the number done directly. */
@Composable
internal fun EditDoneDialog(current: Int, onSave: (Int) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(current.toString()) }
    val parsed = text.toIntOrNull()
    PranaDialog(
        title = stringResource(Res.string.count_set_title),
        onDismiss = onDismiss,
        confirm = DialogAction(stringResource(Res.string.action_save), TestTags.CONFIRM, parsed != null) {
            parsed?.let(onSave)
        },
    ) {
        DigitsField(
            value = text,
            onValueChange = { text = it },
            label = stringResource(Res.string.count_field_done),
            tag = TestTags.DONE_FIELD,
        )
    }
}

@Composable
internal fun ConfirmResetDialog(title: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    ConfirmDialog(
        title = stringResource(Res.string.count_reset_title, title),
        body = stringResource(Res.string.count_reset_body),
        confirm = stringResource(Res.string.action_reset),
        confirmTag = TestTags.CONFIRM,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

@Composable
internal fun ConfirmDeleteDialog(title: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    ConfirmDialog(
        title = stringResource(Res.string.count_delete_title, title),
        body = stringResource(Res.string.count_delete_body),
        confirm = stringResource(Res.string.action_delete),
        confirmTag = TestTags.CONFIRM,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        isDestructive = true,
    )
}

@Composable
internal fun DigitsField(value: String, onValueChange: (String) -> Unit, label: String, tag: String) {
    NumberField(value, { onValueChange(typedDigits(it, MAX_JAPA_DIGITS)) }, label, Modifier.testTag(tag))
}

private const val MAX_TITLE = 60

/** Those of [MAX_GROUP_TARGET]; a count's goal can be as high, because it can be a group's daily pace. */
internal const val MAX_JAPA_DIGITS = 8
