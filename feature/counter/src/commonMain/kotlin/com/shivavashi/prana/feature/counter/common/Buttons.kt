package com.shivavashi.prana.feature.counter.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

private const val DISABLED_BORDER_ALPHA = 0.12f

/**
 * An outlined button in the app's look: primary-coloured content and an
 * `outline` border. Material 3 in Compose 1.13 changed the defaults to grey
 * content and a fainter border; this keeps the counter's minus buttons orange.
 */
@Composable
internal fun PranaOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.outlinedShape,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.primary),
        border = BorderStroke(
            1.dp,
            if (enabled) colors.outline else colors.onSurface.copy(alpha = DISABLED_BORDER_ALPHA),
        ),
        contentPadding = contentPadding,
        content = content,
    )
}
