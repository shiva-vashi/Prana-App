package com.shivavashi.prana.feature.widget

import kotlin.math.ceil
import kotlin.math.min

/**
 * How a button looks, the roomiest first. It needs a place of at least [minWidth] by [minHeight], and [twoLineHeight]
 * for a name on two lines. All in dp, at the phone's normal font size.
 */
internal enum class ButtonLook(val minWidth: Float, val minHeight: Float, val twoLineHeight: Float) {
    ROOMY(minWidth = 64f, minHeight = 60f, twoLineHeight = 78f),
    SMALL(minWidth = 56f, minHeight = 40f, twoLineHeight = 56f),

    /** As [SMALL], where a long name is cut. */
    TIGHT(minWidth = 44f, minHeight = 40f, twoLineHeight = 56f),

    /** No room for a name. */
    ICON_ONLY(minWidth = 0f, minHeight = 0f, twoLineHeight = Float.POSITIVE_INFINITY),
}

/** The number of buttons in each of [rows], from the top, and the place that the narrowest button gets, in dp. */
internal data class WidgetGrid(
    val rows: List<Int>,
    val look: ButtonLook,
    val labelLines: Int,
    val cellWidth: Float,
    val cellHeight: Float,
)

/**
 * Divides [count] buttons, at least one, over a widget of [width] by [height] dp. It takes the roomiest look that fits,
 * and then the rows that leave each button the most room on its shorter side. A button is alone below fuller rows only
 * if nothing more even has room for the names. A larger [fontScale] needs more room for them.
 */
internal fun widgetGrid(count: Int, width: Float, height: Float, fontScale: Float = 1f): WidgetGrid {
    val all = (1..count).map { rows -> gridOf(count, rows, width, height, fontScale) }
    val even = all.filterNot { it.hasLonelyButton }
    val candidates = if (even.any { it.look <= ButtonLook.SMALL }) even else all
    val roomiest = candidates.minOf { it.look }
    return candidates.filter { it.look == roomiest }.maxBy { min(it.cellWidth, it.cellHeight) }
}

private val WidgetGrid.hasLonelyButton get() = rows.last() == 1 && rows.first() > 1

private fun gridOf(count: Int, rows: Int, width: Float, height: Float, fontScale: Float): WidgetGrid {
    val cellWidth = width / ceil(count / rows.toFloat())
    val cellHeight = height / rows
    val look = ButtonLook.entries.first {
        cellWidth >= it.minWidth * fontScale && cellHeight >= it.minHeight * fontScale
    }
    return WidgetGrid(
        // As even as possible, the fuller rows first.
        rows = List(rows) { row -> count / rows + if (row < count % rows) 1 else 0 },
        look = look,
        labelLines = if (cellHeight >= look.twoLineHeight * fontScale) 2 else 1,
        cellWidth = cellWidth,
        cellHeight = cellHeight,
    )
}
