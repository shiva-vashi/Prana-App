package com.shivavashi.prana.feature.lotus

import androidx.compose.ui.geometry.Offset
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class KoiTest {

    private val middle = Offset(1_000f, 1_000f)

    private fun fishAt(place: Offset) = Koi(place, heading = 0f, length = 200f, Coat.GOLD, Random(1))

    private fun Koi.swimFor(seconds: Int, touches: List<Ripple> = emptyList()) =
        repeat(seconds * STEPS) { swim(1f / STEPS, touches) }

    @Test
    fun koi_swimAroundInThePond() {
        val fish = koi()
        val starts = fish.map { it.place }
        repeat(120) {
            fish.forEach { it.swimFor(1) }
            assertTrue(fish.all { it.place.x in -300f..POND_SIZE.width + 300 })
            assertTrue(fish.all { it.place.y in -300f..POND_SIZE.height + 300 })
        }
        fish.zip(starts).forEach { (koi, start) -> assertNotEquals(start, koi.place) }
    }

    @Test
    fun aTouch_startlesAFishNearbyAndItGetsAway() {
        val touch = middle + Offset(100f, 30f)
        val fish = fishAt(middle)
        val calm = fishAt(middle)
        fish.swim(1f / STEPS, listOf(Ripple(touch, age = 0.01f)))
        assertEquals(1f, fish.fright)
        repeat(STEPS) { fish.swim(1f / STEPS, listOf(Ripple(touch, age = 0.01f))) }
        calm.swimFor(1)
        assertTrue((fish.place - touch).getDistance() > (calm.place - touch).getDistance())
        fish.swimFor(3)
        assertEquals(0f, fish.fright)
    }

    @Test
    fun aStartledFish_hidesUnderWeed() {
        val fish = fishAt(middle)
        fish.swim(1f / STEPS, listOf(Ripple(middle + Offset(100f, 30f), age = 0.01f)))
        val hides = (1..30 * STEPS).any {
            fish.swim(1f / STEPS, emptyList())
            weeds.any { it.hides(fish.place) }
        }
        assertTrue(hides)
    }

    @Test
    fun koi_areOftenUnderWeed_butNotAllOfThem() {
        val fish = koi()
        fish.forEach { it.swimFor(60) }
        val hidden = (1..60).map {
            fish.forEach { it.swimFor(1) }
            fish.count { koi -> weeds.any { it.hides(koi.place) } }
        }
        assertTrue(hidden.average() in fish.size * 0.2..fish.size * 0.65, "${hidden.average()}")
    }

    @Test
    fun aTouch_farAwayOrLongAgo_doesNotStartle() {
        val fish = fishAt(middle)
        fish.swim(1f / STEPS, listOf(Ripple(Offset.Zero, age = 0.1f), Ripple(middle, age = 0.9f)))
        assertEquals(0f, fish.fright)
    }

    @Test
    fun theClock_movesTheFish_butNotWithLessMotion() {
        fun moved(isStill: Boolean): Boolean {
            val clock = PondClock(isStill)
            val before = clock.koi.map { it.place }
            clock.advanceTo(0.05f)
            return clock.koi.map { it.place } != before
        }
        assertTrue(moved(isStill = false))
        assertTrue(!moved(isStill = true))
    }

    @Test
    fun afterAPause_theFishDoNotJump() {
        val clock = PondClock(isStill = false)
        val before = clock.koi.map { it.place }
        clock.advanceTo(600f)
        clock.koi.zip(before).forEach { (koi, place) -> assertTrue((koi.place - place).getDistance() < 50f) }
    }

    private companion object {
        const val STEPS = 30
    }
}
