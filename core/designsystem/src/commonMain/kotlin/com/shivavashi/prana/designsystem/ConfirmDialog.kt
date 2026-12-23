package com.shivavashi.prana.designsystem

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import com.shivavashi.prana.designsystem.generated.resources.Res
import com.shivavashi.prana.designsystem.generated.resources.action_cancel
import org.jetbrains.compose.resources.stringResource

/**
 * Asks before something that can't be taken back: a title, a text, [confirm] and "Cancel". It doesn't close
 * itself, so [onConfirm] must. [isDestructive] draws [confirm] in the error colour.
 */
@Composable
fun ConfirmDialog(
    title: String,
    body: String,
    confirm: String,
    confirmTag: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isDestructive: Boolean = false,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(body) },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag(confirmTag)) {
                Text(confirm, color = if (isDestructive) MaterialTheme.colorScheme.error else Color.Unspecified)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}
