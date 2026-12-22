package com.shivavashi.prana.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.database.SilenceEntity
import com.shivavashi.prana.domain.repository.SilenceRepository
import com.shivavashi.prana.model.SilenceSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/** [SilenceRepository] over the SQLDelight database. */
class SilenceRepositoryImpl(database: PranaDatabase, private val dispatchers: DispatcherProvider) :
    SilenceRepository {

    private val queries = database.silenceQueries

    override fun observeSessions(): Flow<List<SilenceSession>> =
        queries.selectSessions().asFlow().mapToList(dispatchers.io).map { rows -> rows.map { it.toDomain() } }

    override suspend fun start(startedAt: Instant, day: LocalDate, plannedSeconds: Int): Outcome<Unit> =
        storageCatching {
            queries.startSession(startedAt.toEpochMilliseconds(), day.toString(), plannedSeconds.toLong())
        }

    override suspend fun addTap(id: Long, second: Int): Outcome<Unit> =
        storageCatching { queries.addTap(second.toString(), id) }

    override suspend fun end(id: Long, actualSeconds: Int): Outcome<Unit> =
        storageCatching { queries.endSession(actualSeconds.toLong(), id) }

    override suspend fun save(id: Long, thoughts: Int, attempts: Int, note: String): Outcome<Unit> =
        storageCatching { queries.saveForm(thoughts.toLong(), attempts.toLong(), note, id) }

    override suspend fun delete(id: Long): Outcome<Unit> = storageCatching { queries.deleteSession(id) }

    private suspend inline fun storageCatching(crossinline block: () -> Unit): Outcome<Unit> =
        withContext(dispatchers.io) {
            @Suppress("TooGenericExceptionCaught")
            try {
                block()
                Outcome.Success(Unit)
            } catch (error: Exception) {
                Outcome.Failure(AppError.Storage(error))
            }
        }
}

internal fun SilenceEntity.toDomain() = SilenceSession(
    id = id,
    startedAt = Instant.fromEpochMilliseconds(startedAt),
    day = LocalDate.parse(day),
    plannedSeconds = plannedSeconds.toInt(),
    actualSeconds = actualSeconds?.toInt(),
    thoughts = thoughts?.toInt(),
    attempts = attempts?.toInt(),
    note = note,
    taps = taps.split(' ').filter { it.isNotEmpty() }.map { it.toInt() },
)

internal fun SilenceSession.toEntity() = SilenceEntity(
    id = id,
    startedAt = startedAt.toEpochMilliseconds(),
    day = day.toString(),
    plannedSeconds = plannedSeconds.toLong(),
    actualSeconds = actualSeconds?.toLong(),
    thoughts = thoughts?.toLong(),
    attempts = attempts?.toLong(),
    note = note,
    taps = taps.joinToString(" "),
)
