package com.shivavashi.prana.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.database.SankalpaEntity
import com.shivavashi.prana.domain.repository.VowsRepository
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

/** [VowsRepository] over the SQLDelight database. */
class VowsRepositoryImpl(private val database: PranaDatabase, private val dispatchers: DispatcherProvider) :
    VowsRepository {

    private val vows = database.sankalpaQueries

    override fun observeVows(): Flow<List<Vow>> = vows.selectVows()
        .asFlow()
        .mapToList(dispatchers.io)
        .map { rows -> rows.map { it.toDomain() } }

    override suspend fun create(vow: Vow): Outcome<Long> = storageCatching {
        vows.transactionWithResult {
            vows.insertVow(
                countId = vow.countId,
                countTitle = vow.countTitle,
                intention = vow.intention,
                dailyAmount = vow.dailyAmount.toLong(),
                lengthDays = vow.lengthDays.toLong(),
                startDay = vow.startDay.toString(),
                restartOnMiss = vow.restartOnMiss.toLong(),
                groupId = vow.groupId,
            )
            database.japaCountQueries.lastInsertId().executeAsOne()
        }
    }

    override suspend fun close(vow: Vow): Outcome<Unit> = storageCatching {
        vows.closeVow(
            status = vow.status.name,
            closedDay = vow.closedDay?.toString(),
            keptDays = vow.keptDays.toLong(),
            missedDays = vow.missedDays.toLong(),
            id = vow.id,
        )
    }

    override suspend fun delete(id: Long): Outcome<Unit> = storageCatching { vows.deleteVow(id) }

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

internal fun SankalpaEntity.toDomain() = Vow(
    id = id,
    countId = countId,
    countTitle = countTitle,
    intention = intention,
    dailyAmount = dailyAmount.toInt(),
    lengthDays = lengthDays.toInt(),
    startDay = LocalDate.parse(startDay),
    restartOnMiss = restartOnMiss != 0L,
    status = VowStatus.valueOf(status),
    closedDay = closedDay?.let(LocalDate::parse),
    keptDays = keptDays.toInt(),
    missedDays = missedDays.toInt(),
    groupId = groupId,
)

internal fun Vow.toEntity() = SankalpaEntity(
    id = id,
    countId = countId,
    countTitle = countTitle,
    intention = intention,
    dailyAmount = dailyAmount.toLong(),
    lengthDays = lengthDays.toLong(),
    startDay = startDay.toString(),
    restartOnMiss = restartOnMiss.toLong(),
    status = status.name,
    closedDay = closedDay?.toString(),
    keptDays = keptDays.toLong(),
    missedDays = missedDays.toLong(),
    groupId = groupId,
)
