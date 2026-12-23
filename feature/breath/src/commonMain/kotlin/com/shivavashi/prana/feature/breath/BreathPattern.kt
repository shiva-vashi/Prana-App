package com.shivavashi.prana.feature.breath

import kotlin.math.ceil
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** What to do with the breath now. */
enum class BreathPhase { INHALE, HOLD, EXHALE, CHANT_A, CHANT_U, CHANT_M, REST }

internal val BreathPhase.isChant: Boolean
    get() = this == BreathPhase.CHANT_A || this == BreathPhase.CHANT_U || this == BreathPhase.CHANT_M

/** One part of a breath. The circle goes from size [from] to [to], where 0 is empty and 1 is full lungs. */
data class BreathStep(val phase: BreathPhase, val length: Duration, val from: Float, val to: Float)

/** The rhythms to choose from. */
enum class BreathPattern {
    EVEN,
    BOX,
    OM,
    ;

    /**
     * The steps to breathe. [boxSeconds] is the length of each side of [BOX], and [omSeconds] that of the
     * whole chant of [OM]; the other patterns ignore them.
     */
    fun rhythm(boxSeconds: Int = DEFAULT_BOX_SECONDS, omSeconds: Int = DEFAULT_OM_SECONDS) = BreathRhythm(
        when (this) {
            EVEN -> listOf(inhale(EVEN_SECONDS), out(BreathPhase.EXHALE, EVEN_SECONDS))
            BOX -> listOf(
                inhale(boxSeconds),
                BreathStep(BreathPhase.HOLD, boxSeconds.seconds, from = 1f, to = 1f),
                out(BreathPhase.EXHALE, boxSeconds),
                BreathStep(BreathPhase.HOLD, boxSeconds.seconds, from = 0f, to = 0f),
            )
            OM -> listOf(inhale(OM_INHALE_SECONDS)) + chant(omSeconds) +
                BreathStep(BreathPhase.REST, OM_REST_SECONDS.seconds, from = 0f, to = 0f)
        },
    )
}

/** Repeats its [steps] for a whole session. */
data class BreathRhythm(val steps: List<BreathStep>) {
    /** One whole breath. */
    val cycle: Duration = steps.fold(Duration.ZERO) { sum, step -> sum + step.length }

    /** [minutes], rounded up to end with a whole breath rather than cut one short. */
    fun sessionLength(minutes: Double): Duration = cycle * ceil(minutes.minutes / cycle).toInt()

    /** Where a session is after [elapsed]. */
    fun momentAt(elapsed: Duration): BreathMoment {
        val cycles = (elapsed / cycle).toInt()
        var left = elapsed - cycle * cycles
        var index = 0
        while (index < steps.lastIndex && left >= steps[index].length) {
            left -= steps[index].length
            index++
        }
        val step = steps[index]
        val progress = (left / step.length).toFloat().coerceIn(0f, 1f)
        return BreathMoment(
            phase = step.phase,
            secondsLeft = ceil((step.length - left) / 1.seconds).toInt().coerceAtLeast(1),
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

/** The shortest session, in minutes: 6 seconds, so in practice one breath. */
const val MIN_SESSION_MINUTES = 0.1

/** The longest session, in minutes. */
const val MAX_SESSION_MINUTES = 60

/** How long each side of a box breath can be, in seconds. */
val BOX_SECONDS = 2..20

const val DEFAULT_BOX_SECONDS = 4

/** How long the chant of an Om can be, in seconds. Multiples of 7 give A, U and M whole seconds. */
val OM_SECONDS = listOf(7, 14, 21, 28, 35)

const val DEFAULT_OM_SECONDS = 14

private const val EVEN_SECONDS = 4
private const val OM_INHALE_SECONDS = 4
private const val OM_REST_SECONDS = 4

private fun inhale(seconds: Int) = BreathStep(BreathPhase.INHALE, seconds.seconds, from = 0f, to = 1f)

private fun out(phase: BreathPhase, seconds: Int) = BreathStep(phase, seconds.seconds, from = 1f, to = 0f)

/** [seconds] divided over A, U and M on one out-breath, each twice as long as the one before. */
private fun chant(seconds: Int): List<BreathStep> {
    val a = seconds.seconds / 7
    val u = a * 2
    val m = u * 2
    return listOf(
        BreathStep(BreathPhase.CHANT_A, a, from = 1f, to = 6 / 7f),
        BreathStep(BreathPhase.CHANT_U, u, from = 6 / 7f, to = 4 / 7f),
        BreathStep(BreathPhase.CHANT_M, m, from = 4 / 7f, to = 0f),
    )
}
