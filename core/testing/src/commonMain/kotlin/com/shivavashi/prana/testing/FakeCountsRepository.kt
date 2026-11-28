package com.shivavashi.prana.testing

import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.CountsRepository
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.CounterViewMode
import com.shivavashi.prana.model.JapaCount
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Instant

/**
 * In-memory [CountsRepository] for tests — a real fake, not a mock (Section 9).
 * Set [failWrites] to exercise error paths.
 */
@Suppress("TooManyFunctions") // one function per repository operation
class FakeCountsRepository(
    private val now: Instant = Instant.fromEpochMilliseconds(1_764_201_600_000),
) : CountsRepository {

    var failWrites: Boolean = false

    private val countsState = MutableStateFlow(emptyList<JapaCount>())
    private val settingsState = MutableStateFlow(CounterSettings())
    private var nextId = 1L

    val counts: List<JapaCount> get() = countsState.value

    override fun observeCounts(): Flow<List<JapaCount>> = countsState.asStateFlow()

    override fun observeCount(id: Long): Flow<JapaCount?> = countsState.map { list -> list.find { it.id == id } }

    override fun observeSettings(): Flow<CounterSettings> = settingsState.asStateFlow()

    override suspend fun create(title: String, goal: Int?): Outcome<Long> {
        if (failWrites) return Outcome.Failure(AppError.Storage())
        val id = nextId++
        countsState.value += JapaCount(id, title, done = 0, goal = goal, startedAt = now)
        return Outcome.Success(id)
    }

    override suspend fun rename(id: Long, title: String) = update(id) { it.copy(title = title) }

    override suspend fun adjust(
        id: Long,
        delta: Int,
    ) = update(id) { if (it.isCompleted) it else it.copy(done = (it.done + delta).coerceAtLeast(0)) }

    override suspend fun setDone(id: Long, done: Int) =
        update(id) { if (it.isCompleted) it else it.copy(done = done.coerceAtLeast(0)) }

    override suspend fun completeReached(): Outcome<Unit> = write {
        countsState.value = countsState.value.map {
            if (!it.isCompleted && it.isGoalReached && (it.goal ?: 0) > 0) it.copy(completedAt = now) else it
        }
    }

    override suspend fun updateCountSettings(
        id: Long,
        goal: Int?,
        view: CounterViewMode?,
        sound: Boolean?,
        haptics: Boolean?,
    ) = update(id) { it.copy(goal = goal, view = view, sound = sound, haptics = haptics) }

    override suspend fun delete(id: Long): Outcome<Unit> = write {
        countsState.value = countsState.value.filterNot { it.id == id }
    }

    override suspend fun restore(count: JapaCount): Outcome<Unit> = write {
        countsState.value = countsState.value.filterNot { it.id == count.id } + count
    }

    override suspend fun updateSettings(settings: CounterSettings): Outcome<Unit> = write {
        settingsState.value = settings
    }

    private fun update(id: Long, transform: (JapaCount) -> JapaCount): Outcome<Unit> = write {
        countsState.value = countsState.value.map { if (it.id == id) transform(it) else it }
    }

    private inline fun write(block: () -> Unit): Outcome<Unit> {
        if (failWrites) return Outcome.Failure(AppError.Storage())
        block()
        return Outcome.Success(Unit)
    }
}
