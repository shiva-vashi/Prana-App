package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.VowsRepository
import com.shivavashi.prana.model.MAX_GROUP_TARGET
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowRhythm
import com.shivavashi.prana.model.VowStatus
import com.shivavashi.prana.model.VowTurn
import com.shivavashi.prana.model.vowProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate

class ObserveVowsUseCase(private val vows: VowsRepository) {
    /** Newest first. */
    operator fun invoke(): Flow<List<Vow>> = vows.observeVows()
}

class CreateVowUseCase(private val vows: VowsRepository) {
    /** Leaves out empty actions. */
    suspend operator fun invoke(vow: Vow): Outcome<Long> = vows.create(
        vow.copy(
            name = vow.name.trim(),
            intention = vow.intention.trim(),
            actions = vow.actions.map { it.trim() }.filter { it.isNotEmpty() },
        ),
    )
}

/** Ticks one action on a day, or unticks it for the whole [VowTurn] of that day. */
class SetVowActionDoneUseCase(private val vows: VowsRepository, private val today: TodayProvider) {
    /** Changes nothing on a day that can't be ticked any more, such as on a page left open for days. */
    suspend operator fun invoke(vow: Vow, day: LocalDate, position: Int, isDone: Boolean): Outcome<Unit> {
        val turn = vow.openTurn(day, today.today())
        val days = when {
            turn == null || position !in vow.actions.indices -> emptySet()
            isDone -> setOf(day)
            else -> vow.done.filter { (on, positions) -> on in turn && position in positions }.keys
        }
        return days.map { vows.setDone(vow.id, it, position, isDone) }.find { it is Outcome.Failure }
            ?: Outcome.Success(Unit)
    }
}

/** Sets what was added on a day towards a target that the user counts. */
class SetVowAmountUseCase(private val vows: VowsRepository, private val today: TodayProvider) {
    /** Changes nothing on a day that is closed by now. */
    suspend operator fun invoke(vow: Vow, day: LocalDate, amount: Int): Outcome<Unit> {
        val canChange = vow.target?.countsJapa == false && vow.openTurn(day, today.today()) != null
        return if (canChange) {
            vows.setAmount(vow.id, day, amount.coerceIn(0, MAX_GROUP_TARGET))
        } else {
            Outcome.Success(Unit)
        }
    }
}

/** The turn of [day] if it can still be changed. */
private fun Vow.openTurn(day: LocalDate, today: LocalDate): VowTurn? =
    vowProgress(this, today).openTurns.find { day in it && day <= today }

/**
 * Closes vows that are finished and can't get better any more. Run when a page that shows vows opens, not
 * right after the last tick, so that a slip of the finger can still be undone.
 */
class SettleVowsUseCase(
    private val observe: ObserveVowsUseCase,
    private val vows: VowsRepository,
    private val today: TodayProvider,
) {
    suspend operator fun invoke() {
        observe().first().filter { it.status == VowStatus.ACTIVE }.forEach { vow ->
            // If this can't be saved, the next opening tries again.
            if (vowProgress(vow, today.today()).isSettled) vows.close(vow.closedOn(today.today()))
        }
    }
}

/** Ends a vow before its last day. */
class EndVowUseCase(private val vows: VowsRepository, private val today: TodayProvider) {
    /** Changes nothing before its first day; such a vow can only be removed. */
    suspend operator fun invoke(vow: Vow): Outcome<Unit> {
        val day = today.today()
        return if (vow.hasStarted(day)) vows.close(vow.closedOn(day)) else Outcome.Success(Unit)
    }
}

class DeleteVowUseCase(private val vows: VowsRepository) {
    suspend operator fun invoke(id: Long): Outcome<Unit> = vows.delete(id)
}

/** Undoes ending or removing a vow. */
class RestoreVowUseCase(private val vows: VowsRepository) {
    /** [vow] is how it was before; its id stays, so its reminder and shortcut still belong to it. */
    suspend operator fun invoke(vow: Vow): Outcome<Unit> = vows.restore(vow)
}

/**
 * The vow with its result: complete if its last day is settled and it was ever kept, otherwise ended [today].
 * From then on more japa doesn't change it.
 */
private fun Vow.closedOn(today: LocalDate): Vow {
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

private fun Vow.reachedDayOfOnce(): LocalDate? = if (rhythm is VowRhythm.Once) reachedDay else null
