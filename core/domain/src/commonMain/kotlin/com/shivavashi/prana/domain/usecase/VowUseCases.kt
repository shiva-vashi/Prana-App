package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.VowsRepository
import com.shivavashi.prana.model.MAX_GROUP_TARGET
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowRhythm
import com.shivavashi.prana.model.VowStatus
import com.shivavashi.prana.model.VowTurn
import com.shivavashi.prana.model.editedTo
import com.shivavashi.prana.model.vowProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate

/** What can be done with vows. */
class VowUseCases(private val vows: VowsRepository, private val today: TodayProvider) {

    /** Newest first. */
    fun observe(): Flow<List<Vow>> = vows.observeVows()

    /** Leaves out empty actions. */
    suspend fun create(vow: Vow): Outcome<Long> = vows.create(vow.trimmed())

    /**
     * Gives the active vow with the id of [vow] its terms, and leaves out empty actions. [origins] has for each action
     * its position before, or null for an added one. See [editedTo] for what stays.
     */
    suspend fun edit(vow: Vow, origins: List<Int?>): Outcome<Unit> {
        // Read again, for what was ticked or counted since the form opened.
        val before = observe().first().find { it.id == vow.id } ?: return Outcome.Success(Unit)
        val filledIn = vow.actions.zip(origins).filter { (action) -> action.isNotBlank() }.map { it.second }
        val new = vow.trimmed()
        val recorded = if (new.target?.countsJapa == true) vows.japaSince(new.startDay) else Outcome.Success(emptyMap())
        return when (recorded) {
            is Outcome.Failure -> recorded
            is Outcome.Success -> vows.update(before.editedTo(new, filledIn, today.today(), recorded.value))
        }
    }

    /**
     * Ticks one action on a day, or unticks it for the whole [VowTurn] of that day. Changes nothing on a day that
     * can't be ticked any more, such as on a page left open for days.
     */
    suspend fun setActionDone(vow: Vow, day: LocalDate, position: Int, isDone: Boolean): Outcome<Unit> {
        val turn = vow.openTurn(day, today.today())
        val days = when {
            turn == null || position !in vow.actions.indices -> emptySet()
            isDone -> setOf(day)
            else -> vow.done.filter { (on, positions) -> on in turn && position in positions }.keys
        }
        return days.map { vows.setDone(vow.id, it, position, isDone) }.find { it is Outcome.Failure }
            ?: Outcome.Success(Unit)
    }

    /**
     * Sets what was added on a day towards a target that the user counts. Changes nothing on a day that is closed by
     * now.
     */
    suspend fun setAmount(vow: Vow, day: LocalDate, amount: Int): Outcome<Unit> {
        val canChange = vow.target?.countsJapa == false && vow.openTurn(day, today.today()) != null
        return if (canChange) {
            vows.setAmount(vow.id, day, amount.coerceIn(0, MAX_GROUP_TARGET))
        } else {
            Outcome.Success(Unit)
        }
    }

    /**
     * Closes vows that are finished and can't get better any more. Run when a page that shows vows opens, not
     * right after the last tick, so that a slip of the finger can still be undone.
     */
    suspend fun settle() {
        observe().first().filter { it.status == VowStatus.ACTIVE }.forEach { vow ->
            // If this can't be saved, the next opening tries again.
            if (vowProgress(vow, today.today()).isSettled) vows.close(vow.closedOn(today.today()))
        }
    }

    /** Ends a vow before its last day. Changes nothing before its first day; such a vow can only be removed. */
    suspend fun end(vow: Vow): Outcome<Unit> {
        val day = today.today()
        return if (vow.hasStarted(day)) vows.close(vow.closedOn(day)) else Outcome.Success(Unit)
    }

    suspend fun delete(id: Long): Outcome<Unit> = vows.delete(id)

    /**
     * Undoes ending or removing a vow. [vow] is how it was before; its id stays, so its reminder and shortcut still
     * belong to it.
     */
    suspend fun restore(vow: Vow): Outcome<Unit> = vows.restore(vow)
}

fun Vow.trimmed() = copy(
    name = name.trim(),
    intention = intention.trim(),
    actions = actions.map { it.trim() }.filter { it.isNotEmpty() },
)

/** The turn of [day] if it can still be changed. */
fun Vow.openTurn(day: LocalDate, today: LocalDate): VowTurn? =
    vowProgress(this, today).openTurns.find { day in it && day <= today }

/**
 * The vow with its result: complete if its last day is settled and it was ever kept, otherwise ended [today].
 * From then on more japa doesn't change it.
 */
fun Vow.closedOn(today: LocalDate): Vow {
    val progress = vowProgress(this, today)
    return copy(
        status = if (progress.isFinished && progress.keptTurns > 0) VowStatus.COMPLETED else VowStatus.ENDED,
        closedDay = if (progress.isFinished) reachedDayOfOnce() ?: progress.lastDay else today,
        keptTurns = progress.keptTurns,
        missedTurns = progress.missedTurns,
        amounts = (amounts.keys + japa.keys).associateWith { ((amounts[it] ?: 0) + (japa[it] ?: 0L)).toInt() },
        japa = emptyMap(),
    )
}

fun Vow.reachedDayOfOnce(): LocalDate? = if (rhythm is VowRhythm.Once) reachedDay else null
