package com.shivavashi.prana.feature.lotus

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.center
import androidx.compose.ui.geometry.toRect
import com.shivavashi.prana.model.PondSection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LitterTest {

    private val flowers = PondSection.entries.flatMap { section ->
        List(MAX_DRAWN) { section.place(it) to flowerRadius(it, room = 0f) }
    }

    @Test
    fun everyKind_liesInThePond() {
        val pond = POND_SIZE.toRect().inflate(40f)
        assertEquals(LitterKind.entries.toSet(), litter.map { it.kind }.toSet())
        litter.forEach { assertEquals(Rect(it.place, it.radius), Rect(it.place, it.radius).intersect(pond)) }
    }

    @Test
    fun lotusLeaves_areLargeAndDoNotCoverEachOther() {
        val leaves = litter.filter { it.kind == LitterKind.LOTUS_LEAF }
        leaves.forEach { leaf ->
            assertTrue(leaf.radius >= 70f)
            assertTrue(leaves.all { it === leaf || (it.place - leaf.place).getDistance() > it.radius + leaf.radius })
        }
    }

    @Test
    fun leavesAndTwigs_haveTheirMiddleInAGap() {
        litter.forEach { one ->
            assertTrue(flowers.all { (place, radius) -> (place - one.place).getDistance() > radius }, "${one.kind}")
            assertTrue(PondSection.entries.all { (it.middle - one.place).getDistance() > 200f })
            assertTrue((POND_SIZE.center - one.place).getDistance() > 150f)
        }
    }
}
