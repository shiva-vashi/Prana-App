package com.shivavashi.prana.feature.lotus

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.shivavashi.prana.model.PondSection
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFalse

/** What moves in the pond changes its picture: the light, the ripples and flowers on their way. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class PondDrawingTest {

    private val view = Size(170f, 217f)
    private val calm = PondClock(isStill = true)
    private val moving = PondClock(isStill = false)

    private fun draw(size: Size = view, block: DrawScope.() -> Unit): IntArray {
        val image = ImageBitmap(size.width.toInt(), size.height.toInt())
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), size, block)
        return image.toPixelMap().buffer
    }

    /** Stripes, so that a picture that moves looks different. */
    private fun striped(light: Color, dark: Color): ImageBitmap = ImageBitmap(64, 64).also { image ->
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), Size(64f, 64f)) {
            drawRect(dark)
            repeat(8) { drawRect(light, Offset(it * 8f, 0f), Size(4f, 64f)) }
        }
    }

    private val bottom = PondBottom(
        stones = striped(Color.Gray, Color.DarkGray),
        lights = listOf(striped(Color.White, Color.Black), striped(Color.Black, Color.White)),
    )

    private fun drawBottom(clock: PondClock, ripples: List<Ripple> = emptyList()) = draw(POND_SIZE / 20f) {
        drawContext.transform.scale(0.05f, 0.05f, Offset.Zero)
        bottom.run { draw(clock, ripples, Rect(Offset.Zero, POND_SIZE)) }
    }

    @Test
    fun theLight_isDrawnOnlyWhenThePondMoves() {
        assertFalse(drawBottom(calm).contentEquals(drawBottom(moving)))
        assertContentEquals(drawBottom(calm), drawBottom(calm, listOf(Ripple(POND_SIZE.center, age = 0.5f))))
    }

    @Test
    fun ripples_bendTheLight() {
        val ripples = listOf(Ripple(POND_SIZE.center, age = 0.5f))
        assertFalse(drawBottom(moving).contentEquals(drawBottom(moving, ripples)))
    }

    @Test
    fun aRipple_isBrightOnOneSideAndDarkOnTheOther() {
        val size = Size(400f, 400f)
        val pixels = draw(size) {
            drawRect(Color.Gray)
            drawRipple(Ripple(size.center, age = 0.1f))
        }.map { Color(it).red }
        val gray = Color.Gray.red
        assertFalse(pixels.none { it > gray + 0.05f }, "nothing is brighter")
        assertFalse(pixels.none { it < gray - 0.05f }, "nothing is darker")
    }

    private val photo = Photo(striped(Color.White, Color.Magenta))
    private val pictures = PondPictures(
        bottom = bottom,
        leaf = photo,
        lotuses = PondSection.entries.associateWith { LotusPhotos(flower = photo, bud = photo) },
        litter = LitterKind.entries.associateWith { photo },
        weeds = WeedKind.entries.associateWith { photo },
    )

    /** The pond with [red] as its red flowers, and none of the others. */
    private fun drawFlowers(red: SectionFrame): IntArray {
        val none = SectionFrame(settled = 0, growing = 0f)
        val frame = PondSection.entries.associateWith { if (it == PondSection.RED) red else none }
        return draw { drawPond(frame, 0, pictures, PondCamera(), calm) { 1f } }
    }

    @Test
    fun anArrivingFlower_movesFromTheMiddleToItsPlace() {
        val start = drawFlowers(SectionFrame(settled = 2, growing = 0f, arriving = 1, arrival = 0.1f))
        val end = drawFlowers(SectionFrame(settled = 2, growing = 0f, arriving = 1, arrival = 0.9f))
        assertFalse(start.contentEquals(end))
    }

    @Test
    fun severalArrivingFlowers_growOnTheirWay() {
        val start = drawFlowers(SectionFrame(settled = 0, growing = 0f, arriving = 5, arrival = 0.1f))
        val end = drawFlowers(SectionFrame(settled = 0, growing = 0f, arriving = 5, arrival = 0.9f))
        assertFalse(start.contentEquals(end))
    }

    @Test
    fun leavingFlowers_gatherElsewhere() {
        val before = drawFlowers(SectionFrame(settled = 5, growing = 1f))
        val leaving = drawFlowers(SectionFrame(settled = 5, growing = 1f, leaving = 0.5f))
        assertFalse(before.contentEquals(leaving))
    }
}
