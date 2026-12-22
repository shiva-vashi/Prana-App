package com.shivavashi.prana.feature.lotus

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.shivavashi.prana.model.PondSection
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/** One ring of petals. Lengths and widths are shares of the flower's radius; the angles are those of an open petal. */
internal class PetalRing(
    val petals: Int,
    val length: Float,
    val width: Float,
    val baseAngle: Float,
    val tipAngle: Float,
)

/** How a section's lotus looks. The rings go from the outside in, and open in that order. */
internal class LotusLook(val rings: List<PetalRing>, val base: Color, val tip: Color, val edge: Color)

/** Petals follow the section's chakra: 4, 10, 16 and "a thousand"; the smaller rings only fill the flower. */
internal val PondSection.look: LotusLook
    get() = when (this) {
        PondSection.RED -> RedLook
        PondSection.YELLOW -> YellowLook
        PondSection.BLUE -> BlueLook
        PondSection.VIOLET -> VioletLook
    }

/** How big the bud is, 0..1, and how far it has opened, 0..1. It grows until half-way and opens from there. */
internal data class Bloom(val bud: Float, val open: Float)

internal fun bloomAt(progress: Float) = Bloom(
    bud = (progress / HALF).coerceIn(0f, 1f),
    open = ((progress - HALF) / HALF).coerceIn(0f, 1f),
)

/** The lotus on [center] at [progress] from a tiny bud (0) to a full flower (1) of [radius], seen from a slant. */
internal fun DrawScope.drawLotus(look: LotusLook, center: Offset, radius: Float, progress: Float) {
    val bloom = bloomAt(progress)
    val size = radius * (SMALLEST + (1 - SMALLEST) * bloom.bud)
    val petals = look.rings.flatMapIndexed { ring, shape ->
        // The outer rings open first.
        val late = STAGGER * ring / look.rings.size
        val open = smooth(((bloom.open - late) / (1 - STAGGER)).coerceIn(0f, 1f))
        List(shape.petals) { index ->
            val turn = 2 * PI.toFloat() * (index + ring % 2 * HALF) / shape.petals + QUARTER_TURN
            petal(shape, center, size, turn, open)
        }
    }.sortedBy { it.depth }
    val (back, front) = petals.partition { it.depth < 0 }
    back.forEach { drawPetal(it, look, size) }
    if (bloom.open > POD_SHOWS) drawPod(center, size * bloom.open)
    front.forEach { drawPetal(it, look, size) }
}

/** The full flower as pictures, because the pond draws hundreds of them. Shrinking the large one looks grainy. */
internal class LotusPictures(look: LotusLook) {
    private val small = picture(look, SMALL_PICTURE)
    private val large = picture(look, LARGE_PICTURE)

    /** The better one for a flower that is [pixels] wide. */
    fun forWidth(pixels: Float): ImageBitmap = if (pixels <= SMALL_PICTURE * ENLARGED) small else large

    private fun picture(look: LotusLook, width: Int) = ImageBitmap(width, width).also { picture ->
        val size = Size(width.toFloat(), width.toFloat())
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(picture), size) {
            drawLotus(look, center, width / 2f, 1f)
        }
    }
}

private class Petal(val path: Path, val foot: Offset, val top: Offset, val depth: Float)

/** Follows the petal from its foot to its tip, bending with it, and lays its two edges out in space. */
private fun petal(ring: PetalRing, center: Offset, size: Float, turn: Float, open: Float): Petal {
    val length = size * ring.length
    val from = CLOSED_BASE + (ring.baseAngle - CLOSED_BASE) * open
    val to = CLOSED_TIP + (ring.tipAngle - CLOSED_TIP) * open
    var out = 0f
    var up = 0f
    var widestOut = 0f
    val right = mutableListOf(center)
    val left = mutableListOf(center)
    var top = center
    for (step in 1..STEPS) {
        val angle = (from + (to - from) * (step - HALF) / STEPS) * PI.toFloat() / HALF_TURN
        out += cos(angle) * length / STEPS
        up += sin(angle) * length / STEPS
        widestOut = maxOf(widestOut, out)
        val width = ring.width * (NARROW + (1 - NARROW) * open)
        val half = length * width * sin(PI * (step / STEPS.toFloat()).pow(WIDEST)).toFloat()
        // A closed petal wraps around the bud; an open one is a shallow cup.
        val edgeOut = out - half * WRAP * (1 - open)
        val edgeUp = up + half * CUP * open
        right += seen(center, turn, edgeOut, half, edgeUp)
        left += seen(center, turn, edgeOut, -half, edgeUp)
        top = seen(center, turn, out, 0f, up)
    }
    val path = Path().apply {
        moveTo(center.x, center.y)
        right.drop(1).forEach { lineTo(it.x, it.y) }
        left.drop(1).reversed().forEach { lineTo(it.x, it.y) }
        close()
    }
    return Petal(path, center, top, depth = sin(turn) * widestOut)
}

