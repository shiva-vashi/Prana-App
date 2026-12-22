package com.shivavashi.prana.model

/** Flowers that fill a section of the pond. It then clears, and they become one flower in the next. */
const val FLOWERS_PER_SECTION = 100

/** The largest total of the pond that can be typed in: 10,000 violet flowers. */
const val MAX_POND_JAPA = 1_000_000_000_000L

/** The four sections of the pond, each with its own lotus. A flower stands for 100 of the section before. */
enum class PondSection(val japaPerFlower: Long) {
    RED(108),
    YELLOW(10_800),
    BLUE(1_080_000),
    VIOLET(108_000_000),
}

/** What a total of [japa] looks like in the pond. Every completed vow adds a [diyas] lamp. */
data class LotusGrowth(val japa: Long, val diyas: Int = 0) {
    private val total: Long get() = japa.coerceAtLeast(0)

    /** Flowers in bloom in [section], 0..99. The last section never clears, so it has no limit. */
    fun flowers(section: PondSection): Long {
        val all = flowersEver(section)
        return if (section == PondSection.entries.last()) all else all % FLOWERS_PER_SECTION
    }

    /** All flowers that ever bloomed in [section], those that cleared included. */
    fun flowersEver(section: PondSection): Long = total / section.japaPerFlower

    /** Japa done for the flower that is growing in [section]. */
    fun japaTowardsNext(section: PondSection): Long = total % section.japaPerFlower

    /** The same as a share, 0 up to but never 1. */
    fun progress(section: PondSection): Float =
        (japaTowardsNext(section).toDouble() / section.japaPerFlower).toFloat().coerceAtMost(ALMOST)

    /** The japa in [section]'s flowers. All of them and red's [japaTowardsNext] add up to the total. */
    fun japaInFlowers(section: PondSection): Long = flowers(section) * section.japaPerFlower

    private companion object {
        /** A flower that still needs japa must not look, or read, like a finished one. */
        const val ALMOST = 0.999f
    }
}
