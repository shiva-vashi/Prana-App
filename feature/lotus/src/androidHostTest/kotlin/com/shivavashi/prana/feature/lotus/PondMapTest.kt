package com.shivavashi.prana.feature.lotus

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import com.shivavashi.prana.model.PondSection
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PondMapTest {

    private val view = Size(1_080f, 1_400f)

    private fun assertNear(expected: Offset, actual: Offset) =
        assertTrue((expected - actual).getDistance() < 0.5f, "expected $expected, was $actual")

    @Test
    fun sections_areFoundByPointAndThePathIsNone() {
        PondSection.entries.forEach { assertEquals(it, sectionAt(it.area.center)) }
        assertNull(sectionAt(POND_SIZE.center))
    }

    @Test
    fun places_areInsideTheirSectionAndApart() {
        PondSection.entries.forEach { section ->
            val places = List(MAX_DRAWN) { section.place(it) }
            assertTrue(places.all { Rect(it, radius = 34f).run { section.area.intersect(this) == this } })
            places.forEachIndexed { i, a ->
                places.drop(i + 1).forEach { b -> assertTrue((a - b).getDistance() > 60f, "$a and $b") }
            }
            // The growing flower has the middle for itself.
            assertTrue(places.all { (it - section.area.center).getDistance() > 150f })
        }
    }

    @Test
    fun pinch_keepsThePointBetweenTheFingers() {
        val fingers = Offset(400f, 700f)
        val before = PondCamera(zoom = 3f)
        val after = before.moved(fingers, Offset.Zero, 1.5f, view)
        assertEquals(4.5f, after.zoom)
        assertNear(before.toPond(fingers, view), after.toPond(fingers, view))
    }

    @Test
    fun zoom_hasLimitsAndNeverLeavesThePond() {
        assertEquals(PondCamera(), PondCamera().moved(view.center, Offset(500f, 500f), 0.1f, view))
        assertEquals(PondCamera.MAX_ZOOM, PondCamera().zoomed(100f, view).zoom)
        val corner = PondCamera(zoom = 4f).moved(view.center, Offset(99_999f, 99_999f), 1f, view)
        assertNear(Offset.Zero, corner.toPond(Offset.Zero, view))
    }

    @Test
    fun aSection_fillsTheView() {
        PondSection.entries.forEach { section ->
            val camera = PondCamera.on(section, view)
            assertEquals(section, sectionAt(camera.toPond(view.center, view)))
            val shown = Rect(camera.toPond(Offset.Zero, view), camera.toPond(Offset(view.width, view.height), view))
            assertTrue(abs(shown.intersect(section.area).width - section.area.width) < 1f)
            assertTrue(abs(shown.intersect(section.area).height - section.area.height) < 1f)
        }
    }
}
