package com.shivavashi.prana.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.CounterSettingsEntity
import com.shivavashi.prana.database.JapaCountEntity
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.domain.repository.CountsRepository
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.CounterViewMode
import com.shivavashi.prana.model.DayTotal
import com.shivavashi.prana.model.SortField
import com.shivavashi.prana.model.SortOption
import com.shivavashi.prana.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Local-first [CountsRepository]: the device DB is the source of truth, reads
 * are reactive SQLDelight flows, and storage failures become [AppError.Storage].
 */
@Suppress("TooManyFunctions") // one function per repository operation
class CountsRepositoryImpl(
    database: PranaDatabase,
    private val dispatchers: DispatcherProvider,
    private val clock: Clock = Clock.System,
    // A provider, not a value: the zone can change while the process is alive.
    private val timeZone: () -> TimeZone = { TimeZone.currentSystemDefault() },
) : CountsRepository {

    private val counts = database.japaCountQueries
    private val settings = database.counterSettingsQueries

    override fun observeCounts(): Flow<List<Count>> = counts.selectAll()
        .asFlow()
        .mapToList(dispatchers.io)
        .map { rows -> rows.map { it.toDomain() } }

    override fun observeCount(id: Long): Flow<Count?> = counts.selectById(id)
        .asFlow()
        .mapToOneOrNull(dispatchers.io)
        .map { it?.toDomain() }

    override fun observeSettings(): Flow<CounterSettings> = settings.selectSettings()
        .asFlow()
        .mapToOneOrNull(dispatchers.io)
        .map { it?.toDomain() ?: CounterSettings() }

    override fun observeDailyTotals(countId: Long): Flow<List<DayTotal>> = counts.dailyForCount(countId)
        .asFlow()
        .mapToList(dispatchers.io)
        .map { rows -> rows.map { DayTotal(LocalDate.parse(it.day), it.amount.toInt()) } }

    override suspend fun create(title: String, goal: Int?): Outcome<Long> = storageCatching {
        counts.transactionWithResult {
            counts.insertCount(title, goal?.toLong(), clock.now().toEpochMilliseconds())
            counts.lastInsertId().executeAsOne()
        }
    }

    override suspend fun rename(id: Long, title: String): Outcome<Unit> = storageCatching { counts.rename(title, id) }

    override suspend fun adjust(id: Long, delta: Int) = storageCatching {
        recordingDaily(id, record = true) { counts.adjust(delta.toLong(), id) }
    }

    // A reset to 0 isn't japa done that day, so it doesn't touch the daily history.
    override suspend fun setDone(id: Long, done: Int) = storageCatching {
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

    override suspend fun updateCountSettings(
        id: Long,
        goal: Int?,
        view: CounterViewMode?,
        sound: Boolean?,
        haptics: Boolean?,
    ): Outcome<Unit> = storageCatching {
        counts.updateCountSettings(
            goal = goal?.toLong(),
            viewMode = view?.name,
            sound = sound?.toLong(),
            haptics = haptics?.toLong(),
            id = id,
        )
    }

    override suspend fun completeReached(): Outcome<Unit> = storageCatching {
        counts.completeReached(clock.now().toEpochMilliseconds())
    }

    override suspend fun delete(id: Long): Outcome<Unit> = storageCatching { counts.deleteById(id) }

    override suspend fun restore(count: Count): Outcome<Unit> =
        storageCatching { counts.restoreCount(count.toEntity()) }

    override suspend fun updateSettings(settings: CounterSettings): Outcome<Unit> = storageCatching {
        this.settings.upsertSettings(
            defaultView = settings.defaultView.name,
            sound = settings.sound.toLong(),
            haptics = settings.haptics.toLong(),
            sortField = settings.sort.field.name,
            sortDescending = settings.sort.descending.toLong(),
            themeMode = settings.theme.name,
            keepScreenOn = settings.keepScreenOn.toLong(),
            volumeKeys = settings.volumeKeys.toLong(),
        )
    }

    private suspend inline fun <T> storageCatching(crossinline block: () -> T): Outcome<T> =
        withContext(dispatchers.io) {
            @Suppress("TooGenericExceptionCaught")
            try {
                Outcome.Success(block())
            } catch (error: Exception) {
                Outcome.Failure(AppError.Storage(error))
            }
        }
}

internal fun Boolean.toLong(): Long = if (this) 1L else 0L

private inline fun <reified E : Enum<E>> enumOrNull(name: String?): E? =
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
