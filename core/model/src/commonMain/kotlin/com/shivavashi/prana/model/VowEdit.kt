package com.shivavashi.prana.model

import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

/** The results that a vow had when it was edited. Its new terms never change them. */
data class VowPast(
    /** The turns that were over by then, true for a kept one. The current terms go on after them. */
    val marks: List<Boolean> = emptyList(),
    val missedTurns: Int = 0,
    /** The first day of the current terms. Null is the first day of the vow. */
    val resumeDay: LocalDate? = null,
    /** The result from before an edit began the vow again, over all such edits. */
    val earlierKept: Int = 0,
    val earlierMissed: Int = 0,
)

/**
 * Whether a vow under way can go on when its rhythm becomes [other]. Turns of another rhythm can't be counted
 * together, so it begins again then. A number goes on, unless it starts to count japa: that would add the japa of
 * days for which the user has added some already.
 */
fun VowRhythm.goesOnAs(other: VowRhythm): Boolean {
    val before = (this as? VowRhythm.Once)?.target
    val after = (other as? VowRhythm.Once)?.target
    return this == other || before != null && after != null && (before.countsJapa || !after.countsJapa)
}

/** Whether this vow can go on with [rhythm] and [firstDay]. If not, an edit that has them starts it afresh. */
fun Vow.goesOnWith(rhythm: VowRhythm, firstDay: LocalDate): Boolean =
    startDay == firstDay && this.rhythm.goesOnAs(rhythm)

/**
 * Whether an edit [today] to [rhythm] and [firstDay] begins this vow again, which takes away what there is of it. One
 * that hasn't started has nothing to lose, and a number that stays a number keeps what was added.
 */
fun Vow.beginsAgainWith(rhythm: VowRhythm, firstDay: LocalDate, today: LocalDate): Boolean {
    val staysANumber = target != null && (rhythm as? VowRhythm.Once)?.target != null
    return hasStarted(today) && !staysANumber && !goesOnWith(rhythm, firstDay)
}

/** The shortest [Vow.length] that doesn't end the vow before [today], if its rhythm and first day stay. */
fun Vow.shortestLength(today: LocalDate): Int = when {
    !hasStarted(today) -> 1
    rhythm is VowRhythm.Once -> startDay.daysUntil(today) + 1
    else -> {
        val turnsEach = turnCount / length
        (vowProgress(this, today).endedMarks.size + turnsEach) / turnsEach
    }
}

/**
 * This vow with the terms of [new], as edited [today]. [origins] has for each action of [new] its position in this
 * one, or null for an added one, so that what was ticked today stays with its action.
 *
 * What was kept and missed before today stays as it is. With another rhythm or first day the vow begins again, and
 * its result until now is kept as the earlier one.
 *
 * [recordedJapa] is the japa of each day since the first one of [new]; it matters only if [new] counts japa.
 */
fun Vow.editedTo(new: Vow, origins: List<Int?>, today: LocalDate, recordedJapa: Map<LocalDate, Long>): Vow {
    val terms = copy(
        name = new.name,
        intention = new.intention,
        actions = new.actions,
        length = new.length,
        startDay = new.startDay,
        restartOnMiss = new.restartOnMiss,
        rhythm = new.rhythm,
    )
    val hasSameActions = origins == actions.indices.toList()
    return when {
        target != null && new.target != null -> terms.copy(amounts = amountsFor(new, recordedJapa))
        !hasStarted(today) -> terms.copy(done = emptyMap(), amounts = emptyMap())
        beginsAgainWith(new.rhythm, new.startDay, today) ->
            terms.copy(done = emptyMap(), amounts = emptyMap(), past = pastBeforeANewBeginning(today))
        hasSameActions && restartOnMiss == new.restartOnMiss -> terms
        else -> {
            // The only turn of a vow that is done once is still open.
            val newPast = if (rhythm is VowRhythm.Once) past else pastUntil(today, new.restartOnMiss)
            terms.copy(done = doneSince(newPast.resumeDay ?: startDay, origins), past = newPast)
        }
    }
}

/**
 * What was added stays. Japa that [new] doesn't count by itself is added to it, so that the total is the same. On a day
 * that only [new] counts by itself, what was added can be that same japa, so [recordedJapa] is taken off it.
 */
fun Vow.amountsFor(new: Vow, recordedJapa: Map<LocalDate, Long>): Map<LocalDate, Int> {
    val amountOn = { day: LocalDate ->
        val added = amounts[day] ?: 0
        when {
            !new.countsJapaOf(day) -> added + (japa[day] ?: 0L).toInt()
            countsJapaOf(day) || added <= 0 -> added
            else -> (added - (recordedJapa[day] ?: 0L)).coerceAtLeast(0).toInt()
        }
    }
    return (amounts.keys + japa.keys)
        .associateWith(amountOn)
        // The user can't add less than nothing, but japa can be corrected down.
        .mapValues { (_, amount) -> if (new.target?.countsJapa == true) amount else amount.coerceAtLeast(0) }
        .filterValues { it != 0 }
}

fun Vow.countsJapaOf(day: LocalDate): Boolean = target?.countsJapa == true && day >= startDay

fun Vow.pastBeforeANewBeginning(today: LocalDate): VowPast {
    // A number has no turns that were kept or missed.
    if (target != null) return VowPast(earlierKept = past.earlierKept, earlierMissed = past.earlierMissed)
    val progress = vowProgress(this, today)
    return VowPast(
        earlierKept = past.earlierKept + progress.keptTurns,
        earlierMissed = past.earlierMissed + progress.missedTurns,
    )
}

fun Vow.pastUntil(today: LocalDate, willRestartOnMiss: Boolean): VowPast {
    val progress = vowProgress(this, today)
    return past.copy(
        marks = progress.endedMarks,
        // With the restart rule it is how often the vow started again, which it never did without the rule.
        missedTurns = if (willRestartOnMiss && !restartOnMiss) 0 else progress.missedTurns,
        resumeDay = progress.todayTurn?.first ?: today,
    )
}

/** The ticks from [day] on, at the new positions of their actions. */
fun Vow.doneSince(day: LocalDate, origins: List<Int?>): Map<LocalDate, Set<Int>> = done.filterKeys { it >= day }
    .mapValues { (_, positions) -> origins.indices.filter { origins[it] in positions }.toSet() }
    .filterValues { it.isNotEmpty() }
