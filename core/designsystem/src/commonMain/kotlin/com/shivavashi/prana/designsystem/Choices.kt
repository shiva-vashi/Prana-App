package com.shivavashi.prana.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.theme.SwitchGreen

/**
 * A grey bar with one part for each of a few [options], of which the [selected] one is raised; null when it is none of
 * them. [tag] is the test tag of an option.
 */
@Composable
fun <T> ChoiceBar(
    options: List<T>,
    selected: T?,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    tag: (T) -> String = { "" },
    label: @Composable (T) -> String,
) {
    Row(
        modifier
            .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.medium)
            .padding(2.dp)
            .height(IntrinsicSize.Min)
            .selectableGroup(),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(MaterialTheme.shapes.medium)
                    .background(if (isSelected) MaterialTheme.colorScheme.surfaceBright else Color.Transparent)
                    .selectable(isSelected, role = Role.RadioButton) { onSelect(option) }
                    .testTag(tag(option))
                    .heightIn(min = 44.dp)
                    .padding(horizontal = 4.dp, vertical = 4.dp),
            ) {
                Text(
                    label(option),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** A green switch with a white knob. Without [onCheckedChange] its row is what is tapped. */
@Composable
fun PranaSwitch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        // With something on it, the knob keeps its size when off.
        thumbContent = { Spacer(Modifier.size(SwitchDefaults.IconSize)) },
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = SwitchGreen,
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = MaterialTheme.colorScheme.outline,
            uncheckedBorderColor = Color.Transparent,
        ),
    )
}

/** A tick at the end of the chosen row of a list, where only one can be chosen. Its row says that it is chosen. */
@Composable
fun Tick(isShown: Boolean, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.primary
    Canvas(modifier.size(22.dp)) { if (isShown) drawTick(color) }
}

/** A circle that is filled and ticked when [isChecked], where any number can be chosen. Its row is what is tapped. */
@Composable
fun RoundCheck(isChecked: Boolean, modifier: Modifier = Modifier, isEnabled: Boolean = true) {
    val colors = MaterialTheme.colorScheme
    val alpha = if (isEnabled) 1f else DISABLED_ALPHA
    Canvas(modifier.size(24.dp)) {
        if (isChecked) {
            drawCircle(colors.primary, alpha = alpha)
            drawTick(colors.onPrimary, TICK_IN_CIRCLE)
        } else {
            val line = 1.5.dp.toPx()
            drawCircle(colors.outline, radius = (size.minDimension - line) / 2, alpha = alpha, style = Stroke(line))
        }
    }
}

private fun DrawScope.drawTick(color: Color, share: Float = 1f) {
    fun at(x: Float, y: Float) = center + Offset((x - 0.5f) * size.width, (y - 0.5f) * size.height) * share
    val path = Path().apply {
        val (start, corner, end) = listOf(at(0.15f, 0.55f), at(0.4f, 0.8f), at(0.85f, 0.22f))
        moveTo(start.x, start.y)
        lineTo(corner.x, corner.y)
        lineTo(end.x, end.y)
    }
    drawPath(path, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private const val DISABLED_ALPHA = 0.38f
private const val TICK_IN_CIRCLE = 0.6f