/** Where the eye sees a point [out] from the middle in the direction [turn], [aside] of it and [up] high. */
private fun seen(center: Offset, turn: Float, out: Float, aside: Float, up: Float) = Offset(
    x = center.x + cos(turn) * out - sin(turn) * aside,
    y = center.y + (sin(turn) * out + cos(turn) * aside) * SLANT_DEPTH - up * SLANT_HEIGHT,
)

private fun DrawScope.drawPetal(petal: Petal, look: LotusLook, size: Float) {
    drawPath(petal.path, Brush.linearGradient(listOf(look.base, look.tip), petal.foot, petal.top))
    drawPath(petal.path, look.edge, style = Stroke(size * EDGE))
}

private fun DrawScope.drawPod(center: Offset, size: Float) {
    val pod = Size(size * POD * 2, size * POD * 2 * SLANT_DEPTH)
    val middle = Offset(center.x, center.y - size * POD * SLANT_HEIGHT)
    drawOval(PodEdge, Offset(middle.x - pod.width / 2, middle.y - pod.height / 2 + size * POD * HALF), pod)
    drawOval(Pod, Offset(middle.x - pod.width / 2, middle.y - pod.height / 2), pod)
}

private fun smooth(share: Float) = share * share * (3 - 2 * share)

private val RedLook = LotusLook(
    rings = listOf(
        PetalRing(8, length = 0.98f, width = 0.24f, baseAngle = 0f, tipAngle = 22f),
        PetalRing(4, length = 0.86f, width = 0.36f, baseAngle = 14f, tipAngle = 52f),
    ),
    base = Color(0xFFFFD0C7),
    tip = Color(0xFFD9303A),
    edge = Color(0xFF8E1622),
)
private val YellowLook = LotusLook(
    rings = listOf(
        PetalRing(10, length = 0.98f, width = 0.21f, baseAngle = 0f, tipAngle = 22f),
        PetalRing(5, length = 0.74f, width = 0.28f, baseAngle = 22f, tipAngle = 62f),
    ),
    base = Color(0xFFFFF8D6),
    tip = Color(0xFFFFC21F),
    edge = Color(0xFFAD7306),
)
private val BlueLook = LotusLook(
    rings = listOf(
        PetalRing(16, length = 0.98f, width = 0.14f, baseAngle = 0f, tipAngle = 20f),
        PetalRing(8, length = 0.78f, width = 0.2f, baseAngle = 18f, tipAngle = 52f),
        PetalRing(5, length = 0.58f, width = 0.24f, baseAngle = 34f, tipAngle = 74f),
    ),
    base = Color(0xFFE3F0FF),
    tip = Color(0xFF3B78E7),
    edge = Color(0xFF1B438F),
)
private val VioletLook = LotusLook(
    rings = listOf(
        PetalRing(24, length = 0.98f, width = 0.1f, baseAngle = 0f, tipAngle = 14f),
        PetalRing(20, length = 0.88f, width = 0.1f, baseAngle = 10f, tipAngle = 30f),
        PetalRing(16, length = 0.76f, width = 0.11f, baseAngle = 20f, tipAngle = 48f),
        PetalRing(12, length = 0.62f, width = 0.13f, baseAngle = 32f, tipAngle = 66f),
        PetalRing(8, length = 0.48f, width = 0.16f, baseAngle = 44f, tipAngle = 82f),
    ),
    base = Color(0xFFF3E4FF),
    tip = Color(0xFF8B3FD1),
    edge = Color(0xFF531C87),
)
private val Pod = Color(0xFFFFE08A)
private val PodEdge = Color(0xFFC79324)

private const val SMALL_PICTURE = 48
private const val LARGE_PICTURE = 320
private const val ENLARGED = 1.5f
private const val HALF = 0.5f
private const val HALF_TURN = 180f
private const val QUARTER_TURN = 1.5707964f
private const val STEPS = 14

/** The petals of the first bud, as a share of the full bud's and the open flower's. Upright ones look shorter. */
private const val SMALLEST = 0.35f

/** How narrow a closed petal is. */
private const val NARROW = 0.6f

/** How much later the innermost ring opens. */
private const val STAGGER = 0.35f
private const val CLOSED_BASE = 40f
private const val CLOSED_TIP = 137f
private const val WIDEST = 1.15f
private const val WRAP = 0.55f
private const val CUP = 0.3f
private const val SLANT_DEPTH = 0.8f
private const val SLANT_HEIGHT = 0.6f
private const val EDGE = 0.012f
private const val POD = 0.13f
private const val POD_SHOWS = 0.3f
