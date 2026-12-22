package com.shivavashi.prana.feature.lotus

import com.shivavashi.prana.model.FLOWERS_PER_SECTION
import com.shivavashi.prana.model.LotusGrowth
import com.shivavashi.prana.model.PondSection
import kotlin.math.min

/** What the pond shows of one colour at one moment. */
internal data class SectionFrame(
    /** Flowers in their places. */
    val settled: Int,
    /** The growing flower, 0..1. */
    val growing: Float,
    /** Flowers on their way from the middle to the places after [settled], and how far they are, 0..1. */
    val arriving: Int = 0,
    val arrival: Float = 0f,
    /** How far all of its flowers have come on their way to the next colour, 0..1. */
    val leaving: Float = 0f,
) {
    /** Flowers in the pond; one on its way in or out counts in part. */
    val flowers: Float get() = settled * (1 - leaving) + arriving * arrival
}

/** How empty the pond is with [flowers]: 1 without any, 0 from [crowded] on. */
internal fun room(flowers: Float, crowded: Float): Float = (1 - flowers / crowded).coerceIn(0f, 1f)

/** The most flowers a section draws. Only violet can have more. */
internal const val MAX_DRAWN = FLOWERS_PER_SECTION - 1

internal fun LotusGrowth.drawn(section: PondSection): Int = min(flowers(section), MAX_DRAWN.toLong()).toInt()

/** The section that cleared on the way between two totals; the highest one if there were several. */
internal fun clearedBetween(from: LotusGrowth, to: LotusGrowth): PondSection? =
    PondSection.entries.zipWithNext().lastOrNull { (_, next) -> to.flowersEver(next) > from.flowersEver(next) }?.first

/**
 * The pond at [time] (0..1) while it grows [from] one total [to] a higher one: buds grow and new flowers find
 * their places. If a section clears, it first fills up, then its flowers gather at the next colour's growing one,
 * which opens.
 */
internal fun pondFrame(from: LotusGrowth, to: LotusGrowth, time: Float): Map<PondSection, SectionFrame> {
    val cleared = clearedBetween(from, to)
    return PondSection.entries.associateWith { section ->
        when {
            time >= 1f -> SectionFrame(to.drawn(section), to.progress(section))
            cleared == null -> grow(from, to, section, time)
            section < cleared && time < DRIFTED -> SectionFrame(from.drawn(section), from.progress(section))
            section < cleared -> appear(to, section, part(time, DRIFTED, 1f))
            section == cleared -> clear(from, to, section, time)
            section.ordinal == cleared.ordinal + 1 -> receive(from, to, section, time)
            else -> grow(from, to, section, time)
        }
    }
}

/** Nothing clears here: the bud grows, or it blooms, moves away, and the next one starts. */
private fun grow(from: LotusGrowth, to: LotusGrowth, section: PondSection, time: Float): SectionFrame {
    val before = from.drawn(section)
    val new = to.drawn(section) - before
    return when {
        to.flowersEver(section) == from.flowersEver(section) ->
            SectionFrame(before, between(from.progress(section), to.progress(section), time))
        time < BLOOMED -> SectionFrame(before, between(from.progress(section), 1f, part(time, 0f, BLOOMED)))
        else -> part(time, BLOOMED, 1f).let { SectionFrame(before, to.progress(section) * it, new, it) }
    }
}

private fun clear(from: LotusGrowth, to: LotusGrowth, section: PondSection, time: Float): SectionFrame = when {
    time < FILLED -> part(time, 0f, FILLED).let {
        val filled = between(from.drawn(section).toFloat(), MAX_DRAWN.toFloat(), it).toInt()
        SectionFrame(filled, between(from.progress(section), 1f, it))
    }
    time < DRIFTED -> SectionFrame(MAX_DRAWN, 1f, leaving = part(time, FILLED, DRIFTED))
    else -> appear(to, section, part(time, DRIFTED, 1f))
}

/** The colour whose growing flower the others gather at: they open its bud, which then finds its place. */
private fun receive(from: LotusGrowth, to: LotusGrowth, section: PondSection, time: Float): SectionFrame {
    val before = from.drawn(section)
    if (time < DRIFTED) {
        return SectionFrame(before, between(from.progress(section), 1f, part(time, 0f, DRIFTED)))
    }
    val arrival = part(time, DRIFTED, 1f)
    return SectionFrame(before, to.progress(section) * arrival, to.drawn(section) - before, arrival)
}

/** The empty places fill with what is there in the end. */
private fun appear(to: LotusGrowth, section: PondSection, share: Float) =
    SectionFrame(settled = 0, to.progress(section) * share, arriving = to.drawn(section), arrival = share)

private fun part(time: Float, start: Float, end: Float) = ((time - start) / (end - start)).coerceIn(0f, 1f)

private fun between(from: Float, to: Float, share: Float) = from + (to - from) * share

private const val BLOOMED = 0.5f
private const val FILLED = 0.3f
private const val DRIFTED = 0.7f
