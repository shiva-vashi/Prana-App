package com.shivavashi.prana.feature.lotus

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform

/**
 * The stones on the bottom of the pond, through clear water. [picture] is a little larger than the pond, to fill a
 * phone's view of it. Further out it goes on as in a mirror, because a view can be of any shape.
 */
internal class PondBottom(picture: ImageBitmap) {
    private val brush = ShaderBrush(ImageShader(picture, TileMode.Mirror, TileMode.Mirror))
    private val scale = POND_SIZE.width * LARGER / picture.width
    private val corner = POND_SIZE.center - Offset(picture.width / 2f, picture.height / 2f) * scale

    fun DrawScope.draw() {
        withTransform({
            translate(corner.x, corner.y)
            scale(scale, scale, Offset.Zero)
        }) {
            drawEverywhere { topLeft, size -> drawRect(brush, topLeft, size) }
        }
        drawEverywhere { topLeft, size -> drawRect(Depth, topLeft, size) }
    }
}

private inline fun drawEverywhere(draw: (Offset, Size) -> Unit) =
    draw(Offset(-ENDLESS, -ENDLESS), Size(2 * ENDLESS, 2 * ENDLESS))

/** The water between the stones and the fish, so that these and the flowers stand out. */
private val Depth = Color(0x4D0A5A66)

private const val LARGER = 1.1f

/** Far past the pond's edges. */
private const val ENDLESS = 20_000f
