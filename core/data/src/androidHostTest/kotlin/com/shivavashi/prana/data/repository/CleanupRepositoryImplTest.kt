package com.shivavashi.prana.data.repository

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.domain.usecase.TimeZoneProvider
import com.shivavashi.prana.model.BackupData
import com.shivavashi.prana.model.BackupReadResult
import com.shivavashi.prana.model.CleanupAmounts
import com.shivavashi.prana.model.CleanupPart
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.GroupInput
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowRhythm
import com.shivavashi.prana.model.VowTarget
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** What each part of a clean-up erases, and above all what it leaves, against the real queries. */
class CleanupRepositoryImplTest {

    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    private lateinit var database: PranaDatabase
    private lateinit var counts: CountsRepositoryImpl
    private lateinit var groups: GroupsRepositoryImpl
    private lateinit var vows: VowsRepositoryImpl
    private lateinit var lotus: LotusRepositoryImpl
    private lateinit var backups: BackupRepositoryImpl
    private val widgets = FakeWidgetButtons()
    private val logger = RecordingLogger()
    private var crashReportsDeleted = 0

    /** A phone with everything: [fullBackup], a deleted count, a japa sankalpa under way and a reminder. */
    @BeforeTest
    fun setUp() = runBlocking {
        PranaDatabase.Schema.create(driver)
        database = PranaDatabase(driver)
        counts = CountsRepositoryImpl(database, testStorage(), backupClock, TimeZoneProvider.System)
        groups = GroupsRepositoryImpl(database, testStorage(), backupClock)
        vows = VowsRepositoryImpl(database, testStorage())
        lotus = LotusRepositoryImpl(database, testStorage())
        backups = testBackups(database, backupClock, widgets)
        backups.restore(fullBackup.copy(widgets = emptyList()))
        val rhythm = VowRhythm.Once(VowTarget(1_000, unit = null))
        vows.create(Vow(0, JAPA_VOW, "", emptyList(), 30, TODAY, restartOnMiss = false, rhythm = rhythm))
        val deleted = (counts.create("Deleted", null) as Outcome.Success).value
        counts.adjust(deleted, 40)
        counts.adjust(7, 2)
        groups.create(GroupInput("Of the deleted one", null, 1, null, setOf(deleted)))
        counts.delete(deleted)
        lotus.markSeen(5)
        driver.execute(null, "INSERT INTO reminderEntity VALUES (3, 1, 390, 127, 4, 45, 1260);", 0)
        Unit
    }

    @AfterTest
    fun tearDown() = driver.close()

    private fun cleanup(widgets: FakeWidgetButtons = this.widgets) =
        CleanupRepositoryImpl(database, testStorage(), widgets, { crashReportsDeleted++ }, logger)

    private suspend fun erase(vararg parts: CleanupPart) =
        assertEquals(Outcome.Success(Unit), cleanup().erase(parts.toSet()))

    private suspend fun saved(): BackupData {
        val file = (backups.export() as Outcome.Success).value
        return assertIs<BackupReadResult.Ready>(backups.read(file)).data
    }

    private suspend fun amounts() = cleanup().observeAmounts().first()
    private suspend fun allJapa() = counts.observeAllJapa().first()
    private suspend fun pond() = lotus.observeJapa().first().total
    private suspend fun japaOfTheVow() = vows.observeVows().first().single { it.name == JAPA_VOW }.total

    @Test
    fun amountsSayHowMuchThereIs() = runTest {
        // The day with less than nothing has no japa to show.
        val expected = CleanupAmounts(
            counts = 2,
            groups = 3,
            deletedCounts = 1,
            days = 2,
            sankalpas = 3,
            silences = 2,
            lotusJapa = 5_000 - 300 + 110 - 2 + 42,
            reminders = 1,
        )
        assertEquals(expected, amounts())
    }

    @Test
    fun nothingChosen_changesNothing() = runTest {
        val before = saved()
        erase()
        assertEquals(before, saved())
        assertNull(widgets.restored)
        assertEquals(0, crashReportsDeleted)
    }

    @Test
    fun counts_goWithTheirGroups_andTheirJapaStays() = runTest {
        val before = saved()
        val japa = allJapa()
        erase(CleanupPart.COUNTS)

        val after = saved()
        assertEquals(emptyList(), after.counts)
        assertEquals(emptyList(), after.groups)
        assertEquals(emptyList(), after.members)
        assertNull(after.lastCountedId)
        assertEquals(before.deletedCounts, after.deletedCounts)
        assertEquals(before.vows, after.vows)
        assertEquals(japa, allJapa())
        assertEquals(42L, japaOfTheVow())
    }

    @Test
    fun deletedCounts_canNotComeBack_andTheirJapaStays() = runTest {
        val before = saved()
        val japa = allJapa()
        erase(CleanupPart.DELETED_COUNTS)

        val after = saved()
        assertEquals(emptyList(), after.deletedCounts)
        assertEquals(before.counts, after.counts)
        assertEquals(before.groups, after.groups)
        assertEquals(fullBackup.members, after.members)
        assertEquals(japa, allJapa())
    }

    @Test
    fun theJapaOfCountsErasedOneAfterTheOther_addsUp() = runTest {
        val japa = allJapa()
        erase(CleanupPart.DELETED_COUNTS)
        erase(CleanupPart.COUNTS)
        assertEquals(japa, allJapa())
        assertEquals(setOf(0L), saved().daily.map { it.countId }.toSet())
        // And again, with new counts on the same day.
        val id = (counts.create("New", null) as Outcome.Success).value
        counts.adjust(id, 8)
        erase(CleanupPart.COUNTS)
        assertEquals(japa.total + 8, allJapa().total)
        // The same once more after a restore of what is left.
        backups.restore(saved())
        assertEquals(japa.total + 8, allJapa().total)
    }

