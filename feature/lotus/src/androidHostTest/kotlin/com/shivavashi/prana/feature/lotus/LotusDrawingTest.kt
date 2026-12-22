package com.shivavashi.prana.feature.lotus

import com.shivavashi.prana.model.LOTUS_PETALS
import kotlin.test.Test
import kotlin.test.assertEquals

class LotusDrawingTest {

    @Test
    fun rings_holdEveryPetalAndOpenFromTheInside() {
        assertEquals(LOTUS_PETALS, PETAL_RINGS.sum())
        assertEquals(listOf(0, 0, 0, 0, 0, 0), openPerRing(0))
        assertEquals(listOf(8, 2, 0, 0, 0, 0), openPerRing(10))
        assertEquals(listOf(8, 12, 16, 20, 24, 27), openPerRing(107))
    }

    @Test
    fun pond_drawsGoldenFirstUpToItsLimit() {
        assertEquals(Pond(golden = 1, pink = 2, more = 0), pondOf(flowers = 2, golden = 1))
        assertEquals(Pond(golden = 2, pink = 28, more = 12), pondOf(flowers = 40, golden = 2))
        assertEquals(Pond(golden = 30, pink = 0, more = 6), pondOf(flowers = 1, golden = 35))
        assertEquals(85_733_882L - 30, pondOf(flowers = 85_733_882, golden = 0).more)
    }

    @Test
    fun pond_growsByRows() {
        assertEquals(listOf(1, 1, 2, 5), listOf(1, 6, 7, 30).map { pondRows(Pond(0, it, 0)) })
    }
}
