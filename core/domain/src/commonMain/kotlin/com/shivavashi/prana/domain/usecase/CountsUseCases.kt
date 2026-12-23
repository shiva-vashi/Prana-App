package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.CountsRepository
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.CountChange
import com.shivavashi.prana.model.CountSettings
import kotlinx.coroutines.flow.Flow

// One action per use case: presentation depends on intentions, not on the repository directly.

class ObserveCountUseCase(private val repository: CountsRepository) {
    operator fun invoke(id: Long): Flow<Count?> = repository.observeCount(id)
}

class ObserveLastCountUseCase(private val repository: CountsRepository) {
    /** The count last added to; null once it is deleted or locked. */
    operator fun invoke(): Flow<Count?> = repository.observeLastCounted()
}

class CreateCountUseCase(private val repository: CountsRepository) {
    /** With [groupId] the count is in that group from the start. */
    suspend operator fun invoke(title: String, goal: Int?, groupId: Long? = null): Outcome<Long> =
        repository.create(title.trim(), goal?.takeIf { it > 0 }, groupId)
}

class RenameCountUseCase(private val repository: CountsRepository) {
    suspend operator fun invoke(id: Long, title: String): Outcome<Unit> = repository.rename(id, title.trim())
}

class AdjustCountUseCase(private val repository: CountsRepository) {
    /** What this changed, or null once the count is deleted. */
    suspend operator fun invoke(id: Long, delta: Int): Outcome<CountChange?> = repository.adjust(id, delta)
}

class SetDoneUseCase(private val repository: CountsRepository) {
    suspend operator fun invoke(id: Long, done: Int): Outcome<Unit> = repository.setDone(id, done)
}

class ResetCountUseCase(private val repository: CountsRepository) {
    suspend operator fun invoke(id: Long): Outcome<Unit> = repository.reset(id)
}

class UndoResetCountUseCase(private val repository: CountsRepository) {
    /** [done] is what the count had before the reset. */
    suspend operator fun invoke(id: Long, done: Int): Outcome<Unit> = repository.undoReset(id, done)
}

class UpdateCountSettingsUseCase(private val repository: CountsRepository) {
    suspend operator fun invoke(id: Long, settings: CountSettings): Outcome<Unit> =
        repository.updateCountSettings(id, settings.copy(goal = settings.goal?.takeIf { it > 0 }))
}

/** Run when the user is back on the list: counts that reached their goal become completed (locked). */
class CompleteReachedCountsUseCase(private val repository: CountsRepository) {
    suspend operator fun invoke(): Outcome<Unit> = repository.completeReached()
}

class DeleteCountUseCase(private val repository: CountsRepository) {
    suspend operator fun invoke(id: Long): Outcome<Unit> = repository.delete(id)
}

class RestoreCountUseCase(private val repository: CountsRepository) {
    suspend operator fun invoke(count: Count): Outcome<Unit> = repository.restore(count)
}
