package com.shivavashi.prana.feature.breath

import kotlin.math.ceil
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** What to do with the breath now. */
enum class BreathPhase { INHALE, HOLD, EXHALE, CHANT }

/** One part of a breath. The circle goes from size [from] to [to], where 0 is empty and 1 is full lungs. */
data class BreathStep(val phase: BreathPhase, val seconds: Int, val from: Float, val to: Float)

/** The rhythms to choose from. */
enum class BreathPattern {
    EVEN,
    BOX,
    OM,
    ;

    /** The steps to breathe; [boxSeconds] is the length of each side of [BOX], and the others ignore it. */
    fun rhythm(boxSeconds: Int = DEFAULT_BOX_SECONDS): BreathRhythm = BreathRhythm(
        when (this) {
            EVEN -> listOf(inhale(4), out(BreathPhase.EXHALE, 4))
            BOX -> listOf(
                inhale(boxSeconds),
                BreathStep(BreathPhase.HOLD, boxSeconds, from = 1f, to = 1f),
                out(BreathPhase.EXHALE, boxSeconds),
                BreathStep(BreathPhase.HOLD, boxSeconds, from = 0f, to = 0f),
            )
            OM -> listOf(inhale(4), out(BreathPhase.CHANT, 10))
        },
    )
}

/** Repeats its [steps] for a whole session. */
data class BreathRhythm(val steps: List<BreathStep>) {
    /** One whole breath. */
    val cycle: Duration = steps.sumOf { it.seconds }.seconds

    /** [minutes], rounded up to end with a whole breath rather than cut one short. */
    fun sessionLength(minutes: Int): Duration = cycle * ceil(minutes.minutes / cycle).toInt()

    /** Where a session is after [elapsed]. */
    fun momentAt(elapsed: Duration): BreathMoment {
        val cycles = (elapsed / cycle).toInt()
        var left = elapsed - cycle * cycles
        var index = 0
        while (index < steps.lastIndex && left >= steps[index].seconds.seconds) {
            left -= steps[index].seconds.seconds
            index++
        }
        val step = steps[index]
        val progress = (left / step.seconds.seconds).toFloat().coerceIn(0f, 1f)
        return BreathMoment(
            phase = step.phase,
            secondsLeft = ceil(step.seconds - left / 1.seconds).toInt().coerceIn(1, step.seconds),
            fullness = step.from + (step.to - step.from) * progress,
            phaseNumber = cycles * steps.size + index,
        )
    }
}

data class BreathMoment(
    val phase: BreathPhase,
    /** Counts down to 1 before the next phase. */
    val secondsLeft: Int,
    /** 0 for empty lungs to 1 for full ones. */
    val fullness: Float,
    /** Phases begun before this one in the session. */
    val phaseNumber: Int,
)

/** Session lengths offered as quick choices, in minutes. */
val SESSION_MINUTES = listOf(3, 5, 10)

/** The longest session, in minutes. */
const val MAX_SESSION_MINUTES = 60

/** How long each side of a box breath can be, in seconds. */
val BOX_SECONDS = 2..20

const val DEFAULT_BOX_SECONDS = 4

private fun inhale(seconds: Int) = BreathStep(BreathPhase.INHALE, seconds, from = 0f, to = 1f)

private fun out(phase: BreathPhase, seconds: Int) = BreathStep(phase, seconds, from = 1f, to = 0f)
