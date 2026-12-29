package com.shivavashi.prana.data.repository

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.DailyCountEntity
import com.shivavashi.prana.database.JapaOfDays
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.database.SankalpaActionEntity
import com.shivavashi.prana.database.SankalpaAmountEntity
import com.shivavashi.prana.database.SankalpaEntity
import com.shivavashi.prana.database.SankalpaQueries
import com.shivavashi.prana.database.SankalpaTickEntity
import com.shivavashi.prana.domain.repository.VowsRepository
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowPast
import com.shivavashi.prana.model.VowStatus
import com.shivavashi.prana.model.VowTurn
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** [VowsRepository] over the SQLDelight database. */
class VowsRepositoryImpl(private val database: PranaDatabase, private val storage: StorageAccess) : VowsRepository {

    private val vows = database.sankalpaQueries

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeVows(): Flow<List<Vow>> = storage.observeList(vows.selectVows()) { it }
        .map { it.firstJapaDay }
        .distinctUntilChanged()
        .flatMapLatest { firstJapaDay ->
            val tables = listOf(vows.selectVows(), vows.selectActions(), vows.selectTicks(), vows.selectAmounts())
            // Every tap of a counter changes the japa, so it is followed only for a vow that counts it.
            storage.observeAll(tables + listOfNotNull(firstJapaDay?.let(vows::japaOfDays))) { vows.readVows() }
        }
        .distinctUntilChanged()

    override suspend fun japaSince(firstDay: LocalDate): Outcome<Map<LocalDate, Long>> = storage.catching {
        vows.japaOfDays(firstDay.toString()).executeAsList().byDay()
    }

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
                keptDays = vow.keptTurns.toLong(),
                missedDays = vow.missedTurns.toLong(),
                id = vow.id,
            )
        }
    }

    override suspend fun delete(id: Long): Outcome<Unit> = storage.catching {
        vows.transaction { vows.deleteWhole(id) }
    }

    override suspend fun update(vow: Vow): Outcome<Unit> = storage.catching {
        vows.transaction { if (vows.isActive(vow.id).executeAsOne()) replaceRows(vow) }
    }

    override suspend fun restore(vow: Vow): Outcome<Unit> = storage.catching {
        // A closed vow still has its rows.
        vows.transaction { replaceRows(vow) }
    }

    fun replaceRows(vow: Vow) {
        vows.deleteWhole(vow.id)
        vows.insertWhole(vow)
    }
}

// A vow has rows in four tables. Those who write or erase whole vows do it with these three, in a transaction of their
// own, so that a new table has one place to be added.

/** Saves [vow] with its id and everything it has. There must be nothing of it yet. */
internal fun SankalpaQueries.insertWhole(vow: Vow) {
    restoreVow(vow.toEntity())
    vow.actionEntities().forEach(::insertAction)
    vow.tickEntities().forEach(::restoreTick)
    vow.amountEntities().forEach(::restoreAmount)
}

internal fun SankalpaQueries.deleteWhole(id: Long) {
    deleteVow(id)
    deleteActionsOfVow(id)
    deleteTicksOfVow(id)
    deleteAmountsOfVow(id)
}

internal fun SankalpaQueries.deleteAllWhole() {
    deleteAllVows()
    deleteAllActions()
    deleteAllTicks()
    deleteAllAmounts()
}

/** All vows, read in one transaction, so that a change is never seen half made. */
internal fun SankalpaQueries.readVows(): List<Vow> = transactionWithResult {
    val rows = selectVows().executeAsList()
    VowRows(
        rows,
        selectActions().executeAsList(),
        selectTicks().executeAsList(),
        selectAmounts().executeAsList(),
    ).toVows(rows.firstJapaDay?.let { japaOfDays(it).executeAsList() }.orEmpty())
}

/** The first day whose japa an active vow counts, or null if none counts any. */
private val List<SankalpaEntity>.firstJapaDay: String?
    get() = filter { it.countsJapa != 0L && it.vowStatus == VowStatus.ACTIVE }.minOfOrNull { it.startDay }

