package com.shivavashi.prana.feature.lotus

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import com.shivavashi.prana.model.PondSection

/** The [photo] of water that lies under all of the pond. */
internal class Water(photo: ImageBitmap) {
    // Mirrored past its edges, so that a view of any shape is full of water without a seam.
    private val brush = ShaderBrush(ImageShader(photo, TileMode.Mirror, TileMode.Mirror))
    private val scale = POND_SIZE.width / photo.width

    /** The photo is higher than the pond, and its middle lies on the pond's. */
    private val top = (POND_SIZE.height - photo.height * scale) / 2

    fun DrawScope.draw() {
        val far = Offset(ENDLESS, ENDLESS)
        withTransform({
            translate(top = top)
            scale(scale, scale, Offset.Zero)
        }) { drawRect(brush, -far, Size(2 * ENDLESS, 2 * ENDLESS)) }
        // Each section only has a breath of its flowers' colour.
        PondSection.entries.forEach { section ->
            val area = section.area
            val tint = section.tint
            val glow = listOf(tint.copy(alpha = TINT), tint.copy(alpha = 0f))
            drawCircle(
                Brush.radialGradient(glow, area.center, area.height / 2),
                area.height / 2,
                area.center,
            )
        }
    }
}

private const val ENDLESS = 20_000f
private const val TINT = 0.16f
