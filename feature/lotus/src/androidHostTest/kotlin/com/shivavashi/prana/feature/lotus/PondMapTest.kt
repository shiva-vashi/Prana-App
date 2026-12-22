package com.shivavashi.prana.feature.lotus

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PondMapTest {

    private val view = Size(1_080f, 1_400f)

    private fun assertNear(expected: Offset, actual: Offset) =
        assertTrue((expected - actual).getDistance() < 0.5f, "expected $expected, was $actual")

    @Test
    fun pinch_keepsThePointBetweenTheFingers() {
        val fingers = Offset(400f, 700f)
        val before = PondCamera(zoom = 3f)
        val after = before.moved(fingers, Offset.Zero, 1.5f, view)
        assertEquals(4.5f, after.zoom)
        assertNear(before.toPond(fingers, view), after.toPond(fingers, view))
    }

    @Test
    fun doubleTaps_goCloserToThePointAndThenBackOut() {
        val point = Offset(700f, 500f)
        val first = PondCamera(PondCamera.FIRST_ZOOM)
        val closer = first.doubleTapped(point, view)
        assertEquals(4f, closer.zoom)
        assertNear(first.toPond(point, view), closer.toPond(point, view))
        val closest = closer.doubleTapped(point, view).doubleTapped(point, view)
        assertEquals(PondCamera.MAX_ZOOM, closest.zoom)
        assertEquals(PondCamera.FIRST_ZOOM, closest.doubleTapped(point, view).zoom)
    }

    @Test
    fun zoom_hasLimitsAndNeverLeavesThePond() {
        assertEquals(PondCamera(), PondCamera().moved(view.center, Offset(500f, 500f), 0.1f, view))
        assertEquals(PondCamera.MAX_ZOOM, PondCamera().zoomed(100f, view).zoom)
        val corner = PondCamera(zoom = 4f).moved(view.center, Offset(99_999f, 99_999f), 1f, view)
        assertNear(Offset.Zero, corner.toPond(Offset.Zero, view))
    }
}