/** The rows of the four tables. */
private class VowRows(
    private val rows: List<SankalpaEntity>,
    private val actions: List<SankalpaActionEntity>,
    private val ticks: List<SankalpaTickEntity>,
    private val amounts: List<SankalpaAmountEntity>,
) {
    /**
     * Puts the rows together, with the [japa] of each day since [firstJapaDay] for the active vows that count it. A row
     * without actions is left out, because such a vow would count as kept every day.
     */
    fun toVows(japa: List<JapaOfDays>): List<Vow> {
        val actionsOf = actions.groupBy({ it.vowId }, { it.title })
        val ticksOf = ticks.groupBy { it.vowId }
        val amountsOf = amounts.filter { it.amount != 0L }.groupBy { it.vowId }
        return rows.mapNotNull { row ->
            val titles = actionsOf[row.id] ?: return@mapNotNull null
            val rhythm = row.rhythm(titles)
            Vow(
                id = row.id,
                name = row.name,
                intention = row.intention,
                actions = rhythm.actionsFrom(titles),
                length = row.lengthDays.toInt(),
                startDay = LocalDate.parse(row.startDay),
                restartOnMiss = row.restartOnMiss != 0L,
                status = row.vowStatus,
                closedDay = row.closedDay?.let(LocalDate::parse),
                keptTurns = row.keptDays.toInt(),
                missedTurns = row.missedDays.toInt(),
                done = ticksOf[row.id].orEmpty().groupBy({ LocalDate.parse(it.day) }, { it.position.toInt() })
                    .mapValues { (_, positions) -> positions.toSet() },
                rhythm = rhythm,
                amounts = amountsOf[row.id].orEmpty().associate { LocalDate.parse(it.day) to it.amount.toInt() },
                past = row.past(),
            ).withJapa(japa)
        }
    }
}

fun SankalpaEntity.past() = VowPast(
    marks = marksOf(pastMarks),
    missedTurns = pastMissed.toInt(),
    resumeDay = resumeDay?.let(LocalDate::parse),
    earlierKept = earlierKept.toInt(),
    earlierMissed = earlierMissed.toInt(),
)

/** Results as tables and files have them: 1 for a kept turn, 0 for a missed one. */
internal fun List<Boolean>.toMarks(): String = joinToString("") { if (it) "1" else "0" }

internal fun marksOf(text: String): List<Boolean> = text.map { it == '1' }

fun SankalpaEntity.rhythm(actions: List<String>) = RhythmColumns(
    name = enumOrNull<RhythmName>(rhythm) ?: RhythmName.DAILY,
    weekdays = weekdaysOf(weekdays),
    monthDay = monthDay?.toInt(),
    target = target?.toInt(),
    countsJapa = countsJapa != 0L,
).toRhythm(actions)

/** A closed vow has its japa in its amounts. */
fun Vow.withJapa(japa: List<JapaOfDays>): Vow {
    if (target?.countsJapa != true || status != VowStatus.ACTIVE) return this
    val days = VowTurn(startDay, startDay.plus(length - 1, DateTimeUnit.DAY))
    return copy(
        japa = japa.byDay().filterKeys { it in days },
    )
}

fun List<JapaOfDays>.byDay(): Map<LocalDate, Long> = associate { LocalDate.parse(it.day) to it.total }

/**
 * The japa that isn't in [daily] any more, because that is erased or came from an older backup, goes with the vow, so
 * that its total stays the same.
 */
internal fun Vow.withCarriedJapa(daily: List<DailyCountEntity>): Vow {
    if (japa.isEmpty()) return this
    val saved = daily.groupBy({ LocalDate.parse(it.day) }, { it.amount }).mapValues { (_, all) -> all.sum() }
    val carried = (amounts.keys + japa.keys).associateWith { day ->
        val stillThere = if (day in japa) saved[day] ?: 0L else 0L
        ((amounts[day] ?: 0) + (japa[day] ?: 0L) - stillThere).toInt()
    }
    return copy(amounts = carried.filterValues { it != 0 }, japa = emptyMap())
}

/** Only an active vow has no closed day, and a backup insists on that, also for a status this version doesn't know. */
private val SankalpaEntity.vowStatus: VowStatus
    get() = enumOrNull<VowStatus>(status) ?: if (closedDay == null) VowStatus.ACTIVE else VowStatus.ENDED

internal fun Vow.toEntity(columns: RhythmColumns = rhythm.toColumns()) = SankalpaEntity(
    id = id,
    name = name,
    intention = intention,
    lengthDays = length.toLong(),
    startDay = startDay.toString(),
    restartOnMiss = restartOnMiss.toLong(),
    status = status.name,
    closedDay = closedDay?.toString(),
    keptDays = keptTurns.toLong(),
    missedDays = missedTurns.toLong(),
    rhythm = columns.name.name,
    weekdays = columns.weekdays.toBits(),
    monthDay = columns.monthDay?.toLong(),
    target = columns.target?.toLong(),
    countsJapa = columns.countsJapa.toLong(),
    pastMarks = past.marks.toMarks(),
    pastMissed = past.missedTurns.toLong(),
    resumeDay = past.resumeDay?.toString(),
    earlierKept = past.earlierKept.toLong(),
    earlierMissed = past.earlierMissed.toLong(),
)

internal fun Vow.actionEntities() =
    storedActions.mapIndexed { position, title -> SankalpaActionEntity(id, position.toLong(), title) }

internal fun Vow.tickEntities() = done.flatMap { (day, positions) ->
    positions.map { SankalpaTickEntity(id, day.toString(), it.toLong()) }
}

internal fun Vow.amountEntities() =
    amounts.map { (day, amount) -> SankalpaAmountEntity(id, day.toString(), amount.toLong()) }
