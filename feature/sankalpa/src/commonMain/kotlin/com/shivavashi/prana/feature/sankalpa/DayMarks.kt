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
 * One mark per day: a full dot for a kept day, a cross for a missed one, a ring for today and a small dot
 * for the days to come. Only shapes tell them apart, never colour alone. The card's text says the same
 * in numbers, so screen readers skip this.
 */
@Composable
internal fun DayMarks(progress: VowProgress, lengthDays: Int, modifier: Modifier) {
    val kept = MaterialTheme.colorScheme.primary
    val other = MaterialTheme.colorScheme.onSurfaceVariant
    val rows = (lengthDays + COLUMNS - 1) / COLUMNS
    Canvas(modifier.aspectRatio(COLUMNS / rows.toFloat())) {
        val cell = size.width / COLUMNS
        repeat(lengthDays) { index ->
            val center = Offset((index % COLUMNS + HALF) * cell, (index / COLUMNS + HALF) * cell)
            when (progress.marks.getOrNull(index)) {
                true -> drawCircle(kept, cell * DOT, center)
                false -> drawCross(other, cell * DOT, center)
                null -> if (index == progress.marks.size && !progress.isTodayKept) {
                    drawCircle(kept, cell * DOT, center, style = Stroke(cell * LINE))
                } else {
                    drawCircle(other, cell * FUTURE_DOT, center)
                }
            }
        }
    }
}

private fun DrawScope.drawCross(color: Color, arm: Float, center: Offset) {
    drawLine(color, center + Offset(-arm, -arm), center + Offset(arm, arm), size.width / COLUMNS * LINE)
    drawLine(color, center + Offset(-arm, arm), center + Offset(arm, -arm), size.width / COLUMNS * LINE)
}

private const val COLUMNS = 20
private const val HALF = 0.5f
private const val DOT = 0.34f
private const val FUTURE_DOT = 0.12f
private const val LINE = 0.12f
