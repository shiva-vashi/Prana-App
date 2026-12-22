package com.shivavashi.prana.feature.lotus

import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.center
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random

/** The pond's own time: what floats sways with it, fish swim, and ripples spread. It stands still when [isStill]. */
@Stable
internal class PondClock(val isStill: Boolean) {
    var seconds by mutableFloatStateOf(0f)
        private set
    val koi = koi()
    private var touches by mutableStateOf(emptyList<Touch>())

    fun advanceTo(time: Float) {
        // After a pause the fish go on from where they were.
        val step = (time - seconds).coerceIn(0f, LONGEST_STEP)
        seconds = time
        if (touches.any { time - it.at > RIPPLE_SECONDS }) touches = touches.filter { time - it.at <= RIPPLE_SECONDS }
        if (!isStill) touchRipples().let { ripples -> koi.forEach { it.swim(step, ripples) } }
    }

    /** Ripples spread from [point], a place in the pond. */
    fun touch(point: Offset) {
        if (!isStill) touches = (touches + Touch(point, seconds)).takeLast(MOST_TOUCHES)
    }

    /** The ripples on the water now: from touches, from a drop now and then, and a swell. */
    fun ripples(): List<Ripple> {
        if (isStill) return emptyList()
        return touchRipples() + listOfNotNull(dropAt(seconds), swellAt(seconds))
    }

    private fun touchRipples() = touches.map { Ripple(it.point, (seconds - it.at) / RIPPLE_SECONDS) }

    private class Touch(val point: Offset, val at: Float)
}

/** The drop that falls every [DROP_EVERY] seconds, each time somewhere else, while its ripples can be seen. */
internal fun dropAt(seconds: Float): Ripple? {
    val number = floor(seconds / DROP_EVERY)
    val age = (seconds - number * DROP_EVERY) / RIPPLE_SECONDS
    // The pond is still at first.
    if (number < 1 || age > 1) return null
    val place = Offset(number * ACROSS % 1 * POND_SIZE.width, number * DOWN % 1 * POND_SIZE.height)
    return Ripple(place, age, DROP_STRENGTH)
}

/**
 * A long, low wave that sometimes rolls over all of the pond, from any of its four sides. There is one in every
 * [SWELL_EVERY] seconds, but when and from where is random. It is part of a ring so large that it is almost straight.
 */
internal fun swellAt(seconds: Float): Ripple? {
    val number = floor(seconds / SWELL_EVERY)
    val random = Random(number.toInt())
    val start = number * SWELL_EVERY + SWELL_CALM + random.nextFloat() * (SWELL_EVERY - SWELL_CALM - SWELL_SECONDS)
    val from = Sides[random.nextInt(Sides.size)]
    val age = (seconds - start) / SWELL_SECONDS
    if (age !in 0f..1f) return null
    val center = POND_SIZE.center + Offset(
        from.x * (POND_SIZE.width / 2 + SWELL_FAR),
        from.y * (POND_SIZE.height / 2 + SWELL_FAR),
    )
    return Ripple(center, age, SWELL_STRENGTH, if (from.x == 0f) Downward else Sideways)
}

private val Sides = listOf(Offset(-1f, 0f), Offset(1f, 0f), Offset(0f, -1f), Offset(0f, 1f))
private val Sideways = swell(POND_SIZE.width)
private val Downward = swell(POND_SIZE.height)

/** Starts and ends out of sight. */
private fun swell(way: Float) = WaveForm(
    start = SWELL_FAR - SWELL_OUTSIDE,
    reach = way + 3 * SWELL_OUTSIDE,
    group = 190f,
    wave = 210f,
    fades = false,
)

/** Slowly back and forth between -1 and 1; [index] keeps things from moving together. */
internal fun sway(seconds: Float, index: Int, speed: Float = 1f): Float = sin(seconds * speed + index * APART)

@Composable
internal fun rememberPondClock(isStill: Boolean): PondClock {
    val clock = remember(isStill) { PondClock(isStill) }
    LaunchedEffect(clock) {
        if (isStill) return@LaunchedEffect
        val start = withInfiniteAnimationFrameMillis { it }
        var last = start
        while (true) {
            withInfiniteAnimationFrameMillis { now ->
                // Such slow motion needs no more frames than this, and drawing the pond less often saves battery.
                if (now - last >= FRAME_MS) {
                    last = now
                    clock.advanceTo((now - start) / MS_PER_SECOND)
                }
            }
        }
    }
    return clock
}

internal const val RIPPLE_SECONDS = 4f
internal const val DROP_EVERY = 7f
private const val DROP_STRENGTH = 0.4f

internal const val SWELL_EVERY = 20f
private const val SWELL_SECONDS = 9f

/** The pond is calm at least so long before the next one. */
private const val SWELL_CALM = 4f
private const val SWELL_STRENGTH = 0.7f
private const val SWELL_FAR = 6_000f
private const val SWELL_OUTSIDE = 400f

/** More at once would only make the water restless and slow to draw. */
private const val MOST_TOUCHES = 8

/** Far from any simple fraction, so that drops don't fall in a pattern. */
private const val ACROSS = 0.6180340f
private const val DOWN = 0.7548777f
private const val APART = 2.4f
private const val LONGEST_STEP = 0.1f
private const val FRAME_MS = 30L
private const val MS_PER_SECOND = 1_000f
