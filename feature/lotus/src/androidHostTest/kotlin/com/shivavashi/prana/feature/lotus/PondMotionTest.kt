package com.shivavashi.prana.feature.lotus

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PondMotionTest {

    @Test
    fun aTouch_makesRipplesThatSpreadAndGo() {
        val clock = PondClock(isStill = false)
        val point = Offset(500f, 600f)
        clock.touch(point)
        assertEquals(listOf(Ripple(point, age = 0f)), clock.ripples())
        clock.advanceTo(RIPPLE_SECONDS / 2)
        assertEquals(listOf(Ripple(point, age = 0.5f)), clock.ripples())
        clock.advanceTo(RIPPLE_SECONDS + 0.1f)
        assertTrue(clock.ripples().isEmpty())
    }

    @Test
    fun withLessMotion_thereAreNoRipples() {
        val clock = PondClock(isStill = true)
        clock.touch(Offset(500f, 600f))
        (0..60).forEach {
            clock.advanceTo(it.toFloat())
            assertTrue(clock.ripples().isEmpty())
        }
    }

    @Test
    fun drops_fallNowAndThenEachInAnotherPlaceOfThePond() {
        assertNull(dropAt(0f))
        assertNull(dropAt(DROP_EVERY + RIPPLE_SECONDS + 0.1f))
        val drops = (1..50).map { assertNotNull(dropAt(it * DROP_EVERY)).center }
        assertTrue(drops.all { it.x in 0f..POND_SIZE.width && it.y in 0f..POND_SIZE.height })
        drops.zipWithNext().forEach { (one, next) -> assertNotEquals(one, next) }
    }

    @Test
    fun aSwell_rollsOverAllOfThePondFromEverySideAtRandomTimes() {
        assertNull(swellAt(0f))
        val swells = (0..40).map { number ->
            val seen = (0..200).map { number * SWELL_EVERY + it * SWELL_EVERY / 200.5f }.filter { swellAt(it) != null }
            assertTrue(seen.isNotEmpty())
            seen.first() % SWELL_EVERY to assertNotNull(swellAt(seen.first() + 0.1f))
        }
        assertEquals(4, swells.map { it.second.center }.toSet().size)
        assertTrue(swells.map { it.first }.toSet().size > 10)
        val corners = listOf(Offset.Zero, Offset(POND_SIZE.width, 0f), Offset(0f, POND_SIZE.height))
        swells.forEach { (_, swell) ->
            corners.forEach { corner ->
                val distance = (corner - swell.center).getDistance()
                assertTrue(distance > swell.copy(age = 0f).outer && distance < swell.copy(age = 1f).front)
            }
        }
    }

    @Test
    fun theLight_fadesFromPictureToPictureAndStartsAgain() {
        assertEquals(LightMoment(picture = 0, next = 1, fade = 0f), lightAt(0f, pictures = 24))
        val between = lightAt(0.3125f, pictures = 24)
        assertEquals(2 to 3, between.picture to between.next)
        assertEquals(0.5f, between.fade, 0.001f)
        val last = lightAt(2.95f, pictures = 24)
        assertEquals(23 to 0, last.picture to last.next)
        assertEquals(1, lightAt(3.15f, pictures = 24).picture)
    }

    @Test
    fun aTouch_pushesTheLightOutwardAndLetsItComeBack() {
        val center = Offset(1_000f, 1_000f)
        val place = center + Offset(200f, 0f)
        fun push(age: Float) = listOf(Ripple(center, age)).pushLight(place)
        assertEquals(Offset.Zero, push(age = 0f))
        assertTrue(push(age = 0.22f).x > 50f && push(age = 0.22f).y == 0f)
        assertEquals(0f, push(age = 1f).x, 0.001f)
        assertEquals(Offset.Zero, listOf(Ripple(center, age = 0.3f)).pushLight(center))
    }

    @Test
    fun aTouch_neverFoldsTheLightOverItself() {
        (1..20).map { listOf(Ripple(Offset.Zero, age = it / 20f)) }.forEach { ripples ->
            val from = (0..1_200 step 5).map { it - ripples.pushLight(Offset(it.toFloat(), 0f)).x }
            from.zipWithNext().forEach { (near, far) -> assertTrue(far > near) }
        }
    }

    @Test
    fun manyTouches_keepOnlyTheLatest() {
        val clock = PondClock(isStill = false)
        repeat(20) { clock.touch(Offset(it.toFloat(), 0f)) }
        assertEquals(8, clock.ripples().size)
        assertEquals(Offset(19f, 0f), clock.ripples().last().center)
    }

    @Test
    fun ripples_travelOutwardAndFade() {
        val center = Offset(1_000f, 1_000f)
        fun highest(ripple: Ripple, from: Int, to: Int) = (from..to).maxOf { abs(ripple.height(it.toFloat())) }
        val young = Ripple(center, age = 0.2f)
        val old = Ripple(center, age = 0.8f)
        assertTrue(highest(young, 0, 400) > highest(young, 401, 1_200))
        assertTrue(highest(old, 401, 1_200) > highest(old, 0, 400))
        assertTrue(highest(old, 0, 1_200) < highest(young, 0, 1_200))
        assertEquals(0f, highest(Ripple(center, age = 1f), 0, 1_200))
    }

    @Test
    fun ripples_rockWhatFloatsAlongTheirWayOnly() {
        val ripple = Ripple(Offset.Zero, age = 0.3f)
        assertEquals(Offset.Zero, ripple.push(Offset.Zero))
        assertEquals(Offset.Zero, ripple.push(Offset(ripple.outer + 1, 0f)))
        val pushes = (200..340).map { ripple.push(Offset(it.toFloat(), 0f)) }
        assertTrue(pushes.all { it.y == 0f } && pushes.any { it.x > 0.1f } && pushes.any { it.x < -0.1f })
    }
}
