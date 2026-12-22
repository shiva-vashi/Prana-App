package com.shivavashi.prana.model

/** What was last chosen for a breathing session. */
data class BreathChoices(
    /** The rhythm's name; the breath feature knows which there are. */
    val pattern: String,
    val boxSeconds: Int,
    val omSeconds: Int,
    val minutes: Double,
)
