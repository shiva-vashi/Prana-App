package com.shivavashi.prana.data.repository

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
import kotlinx.datetime.LocalDate

/** [VowsRepository] over the SQLDelight database. */
class VowsRepositoryImpl(private val database: PranaDatabase, private val storage: StorageAccess) : VowsRepository {

    private val vows = database.sankalpaQueries

    override fun observeVows(): Flow<List<Vow>> = storage.guarded(
        combine(
            storage.observeList(vows.selectVows()) { it },
            storage.observeList(vows.selectActions()) { it },
            storage.observeList(vows.selectTicks()) { it },
            ::toVows,
        ),
    )

    override suspend fun create(vow: Vow): Outcome<Long> = storage.catching {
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
        storage.catching {
            if (isDone) {
                vows.tick(day = day.toString(), position = position.toLong(), vowId = id)
            } else {
                vows.untick(vowId = id, day = day.toString(), position = position.toLong())
            }
        }

    override suspend fun close(vow: Vow): Outcome<Unit> = storage.catching {
        vows.closeVow(
            status = vow.status.name,
            closedDay = vow.closedDay?.toString(),
            keptDays = vow.keptDays.toLong(),
            missedDays = vow.missedDays.toLong(),
            id = vow.id,
        )
    }

    override suspend fun delete(id: Long): Outcome<Unit> = storage.catching {
        vows.transaction { deleteRows(id) }
    }

    override suspend fun restore(vow: Vow): Outcome<Unit> = storage.catching {
        vows.transaction {
            // A closed vow still has its rows.
            deleteRows(vow.id)
            vows.restoreVow(vow.toEntity())
            vow.actionEntities().forEach(vows::insertAction)
            vow.tickEntities().forEach(vows::restoreTick)
        }
    }

    private fun deleteRows(id: Long) {
        vows.deleteVow(id)
        vows.deleteActionsOfVow(id)
        vows.deleteTicksOfVow(id)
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
            status = enumOrNull<VowStatus>(row.status) ?: statusFrom(row.closedDay),
            closedDay = row.closedDay?.let(LocalDate::parse),
            keptDays = row.keptDays.toInt(),
            missedDays = row.missedDays.toInt(),
            done = ticksOf[row.id].orEmpty().groupBy({ LocalDate.parse(it.day) }, { it.position.toInt() })
                .mapValues { (_, positions) -> positions.toSet() },
        )
    }
}

/** For a status this version doesn't know. Only an active vow has no closed day, and a backup insists on that. */
private fun statusFrom(closedDay: String?) = if (closedDay == null) VowStatus.ACTIVE else VowStatus.ENDED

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
