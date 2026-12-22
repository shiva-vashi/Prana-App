package com.shivavashi.prana.feature.lotus

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.center
import com.shivavashi.prana.model.PondSection
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/** Where the colour's growing flower floats. The four are all in the first view, but not in a square. */
internal val PondSection.middle: Offset
    get() = POND_SIZE.center + when (this) {
        PondSection.RED -> Offset(-560f, -640f)
        PondSection.YELLOW -> Offset(530f, -840f)
        PondSection.BLUE -> Offset(-470f, 850f)
        PondSection.VIOLET -> Offset(560f, 600f)
    }

/** Where flower number [index] of this colour floats: always the same place, somewhere among all the others. */
internal fun PondSection.place(index: Int): Offset = places[ordinal][index]

private val places by lazy { dealt(scattered()) }

/** A place for every flower there can be. They start anywhere, and then push each other away until all have room. */
private fun scattered(): List<Offset> {
    val random = Random(SEED)
    val places = MutableList(PondSection.entries.size * MAX_DRAWN) {
        freePlace(random)
    }
    repeat(ROUNDS) {
        for (i in places.indices) {
            for (j in 0 until i) {
                val gap = places[i] - places[j]
                val distance = gap.getDistance()
                if (distance < APART && distance > 0f) {
                    val push = gap / distance * ((APART - distance) / 2)
                    places[i] += push
                    places[j] -= push
                }
            }
        }
        places.indices.forEach { places[it] = free(places[it]) }
    }
    return places
}

/** Anywhere in the pond, but not on a growing flower's leaf or among the lamps. */
internal fun freePlace(random: Random): Offset =
    free(Offset(random.nextFloat() * POND_SIZE.width, random.nextFloat() * POND_SIZE.height))

/** The nearest place to [place] that is inside the pond and not on a growing flower's leaf or among the lamps. */
private fun free(place: Offset): Offset {
    val inside = Offset(
        place.x.coerceIn(EDGE, POND_SIZE.width - EDGE),
        place.y.coerceIn(EDGE, POND_SIZE.height - EDGE),
    )
    return PondSection.entries.fold(outside(inside, POND_SIZE.center, LAMPS)) { free, section ->
        outside(free, section.middle, LEAF)
    }
}

private fun outside(place: Offset, center: Offset, radius: Float): Offset {
    val away = place - center
    val distance = away.getDistance()
    return if (distance >= radius || distance == 0f) place else center + away / distance * radius
}

/**
 * Gives every colour its share of [all] places in turn, each time the one with the most room around it, but the first
 * ones near the middle. So the pond looks scattered in all colours and in only one, and spreads as it grows.
 */
private fun dealt(all: List<Offset>): List<List<Offset>> {
    val left = all.sortedBy(::fromCenter).toMutableList()
    val dealt = PondSection.entries.map { mutableListOf<Offset>() }
    repeat(MAX_DRAWN) {
        PondSection.entries.forEach { section ->
            val near = left.take(CHOICE)
            val own = dealt[section.ordinal]
            val others = dealt.flatten()
            // Its own colour counts double, because only every fourth flower has it.
            val best = near.maxBy { min(room(it, own) / 2, room(it, others)) }
            own += best
            left -= best
        }
    }
    return dealt
}

/** 0 in the center, 0.5 at the edge. */
private fun fromCenter(place: Offset): Float = (place - POND_SIZE.center).run {
    max(abs(x) / POND_SIZE.width, abs(y) / POND_SIZE.height)
}

private fun room(place: Offset, among: List<Offset>): Float =
    among.minOfOrNull { (it - place).getDistance() } ?: POND_SIZE.maxDimension

private const val SEED = 108
private const val ROUNDS = 60

/** More than there is room for, so that the flowers use all of the water. */
private const val APART = 190f

/** Distances that flowers keep, in pond units: from the pond's edge, the lamps and the growing flowers' middle. */
private const val EDGE = 90f
private const val LAMPS = 225f
private const val LEAF = 270f

/** So many places at a time are near enough to the middle to be next. */
private const val CHOICE = 80
