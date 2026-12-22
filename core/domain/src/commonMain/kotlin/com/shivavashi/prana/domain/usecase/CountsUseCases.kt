package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.CountsRepository
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.CountSettings
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.sortedBy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * One action per use case (Section 7): presentation depends on intentions,
 * not on the repository directly.
 */
class ObserveSortedCountsUseCase(private val repository: CountsRepository) {
    /** Counts ordered by the remembered sort option. */
    operator fun invoke(): Flow<List<Count>> =
        combine(repository.observeCounts(), repository.observeSettings()) { counts, settings ->
            counts.sortedBy(settings.sort)
        }
}

class ObserveCountUseCase(private val repository: CountsRepository) {
    operator fun invoke(id: Long): Flow<Count?> = repository.observeCount(id)
}

class ObserveCounterSettingsUseCase(private val repository: CountsRepository) {
    operator fun invoke(): Flow<CounterSettings> = repository.observeSettings()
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
    suspend operator fun invoke(id: Long, delta: Int): Outcome<Unit> = repository.adjust(id, delta)
}

class SetDoneUseCase(private val repository: CountsRepository) {
    suspend operator fun invoke(id: Long, done: Int): Outcome<Unit> = repository.setDone(id, done)
}

class ResetCountUseCase(private val repository: CountsRepository) {
    suspend operator fun invoke(id: Long): Outcome<Unit> = repository.setDone(id, 0)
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

class UpdateCounterSettingsUseCase(private val repository: CountsRepository) {
    suspend operator fun invoke(change: (CounterSettings) -> CounterSettings): Outcome<Unit> =
        repository.updateSettings(change)
}
