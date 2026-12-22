package com.shivavashi.prana.feature.lotus

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.shivavashi.prana.model.PondSection

/** The pond by day, or by moonlight for the dark theme. */
internal class PondColors(
    val stone: Color,
    val joint: Color,
    val water: Color,
    val ripple: Color,
    val leaf: Color,
    val leafEdge: Color,
)

internal fun pondColors(isDark: Boolean) = if (isDark) Moonlight else Daylight

/** All of the pond as [camera] sees it. */
internal fun DrawScope.drawPond(
    frame: Map<PondSection, SectionFrame>,
    diyas: Int,
    pictures: Map<PondSection, LotusPictures>,
    colors: PondColors,
    camera: PondCamera,
) {
    drawRect(colors.stone)
    val scale = camera.scale(size)
    val view = size
    withTransform({
        translate(view.width / 2 - camera.center.x * scale, view.height / 2 - camera.center.y * scale)
        scale(scale, scale, Offset.Zero)
    }) {
        drawJoints(colors)
        PondSection.entries.forEach { drawWater(it, colors) }
        drawDiyas(diyas, colors)
        // A section whose flowers are leaving is drawn last, over the one they drift to.
        PondSection.entries.sortedBy { frame.getValue(it).leaving }.forEach { section ->
            val picture = pictures.getValue(section).forWidth(2 * FLOWER * scale)
            drawFlowers(section, frame.getValue(section), picture, colors)
        }
    }
}

private fun DrawScope.drawJoints(colors: PondColors) {
    // Far enough for a view of any shape.
    val end = SLAB * SLABS
    for (slab in -SLABS..SLABS) {
        drawLine(colors.joint, Offset(-end, slab * SLAB), Offset(end, slab * SLAB), JOINT)
        drawLine(colors.joint, Offset(slab * SLAB, -end), Offset(slab * SLAB, end), JOINT)
    }
}

private fun DrawScope.drawWater(section: PondSection, colors: PondColors) {
    val area = section.area
    drawRoundRect(colors.water, area.topLeft, area.size, CornerRadius(WATER_CORNER))
    drawRoundRect(section.look.tip.copy(alpha = TINT), area.topLeft, area.size, CornerRadius(WATER_CORNER))
    repeat(RIPPLES) { drawRipple(area, RIPPLE_STEP * (it + 1), colors) }
    // Leaves without a flower in the corners, so that even a new pond isn't bare.
    listOf(area.topLeft to 1f, area.topRight to -1f, area.bottomLeft to 1f, area.bottomRight to -1f)
        .forEachIndexed { corner, (point, side) ->
            val down = if (corner < 2) 1f else -1f
            drawLeaf(point + Offset(side * 70f, down * 75f), 44f, corner * 80f, colors)
            drawLeaf(point + Offset(side * 150f, down * 58f), 30f, corner * 80f + 130f, colors)
            drawLeaf(point + Offset(side * 58f, down * 160f), 26f, corner * 80f + 220f, colors)
        }
}

private fun DrawScope.drawRipple(area: Rect, share: Float, colors: PondColors) {
    val ring = Size(area.width * share, area.height * share)
    drawOval(colors.ripple, area.center - ring.center, ring, style = Stroke(RIPPLE))
}

private fun DrawScope.drawFlowers(
    section: PondSection,
    frame: SectionFrame,
    picture: ImageBitmap,
    colors: PondColors,
) {
    val middle = section.area.center
    // Where the flowers of a clearing section go.
    val goal = PondSection.entries.getOrNull(section.ordinal + 1)?.area?.center ?: middle
    val shrink = 1 - frame.leaving * SHRINK
    fun drifting(place: Offset) = place + (goal - place) * frame.leaving

    val grown = drifting(middle)
    if (frame.leaving == 0f) drawLeaf(middle, GROWING_LEAF, turn = 40f, colors)
    repeat(frame.settled) { drawFlower(picture, drifting(section.place(it)), flowerRadius(it) * shrink, it, colors) }
    repeat(frame.arriving) {
        val index = frame.settled + it
        val place = middle + (section.place(index) - middle) * frame.arrival
        // One flower comes straight from the middle, where it bloomed. Many at once would cover each other.
        val start = if (frame.arriving == 1) GROWING else 0f
        drawFlower(picture, place, start + (flowerRadius(index) - start) * frame.arrival, index, colors)
    }
    val lowered = Offset(0f, GROWING * LOWERED)
    drawLotus(section.look, grown + lowered, GROWING * shrink, frame.growing)
}

private fun DrawScope.drawFlower(picture: ImageBitmap, at: Offset, radius: Float, index: Int, colors: PondColors) {
    if (radius <= 0f) return
    drawLeaf(at, radius * FLOWER_LEAF, index * 97f, colors)
    val scale = 2 * radius / picture.width
    withTransform({
        translate(at.x - radius, at.y - radius + radius * LOWERED)
        // Every other flower is mirrored, so that they don't all look the same.
        scale(if (index % 2 == 0) scale else -scale, scale, Offset.Zero)
        if (index % 2 == 1) translate(-picture.width.toFloat(), 0f)
    }) { drawImage(picture) }
}

/** A round leaf with a notch, [turn] degrees around. */
private fun DrawScope.drawLeaf(center: Offset, radius: Float, turn: Float, colors: PondColors) {
    val corner = center - Offset(radius, radius * LEAF_SLANT)
    val size = Size(radius * 2, radius * 2 * LEAF_SLANT)
    drawArc(colors.leaf, turn, LEAF_SWEEP, useCenter = true, corner, size)
    drawArc(colors.leafEdge, turn, LEAF_SWEEP, useCenter = true, corner, size, style = Stroke(radius * LEAF_LINE))
}

/** Between 26 and 34 units, always the same for the same flower. */
private fun flowerRadius(index: Int) = FLOWER + (index * 7 % 9 - 4)

private val Daylight = PondColors(
    stone = Color(0xFFD9CDB8),
    joint = Color(0xFFC2B49B),
    water = Color(0xFF3E8E97),
    ripple = Color(0x24FFFFFF),
    leaf = Color(0xFF4F9A5C),
    leafEdge = Color(0xFF35733F),
)
private val Moonlight = PondColors(
    stone = Color(0xFF3A3833),
    joint = Color(0xFF2B2925),
    water = Color(0xFF12323F),
    ripple = Color(0x1FCFE3FF),
    leaf = Color(0xFF27553A),
    leafEdge = Color(0xFF173A26),
)

private const val SLAB = 180f
private const val SLABS = 40
internal const val JOINT = 6f
private const val WATER_CORNER = 70f
private const val TINT = 0.12f
private const val RIPPLES = 3
private const val RIPPLE_STEP = 0.3f
private const val RIPPLE = 4f
private const val GROWING = 135f
private const val GROWING_LEAF = 118f
private const val FLOWER = 30f
private const val FLOWER_LEAF = 1.05f

/** A flower's middle lies a little below that of its leaf, because the petals rise. */
private const val LOWERED = 0.12f
private const val SHRINK = 0.6f
private const val LEAF_SLANT = 0.86f
private const val LEAF_SWEEP = 325f
private const val LEAF_LINE = 0.05f
