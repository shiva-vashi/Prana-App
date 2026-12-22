package com.shivavashi.prana.feature.lotus

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import com.shivavashi.prana.model.PondSection

/** All of the pond as [camera] sees it. */
internal fun DrawScope.drawPond(
    frame: Map<PondSection, SectionFrame>,
    diyas: Int,
    pictures: PondPictures,
    camera: PondCamera,
) {
    val scale = camera.scale(size)
    val view = size
    withTransform({
        translate(view.width / 2 - camera.center.x * scale, view.height / 2 - camera.center.y * scale)
        scale(scale, scale, Offset.Zero)
    }) {
        with(pictures.water) { draw() }
        val leaf = pictures.leaf.forWidth(2 * FLOWER * scale)
        drawDiyas(diyas)
        // A section whose flowers are leaving is drawn last, over the one they drift to.
        PondSection.entries.sortedBy { frame.getValue(it).leaving }.forEach { section ->
            val flower = pictures.lotuses.getValue(section).flower.forWidth(2 * FLOWER * scale)
            drawFlowers(section, frame.getValue(section), flower, leaf)
            drawGrowing(section, frame.getValue(section), pictures, scale)
        }
    }
}

private fun DrawScope.drawFlowers(section: PondSection, frame: SectionFrame, flower: ImageBitmap, leaf: ImageBitmap) {
    val middle = section.area.center
    val shrink = 1 - frame.leaving * SHRINK
    repeat(frame.settled + frame.arriving) { index ->
        val place = section.place(index)
        val at: Offset
        val radius: Float
        if (index < frame.settled) {
            at = section.drifting(place, frame)
            radius = flowerRadius(index) * shrink
        } else {
            // One flower comes straight from the middle, where it bloomed. Many at once would cover each other.
            val start = if (frame.arriving == 1) GROWING else 0f
            at = middle + (place - middle) * frame.arrival
            radius = start + (flowerRadius(index) - start) * frame.arrival
        }
        // Seen from above, a flower can lie any way around, so no two look the same.
        val turn = index * TURN
        drawLeaf(leaf, at, radius, turn)
        drawPhoto(flower, at, radius, turn)
    }
}

/** The flower in the middle. */
private fun DrawScope.drawGrowing(section: PondSection, frame: SectionFrame, pictures: PondPictures, scale: Float) {
    val radius = GROWING * (1 - frame.leaving * SHRINK)
    val center = section.drifting(section.area.center, frame)
    val pixels = 2 * radius * scale
    drawLeaf(pictures.leaf.forWidth(pixels), center, radius, turn = 0f)
    drawLotus(pictures.lotuses.getValue(section), center, radius, frame.growing, pixels)
}

/** Where something at [place] is while the flowers of a clearing section go to the next one. */
private fun PondSection.drifting(place: Offset, frame: SectionFrame): Offset {
    val goal = PondSection.entries.getOrNull(ordinal + 1)?.area?.center ?: area.center
    return place + (goal - place) * frame.leaving
}

/** A leaf with its shadow on the water. */
private fun DrawScope.drawLeaf(photo: ImageBitmap, at: Offset, radius: Float, turn: Float) {
    drawCircle(LeafShadow, radius * INSIDE_LEAF, at + Offset(radius, radius * 2) * SHADOW_ASIDE)
    drawPhoto(photo, at, radius, turn)
}

/** Between 36 and 44 units, always the same for the same flower. */
private fun flowerRadius(index: Int) = FLOWER + (index * 7 % 9 - 4)

private val LeafShadow = Color(0x40041A1C)

private const val GROWING = 122f
private const val FLOWER = 40f
private const val TURN = 97f
private const val SHRINK = 0.6f
private const val INSIDE_LEAF = 0.88f
private const val SHADOW_ASIDE = 0.05f
