package com.shivavashi.prana.feature.lotus

import com.shivavashi.prana.model.LotusGrowth
import com.shivavashi.prana.model.PondSection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PondFrameTest {

    private fun frame(from: Long, to: Long, time: Float) = pondFrame(LotusGrowth(from), LotusGrowth(to), time)

    @Test
    fun bud_growsUntilHalfwayAndOpensFromThere() {
        assertEquals(Bloom(bud = 0f, open = 0f), bloomAt(0f))
        assertEquals(Bloom(bud = 0.5f, open = 0f), bloomAt(0.25f))
        assertEquals(Bloom(bud = 1f, open = 0f), bloomAt(0.5f))
        assertEquals(Bloom(bud = 1f, open = 0.5f), bloomAt(0.75f))
        assertEquals(Bloom(bud = 1f, open = 1f), bloomAt(1f))
    }

    @Test
    fun cleared_isTheHighestSectionThatFilled() {
        fun cleared(from: Long, to: Long) = clearedBetween(LotusGrowth(from), LotusGrowth(to))
        assertNull(cleared(0, 10_799))
        assertEquals(PondSection.RED, cleared(10_799, 10_800))
        assertEquals(PondSection.BLUE, cleared(0, 108_000_000))
        assertNull(cleared(10_800, 10_700))
    }

    @Test
    fun aNewFlower_bloomsThenFindsItsPlace() {
        val blooming = frame(54, 135, 0.25f).getValue(PondSection.RED)
        assertEquals(SectionFrame(settled = 0, growing = 0.75f), blooming)
        val moving = frame(54, 135, 0.75f).getValue(PondSection.RED)
        assertEquals(SectionFrame(settled = 0, growing = 0.125f, arriving = 1, arrival = 0.5f), moving)
    }

    @Test
    fun room_shrinksWithEveryFlowerWithoutAJump() {
        assertEquals(1f, room(flowers = 0f, crowded = 30f))
        assertEquals(0.5f, room(flowers = 15f, crowded = 30f))
        assertEquals(0f, room(flowers = 99f, crowded = 30f))
        assertEquals(3.5f, SectionFrame(settled = 3, growing = 0f, arriving = 1, arrival = 0.5f).flowers)
        assertEquals(0f, SectionFrame(settled = 99, growing = 1f, leaving = 1f).flowers)
    }

    @Test
    fun aHundredFlowers_gatherAndOpenTheNextColour() {
        val drifting = frame(10_692, 10_800, 0.5f)
        assertEquals(99, drifting.getValue(PondSection.RED).settled)
        assertTrue(drifting.getValue(PondSection.RED).leaving > 0f)
        assertEquals(0, drifting.getValue(PondSection.YELLOW).settled)
        assertEquals(1, frame(10_692, 10_800, 0.9f).getValue(PondSection.YELLOW).arriving)
    }

    @Test
    fun everyGrowth_endsAtTheRealTotalAndStaysDrawable() {
        listOf(0L to 0L, 0L to 107L, 54L to 135L, 10_692L to 10_800L, 0L to 1_234_567L, 5L to 99_000_000_000L)
            .forEach { (from, to) ->
                val growth = LotusGrowth(to)
                val end = PondSection.entries.associateWith { SectionFrame(growth.drawn(it), growth.progress(it)) }
                assertEquals(end, frame(from, to, 1f))
                (0..100).flatMap { frame(from, to, it / 100f).values }.forEach {
                    assertTrue(it.growing in 0f..1f && it.arrival in 0f..1f && it.leaving in 0f..1f, "$from to $to")
                    assertTrue(it.settled >= 0 && it.arriving >= 0 && it.settled + it.arriving <= 99, "$from to $to")
                }
            }
    }
}
