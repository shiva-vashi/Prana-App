package com.shivavashi.prana.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.data.mapper.toDomain
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.domain.repository.CounterRepository
import com.shivavashi.prana.model.Goal
import com.shivavashi.prana.model.JapaSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

/**
 * Local-first [CounterRepository]. The device DB is the source of truth; reads
 * are reactive SQLDelight flows, writes wrap storage failures into [AppError]
 * (Section 8). Increment clamps at the daily target, decrement clamps at zero.
 */
class CounterRepositoryImpl(
    private val database: PranaDatabase,
    private val dispatchers: DispatcherProvider,
) : CounterRepository {

    private val queries = database.japaSessionQueries
    private val goalQueries = database.goalQueries

    override fun observeToday(): Flow<JapaSession> {
        val today = today()
        return queries.selectByDate(today.toString())
            .asFlow()
            .mapToOneOrNull(dispatchers.io)
            .map { entity -> entity?.toDomain() ?: JapaSession(today, count = 0) }
    }

    override fun observeHistory(): Flow<List<JapaSession>> = queries.selectAll()
        .asFlow()
        .mapToList(dispatchers.io)
        .map { rows -> rows.map { it.toDomain() } }

    override fun observeGoal(): Flow<Goal> = goalQueries.selectGoal()
        .asFlow()
        .mapToOneOrNull(dispatchers.io)
        .map { row ->
            if (row == null) Goal() else Goal(row.dailyTarget.toInt(), row.totalDays.toInt())
        }

    override suspend fun increment(): Outcome<Unit> = storageCatching {
        val date = today().toString()
        val dailyTarget = goalQueries.selectGoal().executeAsOneOrNull()?.dailyTarget
            ?: Goal.DEFAULT_DAILY_TARGET.toLong()
        queries.transaction {
            queries.ensureRow(date)
            queries.incrementForDate(maxCount = dailyTarget, date = date)
        }
    }

    override suspend fun decrement(): Outcome<Unit> = storageCatching {
        val date = today().toString()
        queries.transaction {
            queries.ensureRow(date)
            queries.decrementForDate(date)
        }
    }

    override suspend fun reset(): Outcome<Unit> = storageCatching { queries.resetForDate(today().toString()) }

    override suspend fun setCount(count: Int): Outcome<Unit> = storageCatching {
        val dailyTarget = goalQueries.selectGoal().executeAsOneOrNull()?.dailyTarget
            ?: Goal.DEFAULT_DAILY_TARGET.toLong()
        val clamped = count.toLong().coerceIn(0L, dailyTarget)
        queries.setCountForDate(date = today().toString(), count = clamped)
    }

    override suspend fun setGoal(dailyTarget: Int, totalDays: Int): Outcome<Unit> =
        storageCatching { goalQueries.upsertGoal(dailyTarget.toLong(), totalDays.toLong()) }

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

private fun today(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())
