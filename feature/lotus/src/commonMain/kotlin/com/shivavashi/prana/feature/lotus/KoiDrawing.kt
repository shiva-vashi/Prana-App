package com.shivavashi.prana.feature.lotus

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** What a koi looks like from above. */
internal enum class Coat(val body: Color, val patches: List<Patch>) {
    RED_AND_WHITE(Ivory, listOf(Patch(Red, 0.05f, 0.26f, -0.7f, 0.8f), Patch(Red, 0.36f, 0.66f, -1f, 0.5f))),
    GOLD(Gold, listOf(Patch(Amber, 0.1f, 0.85f, -0.45f, 0.45f))),
    BLACK_AND_RED(Coal, listOf(Patch(Red, 0.08f, 0.3f, -0.8f, 0.5f), Patch(Ivory, 0.4f, 0.62f, -0.4f, 1f))),
    ORANGE(Orange, listOf(Patch(Red, 0.15f, 0.8f, -0.5f, 0.5f))),
    SILVER(Silver, listOf(Patch(Slate, 0.25f, 0.9f, -0.35f, 0.35f))),
    THREE_COLORS(
        Ivory,
        listOf(
            Patch(Red, 0.14f, 0.42f, -0.4f, 1f),
            Patch(Coal, 0.38f, 0.52f, -0.9f, 0.1f),
            Patch(Red, 0.58f, 0.8f, -0.8f, 0.8f),
        ),
    ),
}

/** From one place to another along the body, 0 at the nose, and from side to side: -1 is all the way left. */
internal class Patch(val color: Color, val from: Float, val to: Float, val left: Float, val right: Float)

internal fun DrawScope.drawKoi(koi: Koi) {
    val body = KoiBody(koi)
    val outline = body.strip(0f, 1f, -1f, 1f)
    val tail = body.tail()
    // The shadow falls on the bottom, some way below.
    translate(koi.length * SHADOW_ASIDE, koi.length * SHADOW_BELOW) {
        drawPath(outline, Shadow)
        drawPath(tail, Shadow)
    }
    val fins = koi.coat.body.copy(alpha = FIN)
    drawPath(tail, fins)
    drawPath(body.fin(side = -1f), fins)
    drawPath(body.fin(side = 1f), fins)
    drawPath(outline, koi.coat.body)
    koi.coat.patches.forEach { drawPath(body.patch(it), it.color) }
    // Round: darker along both sides, and light on its back.
    drawPath(body.strip(0.04f, 1f, -1f, -0.62f), Shade)
    drawPath(body.strip(0.04f, 1f, 0.62f, 1f), Shade)
    drawPath(body.strip(0.12f, 0.9f, -0.12f, 0.12f), Shine)
    val eye = koi.length * EYE
    drawCircle(Coal, eye, body.at(EYES_AT, -EYES_APART))
    drawCircle(Coal, eye, body.at(EYES_AT, EYES_APART))
}

/** Where the parts of [koi] are now: it bends when it turns, and waves its tail. */
private class KoiBody(private val koi: Koi) {
    private val ahead = Offset(cos(koi.heading), sin(koi.heading))
    private val right = Offset(-ahead.y, ahead.x)
    private val swing = SWING * (1 + koi.fright)

    /** The place [along] the body, 0 at the nose and 1 at the tail, and [aside] from its middle, -1..1. */
    fun at(along: Float, aside: Float): Offset {
        val middle = spine(along)
        val back = spine(along + TINY) - middle
        val side = Offset(back.y, -back.x) / back.getDistance()
        return middle + side * (aside * width(along) * koi.length)
    }

    fun strip(from: Float, to: Float, left: Float, right: Float) = outline { share, isRight ->
        at(from + (to - from) * share, if (isRight) right else left)
    }

    /** Like a strip, but it narrows to both ends and has an uneven edge. */
    fun patch(patch: Patch) = outline { share, isRight ->
        val middle = (patch.left + patch.right) / 2
        val half = (patch.right - patch.left) / 2 * sqrt(sin(share * PI.toFloat()).coerceAtLeast(0f))
        val uneven = 1 + UNEVEN * sin(share * UNEVEN_WAVES + patch.from * UNEVEN_START)
        val aside = middle + (if (isRight) half else -half) * uneven
        at(patch.from + (patch.to - patch.from) * share, aside.coerceIn(-1f, 1f))
    }

