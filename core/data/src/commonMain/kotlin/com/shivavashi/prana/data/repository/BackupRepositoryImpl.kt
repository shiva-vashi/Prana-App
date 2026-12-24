package com.shivavashi.prana.data.repository

import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.common.logging.AppLogger
import com.shivavashi.prana.data.backup.BackupFormat
import com.shivavashi.prana.database.DailyCountEntity
import com.shivavashi.prana.database.GroupMemberEntity
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.domain.repository.BackupRepository
import com.shivavashi.prana.domain.repository.WidgetButtonsRepository
import com.shivavashi.prana.model.BackupData
import com.shivavashi.prana.model.BackupReadResult
import com.shivavashi.prana.model.DailyCount
import com.shivavashi.prana.model.GroupMember
import com.shivavashi.prana.model.MAX_BACKUP_BYTES
import com.shivavashi.prana.model.MAX_BACKUP_WIDGETS
import com.shivavashi.prana.model.ShortcutTarget
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.WidgetButtons
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

/** [BackupRepository] over the SQLDelight database and the [BackupFormat] file. */
class BackupRepositoryImpl(
    database: PranaDatabase,
    private val storage: StorageAccess,
    private val dispatchers: DispatcherProvider,
    private val clock: Clock,
    private val widgets: WidgetButtonsRepository,
    private val logger: AppLogger,
) : BackupRepository {

    private val counts = database.japaCountQueries
    private val groups = database.japaGroupQueries
    private val settings = database.counterSettingsQueries
    private val vows = database.sankalpaQueries
    private val lotus = database.lotusQueries
    private val reminders = database.reminderQueries
    private val silence = database.silenceQueries
    private val breath = database.breathQueries
    private val shortcuts = database.shortcutsQueries

    override suspend fun export(): Outcome<ByteArray> = storage.catching {
        val bytes = BackupFormat.encode(snapshot())
        // A file the app couldn't read back would be no backup.
        check(bytes.size <= MAX_BACKUP_BYTES) { "Backup is ${bytes.size} bytes" }
        bytes
    }

    override suspend fun read(bytes: ByteArray): BackupReadResult =
        withContext(dispatchers.default) { BackupFormat.decode(bytes) }

    override suspend fun restore(data: BackupData): Outcome<Unit> = storage.catching {
        replaceAll(data)
        // An older file or a phone without widgets has none; this phone's then stay as they are.
        if (data.widgets.isNotEmpty()) restoreWidgets(data.widgets)
    }

    /** Never throws: the data is restored by now, and a failure would say that nothing changed. */
    private fun restoreWidgets(saved: List<WidgetButtons>) {
        @Suppress("TooGenericExceptionCaught")
        try {
            widgets.restore(saved)
        } catch (error: Exception) {
            logger.error("Backup", "Restoring the widgets' buttons failed", error)
        }
    }

    /** One transaction, so the tables are read at the same moment. */
    private fun snapshot(): BackupData = counts.transactionWithResult {
        val daily = counts.selectDaily().executeAsList()
        BackupData(
            createdAt = clock.now(),
            counts = counts.selectAll().executeAsList().map { it.toDomain() },
            groups = groups.selectGroups().executeAsList().map { it.toDomain() },
            members = groups.selectMembers(::GroupMember).executeAsList(),
            daily = daily.map { DailyCount(it.countId, LocalDate.parse(it.day), it.amount.toInt()) },
            settings = settings.selectSettings().executeAsOneOrNull().orDefaults(),
            vows = savedVows().map { it.withCarriedJapa(daily) },
            // Whatever the days above don't cover, so the lotus is the same after a restore.
            lotusCarried = lotus.recordedJapa().executeAsOne() - daily.sumOf { it.amount },
            lotusAdded = lotus.selectLotus().executeAsOneOrNull()?.added ?: 0,
            silence = silence.selectSessions().executeAsList().map { it.toDomain() }.filter { it.isSaved },
            breath = breath.selectChoices().executeAsOneOrNull()?.toDomain(),
            lastCountedId = counts.selectLastCounted().executeAsOneOrNull()?.id,
            shortcuts = shortcuts.chosen(),
            widgets = widgets.placed().take(MAX_BACKUP_WIDGETS),
        )
    }

    private fun savedVows(): List<Vow> {
        val rows = VowRows(
            vows.selectVows().executeAsList(),
            vows.selectActions().executeAsList(),
            vows.selectTicks().executeAsList(),
            vows.selectAmounts().executeAsList(),
        )
        return rows.toVows(rows.firstJapaDay?.let { vows.japaOfDays(it).executeAsList() }.orEmpty())
    }

    /** The japa that [daily] doesn't have, that of deleted counts, goes with the vow, so its total stays the same. */
    private fun Vow.withCarriedJapa(daily: List<DailyCountEntity>): Vow {
        if (japa.isEmpty()) return this
        val saved = daily.groupBy({ LocalDate.parse(it.day) }, { it.amount }).mapValues { (_, all) -> all.sum() }
        val carried = (amounts.keys + japa.keys)
            .associateWith {
                (
                    (amounts[it] ?: 0) + (japa[it] ?: 0L) - (
                        if (it in
                            japa
                        ) {
                            saved[it] ?: 0L
                        } else {
                            0L
                        }
                        )
                    ).toInt()
            }
        return copy(amounts = carried.filterValues { it != 0 }, japa = emptyMap())
    }

    private fun replaceAll(data: BackupData) = counts.transaction {
        val before = savedVows().associateBy { it.id }
        counts.deleteAll()
        counts.deleteAllDaily()
        // The same id can be another count in the file.
        counts.forgetLastCounted()
        groups.deleteAllGroups()
        groups.deleteAllMembers()
        vows.deleteAllVows()
        vows.deleteAllActions()
        vows.deleteAllTicks()
        vows.deleteAllAmounts()
        silence.deleteAllSessions()

        data.counts.forEach { counts.restoreCount(it.toEntity()) }
        data.lastCountedId?.let(counts::setLastCounted)
        data.groups.forEach { groups.restoreGroup(it.toEntity()) }
        data.members.forEach { groups.restoreMember(GroupMemberEntity(it.groupId, it.countId)) }
        data.daily.forEach { counts.insertDaily(it.countId, it.day.toString(), it.amount.toLong()) }
        data.vows.forEach { vow ->
            vows.restoreVow(vow.toEntity())
            vow.actionEntities().forEach(vows::insertAction)
            vow.tickEntities().forEach(vows::restoreTick)
            vow.amountEntities().forEach(vows::restoreAmount)
            // The same id can be another vow here; its reminder then stays as a general one.
            if (before[vow.id]?.isSameVowAs(vow) != true) reminders.unlinkVow(vow.id)
        }
        lotus.restoreLotus(data.lotusCarried, data.lotusAdded)
        data.silence.forEach { silence.restoreSession(it.toEntity()) }
        settings.save(data.settings)
        // Older files don't have them; the phone's own choices then stay.
        data.breath?.let(breath::save)
        val chosen = data.shortcuts ?: shortcutsThatStay()
        shortcuts.forgetChosen()
        chosen?.let(shortcuts::save)
    }

    /** Leaves out those to a count, group or vow, since the same id can be another one in the file. */
    private fun shortcutsThatStay(): List<String>? {
        val chosen = shortcuts.chosen() ?: return null
        val staying = chosen.filter { id -> ShortcutTarget.entries.none { it.thingIn(id) != null } }
        // Null brings the first ones back, unless the user wanted none.
        return staying.takeIf { it.isNotEmpty() || chosen.isEmpty() }
    }

    private fun Vow.isSameVowAs(other: Vow) = name == other.name &&
        startDay == other.startDay &&
        length == other.length &&
        rhythm == other.rhythm
}
