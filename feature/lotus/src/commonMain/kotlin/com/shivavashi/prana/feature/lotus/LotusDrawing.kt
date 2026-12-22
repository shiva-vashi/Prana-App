package com.shivavashi.prana.feature.lotus

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.shivavashi.prana.model.PondSection

/** The breath of colour that a section's flowers give its water. */
internal val PondSection.tint: Color
    get() = when (this) {
        PondSection.RED -> Color(0xFFDE3350)
        PondSection.YELLOW -> Color(0xFFFBC02D)
        PondSection.BLUE -> Color(0xFF4478E0)
        PondSection.VIOLET -> Color(0xFF9145D6)
    }

/** How big the bud is, 0..1, and how far it has opened, 0..1. It grows until half-way and opens from there. */
internal data class Bloom(val bud: Float, val open: Float)

internal fun bloomAt(progress: Float) = Bloom(
    bud = (progress / HALF).coerceIn(0f, 1f),
    open = ((progress - HALF) / HALF).coerceIn(0f, 1f),
)

/**
 * The lotus on [center] at [progress] from a tiny bud (0) to a full flower (1) on a leaf of [radius]. The flower
 * unfolds out of the bud: it widens and turns while the bud above it fades. [pixels] is the leaf's width on screen.
 */
internal fun DrawScope.drawLotus(photos: LotusPhotos, center: Offset, radius: Float, progress: Float, pixels: Float) {
    val bloom = bloomAt(progress)
    val open = smooth(bloom.open)
    if (bloom.open > 0) {
        val share = BUD + (1 - BUD) * open
        drawPhoto(
            photos.flower.forWidth(pixels * share),
            center,
            radius * share,
            turn = UNFOLD * (1 - open),
            alpha = smooth((bloom.open / FLOWER_SHOWS).coerceAtMost(1f)),
        )
    }
    val left = 1 - smooth((bloom.open / BUD_GONE).coerceAtMost(1f))
    if (left > 0) {
        val share = BUD * (SMALLEST + (1 - SMALLEST) * bloom.bud) * (1 + open)
        drawPhoto(photos.bud.forWidth(pixels * share), center, radius * share, alpha = left)
    }
}

private fun smooth(share: Float) = share * share * (3 - 2 * share)

private const val HALF = 0.5f

/** The full bud, as a share of the leaf, and the first one as a share of that. */
private const val BUD = 0.42f
private const val SMALLEST = 0.35f

/** Degrees that a flower turns while it opens. */
private const val UNFOLD = -40f

/** When the flower is all there and the bud is gone, as shares of the opening. */
private const val FLOWER_SHOWS = 0.15f
private const val BUD_GONE = 0.45f
