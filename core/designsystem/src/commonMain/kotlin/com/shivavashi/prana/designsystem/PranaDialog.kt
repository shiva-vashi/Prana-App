@file:OptIn(ExperimentalMaterial3Api::class)

package com.shivavashi.prana.designsystem

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.generated.resources.Res
import com.shivavashi.prana.designsystem.generated.resources.action_cancel
import org.jetbrains.compose.resources.stringResource

/** A button of a [PranaDialog]. It doesn't close the dialog by itself. */
class DialogAction(
    val label: String,
    val tag: String = "",
    val isEnabled: Boolean = true,
    /** Drawn in red, for what can't be taken back. */
    val isDestructive: Boolean = false,
    val onClick: () -> Unit,
)

/**
 * A dialog with its title in the middle and its buttons below a line: two next to each other with [confirm] last, any
 * other number below each other with [confirm] first. [others] is "Cancel" when it isn't given. [content] scrolls only
 * if it does so itself.
 */
@Composable
fun PranaDialog(
    title: String,
    onDismiss: () -> Unit,
    confirm: DialogAction?,
    others: List<DialogAction>? = null,
    content: @Composable () -> Unit,
) {
    val rest = others ?: listOf(DialogAction(stringResource(Res.string.action_cancel), onClick = onDismiss))
    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, top = 20.dp, end = 16.dp)
                        .semantics { heading() },
                )
                Box(Modifier.weight(1f, fill = false).padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 20.dp)) {
                    ProvideTextStyle(MaterialTheme.typography.bodyMedium, content)
                }
                if (confirm != null && rest.size == 1) {
                    HorizontalDivider()
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                        ActionButton(rest.single(), Modifier.weight(1f).fillMaxHeight())
                        VerticalDivider()
                        ActionButton(confirm, Modifier.weight(1f).fillMaxHeight(), isMain = true)
                    }
                } else {
                    (listOfNotNull(confirm) + rest).forEach {
                        HorizontalDivider()
                        ActionButton(it, Modifier.fillMaxWidth(), isMain = it === confirm)
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionButton(action: DialogAction, modifier: Modifier, isMain: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clickable(enabled = action.isEnabled, role = Role.Button, onClick = action.onClick)
            .testTag(action.tag)
            .heightIn(min = 48.dp)
            .padding(horizontal = 8.dp, vertical = 10.dp),
    ) {
        Text(
            action.label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (isMain) FontWeight.SemiBold else FontWeight.Normal,
            textAlign = TextAlign.Center,
            color = when {
                !action.isEnabled -> colors.onSurface.copy(alpha = DISABLED_ALPHA)
                action.isDestructive -> colors.error
                else -> colors.primary
            },
        )
    }
}

private const val DISABLED_ALPHA = 0.38f
