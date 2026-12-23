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
 * are gone; [strength] is how high they are at first, and [form] how long and how far they go.
 */
internal data class Ripple(
    val center: Offset,
    val age: Float,
    val strength: Float = 1f,
    val form: WaveForm = WaveForm.Ring,
) {

    /** How far the waves have come. They travel as a group of a few rings around it. */
    val front = form.start + form.reach * age
    val outer = front + form.group * 2

    /** The water's height at [distance] from the center, -1..1. */
    fun height(distance: Float): Float {
        val behind = (distance - front) / form.group
        val calmer = if (form.fades) 1 - age * age else 1f
        // In the very middle there is no room for a wave yet.
        val room = min(distance / form.wave, 1f)
        return strength * calmer * room * exp(-behind * behind) * sin((distance - front) / form.wave * TWO_PI)
    }

    /** Where the waves push something that floats at [place], as a share of the most they can. */
    fun push(place: Offset): Offset {
        val away = place - center
        val distance = away.getDistance()
        return if (distance == 0f || distance > outer) Offset.Zero else away / distance * height(distance)
    }

    /** The same for the light on the bottom. It moves outward in one broad wave, and comes back behind it. */
    fun pushLight(place: Offset): Offset {
        val away = place - center
        val distance = away.getDistance()
        if (distance == 0f) return Offset.Zero
        val behind = (distance - front) / LIGHT_WAVE
        val calmer = if (form.fades) 1 - age * age else 1f
        val begun = min(age / LIGHT_STARTS, 1f)
        val room = min(distance / LIGHT_WAVE, 1f)
        return away / distance * (strength * calmer * begun * room * exp(-behind * behind))
    }
}

/**
 * In pond units: how far from their center waves [start] and how much further they [reach], how wide their [group] is
 * and how long one [wave] is. If one [fades], it is gone where it ends.
 */
internal class WaveForm(val start: Float, val reach: Float, val group: Float, val wave: Float, val fades: Boolean) {
    companion object {
        val Ring = WaveForm(start = 0f, reach = 900f, group = 66f, wave = 60f, fades = true)
    }
}

/** What all ripples together do to something at [place], in pond units. */
internal fun List<Ripple>.push(place: Offset): Offset =
    fold(Offset.Zero) { sum, ripple -> sum + ripple.push(place) } * PUSH

/** How far all ripples together move the light on the bottom at [place], in pond units. */
internal fun List<Ripple>.pushLight(place: Offset): Offset =
    fold(Offset.Zero) { sum, ripple -> sum + ripple.pushLight(place) } * PUSH_LIGHT

/** The waves as the light from above left shows them: bright on the side that faces it, dark on the other. */
internal fun DrawScope.drawRipple(ripple: Ripple) {
    val toLight = ToLight * (ripple.form.wave / WaveForm.Ring.wave)
    drawWaves(ripple, Shade, SHADE, toLight * -1f)
    drawWaves(ripple, Shine, SHINE, toLight)
}

private fun DrawScope.drawWaves(ripple: Ripple, color: Color, alpha: Float, aside: Offset) {
    val center = ripple.center + aside
    val inner = (ripple.outer - ripple.form.group * 4).coerceAtLeast(0f)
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

/** In pond units. */
private const val PUSH = 16f
private const val PUSH_LIGHT = 120f
private const val LIGHT_WAVE = 170f

/** The age at which a ripple moves the light fully, so that a touch doesn't make it jump. */
private const val LIGHT_STARTS = 0.1f

/** Makes the crests narrower than the troughs, as on real water. */
private const val SHARP = 1.5f
private const val STEPS = 64
private const val TWO_PI = (2 * PI).toFloat()
