package com.shivavashi.prana.feature.counter.list

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.usecase.CompleteReachedCountsUseCase
import com.shivavashi.prana.domain.usecase.CreateCountUseCase
import com.shivavashi.prana.domain.usecase.DeleteCountUseCase
import com.shivavashi.prana.domain.usecase.RenameCountUseCase
import com.shivavashi.prana.domain.usecase.ResetCountUseCase
import com.shivavashi.prana.domain.usecase.RestoreCountUseCase
import com.shivavashi.prana.domain.usecase.UndoResetCountUseCase
import com.shivavashi.prana.domain.usecase.UpdateCountSettingsUseCase
import com.shivavashi.prana.feature.counter.common.Undoable
import com.shivavashi.prana.feature.counter.common.defaultCountTitle
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.GroupProgress
import kotlinx.datetime.LocalDateTime

/** What the list and the group page can do to counts. */
class CountActions(
    private val createCount: CreateCountUseCase,
    private val renameCount: RenameCountUseCase,
    private val resetCount: ResetCountUseCase,
    private val undoResetCount: UndoResetCountUseCase,
    private val updateSettings: UpdateCountSettingsUseCase,
    private val deleteCount: DeleteCountUseCase,
    private val restoreCount: RestoreCountUseCase,
    private val completeReachedCounts: CompleteReachedCountsUseCase,
) {
    suspend fun apply(change: CountChange): Outcome<Unit> = when (change) {
        is CountListIntent.Rename -> renameCount(change.id, change.title)
        is CountListIntent.SaveCountSettings -> updateSettings(change.id, change.settings)
    }

    /**
     * Creates a count named after [now], unlike any of the [others], and returns its id. If it is for a [group], it is
     * put there and gets the group's daily pace as its goal.
     */
    suspend fun create(now: LocalDateTime, others: List<Count>, group: GroupProgress?): Outcome<Long> =
        createCount(defaultCountTitle(now, others.map { it.title }), group?.dailyPace, group?.group?.id)

    suspend fun delete(count: Count): Outcome<Unit> = deleteCount(count.id)

    suspend fun reset(count: Count): Outcome<Unit> = resetCount(count.id)

    /** Undoes [delete] or [reset]. */
    suspend fun undo(undoable: Undoable): Outcome<Unit> = when (undoable) {
        is Undoable.Deleted -> restoreCount(undoable.count)
        is Undoable.Reset -> undoResetCount(undoable.count.id, undoable.count.done)
    }

    /** Locks the counts that reached their goal. */
    suspend fun completeReached(): Outcome<Unit> = completeReachedCounts()
}
