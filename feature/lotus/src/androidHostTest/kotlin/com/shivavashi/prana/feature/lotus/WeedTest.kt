package com.shivavashi.prana.feature.lotus

import androidx.compose.ui.geometry.center
import com.shivavashi.prana.model.PondSection
import kotlin.math.abs
import kotlin.math.max
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WeedTest {

    @Test
    fun clumps_areSpreadOverThePond() {
        assertEquals(WeedKind.entries.toSet(), weeds.map { it.kind }.toSet())
        weeds.forEach { weed ->
            assertTrue(weed.place.x in 0f..POND_SIZE.width && weed.place.y in 0f..POND_SIZE.height)
            assertTrue(weeds.all { it === weed || (it.place - weed.place).getDistance() > 300f })
            assertTrue(PondSection.entries.all { (it.middle - weed.place).getDistance() > 269f })
        }
    }

    @Test
    fun bushes_growInEveryPartOfThePondInSeveralShapesAndColours() {
        val bushes = weeds.filter { it.kind.isBush }
        assertTrue(bushes.size in 20..25, "${bushes.size}")
        val parts = bushes.groupBy { (it.place.x < POND_SIZE.width / 2) to (it.place.y < POND_SIZE.height / 2) }
        assertEquals(4, parts.size)
        parts.values.forEach { part -> assertTrue(part.map { it.kind }.toSet().size >= 2) }
    }

    @Test
    fun onlyUprightClumps_allStandTheSameWay() {
        val (upright, others) = weeds.partition { it.kind.isUpright }
        assertTrue(upright.isNotEmpty() && upright.all { it.turn == 0f })
        assertEquals(others.size, others.map { it.turn }.toSet().size)
    }

    @Test
    fun someClumps_areSeenAtFirst() {
        val seen = weeds.count {
            val away = it.place - POND_SIZE.center
            max(abs(away.x) / POND_SIZE.width, abs(away.y) / POND_SIZE.height) < 0.5f / PondCamera.FIRST_ZOOM
        }
        assertTrue(seen >= 5, "$seen")
    }
}
