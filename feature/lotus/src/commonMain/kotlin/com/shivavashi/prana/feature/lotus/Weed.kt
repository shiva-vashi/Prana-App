package com.shivavashi.prana.feature.lotus

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.shivavashi.prana.feature.lotus.generated.resources.Res
import com.shivavashi.prana.feature.lotus.generated.resources.bush_long_blue
import com.shivavashi.prana.feature.lotus.generated.resources.bush_long_green
import com.shivavashi.prana.feature.lotus.generated.resources.bush_loose_green
import com.shivavashi.prana.feature.lotus.generated.resources.bush_loose_red
import com.shivavashi.prana.feature.lotus.generated.resources.bush_round_green
import com.shivavashi.prana.feature.lotus.generated.resources.bush_round_olive
import com.shivavashi.prana.feature.lotus.generated.resources.weed_flowing
import com.shivavashi.prana.feature.lotus.generated.resources.weed_tuft
import org.jetbrains.compose.resources.DrawableResource
import kotlin.math.min
import kotlin.random.Random

/**
 * Bushes and grass under water, and how many clumps there are of each. `tools/pond_litter.py` made the pictures. A
 * clump is two layers of its picture, the upper one turned [apart] degrees further. The clump itself can lie any way
 * around, unless it [isUpright].
 */
internal enum class WeedKind(
    val picture: DrawableResource,
    val count: Int,
    val apart: Float,
    val isBush: Boolean,
    val isUpright: Boolean = false,
) {
    ROUND_GREEN(Res.drawable.bush_round_green, count = 4, apart = 75f, isBush = true),
    ROUND_OLIVE(Res.drawable.bush_round_olive, count = 4, apart = 40f, isBush = true),
    LONG_GREEN(Res.drawable.bush_long_green, count = 4, apart = 8f, isBush = true),
    LONG_BLUE(Res.drawable.bush_long_blue, count = 3, apart = 8f, isBush = true),
    LOOSE_GREEN(Res.drawable.bush_loose_green, count = 4, apart = 60f, isBush = true),
    LOOSE_RED(Res.drawable.bush_loose_red, count = 3, apart = 60f, isBush = true),
    TUFT(Res.drawable.weed_tuft, count = 5, apart = 140f, isBush = false),
    FLOWING(Res.drawable.weed_flowing, count = 5, apart = 6f, isBush = false, isUpright = true),
}

/** A clump of water weed that grows at [place]. Koi swim under it to hide. */
internal class Weed(val kind: WeedKind, val place: Offset, val radius: Float, val turn: Float) {

    fun hides(point: Offset) = (point - place).getDistance() < radius
}

/** All of it, always the same, spread over the pond but not under the growing flowers' leaves. */
internal val weeds: List<Weed> by lazy {
    val random = Random(SEED)
    val taken = mutableListOf<Offset>()
    val kinds = WeedKind.entries.flatMap { kind -> List(kind.count) { kind } }.shuffled(random)
    // The bushes stand out most, so they get the pond to themselves first, and the grass grows in between.
    kinds.sortedByDescending { it.isBush }.map { kind ->
        val radius = SMALL + random.nextFloat() * (LARGE - SMALL)
        val place = random.gap(taken) { room(it, taken) }
        val turn = random.nextFloat() * FULL_TURN
        Weed(kind, place, radius, if (kind.isUpright) 0f else turn)
    }
}

/** How far [place] is from other clumps and from the pond's edge, where they would hardly be seen. */
private fun room(place: Offset, taken: List<Offset>): Float {
    val edge = min(min(place.x, POND_SIZE.width - place.x), min(place.y, POND_SIZE.height - place.y))
    return min(edge * 2, place.nearest(taken))
}

/** [weeds] over the koi. Each clump is two layers that sway by themselves, so that its leaves move past each other. */
internal fun DrawScope.drawWeeds(pictures: PondPictures, scale: Float, seconds: Float, ripples: List<Ripple>) {
    weeds.forEachIndexed { index, weed ->
        val picture = pictures.weeds.getValue(weed.kind).forWidth(2 * weed.radius * scale)
        val push = ripples.push(weed.place)
        val below = weed.turn + sway(seconds, index, SLOW) * SWAY
        val above = weed.turn + weed.kind.apart + sway(seconds, index + weeds.size, SLOWER) * SWAY
        drawPhoto(picture, weed.place, weed.radius, below)
        drawPhoto(picture, weed.place + push, weed.radius * INNER, above)
    }
}

private const val SEED = 5

/** In pond units. */
private const val SMALL = 150f
private const val LARGE = 280f

/** The upper layer's size, compared to the lower one. */
private const val INNER = 0.76f

/** In degrees. */
private const val SWAY = 5f
private const val FULL_TURN = 360f
private const val SLOW = 0.8f
private const val SLOWER = 0.55f
