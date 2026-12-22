package com.shivavashi.prana.model

import kotlinx.datetime.LocalDate
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** The lengths in minutes offered as quick choices. */
val SILENCE_MINUTES: List<Int> = listOf(5, 10, 20)

/** The longest a sitting in silence can be, in minutes. */
const val MAX_SILENCE_MINUTES = 180

/** The shortest: a tenth of a minute. */
const val MIN_SILENCE_SECONDS = 6

/** The most thoughts, or attempts to regain calm, one sitting can hold. */
const val MAX_SILENCE_COUNT = 9_999

const val MAX_SILENCE_NOTE = 500

/** One sitting in silence. It is counted down first, and its form is filled in afterwards. */
data class SilenceSession(
    val id: Long,
    val startedAt: Instant,
    /** The local day it started on. */
    val day: LocalDate,
    val plannedSeconds: Int,
    /** How long it really was; null until it is over and its alarm closed. */
    val actualSeconds: Int? = null,
    /** Null until the form is saved, and so is [attempts]. */
    val thoughts: Int? = null,
    /** How often the user tried to regain calm. */
    val attempts: Int? = null,
    val note: String = "",
    /** When a thought was tapped during the countdown, in seconds from the start; the form starts with how many. */
    val taps: List<Int> = emptyList(),
) {
    val isRunning: Boolean get() = actualSeconds == null
    val isSaved: Boolean get() = thoughts != null
    val endsAt: Instant get() = startedAt + plannedSeconds.seconds

    /** The time sat laid out over a mala: how many thoughts were tapped during each of its [MALA_BEADS] beads. */
    fun tapsPerBead(): List<Int> {
        val length = actualSeconds ?: plannedSeconds
        val beads = taps.groupingBy { (it * MALA_BEADS / length).coerceIn(0, MALA_BEADS - 1) }.eachCount()
        return List(MALA_BEADS) { beads[it] ?: 0 }
    }

    /** Never negative, and never more than the whole, even if the phone's clock is changed meanwhile. */
    fun remaining(now: Instant): Duration = (endsAt - now).coerceIn(Duration.ZERO, plannedSeconds.seconds)
}
