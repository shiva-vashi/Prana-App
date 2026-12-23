package com.shivavashi.prana.feature.lotus

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.shivavashi.prana.feature.lotus.generated.resources.Res
import com.shivavashi.prana.feature.lotus.generated.resources.litter_leaf_brown
import com.shivavashi.prana.feature.lotus.generated.resources.litter_leaf_gold
import com.shivavashi.prana.feature.lotus.generated.resources.litter_leaf_green
import com.shivavashi.prana.feature.lotus.generated.resources.litter_lotus_leaf
import com.shivavashi.prana.feature.lotus.generated.resources.litter_twig_forked
import com.shivavashi.prana.feature.lotus.generated.resources.litter_twig_long
import com.shivavashi.prana.model.PondSection
import org.jetbrains.compose.resources.DrawableResource
import kotlin.math.min
import kotlin.random.Random

/** What floats between the flowers. `tools/pond_litter.py` made the pictures. */
internal enum class LitterKind(val picture: DrawableResource) {
    LOTUS_LEAF(Res.drawable.litter_lotus_leaf),
    GOLD_LEAF(Res.drawable.litter_leaf_gold),
    BROWN_LEAF(Res.drawable.litter_leaf_brown),
    GREEN_LEAF(Res.drawable.litter_leaf_green),
    LONG_TWIG(Res.drawable.litter_twig_long),
    FORKED_TWIG(Res.drawable.litter_twig_forked),
}

/** One of them, afloat at [place] and turned by [turn] degrees. */
internal class Litter(val kind: LitterKind, val place: Offset, val radius: Float, val turn: Float)

/** All of them, always the same, in the gaps between the places for flowers. */
internal val litter: List<Litter> by lazy {
    val random = Random(SEED)
    val taken = PondSection.entries.flatMap { section -> List(MAX_DRAWN) { section.place(it) } }.toMutableList()
    val flowers = taken.toList()
    val leafPlaces = mutableListOf<Offset>()
    val lotusLeaves = List(LOTUS_LEAVES) {
        val place = random.gap(leafPlaces) { min(it.nearest(flowers), it.nearest(leafPlaces) * LEAVES_APART) }
        Litter(LitterKind.LOTUS_LEAF, place, random.between(70f, 115f), random.turn())
    }
    taken += leafPlaces
    val leaves = List(LEAVES) {
        Litter(FallenLeaves[it % FallenLeaves.size], random.gap(taken), random.between(44f, 62f), random.turn())
    }
    val twigs = List(TWIGS) {
        Litter(Twigs[it % Twigs.size], random.gap(taken), random.between(80f, 120f), random.turn())
    }
    lotusLeaves + twigs + leaves
}

/** The one of some random places with the most [room] around it, which is then [taken]. */
internal fun Random.gap(taken: MutableList<Offset>, room: (Offset) -> Float = { it.nearest(taken) }): Offset {
    val places = List(TRIES) { freePlace(this) }
    return places.maxBy(room).also { taken += it }
}

/** How far the nearest of [others] is. */
internal fun Offset.nearest(others: List<Offset>): Float =
    others.minOfOrNull { (it - this).getDistance() } ?: Float.MAX_VALUE

private fun Random.between(from: Float, to: Float) = from + nextFloat() * (to - from)

private fun Random.turn() = between(0f, FULL_TURN)

/** [litter] on the water, where it sways and the ripples rock it. */
internal fun DrawScope.drawLitter(pictures: PondPictures, scale: Float, seconds: Float, ripples: List<Ripple>) {
    litter.forEachIndexed { index, one ->
        val push = ripples.push(one.place)
        val at = one.place + push + Offset(sway(seconds, index, SLOWER), sway(seconds, index)) * BOB
        val picture = pictures.litter.getValue(one.kind).forWidth(2 * one.radius * scale)
        val turn = one.turn + sway(seconds, index, SLOWER) * TURN_SWAY + push.x
        drawPhoto(picture, at, one.radius, turn)
    }
}

private val FallenLeaves = listOf(LitterKind.GOLD_LEAF, LitterKind.BROWN_LEAF, LitterKind.GREEN_LEAF)
private val Twigs = listOf(LitterKind.LONG_TWIG, LitterKind.FORKED_TWIG)

private const val SEED = 21
private const val LOTUS_LEAVES = 18

/** Low, so that lotus leaves keep farther from each other than from flowers. */
private const val LEAVES_APART = 0.35f
private const val LEAVES = 27
private const val TWIGS = 12
private const val TRIES = 60

private const val BOB = 3f
private const val TURN_SWAY = 5f
private const val SLOWER = 0.6f
