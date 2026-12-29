package com.shivavashi.prana.feature.lotus

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.VertexMode
import androidx.compose.ui.graphics.Vertices
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max

/**
 * The [stones] on the bottom of the pond, through clear water, and the [lights] that move over them, which follow each
 * other in a circle. All are pictures of the same place, a little larger than the pond, to fill a phone's view of it.
 * The ripples push the light along. Further out the pictures go on as in a mirror, because a view can be of any shape.
 */
internal class PondBottom(stones: ImageBitmap, lights: List<ImageBitmap>) {
    private val stones = Layer(stones)
    private val lights = lights.map(::Layer)

    /** [view] is the part of the pond that can be seen. */
    fun DrawScope.draw(clock: PondClock, ripples: List<Ripple>, view: Rect) {
        stones.run { draw() }
        if (!clock.isStill) {
            val now = lightAt(clock.seconds, lights.size)
            val net = if (ripples.isEmpty()) null else lights[now.picture].net(ripples, view)
            lights[now.picture].run { drawLight(1 - now.fade, net) }
            lights[now.next].run { drawLight(now.fade, net) }
        }
        drawEverywhere { topLeft, size -> drawRect(Depth, topLeft, size) }
    }

    private class Layer(picture: ImageBitmap) {
        private val shader = ImageShader(picture, TileMode.Mirror, TileMode.Mirror)
        private val brush = ShaderBrush(shader)
        private val paint = Paint().also {
            it.shader = shader
            it.blendMode = BlendMode.Overlay
        }
        private val scale = POND_SIZE.width * LARGER / picture.width
        private val corner = POND_SIZE.center - Offset(picture.width / 2f, picture.height / 2f) * scale

        fun DrawScope.draw(alpha: Float = 1f, blendMode: BlendMode = BlendMode.SrcOver) = withTransform({
            translate(corner.x, corner.y)
            scale(scale, scale, Offset.Zero)
        }) {
            drawEverywhere { topLeft, size -> drawRect(brush, topLeft, size, alpha, blendMode = blendMode) }
        }

        /** Mid gray changes nothing, lighter is sunlight and darker is shadow. A [net] stretches it. */
        fun DrawScope.drawLight(alpha: Float, net: Vertices?) {
            if (net == null) return draw(alpha, BlendMode.Overlay)
            paint.alpha = alpha
            drawIntoCanvas { it.drawVertices(net, BlendMode.Modulate, paint) }
        }

        /** Covers [view] with squares whose corners show the light from where [ripples] pushed it away. */
        fun net(ripples: List<Ripple>, view: Rect): Vertices {
            val mesh = max(MESH, max(view.width, view.height) / MOST_MESHES)
            val left = floor(view.left / mesh)
            val top = floor(view.top / mesh)
            val columns = ceil(view.right / mesh - left).toInt() + 1
            val rows = ceil(view.bottom / mesh - top).toInt() + 1
            val knots = List(columns * rows) { Offset(left + it % columns, top + it / columns) * mesh }
            val squares = (0 until rows - 1).flatMap { row -> (0 until columns - 1).map { row * columns + it } }
            return Vertices(
                VertexMode.Triangles,
                positions = knots,
                textureCoordinates = knots.map { (it - ripples.pushLight(it) - corner) / scale },
                colors = List(knots.size) { Color.White },
                indices = squares.flatMap { listOf(it, it + 1, it + columns, it + 1, it + columns + 1, it + columns) },
            )
        }
    }
}

/** The [picture] of the light to show, and how far the [next] one has replaced it, 0..1. */
internal data class LightMoment(val picture: Int, val next: Int, val fade: Float)

internal fun lightAt(seconds: Float, pictures: Int): LightMoment {
    val at = seconds * LIGHTS_PER_SECOND
    val picture = at.toInt()
    return LightMoment(picture % pictures, (picture + 1) % pictures, at - picture)
}

inline fun drawEverywhere(draw: (Offset, Size) -> Unit) =
    draw(Offset(-ENDLESS, -ENDLESS), Size(2 * ENDLESS, 2 * ENDLESS))

/** The turquoise water between the stones and the fish, so that these and the flowers stand out. */
private val Depth = Color(0x4D00A5A5)

private const val LARGER = 1.1f
private const val LIGHTS_PER_SECOND = 8f

/** The squares of the net, in pond units, and how many there are at most to each side. */
private const val MESH = 75f
private const val MOST_MESHES = 48

/** Far past the pond's edges. */
@PublishedApi
internal const val ENDLESS = 20_000f
