package com.shivavashi.prana.data.repository

import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.CounterSettingsEntity
import com.shivavashi.prana.database.JapaCountEntity
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.domain.repository.CountsRepository
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.CountSettings
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.CounterViewMode
import com.shivavashi.prana.model.DayTotal
import com.shivavashi.prana.model.SortField
import com.shivavashi.prana.model.SortOption
import com.shivavashi.prana.model.ThemeMode
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Local-first [CountsRepository]: the device DB is the source of truth, reads
 * are reactive SQLDelight flows, and storage failures become [AppError.Storage]; see [StorageAccess].
 */
@Suppress("TooManyFunctions") // one function per repository operation
class CountsRepositoryImpl(
    database: PranaDatabase,
    private val storage: StorageAccess,
    private val clock: Clock,
    // A provider, not a value: the zone can change while the process is alive.
    private val timeZone: () -> TimeZone = { TimeZone.currentSystemDefault() },
) : CountsRepository {

    private val counts = database.japaCountQueries
    private val groups = database.japaGroupQueries
    private val settings = database.counterSettingsQueries

    /** Gives waiting changes their turn in the order they were made, which IO threads alone wouldn't. */
    private val settingsChanges = Mutex()

    override fun observeCounts(): Flow<List<Count>> = storage.observeList(counts.selectAll()) { it.toDomain() }

    override fun observeCount(id: Long): Flow<Count?> = storage.observeOne(counts.selectById(id)) { it?.toDomain() }

    override fun observeSettings(): Flow<CounterSettings> =
        storage.observeOne(settings.selectSettings()) { it.orDefaults() }

    override fun observeDailyTotals(countId: Long): Flow<List<DayTotal>> =
        storage.observeList(counts.dailyForCount(countId)) { DayTotal(LocalDate.parse(it.day), it.amount.toInt()) }

    override suspend fun create(title: String, goal: Int?, groupId: Long?): Outcome<Long> = storage.catching {
        counts.transactionWithResult {
            counts.insertCount(title, goal?.toLong(), clock.now().toEpochMilliseconds())
            val id = counts.lastInsertId().executeAsOne()
            if (groupId != null) groups.enroll(groupId, id)
            id
        }
    }

    override suspend fun rename(id: Long, title: String): Outcome<Unit> = storage.catching { counts.rename(title, id) }

    override suspend fun adjust(id: Long, delta: Int) = storage.catching {
        recordingDaily(id, record = true) { counts.adjust(delta.toLong(), id) }
    }

    // A reset to 0 isn't japa done that day, so it doesn't touch the daily history.
    override suspend fun setDone(id: Long, done: Int) = storage.catching {
        recordingDaily(id, record = done > 0) { counts.setDone(done.toLong(), id) }
    }

    /** Runs [write] and adds the change in done to today's total for the count. */
    private fun recordingDaily(id: Long, record: Boolean, write: () -> Unit) = counts.transaction {
        val before = counts.doneOf(id).executeAsOneOrNull()
        write()
        val change = (counts.doneOf(id).executeAsOneOrNull() ?: before)?.minus(before ?: 0L) ?: 0L
        if (record && change != 0L) {
            val day = clock.now().toLocalDateTime(timeZone()).date.toString()
            counts.ensureDaily(id, day)
            counts.addDaily(change, id, day)
        }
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

    override suspend fun delete(id: Long): Outcome<Unit> = storage.catching { counts.deleteById(id) }

    override suspend fun restore(count: Count): Outcome<Unit> =
        storage.catching { counts.restoreCount(count.toEntity()) }

    // Not cancellable: leaving the page must not drop a change that is waiting for the one before it.
    override suspend fun updateSettings(change: (CounterSettings) -> CounterSettings): Outcome<Unit> =
        withContext(NonCancellable) {
            settingsChanges.withLock {
                storage.catching {
                    settings.transaction { write(change(settings.selectSettings().executeAsOneOrNull().orDefaults())) }
                }
            }
        }

    private fun write(changed: CounterSettings) {
        settings.upsertSettings(
            defaultView = changed.defaultView.name,
            sound = changed.sound.toLong(),
            haptics = changed.haptics.toLong(),
            sortField = changed.sort.field.name,
            sortDescending = changed.sort.descending.toLong(),
            themeMode = changed.theme.name,
            keepScreenOn = changed.keepScreenOn.toLong(),
            volumeKeys = changed.volumeKeys.toLong(),
        )
    }
}

/** There is no row until a setting is changed. */
private fun CounterSettingsEntity?.orDefaults(): CounterSettings = this?.toDomain() ?: CounterSettings()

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

internal fun CounterSettingsEntity.toDomain() = CounterSettings(
    defaultView = enumOrNull<CounterViewMode>(defaultView) ?: CounterViewMode.BIG_PLUS,
    sound = sound != 0L,
    haptics = haptics != 0L,
    sort = SortOption(
        field = enumOrNull<SortField>(sortField) ?: SortField.STARTED,
        descending = sortDescending != 0L,
    ),
    theme = enumOrNull<ThemeMode>(themeMode) ?: ThemeMode.SYSTEM,
    keepScreenOn = keepScreenOn != 0L,
    volumeKeys = volumeKeys != 0L,
)
