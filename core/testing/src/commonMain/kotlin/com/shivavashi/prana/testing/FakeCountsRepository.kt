package com.shivavashi.prana.testing

import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.CountsRepository
import com.shivavashi.prana.model.AllJapa
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.CountChange
import com.shivavashi.prana.model.CountSettings
import com.shivavashi.prana.model.DayTotal
import com.shivavashi.prana.model.DeletedCount
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/**
 * In-memory [CountsRepository] for tests — a real fake, not a mock.
 * Set [failWrites] to exercise error paths.
 */
class FakeCountsRepository(private val now: Instant = Instant.fromEpochMilliseconds(1_764_201_600_000)) :
    CountsRepository {

    var failWrites: Boolean = false

    private val countsState = MutableStateFlow(emptyList<Count>())
    private var nextId = 1L

    /** Recorded japa per day for each count; set directly by tests. */
    val dailyTotals = MutableStateFlow(emptyMap<Long, List<DayTotal>>())

    val counts: List<Count> get() = countsState.value

    override fun observeCounts(): Flow<List<Count>> = countsState.asStateFlow()

    override fun observeCount(id: Long): Flow<Count?> = countsState.map { list -> list.find { it.id == id } }

    override fun observeDailyTotals(countId: Long): Flow<List<DayTotal>> = dailyTotals.map { it[countId].orEmpty() }

    private val lastCounted = MutableStateFlow<Long?>(null)

    override fun observeLastCounted(): Flow<Count?> = combine(countsState, lastCounted) { list, id ->
        list.find { it.id == id && !it.isCompleted }
    }

    override fun observeTotalOf(day: LocalDate): Flow<Long> = dailyTotals.map { totals ->
        totals.values.flatten().filter { it.day == day }.sumOf { it.amount.toLong() }
    }

    override fun observeAllJapa(): Flow<AllJapa> = dailyTotals.map { totals ->
        val days = totals.values.flatten().groupBy { it.day }.toList().sortedBy { (day, _) -> day }
            .map { (day, all) -> DayTotal(day, all.sumOf { it.amount }) }
        AllJapa(days.sumOf { it.amount.toLong() }, days)
    }

    /** What was deleted; set directly by tests for counts without a name. */
    val deleted = MutableStateFlow(emptyList<DeletedCount>())

    override fun observeDeleted(): Flow<List<DeletedCount>> = deleted.asStateFlow()

    /** Puts a new count in a group; set by [FakeGroupsRepository], which holds the memberships. */
    internal var enroll: (groupId: Long, countId: Long) -> Unit = { _, _ -> error("No groups repository") }

    override suspend fun create(title: String, goal: Int?, groupId: Long?): Outcome<Long> {
        if (failWrites) return Outcome.Failure(AppError.Storage())
        val id = nextId++
        countsState.value += Count(id, title, done = 0, goal = goal, startedAt = now)
        if (groupId != null) enroll(groupId, id)
        return Outcome.Success(id)
    }

    override suspend fun rename(id: Long, title: String) = update(id) { it.copy(title = title) }

    override suspend fun adjust(id: Long, delta: Int): Outcome<CountChange?> = write {
        val before = counts.find { it.id == id }
        update(id) { if (it.isCompleted) it else it.copy(done = (it.done + delta).coerceAtLeast(0)) }
        if (delta > 0) lastCounted.value = id
        before?.let { CountChange(it.done, counts.first { count -> count.id == id }.done, it.goal) }
    }

    override suspend fun setDone(id: Long, done: Int) =
        update(id) { if (it.isCompleted) it else it.copy(done = done.coerceAtLeast(0)) }

    override suspend fun reset(id: Long) = update(id) { if (it.isCompleted) it else it.copy(done = 0) }

    override suspend fun undoReset(id: Long, done: Int) = update(id) { it.copy(done = it.done + done) }

    override suspend fun completeReached(): Outcome<Unit> = write {
        countsState.value = countsState.value.map {
            if (!it.isCompleted && it.isGoalReached && (it.goal ?: 0) > 0) it.copy(completedAt = now) else it
        }
    }

    override suspend fun updateCountSettings(id: Long, settings: CountSettings) = update(id) {
        it.copy(
            goal = settings.goal,
            view = settings.view,
            sound = settings.sound,
            haptics = settings.haptics,
            completedAt = it.completedAt.takeIf { _ -> settings.goal?.let { goal -> goal <= it.done } == true },
        )
    }

    override suspend fun delete(id: Long): Outcome<Unit> = write {
        deleted.value = counts.filter { it.id == id }.map { DeletedCount(it, deletedAt = now) } + deleted.value
        countsState.value = countsState.value.filterNot { it.id == id }
    }

    override suspend fun restore(count: Count): Outcome<Unit> = write {
        countsState.value = countsState.value.filterNot { it.id == count.id } + count
        deleted.value = deleted.value.filterNot { it.count.id == count.id }
    }

    override suspend fun bringBack(id: Long, title: String): Outcome<Unit> = write {
        val found = deleted.value.filter { it.count.id == id }
        countsState.value += found.map { if (it.hasName) it.count else it.count.copy(title = title) }
        deleted.value -= found.toSet()
    }

    /** Also for [FakeGroupsRepository], whose reset changes counts. */
    internal fun update(id: Long, transform: (Count) -> Count): Outcome<Unit> = write {
        countsState.value = countsState.value.map { if (it.id == id) transform(it) else it }
    }

    private inline fun <T> write(block: () -> T): Outcome<T> {
        if (failWrites) return Outcome.Failure(AppError.Storage())
        return Outcome.Success(block())
    }
}