    fun tail(): Path {
        val root = spine(TAIL_AT)
        val tip = spine(1f + TAIL)
        val back = tip - root
        val side = Offset(back.y, -back.x) * TAIL_SPREAD
        return Path().apply {
            moveTo(root)
            curveTo(root + back * 0.45f - side * 0.35f, tip - side)
            curveTo(root + back * 0.8f - side * 0.3f, root + back * 0.68f)
            curveTo(root + back * 0.8f + side * 0.3f, tip + side)
            curveTo(root + back * 0.45f + side * 0.35f, root)
            close()
        }
    }

    /** The fin on one [side]: -1 is left. It paddles a little. */
    fun fin(side: Float): Path {
        val root = at(FINS_AT, side * 0.8f)
        val back = (spine(FINS_AT + TINY) - spine(FINS_AT)).let { it / it.getDistance() } * (koi.length * FINS)
        val out = Offset(back.y, -back.x) * side * (1 + PADDLE * sin(koi.beat / 2))
        val tip = root + out * 0.85f + back * 0.75f
        return Path().apply {
            moveTo(root)
            curveTo(root + out * 0.75f, tip)
            curveTo(root + out * 0.25f + back * 1.05f, root + back * 0.45f)
            close()
        }
    }

    private fun spine(along: Float): Offset {
        val wave = sin(koi.beat - along * WAVES) * swing * (STIFF + along * along)
        // The tail follows where the head came from.
        val bend = -koi.turning * BEND * along * along
        return koi.place + (ahead * (HALF - along) + right * (wave + bend)) * koi.length
    }

    /** Half as wide as the body is there: a blunt head, widest behind it, and thin before the tail. */
    private fun width(along: Float) = WIDEST * along.coerceAtLeast(0f).pow(BLUNT) * (1 - along * SLIM).pow(TAPER)
}

/** A smooth closed line: down one side of the body and back up the other. */
private fun outline(place: (share: Float, isRight: Boolean) -> Offset): Path {
    // Closer together at the ends, where it turns.
    val shares = List(POINTS + 1) { (1 - cos(it * PI.toFloat() / POINTS)) / 2 }
    val points = shares.map { place(it, false) } + shares.asReversed().map { place(it, true) }
    return Path().apply {
        moveTo((points.last() + points.first()) / 2f)
        points.forEachIndexed { index, point -> curveTo(point, (point + points[(index + 1) % points.size]) / 2f) }
        close()
    }
}

private fun Path.moveTo(place: Offset) = moveTo(place.x, place.y)

private fun Path.curveTo(towards: Offset, place: Offset) = quadraticTo(towards.x, towards.y, place.x, place.y)

private val Ivory = Color(0xFFE9EEE6)
private val Red = Color(0xFFDB4A2B)
private val Orange = Color(0xFFE9773A)
private val Gold = Color(0xFFEDB53F)
private val Amber = Color(0xFFDB9426)
private val Coal = Color(0xFF24302F)
private val Silver = Color(0xFFA9BFCC)
private val Slate = Color(0xFF7F98AA)
private val Shadow = Color(0x3300181C)
private val Shade = Color(0x24003038)
private val Shine = Color(0x38FFFFFF)

private const val SHADOW_ASIDE = 0.1f
private const val SHADOW_BELOW = 0.17f
private const val FIN = 0.62f

// All of these are shares of the fish's length.
private const val WIDEST = 0.255f
private const val EYE = 0.011f
private const val TAIL = 0.24f
private const val FINS = 0.17f
private const val SWING = 0.075f
private const val BEND = 0.16f

private const val BLUNT = 0.55f
private const val SLIM = 0.93f
private const val TAPER = 1.05f
private const val EYES_AT = 0.09f
private const val EYES_APART = 0.72f
private const val FINS_AT = 0.27f
private const val TAIL_AT = 0.94f
private const val TAIL_SPREAD = 0.5f
private const val PADDLE = 0.18f
private const val WAVES = 3.4f
private const val STIFF = 0.12f
private const val UNEVEN = 0.16f
private const val UNEVEN_WAVES = 9f
private const val UNEVEN_START = 20f
private const val HALF = 0.5f
private const val TINY = 0.01f
private const val POINTS = 12
