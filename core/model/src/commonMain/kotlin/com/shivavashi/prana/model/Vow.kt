package com.shivavashi.prana.model

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** The traditional lengths in days, offered as quick choices. */
val VOW_LENGTHS: List<Int> = listOf(21, 40, 108)

/** The longest a vow can be, in days. */
const val MAX_VOW_DAYS = 365

/** The most actions a vow can ask for every day. */
const val MAX_VOW_ACTIONS = 10

enum class VowStatus {
    ACTIVE,

    /** Reached its last day with at least one day kept. */
    COMPLETED,

    /** Ended early, or not kept on any day. */
    ENDED,
}

/** A sankalpa: every one of [actions] done and ticked by the user, as often as [rhythm] asks, for its [length]. */
data class Vow(
    val id: Long,
    val name: String,
    /** The user's own words; can be empty. */
    val intention: String,
    /**
     * What to do each time, in the user's order. Empty only with a [target], which has nothing to tick.
     */
    val actions: List<String>,
    /** In days, weeks or months, whichever [rhythm] goes by. For [VowRhythm.Once] the days up to its date. */
    val length: Int,
    val startDay: LocalDate,
    /** The traditional rule: a miss starts the vow again from the beginning. */
    val restartOnMiss: Boolean,
    val status: VowStatus = VowStatus.ACTIVE,
    /** The last day of a vow that isn't active any more; null while it is. */
    val closedDay: LocalDate? = null,
    /** The result of a vow that isn't active any more, in turns: days, weekdays, months. See [VowProgress]. */
    val keptTurns: Int = 0,
    val missedTurns: Int = 0,
    /** The ticked actions of each day, as positions in [actions]. */
    val done: Map<LocalDate, Set<Int>> = emptyMap(),
    val rhythm: VowRhythm = VowRhythm.Daily,
    /** What was added towards the target on each day. */
    val amounts: Map<LocalDate, Int> = emptyMap(),
    /** The japa of each of its days, while it is active and its target counts them. Never saved with the vow. */
    val japa: Map<LocalDate, Long> = emptyMap(),
    /** The results from before it was edited. */
    val past: VowPast = VowPast(),
) {
    /** The number to reach, for a vow that has one. */
    val target: VowTarget? get() = (rhythm as? VowRhythm.Once)?.target

    /** What there is towards the target. Japa can be corrected down, but it never counts as less than nothing. */
    val total: Long get() = (amounts.values.sumOf { it.toLong() } + japa.values.sum()).coerceAtLeast(0)

    /** Before its first day it asks for nothing, and there is nothing to end. */
    fun hasStarted(today: LocalDate): Boolean = today >= startDay

    /** The actions ticked on any day of [turn]. */
    fun doneIn(turn: VowTurn): Set<Int> = if (turn.first ==
        turn.last
    ) {
        done[turn.first].orEmpty()
    } else {
        done.filterKeys { it in turn }.values.flatten().toSet()
    }

    /** Every action is ticked in [turn], or the target reached. */
    fun isKept(turn: VowTurn): Boolean =
        target?.let { total >= it.amount } ?: doneIn(turn).containsAll(actions.indices.toList())

    /** The day a vow that is done [VowRhythm.Once] was completed, or null if it wasn't. */
    val reachedDay: LocalDate?
        get() {
            val goal = target ?: return done.keys.maxOrNull()?.takeIf { isKept(turnAt(0, startDay)) }
            var sum = 0L
            return (amounts.keys + japa.keys).sorted()
                .firstOrNull { day ->
                    sum += (amounts[day] ?: 0) + (japa[day] ?: 0L)
                    sum >= goal.amount
                }
        }
}

/** How far an active vow has come. */
data class VowProgress(
    /** Settled turns in order, true for a kept one. Only since the last restart, if misses restart the vow. */
    val marks: List<Boolean>,
    /** Every missed turn; with [Vow.restartOnMiss], how often the vow started again. */
    val missedTurns: Int,
    val isTodayKept: Boolean,
    /** The day, week or month that the vow is in, 1 to its length. */
    val number: Int,
    /** The day the vow ends if no more restarts come. */
    val lastDay: LocalDate,
    /** The [marks] without today's turn, which can still change. */
    val endedMarks: List<Boolean>,
    /** Every turn has passed or been kept. */
    val isFinished: Boolean,
    /** The turns whose actions can still be ticked, newest first: those that today or yesterday belongs to. */
    val openTurns: List<VowTurn>,
    /** The one of [openTurns] with today in it; null on a day that the vow doesn't ask for. */
    val todayTurn: VowTurn?,
    /** It is finished, and no tick could still make it better. */
    val isSettled: Boolean,
) {
    val keptTurns: Int get() = marks.count { it }
}

/**
 * Works out [vow]'s progress from its ticks, after the turns that an edit left as they were ([Vow.past]).
 *
 * A turn counts as kept as soon as everything is ticked, and as missed only once it is over. One that ended
 * yesterday counts as missed too, but can still be ticked, which puts it right again. "Today" is wherever the user
 * is now: after travelling west a day can come twice and be kept the second time, and after travelling east a
 * skipped day is missed.
 */
fun vowProgress(vow: Vow, today: LocalDate): VowProgress {
    val count = vow.turnCount
    val marks = vow.past.marks.toMutableList()
    // The turns that aren't worked out any more.
    var fixed = marks.size
    val passed = mutableListOf<VowTurn>()
    var runStart = vow.past.resumeDay ?: vow.startDay
    var missed = vow.past.missedTurns
    var turn = vow.turnAt(0, runStart)
    while (marks.size < count && vow.isSettled(turn, today)) {
        passed += turn
        if (vow.isKept(turn)) {
            marks += true
        } else {
            missed++
            if (vow.restartOnMiss) {
                marks.clear()
                fixed = 0
                runStart = turn.last.plus(1, DateTimeUnit.DAY)
            } else {
                marks += false
            }
        }
        turn = vow.turnAt(marks.size - fixed, runStart)
    }
    val isFinished = marks.size >= count
    val yesterday = today.minus(1, DateTimeUnit.DAY)
    val openTurns = (if (isFinished) passed else passed + turn).takeLast(OPEN_TURNS + 1).reversed()
        .filter { it.first <= today && (today in it || yesterday in it) }
    val todayTurn = openTurns.find { today in it }
    val isTodayKept = todayTurn != null && vow.isKept(todayTurn)
    return VowProgress(
        marks = marks,
        missedTurns = missed,
        isTodayKept = isTodayKept,
        number = vow.numberOf(if (isTodayKept || isFinished) marks.size.coerceAtLeast(1) else marks.size + 1),
        lastDay = vow.turnAt((count - 1 - fixed).coerceAtLeast(0), runStart).last,
        endedMarks = if (isTodayKept) marks.dropLast(1) else marks,
        isFinished = isFinished,
        openTurns = openTurns,
        todayTurn = todayTurn,
        isSettled = isFinished && openTurns.all(vow::isKept),
    )
}

/** [turn] is over, or already kept. */
fun Vow.isSettled(turn: VowTurn, today: LocalDate): Boolean = turn.last < today || turn.first <= today && isKept(turn)

/** The day, week or month of the turn at [position], from 1. A week has a turn for each of its days. */
fun Vow.numberOf(position: Int): Int =
    if (rhythm is VowRhythm.Weekly) (position - 1) / rhythm.days.size + 1 else position

/** Today's and yesterday's. */
private const val OPEN_TURNS = 2
