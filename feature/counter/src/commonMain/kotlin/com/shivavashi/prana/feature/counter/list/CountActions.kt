package com.shivavashi.prana.feature.counter.list

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.usecase.CountsUseCases
import com.shivavashi.prana.feature.counter.common.Undoable
import com.shivavashi.prana.feature.counter.common.defaultCountTitle
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.GroupProgress
import kotlinx.datetime.LocalDateTime

/** What the list and the group page can do to counts. */
class CountActions(private val counts: CountsUseCases) {
    suspend fun apply(change: CountChange): Outcome<Unit> = when (change) {
        is CountListIntent.Rename -> counts.rename(change.id, change.title)
        is CountListIntent.SaveCountSettings -> counts.updateSettings(change.id, change.settings)
    }

    /**
     * Creates a count named after [now], unlike any of the [others], and returns its id. If it is for a [group], it is
     * put there and gets the group's daily pace as its goal.
     */
    suspend fun create(now: LocalDateTime, others: List<Count>, group: GroupProgress?): Outcome<Long> =
        counts.create(defaultCountTitle(now, others.map { it.title }), group?.dailyPace, group?.group?.id)

    suspend fun delete(count: Count): Outcome<Unit> = counts.delete(count.id)

    suspend fun reset(count: Count): Outcome<Unit> = counts.reset(count.id)

    /** Undoes [delete] or [reset]. */
    suspend fun undo(undoable: Undoable): Outcome<Unit> = when (undoable) {
        is Undoable.Deleted -> counts.restore(undoable.count)
        is Undoable.Reset -> counts.undoReset(undoable.count.id, undoable.count.done)
    }

    /** Locks the counts that reached their goal. */
    suspend fun completeReached(): Outcome<Unit> = counts.completeReached()
}
