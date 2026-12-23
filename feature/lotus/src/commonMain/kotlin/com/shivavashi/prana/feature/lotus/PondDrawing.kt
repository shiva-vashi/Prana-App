package com.shivavashi.prana.feature.lotus

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import com.shivavashi.prana.model.PondSection

/** All of the pond as [camera] sees it. [shown] is how much of each colour is: 0 for one that is filtered out. */
internal fun DrawScope.drawPond(
    frame: Map<PondSection, SectionFrame>,
    diyas: Int,
    pictures: PondPictures,
    camera: PondCamera,
    clock: PondClock,
    shown: (PondSection) -> Float,
) {
    val scale = camera.scale(size)
    val view = size
    val ripples = clock.ripples()
    val room = room(frame.values.sumOf { it.flowers.toDouble() }.toFloat(), CROWDED_POND)
    withTransform({
        translate(view.width / 2 - camera.center.x * scale, view.height / 2 - camera.center.y * scale)
        scale(scale, scale, Offset.Zero)
    }) {
        pictures.bottom.run { draw(clock, ripples, camera.seen(view)) }
        clock.koi.forEach { drawKoi(it) }
        drawWeeds(pictures, scale, clock.seconds, ripples)
        ripples.forEach { drawRipple(it) }
        drawLitter(pictures, scale, clock.seconds, ripples)
        drawDiyas(diyas, clock.seconds, ripples)
        // Flowers that are leaving are drawn last, over the one they gather at.
        PondSection.entries.sortedBy { frame.getValue(it).leaving }.forEach { section ->
            SectionDrawing(
                section,
                frame.getValue(section),
                pictures,
                scale,
                clock.seconds,
                ripples,
                room,
                shown(section),
            )
                .run { draw() }
        }
    }
}

/** One colour as [frame] has it. [scale] is in pixels per pond unit, and [room] is how empty the pond is. */
private class SectionDrawing(
    private val section: PondSection,
    private val frame: SectionFrame,
    private val pictures: PondPictures,
    private val scale: Float,
    private val seconds: Float,
    private val ripples: List<Ripple>,
    private val room: Float,
    private val shown: Float,
) {

    /** The growing flower's leaf: larger while its colour has few flowers. */
    private val growingRadius = (GROWING + room(frame.flowers, CROWDED) * GROWING_WIDER) * shown

    /** Its place, rocked by the ripples. A large leaf moves less than a small one. */
    private val growingPlace = section.middle + ripples.push(section.middle) * HEAVIER

    /** The one that just filled the hundred leaves with the others, and a new bud starts. */
    private val growing = if (frame.leaving > 0f) 0f else frame.growing

    fun DrawScope.draw() {
        if (shown == 0f) return
        drawRing()
        drawGrowing()
        drawFlowers()
    }

    /** How far the growing flower is, around its leaf. */
    private fun DrawScope.drawRing() {
        val radius = growingRadius
        drawCircle(Color.White.copy(alpha = RING_TRACK), radius, growingPlace, style = Stroke(RING_WIDTH))
        drawArc(
            color = section.ring,
            startAngle = TOP,
            sweepAngle = FULL_TURN * growing,
            useCenter = false,
            topLeft = growingPlace - Offset(radius, radius),
            size = Size(2 * radius, 2 * radius),
            style = Stroke(RING_WIDTH, cap = StrokeCap.Round),
        )
    }

    private fun DrawScope.drawFlowers() {
        val largest = 2 * FLOWER * (1 + FLOWER_WIDER * room) * scale
        val flower = pictures.lotuses.getValue(section).flower.forWidth(largest)
        val leaf = pictures.leaf.forWidth(largest)
        repeat(frame.settled + frame.arriving) { index ->
            val rest = section.place(index)
            val push = ripples.push(rest)
            val place = rest + push + Offset(sway(seconds, index, SLOWER), sway(seconds, index)) * BOB
            val full = flowerRadius(index, room) * shown
            val at: Offset
            val radius: Float
            if (index < frame.settled) {
                at = gathering(place)
                radius = full * (1 - frame.leaving * SHRINK)
            } else {
                // One flower comes straight from the middle, where it bloomed. Many at once would cover each other.
                val start = if (frame.arriving == 1) growingRadius else 0f
                at = section.middle + (place - section.middle) * frame.arrival
                radius = start + (full - start) * frame.arrival
            }
            // Seen from above, a flower can lie any way around, so no two look the same.
            val turn = index * TURN + sway(seconds, index, SLOWER) * TURN_SWAY + push.x
            drawLeaf(leaf, at, radius, turn)
            drawPhoto(flower, at, radius, turn)
        }
        if (frame.leaving > 0f) {
            val radius = growingRadius * LEAF_IN_RING * (1 - frame.leaving * SHRINK)
            drawPhoto(flower, gathering(section.middle), radius)
        }
    }

    /** The growing flower. */
    private fun DrawScope.drawGrowing() {
        val radius = growingRadius * LEAF_IN_RING
        val pixels = 2 * radius * scale
        val turn = sway(seconds, section.ordinal, SLOWER) * GROWING_SWAY
        drawLeaf(pictures.leaf.forWidth(pixels), growingPlace, radius, turn)
        drawLotus(pictures.lotuses.getValue(section), growingPlace, radius, growing, pixels)
    }

    /** Where a flower from [place] is while a hundred of them gather at the next colour's growing one. */
    private fun gathering(place: Offset): Offset {
        val goal = PondSection.entries.getOrNull(section.ordinal + 1)?.middle ?: section.middle
        return place + (goal - place) * frame.leaving
    }
}

/** A leaf with its shadow on the water. */
private fun DrawScope.drawLeaf(photo: ImageBitmap, at: Offset, radius: Float, turn: Float) {
    drawCircle(LeafShadow, radius * INSIDE_LEAF, at + Offset(radius, radius * 2) * SHADOW_ASIDE)
    drawPhoto(photo, at, radius, turn)
}

/** Always the same for the same flower, but larger while there is [room] in the pond. */
internal fun flowerRadius(index: Int, room: Float) = (FLOWER + (index * 7 % 9 - 4)) * (1 + FLOWER_WIDER * room)

/** The section's colour, light enough for a thin line on dark water. */
private val PondSection.ring: Color get() = lerp(tint, Color.White, RING_LIGHTER)

private val LeafShadow = Color(0x40041A1C)

private const val GROWING = 122f
private const val GROWING_WIDER = 65f
private const val LEAF_IN_RING = 0.96f
private const val FLOWER = 50f
private const val FLOWER_WIDER = 0.4f

/** So many flowers of one colour, or of all, leave no room for larger ones. */
private const val CROWDED = 30f
internal const val CROWDED_POND = 90f

private const val TURN = 97f
private const val SHRINK = 0.8f
private const val INSIDE_LEAF = 0.88f
private const val SHADOW_ASIDE = 0.05f

/** Pond units and degrees that things move to each side while they float. */
private const val BOB = 3f
private const val TURN_SWAY = 4f
private const val HEAVIER = 0.6f
private const val GROWING_SWAY = 1.5f
private const val SLOWER = 0.6f

private const val RING_WIDTH = 9f
private const val RING_TRACK = 0.35f
private const val RING_LIGHTER = 0.35f
private const val TOP = -90f
internal const val FULL_TURN = 360f
