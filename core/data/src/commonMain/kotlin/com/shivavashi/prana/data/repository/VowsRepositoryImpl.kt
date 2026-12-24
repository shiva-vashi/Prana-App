package com.shivavashi.prana.data.repository

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.JapaOfDays
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.database.SankalpaActionEntity
import com.shivavashi.prana.database.SankalpaAmountEntity
import com.shivavashi.prana.database.SankalpaEntity
import com.shivavashi.prana.database.SankalpaTickEntity
import com.shivavashi.prana.domain.repository.VowsRepository
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowStatus
import com.shivavashi.prana.model.VowTurn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** [VowsRepository] over the SQLDelight database. */
class VowsRepositoryImpl(private val database: PranaDatabase, private val storage: StorageAccess) : VowsRepository {

    private val vows = database.sankalpaQueries

    override fun observeVows(): Flow<List<Vow>> = storage.guarded(
        combine(
            storage.observeList(vows.selectVows()) { it },
            storage.observeList(vows.selectActions()) { it },
            storage.observeList(vows.selectTicks()) { it },
            storage.observeList(vows.selectAmounts()) { it },
            storage.observeList(vows.japaOfDays()) { it },
            ::toVows,
            // Counting japa changes only a vow that counts it.
        ).distinctUntilChanged(),
    )

    override suspend fun create(vow: Vow): Outcome<Long> = storage.catching {
        vows.transactionWithResult {
            val rhythm = vow.rhythm.toColumns()
            vows.insertVow(
                name = vow.name,
                intention = vow.intention,
                lengthDays = vow.length.toLong(),
                startDay = vow.startDay.toString(),
                restartOnMiss = vow.restartOnMiss.toLong(),
                rhythm = rhythm.name.name,
                weekdays = rhythm.weekdays.toBits(),
                monthDay = rhythm.monthDay?.toLong(),
                target = rhythm.target?.toLong(),
                countsJapa = rhythm.countsJapa.toLong(),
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

    override suspend fun setAmount(id: Long, day: LocalDate, amount: Int): Outcome<Unit> = storage.catching {
        vows.setAmount(day = day.toString(), amount = amount.toLong(), vowId = id)
    }

    override suspend fun close(vow: Vow): Outcome<Unit> = storage.catching {
        vows.transaction {
            // First, because a closed vow takes no more.
            vow.amountEntities().forEach { vows.setAmount(it.day, it.amount, it.vowId) }
            vows.closeVow(
                status = vow.status.name,
                closedDay = vow.closedDay?.toString(),
                keptDays = vow.keptDays.toLong(),
                missedDays = vow.missedDays.toLong(),
                id = vow.id,
            )
        }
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
            vow.amountEntities().forEach(vows::restoreAmount)
        }
    }

    private fun deleteRows(id: Long) {
        vows.deleteVow(id)
        vows.deleteActionsOfVow(id)
        vows.deleteTicksOfVow(id)
        vows.deleteAmountsOfVow(id)
    }
}

/**
 * Puts the rows of the four tables together, with the japa of each day for the active vows that count it. While a new
 * vow is being written its row can be here before its actions; it is left out until they are, because a vow without
 * actions would count as kept every day.
 */
internal fun toVows(
    rows: List<SankalpaEntity>,
    actions: List<SankalpaActionEntity>,
    ticks: List<SankalpaTickEntity>,
    amounts: List<SankalpaAmountEntity>,
    japa: List<JapaOfDays>,
): List<Vow> {
    val actionsOf = actions.groupBy({ it.vowId }, { it.title })
    val ticksOf = ticks.groupBy { it.vowId }
    val amountsOf = amounts.filter { it.amount != 0L }.groupBy { it.vowId }
    return rows.mapNotNull { row ->
        val titles = actionsOf[row.id] ?: return@mapNotNull null
        Vow(
            id = row.id,
            name = row.name,
            intention = row.intention,
            actions = titles,
            length = row.lengthDays.toInt(),
            startDay = LocalDate.parse(row.startDay),
            restartOnMiss = row.restartOnMiss != 0L,
            status = enumOrNull<VowStatus>(row.status) ?: statusFrom(row.closedDay),
            closedDay = row.closedDay?.let(LocalDate::parse),
            keptDays = row.keptDays.toInt(),
            missedDays = row.missedDays.toInt(),
            done = ticksOf[row.id].orEmpty().groupBy({ LocalDate.parse(it.day) }, { it.position.toInt() })
                .mapValues { (_, positions) -> positions.toSet() },
            rhythm = row.rhythm(),
            amounts = amountsOf[row.id].orEmpty().associate { LocalDate.parse(it.day) to it.amount.toInt() },
        ).withJapa(japa)
    }
}

private fun SankalpaEntity.rhythm() = RhythmColumns(
    name = enumOrNull<RhythmName>(rhythm) ?: RhythmName.DAILY,
    weekdays = weekdaysOf(weekdays),
    monthDay = monthDay?.toInt(),
    target = target?.toInt(),
    countsJapa = countsJapa != 0L,
).toRhythm()

/** A closed vow has its japa in its amounts. */
private fun Vow.withJapa(japa: List<JapaOfDays>): Vow {
    if (target?.countsJapa != true || status != VowStatus.ACTIVE) return this
    val days = VowTurn(startDay, startDay.plus(length - 1, DateTimeUnit.DAY))
    return copy(
        japa = japa.associate { LocalDate.parse(it.day) to it.total }.filterKeys { it in days },
    )
}

/** For a status this version doesn't know. Only an active vow has no closed day, and a backup insists on that. */
private fun statusFrom(closedDay: String?) = if (closedDay == null) VowStatus.ACTIVE else VowStatus.ENDED

internal fun Vow.toEntity(columns: RhythmColumns = rhythm.toColumns()) = SankalpaEntity(
    id = id,
    name = name,
    intention = intention,
    lengthDays = length.toLong(),
    startDay = startDay.toString(),
    restartOnMiss = restartOnMiss.toLong(),
    status = status.name,
    closedDay = closedDay?.toString(),
    keptDays = keptDays.toLong(),
    missedDays = missedDays.toLong(),
    rhythm = columns.name.name,
    weekdays = columns.weekdays.toBits(),
    monthDay = columns.monthDay?.toLong(),
    target = columns.target?.toLong(),
    countsJapa = columns.countsJapa.toLong(),
)

internal fun Vow.actionEntities() =
    actions.mapIndexed { position, title -> SankalpaActionEntity(id, position.toLong(), title) }

internal fun Vow.tickEntities() = done.flatMap { (day, positions) ->
    positions.map { SankalpaTickEntity(id, day.toString(), it.toLong()) }
}

internal fun Vow.amountEntities() =
    amounts.map { (day, amount) -> SankalpaAmountEntity(id, day.toString(), amount.toLong()) }
