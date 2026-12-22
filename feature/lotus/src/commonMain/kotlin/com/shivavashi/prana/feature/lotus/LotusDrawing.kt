package com.shivavashi.prana.feature.lotus

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.min

/** Petals in each ring from the inside out: 108 in all. They open in this order. */
internal val PETAL_RINGS = listOf(8, 12, 16, 20, 24, 28)

/** How many petals of each ring are open. */
internal fun openPerRing(openPetals: Int): List<Int> {
    var left = openPetals
    return PETAL_RINGS.map { ring -> min(ring, left).also { left -= it } }
}

/** What the pond draws. Only some flowers of a big pond are drawn; [more] counts the others. */
internal data class Pond(val golden: Int, val pink: Int, val more: Long)

internal fun pondOf(flowers: Long, golden: Int): Pond {
    val drawnGolden = min(golden, MAX_POND_FLOWERS)
    val drawnPink = min(flowers, (MAX_POND_FLOWERS - drawnGolden).toLong()).toInt()
    return Pond(drawnGolden, drawnPink, more = golden + flowers - drawnGolden - drawnPink)
}

/** The growing flower seen from above: open petals in colour, the others as outlines. */
internal fun DrawScope.drawLotus(openPetals: Int, outline: Color) {
    val radius = size.minDimension / 2
    val open = openPerRing(openPetals)
    // Outer rings first, so that the inner ones lie on top.
    PETAL_RINGS.indices.reversed().forEach { ring ->
        val petals = PETAL_RINGS[ring]
        val tip = radius * (CORE + (1 - CORE) * (ring + 1) / PETAL_RINGS.size)
        val length = radius * PETAL_LENGTH
        val width = (2 * PI * tip / petals).toFloat() * PETAL_OVERLAP
        val petal = petalPath(center, tip, length, width)
        val color = lerp(InnerPetal, OuterPetal, ring / (PETAL_RINGS.size - 1f))
        repeat(petals) { index ->
            // Every other ring is turned by half a petal.
            rotate((index + ring % 2 * HALF) * FULL_TURN / petals) {
                if (index < open[ring]) drawPath(petal, color)
                drawPath(petal, if (index < open[ring]) PetalEdge else outline, style = Stroke(radius * EDGE))
            }
        }
    }
    drawCircle(Gold, radius * CORE)
}

/** Water with small flowers on their leaves, golden ones first. */
internal fun DrawScope.drawPond(pond: Pond) {
    drawRoundRect(Water, cornerRadius = CornerRadius(size.width * POND_CORNER))
    val cell = size.width / POND_COLUMNS
    repeat(pond.golden + pond.pink) { index ->
        val row = index / POND_COLUMNS
        val center = Offset((index % POND_COLUMNS + HALF) * cell, (row + HALF) * cell)
        val isGolden = index < pond.golden
        drawCircle(Leaf, cell * LEAF, center)
        val petal = petalPath(center, cell * FLOWER, cell * FLOWER, cell * FLOWER * HALF)
        repeat(POND_PETALS) {
            rotate(it * FULL_TURN / POND_PETALS, center) {
                drawPath(petal, if (isGolden) Gold else InnerPetal)
                drawPath(petal, if (isGolden) GoldEdge else PetalEdge, style = Stroke(cell * EDGE))
            }
        }
        drawCircle(if (isGolden) GoldEdge else Gold, cell * FLOWER * CORE * 2, center)
    }
}

internal fun pondRows(pond: Pond): Int = ((pond.golden + pond.pink + POND_COLUMNS - 1) / POND_COLUMNS).coerceAtLeast(1)

/** A pointed petal above [center], its tip at the distance [tip]. */
private fun petalPath(center: Offset, tip: Float, length: Float, width: Float) = Path().apply {
    val top = center.y - tip
    val bottom = top + length
    moveTo(center.x, bottom)
    cubicTo(center.x - width, bottom - length / 3, center.x - width / 2, top + length / 4, center.x, top)
    cubicTo(center.x + width / 2, top + length / 4, center.x + width, bottom - length / 3, center.x, bottom)
    close()
}

private val InnerPetal = Color(0xFFFCE4EC)
private val OuterPetal = Color(0xFFEC6A9C)
private val PetalEdge = Color(0xFFC2447A)
private val Gold = Color(0xFFFFC83D)
private val GoldEdge = Color(0xFFB57A00)
private val Water = Color(0xFF2F6F8F)
private val Leaf = Color(0xFF3F8F5B)

internal const val POND_COLUMNS = 6
internal const val MAX_POND_FLOWERS = 30
private const val POND_PETALS = 8
private const val HALF = 0.5f
private const val FULL_TURN = 360f
private const val CORE = 0.12f
private const val PETAL_LENGTH = 0.32f
private const val PETAL_OVERLAP = 0.75f
private const val EDGE = 0.006f
private const val POND_CORNER = 0.04f
private const val LEAF = 0.42f
private const val FLOWER = 0.36f
