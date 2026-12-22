package com.shivavashi.prana.feature.counter.list

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.usecase.CompleteReachedCountsUseCase
import com.shivavashi.prana.domain.usecase.CreateCountUseCase
import com.shivavashi.prana.domain.usecase.DeleteCountUseCase
import com.shivavashi.prana.domain.usecase.RenameCountUseCase
import com.shivavashi.prana.domain.usecase.ResetCountUseCase
import com.shivavashi.prana.domain.usecase.RestoreCountUseCase
import com.shivavashi.prana.domain.usecase.UpdateCountSettingsUseCase
import com.shivavashi.prana.model.Count

/** What the list and the group page can do to counts. */
class CountActions(
    private val createCount: CreateCountUseCase,
    private val renameCount: RenameCountUseCase,
    private val resetCount: ResetCountUseCase,
    private val updateSettings: UpdateCountSettingsUseCase,
    private val deleteCount: DeleteCountUseCase,
    private val restoreCount: RestoreCountUseCase,
    private val completeReachedCounts: CompleteReachedCountsUseCase,
) {
    suspend fun apply(change: CountChange): Outcome<Unit> = when (change) {
        is CountListIntent.Rename -> renameCount(change.id, change.title)
        is CountListIntent.ConfirmReset -> resetCount(change.id)
        is CountListIntent.SaveCountSettings -> updateSettings(change.id, change.settings)
    }

    /** Creates a count, in the group [groupId] if given, and returns its id. */
    suspend fun create(title: String, goal: Int?, groupId: Long?): Outcome<Long> = createCount(title, goal, groupId)

    suspend fun delete(count: Count): Outcome<Unit> = deleteCount(count.id)

    /** Undoes [delete]. */
    suspend fun restore(count: Count): Outcome<Unit> = restoreCount(count)

    /** Locks the counts that reached their goal. */
    suspend fun completeReached(): Outcome<Unit> = completeReachedCounts()
}
