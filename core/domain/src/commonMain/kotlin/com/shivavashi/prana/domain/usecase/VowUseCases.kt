package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.VowsRepository
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowStatus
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

/** Ticks or unticks one action of a day. */
class SetVowActionDoneUseCase(private val vows: VowsRepository, private val today: TodayProvider) {
    /** Changes nothing on a day that can't be ticked any more, such as on a page left open for days. */
    suspend operator fun invoke(vow: Vow, day: LocalDate, position: Int, isDone: Boolean): Outcome<Unit> {
        val canChange = day in vowProgress(vow, today.today()).openDays && position in vow.actions.indices
        return if (canChange) vows.setDone(vow.id, day, position, isDone) else Outcome.Success(Unit)
    }
}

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
    suspend operator fun invoke(vow: Vow): Outcome<Unit> = vows.close(vow.closedOn(today.today()))
}

class DeleteVowUseCase(private val vows: VowsRepository) {
    suspend operator fun invoke(id: Long): Outcome<Unit> = vows.delete(id)
}

/** Undoes ending or removing a vow. */
class RestoreVowUseCase(private val vows: VowsRepository) {
    /** [vow] is how it was before; its id stays, so its reminder and shortcut still belong to it. */
    suspend operator fun invoke(vow: Vow): Outcome<Unit> = vows.restore(vow)
}

/** The vow with its result: complete if its last day is settled and it was ever kept, otherwise ended [today]. */
private fun Vow.closedOn(today: LocalDate): Vow {
    val progress = vowProgress(this, today)
    return copy(
        status = if (progress.isFinished && progress.keptDays > 0) VowStatus.COMPLETED else VowStatus.ENDED,
        closedDay = if (progress.isFinished) progress.lastDay else today,
        keptDays = progress.keptDays,
        missedDays = progress.missedDays,
    )
}
