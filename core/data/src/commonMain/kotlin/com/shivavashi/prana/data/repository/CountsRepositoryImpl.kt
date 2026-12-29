package com.shivavashi.prana.data.repository

import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.DeletedCountEntity
import com.shivavashi.prana.database.JapaCountEntity
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.domain.repository.CountsRepository
import com.shivavashi.prana.domain.usecase.TimeZoneProvider
import com.shivavashi.prana.model.AllJapa
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.CountChange
import com.shivavashi.prana.model.CountSettings
import com.shivavashi.prana.model.CounterViewMode
import com.shivavashi.prana.model.DayTotal
import com.shivavashi.prana.model.DeletedCount
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Local-first [CountsRepository]: the device DB is the source of truth, reads
 * are reactive SQLDelight flows, and storage failures become [AppError.Storage]; see [StorageAccess].
 */
class CountsRepositoryImpl(
    database: PranaDatabase,
    private val storage: StorageAccess,
    private val clock: Clock,
    private val timeZone: TimeZoneProvider,
) : CountsRepository {

    private val counts = database.japaCountQueries
    private val groups = database.japaGroupQueries
    private val lotus = database.lotusQueries

    override fun observeCounts(): Flow<List<Count>> = storage.observeList(counts.selectAll()) { it.toDomain() }

    override fun observeCount(id: Long): Flow<Count?> = storage.observeOne(counts.selectById(id)) { it?.toDomain() }

    override fun observeDailyTotals(countId: Long): Flow<List<DayTotal>> =
        storage.observeList(counts.dailyForCount(countId)) { DayTotal(LocalDate.parse(it.day), it.amount.toInt()) }

    override fun observeLastCounted(): Flow<Count?> = storage.observeOne(counts.selectLastCounted()) { it?.toDomain() }

    override fun observeTotalOf(day: LocalDate): Flow<Long> =
        storage.observeOne(counts.totalOfDay(day.toString())) { it ?: 0L }

    override fun observeAllJapa(): Flow<AllJapa> =
        storage.observeAll(listOf(counts.dailyForAll(), lotus.recordedJapa())) {
            counts.transactionWithResult {
                AllJapa(
                    total = lotus.recordedJapa().executeAsOne(),
                    days = counts.dailyForAll().executeAsList()
                        .map { DayTotal(LocalDate.parse(it.day), it.total.toInt()) },
                )
            }
        }

    override fun observeDeleted(): Flow<List<DeletedCount>> =
        storage.observeList(counts.selectDeleted()) { it.toDomain() }

    override suspend fun create(title: String, goal: Int?, groupId: Long?): Outcome<Long> = storage.catching {
        counts.transactionWithResult {
            counts.insertCount(title, goal?.toLong(), clock.now().toEpochMilliseconds())
            val id = counts.lastInsertId().executeAsOne()
            if (groupId != null) groups.enroll(groupId, id)
            id
        }
    }

    override suspend fun rename(id: Long, title: String): Outcome<Unit> = storage.catching { counts.rename(title, id) }

    override suspend fun adjust(id: Long, delta: Int): Outcome<CountChange?> = storage.catching {
        recordingDaily(id) {
            counts.adjust(delta.toLong(), id)
            // Undoing isn't counting on.
            if (delta > 0) counts.setLastCounted(id)
        }
    }

    override suspend fun setDone(id: Long, done: Int): Outcome<Unit> = storage.catching {
        recordingDaily(id) { counts.setDone(done.toLong(), id) }
    }

    override suspend fun reset(id: Long): Outcome<Unit> = storage.catching { counts.setDone(0, id) }

    override suspend fun undoReset(id: Long, done: Int): Outcome<Unit> =
        storage.catching { counts.undoReset(done.toLong(), id) }

    /** Runs [write], adds the change in done to today's total for the count and returns it; null without the count. */
    fun recordingDaily(id: Long, write: () -> Unit): CountChange? = counts.transactionWithResult {
        val before = counts.selectById(id).executeAsOneOrNull()
        write()
        if (before == null) return@transactionWithResult null
        val after = counts.doneOf(id).executeAsOne()
        if (after != before.done) {
            val day = clock.now().toLocalDateTime(timeZone.current()).date.toString()
            counts.ensureDaily(id, day)
            counts.addDaily(after - before.done, id, day)
        }
        CountChange(before.done.toInt(), after.toInt(), before.goal?.toInt())
    }

    override suspend fun updateCountSettings(id: Long, settings: CountSettings): Outcome<Unit> = storage.catching {
        counts.updateCountSettings(
            goal = settings.goal?.toLong(),
            viewMode = settings.view?.name,
            sound = settings.sound?.toLong(),
            haptics = settings.haptics?.toLong(),
            id = id,
        )
    }

    override suspend fun completeReached(): Outcome<Unit> = storage.catching {
        counts.completeReached(clock.now().toEpochMilliseconds())
    }

    override suspend fun delete(id: Long): Outcome<Unit> = storage.catching {
        counts.transaction {
            counts.keepDeleted(now = clock.now().toEpochMilliseconds(), id = id)
            counts.deleteById(id)
        }
    }

    override suspend fun restore(count: Count): Outcome<Unit> = storage.catching {
        counts.transaction {
            counts.restoreCount(count.toEntity())
            counts.forgetDeleted(count.id)
        }
    }

    override suspend fun bringBack(id: Long, title: String): Outcome<Unit> = storage.catching {
        counts.transaction {
            val deleted = counts.selectDeletedById(id).executeAsOneOrNull() ?: return@transaction
            val hasName = deleted.deletedAt != null
            counts.restoreCount(deleted.toCountEntity(title = if (hasName) deleted.title else title))
            counts.forgetDeleted(id)
        }
    }
}

internal fun Boolean.toLong(): Long = if (this) 1L else 0L

/** The entry called [name]; null for a name this version of the app doesn't know. */
internal inline fun <reified E : Enum<E>> enumOrNull(name: String?): E? =
    name?.let { n -> enumValues<E>().firstOrNull { it.name == n } }

internal fun JapaCountEntity.toDomain() = Count(
    id = id,
    title = title,
    done = done.toInt(),
    goal = goal?.toInt(),
    startedAt = Instant.fromEpochMilliseconds(startedAt),
    view = enumOrNull<CounterViewMode>(viewMode),
    sound = sound?.let { it != 0L },
    haptics = haptics?.let { it != 0L },
    completedAt = completedAt?.let(Instant::fromEpochMilliseconds),
)

internal fun Count.toEntity() = JapaCountEntity(
    id = id,
    title = title,
    done = done.toLong(),
    goal = goal?.toLong(),
    startedAt = startedAt.toEpochMilliseconds(),
    viewMode = view?.name,
    sound = sound?.toLong(),
    haptics = haptics?.toLong(),
    completedAt = completedAt?.toEpochMilliseconds(),
)

/** The count as it was, with another [title] if it has none. A new column has to be added here to compile. */
internal fun DeletedCountEntity.toCountEntity(title: String = this.title) =
    JapaCountEntity(id, title, done, goal, startedAt, viewMode, sound, haptics, completedAt)

internal fun DeletedCountEntity.toDomain() = DeletedCount(
    count = toCountEntity().toDomain(),
    deletedAt = deletedAt?.let(Instant::fromEpochMilliseconds),
)

internal fun DeletedCount.toEntity() = with(count.toEntity()) {
    DeletedCountEntity(
        id,
        title,
        done,
        goal,
        startedAt,
        viewMode,
        sound,
        haptics,
        completedAt,
        deletedAt?.toEpochMilliseconds(),
    )
}
