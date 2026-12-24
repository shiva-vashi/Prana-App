package com.shivavashi.prana.feature.sankalpa

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.shivavashi.prana.model.VowProgress

/**
 * One mark for each time the vow asks: a full dot for a kept one, a cross for a missed one, a ring for the one that
 * is open today and a small dot for those to come. Only shapes tell them apart, never colour alone. The card's text
 * says the same in numbers, so screen readers skip this.
 */
@Composable
internal fun DayMarks(progress: VowProgress, count: Int, modifier: Modifier) {
    val kept = MaterialTheme.colorScheme.primary
    val other = MaterialTheme.colorScheme.onSurfaceVariant
    val columns = columnsFor(count)
    val rows = (count + columns - 1) / columns
    Canvas(modifier.aspectRatio(columns / rows.toFloat())) {
        val cell = size.width / columns
        repeat(count) { index ->
            val center = Offset((index % columns + HALF) * cell, (index / columns + HALF) * cell)
            when (progress.marks.getOrNull(index)) {
                true -> drawCircle(kept, cell * DOT, center)
                false -> drawCross(other, cell * DOT, cell * LINE, center)
                null -> if (index == progress.marks.size && progress.todayTurn != null && !progress.isTodayKept) {
                    drawCircle(kept, cell * DOT, center, style = Stroke(cell * LINE))
                } else {
                    drawCircle(other, cell * FUTURE_DOT, center)
                }
            }
        }
    }
}

private fun DrawScope.drawCross(color: Color, arm: Float, width: Float, center: Offset) {
    drawLine(color, center + Offset(-arm, -arm), center + Offset(arm, arm), width)
    drawLine(color, center + Offset(-arm, arm), center + Offset(arm, -arm), width)
}

/** Full rows when the length allows it (40 days are 2 of 20, 108 are 6 of 18), and otherwise as many as fit. */
internal fun columnsFor(count: Int): Int =
    (MAX_COLUMNS downTo MIN_COLUMNS).firstOrNull { count % it == 0 } ?: MAX_COLUMNS

private const val MAX_COLUMNS = 21

/** Fewer would make the marks too large. */
private const val MIN_COLUMNS = 14
private const val HALF = 0.5f
private const val DOT = 0.34f
private const val FUTURE_DOT = 0.12f
private const val LINE = 0.12f
