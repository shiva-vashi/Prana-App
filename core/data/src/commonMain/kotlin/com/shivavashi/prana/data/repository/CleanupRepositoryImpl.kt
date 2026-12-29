package com.shivavashi.prana.data.repository

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.common.logging.AppLogger
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.domain.repository.CleanupRepository
import com.shivavashi.prana.domain.repository.CrashReportEraser
import com.shivavashi.prana.domain.repository.WidgetButtonsRepository
import com.shivavashi.prana.model.CleanupAmounts
import com.shivavashi.prana.model.CleanupPart
import kotlinx.coroutines.flow.Flow

/** [CleanupRepository] over the SQLDelight database. The alarms follow the tables by themselves. */
class CleanupRepositoryImpl(
    database: PranaDatabase,
    private val storage: StorageAccess,
    private val widgets: WidgetButtonsRepository,
    private val crashReport: CrashReportEraser,
    private val logger: AppLogger,
) : CleanupRepository {

    private val counts = database.japaCountQueries
    private val groups = database.japaGroupQueries
    private val vows = database.sankalpaQueries
    private val silence = database.silenceQueries
    private val lotus = database.lotusQueries
    private val reminders = database.reminderQueries
    private val settings = database.counterSettingsQueries
    private val shortcuts = database.shortcutsQueries
    private val breath = database.breathQueries

    override fun observeAmounts(): Flow<CleanupAmounts> = storage.observeAll(
        listOf(
            counts.selectAll(),
            groups.selectGroups(),
            counts.selectDeleted(),
            counts.dailyForAll(),
            vows.selectVows(),
            silence.selectSessions(),
            lotus.recordedJapa(),
            reminders.selectReminders(),
        ),
        ::amounts,
    )

    fun amounts(): CleanupAmounts = counts.transactionWithResult {
        CleanupAmounts(
            counts = counts.selectAll().executeAsList().size,
            groups = groups.selectGroups().executeAsList().size,
            deletedCounts = counts.selectDeleted().executeAsList().size,
            days = counts.dailyForAll().executeAsList().count { it.total > 0 },
            sankalpas = vows.selectVows().executeAsList().size,
            silences = silence.selectSessions().executeAsList().size,
            lotusJapa = lotus.recordedJapa().executeAsOne() + (lotus.selectLotus().executeAsOneOrNull()?.added ?: 0),
            reminders = reminders.selectReminders().executeAsList().size,
        )
    }

    override suspend fun erase(parts: Set<CleanupPart>): Outcome<Unit> = storage.catching {
        // In the order of the parts: the history looks at the sankalpas and the pond that are left.
        counts.transaction { CleanupPart.entries.filter { it in parts }.forEach(::erase) }
        if (CleanupPart.SETTINGS in parts) eraseOutsideTheDatabase()
    }

    fun erase(part: CleanupPart) = when (part) {
        CleanupPart.COUNTS -> {
            counts.deleteAll()
            counts.forgetLastCounted()
            groups.deleteAllGroups()
            groups.deleteAllMembers()
            keepDaysWithoutCounts()
        }
        CleanupPart.DELETED_COUNTS -> {
            counts.forgetAllDeleted()
            groups.deleteMembersOfNoCount()
            keepDaysWithoutCounts()
        }
        CleanupPart.JAPA_HISTORY -> eraseHistory()
        CleanupPart.SANKALPAS -> {
            vows.deleteAllVows()
            vows.deleteAllActions()
            vows.deleteAllTicks()
            vows.deleteAllAmounts()
        }
        CleanupPart.SILENCE -> silence.deleteAllSessions()
        CleanupPart.LOTUS -> {
            lotus.ensureLotus()
            // Recorded japa stays in the insights, so the pond takes it off its total.
            lotus.setAdded(-lotus.recordedJapa().executeAsOne())
            lotus.setSeen(0)
        }
        CleanupPart.REMINDERS -> reminders.deleteAllReminders()
        CleanupPart.SETTINGS -> {
            settings.deleteSettings()
            shortcuts.forgetChosen()
            breath.forgetChoices()
        }
    }

    fun keepDaysWithoutCounts() {
        counts.ensureDaysOfNoCount()
        counts.addDaysOfNoCount()
        counts.deleteDaysOfNoCount()
    }

    fun eraseHistory() {
        vows.readVows().filter { it.japa.isNotEmpty() }.forEach { vow ->
            vows.deleteAmountsOfVow(vow.id)
            vow.withCarriedJapa(daily = emptyList()).amountEntities().forEach(vows::restoreAmount)
        }
        lotus.ensureLotus()
        lotus.keepErasedJapa(lotus.recordedJapa().executeAsOne())
        counts.deleteAllDaily()
    }

    /** Never throws: the rest is erased by now, and a failure would say that nothing changed. */
    fun eraseOutsideTheDatabase() {
        crashReport.delete()
        @Suppress("TooGenericExceptionCaught")
        try {
            widgets.reset()
        } catch (error: Exception) {
            logger.error("Cleanup", "Resetting the widgets' buttons failed", error)
        }
    }
}
