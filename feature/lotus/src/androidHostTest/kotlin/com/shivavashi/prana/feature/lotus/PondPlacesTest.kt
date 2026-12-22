package com.shivavashi.prana.feature.lotus

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.geometry.toRect
import com.shivavashi.prana.model.PondSection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PondPlacesTest {

    /** The first [count] flowers of each of [sections]: where they are, and how large. */
    private fun flowers(count: Int, sections: List<PondSection>): List<Pair<Offset, Float>> {
        val room = room((count * sections.size).toFloat(), CROWDED_POND)
        return sections.flatMap { section -> List(count) { section.place(it) to flowerRadius(it, room) } }
    }

    @Test
    fun flowers_neverCoverEachOther_inAllColoursOrInOne() {
        (PondSection.entries.map { listOf(it) } + listOf(PondSection.entries)).forEach { sections ->
            (1..MAX_DRAWN).forEach { count ->
                val flowers = flowers(count, sections)
                flowers.forEachIndexed { i, (a, radius) ->
                    flowers.drop(i + 1).forEach { (b, other) ->
                        assertTrue((a - b).getDistance() > radius + other, "$count of $sections: $a and $b")
                    }
                }
            }
        }
    }

    @Test
    fun flowers_areInThePondAndKeepOffTheLampsAndTheGrowingOnes() {
        val pond = POND_SIZE.toRect()
        flowers(MAX_DRAWN, PondSection.entries).forEach { (place, radius) ->
            assertEquals(Rect(place, radius), Rect(place, radius).intersect(pond))
            assertTrue((place - POND_SIZE.center).getDistance() > 200f)
            assertTrue(PondSection.entries.all { (place - it.middle).getDistance() > 240f })
        }
    }

    @Test
    fun theFirstFlowersAndAllGrowingOnes_areInTheFirstView() {
        val view = Size(1_080f, 1_480f)
        val camera = PondCamera(PondCamera.FIRST_ZOOM)
        val shown = Rect(camera.toPond(Offset.Zero, view), camera.toPond(Offset(view.width, view.height), view))
        PondSection.entries.forEach { section ->
            assertTrue(section.middle in shown)
            repeat(10) { assertTrue(section.place(it) in shown, "$section $it") }
        }
    }

    @Test
    fun everyColour_isSpreadOverAllOfThePond() {
        PondSection.entries.forEach { section ->
            val places = List(MAX_DRAWN) { section.place(it) }
            val quarters = places.groupingBy { (it.x < POND_SIZE.center.x) to (it.y < POND_SIZE.center.y) }.eachCount()
            assertTrue(quarters.size == 4 && quarters.values.all { it > 12 }, "$section: $quarters")
        }
    }
}
