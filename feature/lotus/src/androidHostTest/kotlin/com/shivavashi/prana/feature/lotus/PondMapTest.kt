package com.shivavashi.prana.feature.lotus

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import kotlinx.coroutines.test.runTest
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

    private fun PondView.assertInsideThePond() {
        val seen = camera.seen(size)
        val isWithinTheSides = seen.left > -1f && seen.right < POND_SIZE.width + 1f
        val isInside = isWithinTheSides && seen.top > -1f && seen.bottom < POND_SIZE.height + 1f
        assertTrue(isInside, "saw $seen")
    }

    @Test
    fun aTurnedPhone_neverShowsWhatIsPastThePondsEdge() = runTest {
        val turned = PondView(this, isStill = true, PondCamera(zoom = 4f))
        // Not measured yet.
        turned.resize(Size.Zero)
        assertEquals(PondCamera(zoom = 4f), turned.camera)
        turned.resize(view)
        turned.move(view.center, Offset(99_999f, 99_999f), 1f)
        turned.assertInsideThePond()
        turned.resize(Size(1_400f, 700f))
        turned.assertInsideThePond()
        assertEquals(4f, turned.camera.zoom)
    }
}
