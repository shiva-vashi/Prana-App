package com.shivavashi.prana.feature.lotus

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * A fish in the pond, [length] pond units long. It swims from place to place, lingers under water
 * weed, and darts away from a touch to hide there.
 */
internal class Koi(place: Offset, heading: Float, val length: Float, val coat: Coat, private val random: Random) {
    var place = place
        private set

    /** Where it looks, in radians. */
    var heading = heading
        private set

    /** How fast it turns, in radians a second; its body bends with it. */
    var turning = 0f
        private set

    /** Where its tail is in its beat, in radians. */
    var beat = random.nextFloat() * TWO_PI
        private set

    /** From 0, calm, to 1, just startled. */
    var fright = 0f
        private set
    private var goal = somewhere(random)
    private val isHidden get() = weeds.any { it.hides(place) }

    /** Swims on for [seconds]. Young waves from [touches] startle it when they get close. */
    fun swim(seconds: Float, touches: List<Ripple>) {
        fright = (fright - seconds / CALMS_IN).coerceAtLeast(0f)
        val danger = touches.lastOrNull { it.isFresh && (place - it.center).getDistance() < it.front + WARY }
        if (danger != null) {
            fright = 1f
            goal = hidingPlace(danger.center)
        }
        if ((goal - place).getDistance() < CLOSE_TO_GOAL) goal = next()

        val way = if (danger != null) place - danger.center else goal - place
        val most = TURN * (1 + fright * FASTER)
        val wanted = (around(atan2(way.y, way.x) - heading) * EAGER).coerceIn(-most, most)
        turning += (wanted - turning) * (seconds * SMOOTH).coerceAtMost(1f)
        heading = around(heading + turning * seconds)
        val pace = if (isHidden) LINGERING else PACE
        place += Offset(cos(heading), sin(heading)) * (length * pace * (1 + fright * FASTER) * seconds)
        beat = (beat + (BEAT + fright * BEAT_FASTER) * seconds) % TWO_PI
    }

    /** Often a clump of weed, else anywhere. */
    private fun next() = if (random.nextFloat() < TO_WEED) weeds.random(random).place else somewhere(random)

    /** The nearest weed that is not where the [danger] is. */
    private fun hidingPlace(danger: Offset) =
        weeds.filterNot { it.hides(danger) }.minBy { (it.place - place).getDistance() }.place

    private val Ripple.isFresh get() = age < FRESH
}

/** The pond's fish, the same ones each time. */
internal fun koi(): List<Koi> {
    val random = Random(SEED)
    return List(KOI) { index ->
        // Bigger ones last, so that they swim above the others.
        val length = SMALL + (LARGE - SMALL) * index / (KOI - 1)
        Koi(somewhere(random), random.nextFloat() * TWO_PI, length, Coat.entries[index % Coat.entries.size], random)
    }
}

private fun somewhere(random: Random) =
    Offset(random.nextFloat() * POND_SIZE.width, random.nextFloat() * POND_SIZE.height)

/** The same direction, between half a turn to the left and half a turn to the right. */
private fun around(angle: Float): Float {
    val turned = (angle + PI.toFloat()).mod(TWO_PI)
    return turned - PI.toFloat()
}

/** Enough to be lively, few enough that the flowers stay the main thing. */
private const val KOI = 31
private const val SEED = 108
private const val SMALL = 130f
private const val LARGE = 230f

/** Lengths a second. */
private const val PACE = 0.34f
private const val LINGERING = 0.17f
private const val TURN = 0.6f
private const val EAGER = 1.2f
private const val SMOOTH = 3f
private const val CLOSE_TO_GOAL = 140f

/** How often a fish swims to weed next. */
private const val TO_WEED = 0.35f

private const val FASTER = 4f
private const val CALMS_IN = 1.6f
private const val WARY = 130f

/** The share of a ripple's life in which it still startles. */
private const val FRESH = 0.35f

private const val BEAT = 4.5f
private const val BEAT_FASTER = 13f
private const val TWO_PI = (2 * PI).toFloat()
