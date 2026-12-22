package com.shivavashi.prana.feature.lotus

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RadialGradientShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * Waves that spread in circles from [center], as after a touch or a drop. [age] is 0 when they start and 1 when they
 * are gone; [strength] is how high they are at first.
 */
internal data class Ripple(val center: Offset, val age: Float, val strength: Float = 1f) {

    /** How far the waves have come. They travel as a group of a few rings around it. */
    val front = REACH * age
    val outer = front + GROUP * 2

    /** The water's height at [distance] from the center, -1..1. */
    fun height(distance: Float): Float {
        val behind = (distance - front) / GROUP
        val calmer = 1 - age * age
        // In the very middle there is no room for a wave yet.
        val room = min(distance / WAVE, 1f)
        return strength * calmer * room * exp(-behind * behind) * sin((distance - front) / WAVE * TWO_PI)
    }

    /** Where the waves push something that floats at [place], as a share of the most they can. */
    fun push(place: Offset): Offset {
        val away = place - center
        val distance = away.getDistance()
        return if (distance == 0f || distance > outer) Offset.Zero else away / distance * height(distance)
    }
}

/** What all ripples together do to something at [place], in pond units. */
internal fun List<Ripple>.push(place: Offset): Offset =
    fold(Offset.Zero) { sum, ripple -> sum + ripple.push(place) } * PUSH

/** The waves as the light from above left shows them: bright on the side that faces it, dark on the other. */
internal fun DrawScope.drawRipple(ripple: Ripple) {
    drawWaves(ripple, Shade, SHADE, ToLight * -1f)
    drawWaves(ripple, Shine, SHINE, ToLight)
}

private fun DrawScope.drawWaves(ripple: Ripple, color: Color, alpha: Float, aside: Offset) {
    val center = ripple.center + aside
    val inner = (ripple.outer - GROUP * 4).coerceAtLeast(0f)
    val distances = List(STEPS + 1) { inner + (ripple.outer - inner) * it / STEPS }
    val colors = distances.map { color.copy(alpha = alpha * ripple.height(it).coerceAtLeast(0f).pow(SHARP)) }
    val waves = RadialGradientShader(center, ripple.outer, colors, distances.map { it / ripple.outer })
    drawCircle(ShaderBrush(waves), ripple.outer, center)
}

private val Shine = Color(0xFFD8FBF7)
private val Shade = Color(0xFF00141A)
private const val SHINE = 0.85f
private const val SHADE = 0.35f

/** A quarter of a wave to each side, so that crests and troughs lie next to each other. */
private val ToLight = Offset(-7f, -8f)

/** In pond units: how far waves get, how wide their group is and how long one wave is. */
private const val REACH = 900f
private const val GROUP = 66f
private const val WAVE = 60f
private const val PUSH = 16f

/** Makes the crests narrower than the troughs, as on real water. */
private const val SHARP = 1.5f
private const val STEPS = 64
private const val TWO_PI = (2 * PI).toFloat()
