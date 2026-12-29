package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.CountsRepository
import com.shivavashi.prana.model.AllJapa
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.CountChange
import com.shivavashi.prana.model.CountSettings
import com.shivavashi.prana.model.DeletedCount
import kotlinx.coroutines.flow.Flow

/** What can be done with counts. The pages use this and not the repository, so that its rules always apply. */
class CountsUseCases(private val repository: CountsRepository) {

    fun observe(id: Long): Flow<Count?> = repository.observeCount(id)

    /** The count last added to; null once it is deleted or locked. */
    fun observeLast(): Flow<Count?> = repository.observeLastCounted()

    /** The japa of all counts together, deleted ones included. */
    fun observeAllJapa(): Flow<AllJapa> = repository.observeAllJapa()

    fun observeDeleted(): Flow<List<DeletedCount>> = repository.observeDeleted()

    /** With [groupId] the count is in that group from the start. */
    suspend fun create(title: String, goal: Int?, groupId: Long? = null): Outcome<Long> =
        repository.create(title.trim(), goal?.takeIf { it > 0 }, groupId)

    suspend fun rename(id: Long, title: String): Outcome<Unit> = repository.rename(id, title.trim())

    /** What this changed, or null once the count is deleted. */
    suspend fun adjust(id: Long, delta: Int): Outcome<CountChange?> = repository.adjust(id, delta)

    suspend fun setDone(id: Long, done: Int): Outcome<Unit> = repository.setDone(id, done)

    suspend fun reset(id: Long): Outcome<Unit> = repository.reset(id)

    /** [done] is what the count had before the reset. */
    suspend fun undoReset(id: Long, done: Int): Outcome<Unit> = repository.undoReset(id, done)

    suspend fun updateSettings(id: Long, settings: CountSettings): Outcome<Unit> =
        repository.updateCountSettings(id, settings.copy(goal = settings.goal?.takeIf { it > 0 }))

    /** Run when the user is back on the list: counts that reached their goal become completed (locked). */
    suspend fun completeReached(): Outcome<Unit> = repository.completeReached()

    suspend fun delete(id: Long): Outcome<Unit> = repository.delete(id)

    suspend fun restore(count: Count): Outcome<Unit> = repository.restore(count)

    /** [title] is for a count whose own name wasn't kept. */
    suspend fun bringBack(id: Long, title: String): Outcome<Unit> = repository.bringBack(id, title)
}
