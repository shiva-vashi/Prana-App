package com.shivavashi.prana.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.database.SankalpaActionEntity
import com.shivavashi.prana.database.SankalpaEntity
import com.shivavashi.prana.database.SankalpaTickEntity
import com.shivavashi.prana.domain.repository.VowsRepository
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

/** [VowsRepository] over the SQLDelight database. */
class VowsRepositoryImpl(private val database: PranaDatabase, private val dispatchers: DispatcherProvider) :
    VowsRepository {

    private val vows = database.sankalpaQueries

    override fun observeVows(): Flow<List<Vow>> = combine(
        vows.selectVows().asFlow().mapToList(dispatchers.io),
        vows.selectActions().asFlow().mapToList(dispatchers.io),
        vows.selectTicks().asFlow().mapToList(dispatchers.io),
        ::toVows,
    )

    override suspend fun create(vow: Vow): Outcome<Long> = storageCatching {
        vows.transactionWithResult {
            vows.insertVow(
                name = vow.name,
                intention = vow.intention,
                lengthDays = vow.lengthDays.toLong(),
                startDay = vow.startDay.toString(),
                restartOnMiss = vow.restartOnMiss.toLong(),
            )
            val id = database.japaCountQueries.lastInsertId().executeAsOne()
            vow.copy(id = id).actionEntities().forEach(vows::insertAction)
            id
        }
    }

    override suspend fun setDone(id: Long, day: LocalDate, position: Int, isDone: Boolean): Outcome<Unit> =
        storageCatching {
            if (isDone) {
                vows.tick(day = day.toString(), position = position.toLong(), vowId = id)
            } else {
                vows.untick(vowId = id, day = day.toString(), position = position.toLong())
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

    override suspend fun delete(id: Long): Outcome<Unit> = storageCatching {
        vows.transaction {
            vows.deleteVow(id)
            vows.deleteActionsOfVow(id)
            vows.deleteTicksOfVow(id)
        }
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

/**
 * Puts the rows of the three tables together. While a new vow is being written its row can be here before its
 * actions; it is left out until they are, because a vow without actions would count as kept every day.
 */
internal fun toVows(
    rows: List<SankalpaEntity>,
    actions: List<SankalpaActionEntity>,
    ticks: List<SankalpaTickEntity>,
): List<Vow> {
    val actionsOf = actions.groupBy({ it.vowId }, { it.title })
    val ticksOf = ticks.groupBy { it.vowId }
    return rows.mapNotNull { row ->
        val titles = actionsOf[row.id] ?: return@mapNotNull null
        Vow(
            id = row.id,
            name = row.name,
            intention = row.intention,
            actions = titles,
            lengthDays = row.lengthDays.toInt(),
            startDay = LocalDate.parse(row.startDay),
            restartOnMiss = row.restartOnMiss != 0L,
            status = VowStatus.valueOf(row.status),
            closedDay = row.closedDay?.let(LocalDate::parse),
            keptDays = row.keptDays.toInt(),
            missedDays = row.missedDays.toInt(),
            done = ticksOf[row.id].orEmpty().groupBy({ LocalDate.parse(it.day) }, { it.position.toInt() })
                .mapValues { (_, positions) -> positions.toSet() },
        )
    }
}

internal fun Vow.toEntity() = SankalpaEntity(
    id = id,
    name = name,
    intention = intention,
    lengthDays = lengthDays.toLong(),
    startDay = startDay.toString(),
    restartOnMiss = restartOnMiss.toLong(),
    status = status.name,
    closedDay = closedDay?.toString(),
    keptDays = keptDays.toLong(),
    missedDays = missedDays.toLong(),
)

internal fun Vow.actionEntities() =
    actions.mapIndexed { position, title -> SankalpaActionEntity(id, position.toLong(), title) }

internal fun Vow.tickEntities() = done.flatMap { (day, positions) ->
    positions.map { SankalpaTickEntity(id, day.toString(), it.toLong()) }
}
