package com.shivavashi.prana.feature.widget

import kotlin.math.max
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** How the widget's buttons are divided over rows. The sizes are in dp, without the widget's padding. */
class WidgetGridTest {

    private fun rows(count: Int, width: Int, height: Int) = widgetGrid(count, width.toFloat(), height.toFloat()).rows

    @Test
    fun aWideLowWidget_isASingleRow() {
        assertEquals(listOf(3), rows(3, 268, 88))
        assertEquals(listOf(5), rows(5, 350, 60))
    }

    @Test
    fun aNarrowTallWidget_isASingleColumn() {
        assertEquals(listOf(1, 1, 1), rows(3, 76, 200))
        assertEquals(List(10) { 1 }, rows(10, 76, 408))
    }

    @Test
    fun aWidgetInBetween_isABalancedGrid() {
        assertEquals(listOf(2, 2), rows(4, 171, 194))
        assertEquals(listOf(3, 3, 3), rows(9, 171, 408))
        assertEquals(listOf(5, 5), rows(10, 352, 192))
        assertEquals(listOf(4, 3), rows(7, 268, 88))
    }

    @Test
    fun noButtonIsAloneBelowFullerRows_whereAMoreEvenSplitFits() {
        assertEquals(listOf(1, 1, 1), rows(3, 172, 192))
        assertEquals(listOf(3, 2), rows(5, 171, 194))
    }

    @Test
    fun aButtonIsAlone_whereNothingMoreEvenHasRoomForTheNames() {
        assertEquals(listOf(2, 2, 1), rows(5, 100, 130))
    }

    @Test
    fun everyButtonIsShown_inRowsThatDifferByOneAtMost_atEverySize() {
        for (count in 1..10) {
            for (width in 40..600 step 20) {
                for (height in 40..600 step 20) {
                    val grid = widgetGrid(count, width.toFloat(), height.toFloat())
                    val case = "$count in $width x $height: $grid"
                    assertEquals(count, grid.rows.sum(), case)
                    assertTrue(grid.rows.max() - grid.rows.min() <= 1, case)
                    assertEquals(grid.rows.sortedDescending(), grid.rows, case)
                    assertEquals(width.toFloat(), grid.cellWidth * grid.rows.first(), absoluteTolerance = 0.01f, case)
                    assertEquals(height.toFloat(), grid.cellHeight * grid.rows.size, absoluteTolerance = 0.01f, case)
                }
            }
        }
    }

    @Test
    fun aName_isShownOnlyWhereItHasRoom() {
        for (count in 1..10) {
            for (width in 40..600 step 20) {
                for (height in 40..600 step 20) {
                    val grid = widgetGrid(count, width.toFloat(), height.toFloat())
                    val hasRoom = grid.cellWidth >= 44f && grid.cellHeight >= 40f
                    assertEquals(hasRoom, grid.look != ButtonLook.ICON_ONLY, "$count in $width x $height: $grid")
                }
            }
        }
    }

    @Test
    fun theLook_isRoomyWithSpace_andSmallerWithout() {
        assertEquals(ButtonLook.ROOMY, widgetGrid(3, 268f, 88f).look)
        assertEquals(ButtonLook.SMALL, widgetGrid(7, 268f, 88f).look)
        assertEquals(ButtonLook.TIGHT, widgetGrid(10, 268f, 88f).look)
        assertEquals(ButtonLook.ICON_ONLY, widgetGrid(10, 76f, 88f).look)
    }

    @Test
    fun inTheSmallestWidget_theIconsKeepAPlaceThatIsNotFlat() {
        val grid = widgetGrid(10, 76f, 88f)
        assertTrue(max(grid.cellWidth, grid.cellHeight) < 1.5f * min(grid.cellWidth, grid.cellHeight), "$grid")
    }

    @Test
    fun aName_hasTwoLinesOnlyWhereTheyFit() {
        assertEquals(2, widgetGrid(3, 268f, 88f).labelLines)
        assertEquals(1, widgetGrid(3, 268f, 62f).labelLines)
        assertEquals(1, widgetGrid(7, 268f, 88f).labelLines)
        assertEquals(1, widgetGrid(10, 76f, 88f).labelLines)
    }

    @Test
    fun aLargerFont_needsMoreRoom() {
        assertEquals(ButtonLook.ROOMY, widgetGrid(3, 200f, 88f, fontScale = 1f).look)
        assertEquals(ButtonLook.TIGHT, widgetGrid(3, 200f, 88f, fontScale = 1.3f).look)
        assertEquals(ButtonLook.ICON_ONLY, widgetGrid(3, 200f, 70f, fontScale = 2f).look)
    }
}
