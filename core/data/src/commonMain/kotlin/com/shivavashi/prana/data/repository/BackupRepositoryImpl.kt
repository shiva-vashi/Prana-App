package com.shivavashi.prana.data.repository

import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.data.backup.BackupFormat
import com.shivavashi.prana.database.GroupMemberEntity
import com.shivavashi.prana.database.JapaGroupEntity
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.database.SankalpaEntity
import com.shivavashi.prana.domain.repository.BackupRepository
import com.shivavashi.prana.model.BackupData
import com.shivavashi.prana.model.BackupReadResult
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.DailyCount
import com.shivavashi.prana.model.MAX_BACKUP_BYTES
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

/** [BackupRepository] over the SQLDelight database and the [BackupFormat] file. */
class BackupRepositoryImpl(
    database: PranaDatabase,
    private val dispatchers: DispatcherProvider,
    private val clock: Clock = Clock.System,
) : BackupRepository {

    private val counts = database.japaCountQueries
    private val groups = database.japaGroupQueries
    private val settings = database.counterSettingsQueries
    private val vows = database.sankalpaQueries
    private val lotus = database.lotusQueries
    private val reminders = database.reminderQueries

    override suspend fun export(): Outcome<ByteArray> = withContext(dispatchers.io) {
        @Suppress("TooGenericExceptionCaught")
        try {
            val bytes = BackupFormat.encode(snapshot())
            // A file the app couldn't read back would be no backup.
            check(bytes.size <= MAX_BACKUP_BYTES) { "Backup is ${bytes.size} bytes" }
            Outcome.Success(bytes)
        } catch (error: Exception) {
            Outcome.Failure(AppError.Storage(error))
        }
    }

    override suspend fun read(bytes: ByteArray): BackupReadResult =
        withContext(dispatchers.default) { BackupFormat.decode(bytes) }

    override suspend fun restore(data: BackupData): Outcome<Unit> = withContext(dispatchers.io) {
        @Suppress("TooGenericExceptionCaught")
        try {
            replaceAll(data)
            Outcome.Success(Unit)
        } catch (error: Exception) {
            Outcome.Failure(AppError.Storage(error))
        }
    }

    /** One transaction, so the tables are read at the same moment. */
    private fun snapshot(): BackupData = counts.transactionWithResult {
        val daily = counts.selectDaily().executeAsList()
        BackupData(
            createdAt = clock.now(),
            counts = counts.selectAll().executeAsList().map { it.toDomain() },
            groups = groups.selectGroups().executeAsList().map { it.toDomain() },
            members = groups.selectMembersForBackup(::toMember).executeAsList(),
            daily = daily.map { DailyCount(it.countId, LocalDate.parse(it.day), it.amount.toInt()) },
            settings = settings.selectSettings().executeAsOneOrNull()?.toDomain() ?: CounterSettings(),
            vows = vows.selectVows().executeAsList().map { it.toDomain() },
            // Whatever the days above don't cover, so the lotus is the same after a restore.
            lotusCarried = lotus.recordedJapa().executeAsOne() - daily.sumOf { it.amount },
            lotusAdded = lotus.selectLotus().executeAsOneOrNull()?.added ?: 0,
        )
    }

    private fun replaceAll(data: BackupData) = counts.transaction {
        val before = vows.selectVows().executeAsList().associateBy { it.id }
        counts.deleteAll()
        counts.deleteAllDaily()
        groups.deleteAllGroups()
        groups.deleteAllMembers()
        vows.deleteAllVows()

        data.counts.forEach { counts.restoreCount(it.toEntity()) }
        data.groups.forEach {
            groups.restoreGroup(
                JapaGroupEntity(
                    id = it.id,
                    name = it.name,
                    description = it.description,
                    target = it.target.toLong(),
                    targetDate = it.targetDate?.toString(),
                    createdAt = it.createdAt.toEpochMilliseconds(),
                    collapsed = it.collapsed.toLong(),
                ),
            )
        }
        data.members.forEach {
            groups.restoreMember(GroupMemberEntity(it.groupId, it.countId, it.baseline.toLong()))
        }
        data.daily.forEach { counts.insertDaily(it.countId, it.day.toString(), it.amount.toLong()) }
        data.vows.map { it.toEntity() }.forEach { vow ->
            vows.restoreVow(vow)
            // The same id can be another vow here; its reminder then stays as a general one.
            if (before[vow.id]?.isSameVowAs(vow) != true) reminders.unlinkVow(vow.id)
        }
        lotus.restoreLotus(data.lotusCarried, data.lotusAdded)
        skipIdsOfDeletedCounts(data)
        skipIdsOfDeletedGroups(data)
        with(data.settings) {
            settings.upsertSettings(
                defaultView = defaultView.name,
                sound = sound.toLong(),
                haptics = haptics.toLong(),
                sortField = sort.field.name,
                sortDescending = sort.descending.toLong(),
                themeMode = theme.name,
                keepScreenOn = keepScreenOn.toLong(),
                volumeKeys = volumeKeys.toLong(),
            )
        }
    }

    private fun SankalpaEntity.isSameVowAs(other: SankalpaEntity) =
        listOf(countId, groupId) == listOf(other.countId, other.groupId) &&
            startDay == other.startDay &&
            lengthDays == other.lengthDays

    /**
     * A vow, or a membership kept for one, can point at a deleted count. A new count must not get that id, or
     * it would get the vow too.
     */
    private fun skipIdsOfDeletedCounts(data: BackupData) {
        val highest = (data.vows.map { it.countId } + data.members.map { it.countId }).maxOrNull() ?: return
        if (highest > (data.counts.maxOfOrNull { it.id } ?: 0)) {
            // Rows that come and go still move AUTOINCREMENT on.
            counts.restoreCount(Count(highest, title = "", done = 0, goal = null, startedAt = clock.now()).toEntity())
            counts.deleteById(highest)
        }
    }

    /** The same for a deleted group. */
    private fun skipIdsOfDeletedGroups(data: BackupData) {
        val highest = data.vows.mapNotNull { it.groupId }.maxOrNull() ?: return
        if (highest > (data.groups.maxOfOrNull { it.id } ?: 0)) {
            groups.restoreGroup(
                JapaGroupEntity(highest, name = "", null, target = 1, null, createdAt = 0, collapsed = 0),
            )
            groups.deleteGroup(highest)
        }
    }
}
