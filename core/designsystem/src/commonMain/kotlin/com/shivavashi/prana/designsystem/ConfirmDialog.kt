package com.shivavashi.prana.designsystem

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign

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
    PranaDialog(
        title = title,
        onDismiss = onDismiss,
        confirm = DialogAction(confirm, confirmTag, isDestructive = isDestructive, onClick = onConfirm),
    ) { Text(body, Modifier.fillMaxWidth(), textAlign = TextAlign.Center) }
}
