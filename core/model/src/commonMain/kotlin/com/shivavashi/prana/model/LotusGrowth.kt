package com.shivavashi.prana.model

/** Petals in one flower. */
const val LOTUS_PETALS = 108

/**
 * The lotus that grows with japa: each mala opens a petal, [LOTUS_PETALS] petals complete a flower, and a
 * finished flower moves to the pond. A completed vow adds a golden flower.
 */
data class LotusGrowth(val japa: Long, val goldenFlowers: Int) {
    private val malas: Long get() = japa.coerceAtLeast(0) / MALA_BEADS

    /** Finished flowers. */
    val flowers: Long get() = malas / LOTUS_PETALS

    /** Petals open on the flower that is growing, 0..107. */
    val openPetals: Int get() = (malas % LOTUS_PETALS).toInt()

    /** Japa done towards the next petal, 0..107. */
    val beads: Int get() = (japa.coerceAtLeast(0) % MALA_BEADS).toInt()
}
