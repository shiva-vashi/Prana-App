package com.shivavashi.prana.feature.lotus

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import com.shivavashi.prana.feature.lotus.generated.resources.Res
import com.shivavashi.prana.feature.lotus.generated.resources.allDrawableResources
import com.shivavashi.prana.feature.lotus.generated.resources.bud_blue
import com.shivavashi.prana.feature.lotus.generated.resources.bud_red
import com.shivavashi.prana.feature.lotus.generated.resources.bud_violet
import com.shivavashi.prana.feature.lotus.generated.resources.bud_yellow
import com.shivavashi.prana.feature.lotus.generated.resources.lotus_blue
import com.shivavashi.prana.feature.lotus.generated.resources.lotus_leaf
import com.shivavashi.prana.feature.lotus.generated.resources.lotus_red
import com.shivavashi.prana.feature.lotus.generated.resources.lotus_violet
import com.shivavashi.prana.feature.lotus.generated.resources.lotus_yellow
import com.shivavashi.prana.feature.lotus.generated.resources.pond_bottom
import com.shivavashi.prana.model.PondSection
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.imageResource

/** Everything in the pond that is a picture. */
internal class PondPictures(
    val bottom: PondBottom,
    val leaf: Photo,
    val lotuses: Map<PondSection, LotusPhotos>,
    val litter: Map<LitterKind, Photo>,
    val weeds: Map<WeedKind, Photo>,
)

/** One section's lotus. The flower fits its leaf: both photos show the same square. */
internal class LotusPhotos(val flower: Photo, val bud: Photo)

@Composable
internal fun rememberPondPictures(): PondPictures {
    val stones = imageResource(Res.drawable.pond_bottom)
    val lights = Lights.map { imageResource(it) }
    val leaf = rememberPhoto(Res.drawable.lotus_leaf)
    val lotuses = PondSection.entries.associateWith { rememberLotus(it) }
    val litter = LitterKind.entries.associateWith { rememberPhoto(it.picture) }
    val weeds = WeedKind.entries.associateWith { rememberPhoto(it.picture) }
    return remember(stones, lights, leaf, lotuses, litter, weeds) {
        PondPictures(PondBottom(stones, lights), leaf, lotuses, litter, weeds)
    }
}

@Composable
internal fun rememberLotus(section: PondSection): LotusPhotos {
    val flower = rememberPhoto(section.flower)
    val bud = rememberPhoto(section.bud)
    return remember(flower, bud) { LotusPhotos(flower, bud) }
}

@Composable
internal fun rememberPhoto(resource: DrawableResource): Photo {
    val image = imageResource(resource)
    return remember(image) { Photo(image) }
}

/** A square photo, also in halves of its size, because shrinking a large one looks grainy. */
internal class Photo(image: ImageBitmap) {
    private val sizes by lazy {
        generateSequence(image) { if (it.width / 2 >= SMALLEST) half(it) else null }.toList().asReversed()
    }

    /** The best one for something that is [pixels] wide. */
    fun forWidth(pixels: Float): ImageBitmap = sizes.firstOrNull { pixels <= it.width } ?: sizes.last()

    private fun half(image: ImageBitmap): ImageBitmap {
        val width = image.width / 2
        val size = Size(width.toFloat(), width.toFloat())
        return ImageBitmap(width, width).also { half ->
            CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(half), size) {
                drawImage(image, dstSize = IntSize(width, width))
            }
        }
    }
}

/** [photo] around [center], as wide as a circle of [radius] and [turn] degrees around. */
internal fun DrawScope.drawPhoto(
    photo: ImageBitmap,
    center: Offset,
    radius: Float,
    turn: Float = 0f,
    alpha: Float = 1f,
) {
    if (radius <= 0f) return
    withTransform({
        translate(center.x, center.y)
        rotate(turn, Offset.Zero)
        scale(2 * radius / photo.width, 2 * radius / photo.width, Offset.Zero)
    }) {
        drawImage(photo, Offset(-photo.width / 2f, -photo.height / 2f), alpha = alpha)
    }
}

internal val PondSection.flower: DrawableResource
    get() = when (this) {
        PondSection.RED -> Res.drawable.lotus_red
        PondSection.YELLOW -> Res.drawable.lotus_yellow
        PondSection.BLUE -> Res.drawable.lotus_blue
        PondSection.VIOLET -> Res.drawable.lotus_violet
    }

private val PondSection.bud: DrawableResource
    get() = when (this) {
        PondSection.RED -> Res.drawable.bud_red
        PondSection.YELLOW -> Res.drawable.bud_yellow
        PondSection.BLUE -> Res.drawable.bud_blue
        PondSection.VIOLET -> Res.drawable.bud_violet
    }

/** `pond_light_00` and so on, in their order. `tools/pond_litter.py` made them. */
private val Lights: List<DrawableResource> =
    Res.allDrawableResources.filterKeys { it.startsWith("pond_light_") }.entries.sortedBy { it.key }.map { it.value }

private const val SMALLEST = 32