    @Test
    fun theHistory_goes_andEveryNumberStays() = runTest {
        val before = saved()
        val pond = pond()
        erase(CleanupPart.JAPA_HISTORY)

        assertEquals(0L, allJapa().total)
        assertEquals(emptyList(), allJapa().days)
        assertEquals(before.counts, saved().counts)
        assertEquals(before.deletedCounts, saved().deletedCounts)
        assertEquals(pond, pond())
        assertEquals(42L, japaOfTheVow())

        counts.adjust(7, 10)
        assertEquals(pond + 10, pond())
        assertEquals(52L, japaOfTheVow())
        // A backup counts nothing twice.
        backups.restore(saved())
        assertEquals(pond + 10, pond())
        assertEquals(52L, japaOfTheVow())
        assertEquals(10L, allJapa().total)
    }

    @Test
    fun sankalpas_goActiveAndPast_andJapaStays() = runTest {
        val japa = allJapa()
        erase(CleanupPart.SANKALPAS)
        assertEquals(emptyList(), saved().vows)
        assertEquals(japa, allJapa())
    }

    /** By their names, so that a new table of a sankalpa is looked at too. */
    @Test
    fun sankalpas_leaveNoRowInAnyOfTheirTables() = runTest {
        val vow = vows.observeVows().first().single { it.name == JAPA_VOW }
        vows.setAmount(vow.id, TODAY, 5)
        val before = rowsOfSankalpaTables()
        assertTrue(before.isNotEmpty() && before.values.all { it > 0 }, "Each table needs a row to erase: $before")
        erase(CleanupPart.SANKALPAS)
        assertEquals(before.mapValues { 0L }, rowsOfSankalpaTables())
    }

    @Test
    fun silence_goesWithTheOneThatIsRunning() = runTest {
        database.silenceQueries.startSession(1_000, "2026-12-21", 600)
        erase(CleanupPart.SILENCE)
        assertEquals(emptyList(), database.silenceQueries.selectSessions().executeAsList())
    }

    @Test
    fun theLotus_startsAgainFromZero_andJapaStays() = runTest {
        val japa = allJapa()
        erase(CleanupPart.LOTUS)
        assertEquals(0L, pond())
        assertEquals(0L, lotus.observeJapa().first().seen)
        assertEquals(japa, allJapa())
        counts.adjust(7, 10)
        assertEquals(10L, pond())
    }

    @Test
    fun reminders_go() = runTest {
        erase(CleanupPart.REMINDERS)
        assertEquals(0, amounts().reminders)
        assertEquals(3, amounts().sankalpas)
    }

    @Test
    fun settings_goBackToTheFirstOnes_withWidgetsAndCrashReport() = runTest {
        erase(CleanupPart.SETTINGS)
        val after = saved()
        assertEquals(CounterSettings(), after.settings)
        assertNull(after.shortcuts)
        assertNull(after.breath)
        assertEquals(emptyList(), widgets.restored)
        assertEquals(1, crashReportsDeleted)
        assertEquals(2, after.counts.size)
    }

    @Test
    fun everything_leavesAnAppLikeANewOne() = runTest {
        erase(*CleanupPart.entries.toTypedArray())
        assertEquals(CleanupAmounts(), amounts())
        val empty =
            BackupData(backupClock.now(), emptyList(), emptyList(), emptyList(), emptyList(), CounterSettings())
        assertEquals(empty, saved())
    }

    @Test
    fun widgetsThatFail_areLogged_andTheRestIsErased() = runTest {
        val outcome = cleanup(FakeWidgetButtons(failsToRestore = true)).erase(CleanupPart.entries.toSet())
        assertEquals(Outcome.Success(Unit), outcome)
        assertEquals("Resetting the widgets' buttons failed", logger.errors.single().message)
        assertEquals(CleanupAmounts(), amounts())
    }

    @Test
    fun aFailureMidway_changesNothing() = runTest {
        val before = saved()
        driver.execute(
            null,
            "CREATE TRIGGER broken BEFORE DELETE ON reminderEntity BEGIN SELECT RAISE(ABORT, 'no'); END;",
            0,
        )
        assertTrue(cleanup().erase(CleanupPart.entries.toSet()) is Outcome.Failure)
        assertEquals(before, saved())
        assertNull(widgets.restored)
        assertEquals(0, crashReportsDeleted)
    }

    private fun rowsOfSankalpaTables(): Map<String, Long> {
        val tables = query("SELECT name FROM sqlite_master WHERE type = 'table' AND name LIKE 'sankalpa%'") {
            checkNotNull(it.getString(0))
        }
        return tables.associateWith { table ->
            query("SELECT count(*) FROM $table") { checkNotNull(it.getLong(0)) }.single()
        }
    }

    private fun <T> query(sql: String, read: (SqlCursor) -> T): List<T> = driver.executeQuery(
        identifier = null,
        sql = sql,
        mapper = { cursor -> QueryResult.Value(buildList { while (cursor.next().value) add(read(cursor)) }) },
        parameters = 0,
    ).value

    private companion object {
        const val JAPA_VOW = "Japa"
        val TODAY = LocalDate(2026, 12, 21)
    }
}
