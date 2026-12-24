package com.shivavashi.prana.data.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.model.BackupData
import com.shivavashi.prana.model.BackupReadResult
import com.shivavashi.prana.model.BackupRejection
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.CountGroup
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.MAX_BACKUP_WIDGETS
import com.shivavashi.prana.model.WidgetButtons
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** The widgets' buttons in a backup file. They are outside the database, unlike the rest. */
class BackupWidgetsTest {

    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { PranaDatabase.Schema.create(it) }
    private val database = PranaDatabase(driver)
    private val widgets = FakeWidgetButtons()
    private val backups = testBackups(database, widgets = widgets)

    private val saved = listOf(
        WidgetButtons(listOf("LOTUS", "JAPA"), hasHomeShortcuts = false),
        WidgetButtons(emptyList(), hasHomeShortcuts = true),
    )
    private val count = Count(3, "Gayatri", 0, null, Instant.fromEpochMilliseconds(1_000))
    private val data = BackupData(
        createdAt = Instant.fromEpochMilliseconds(2_000),
        counts = listOf(count),
        groups = emptyList(),
        members = emptyList(),
        daily = emptyList(),
        settings = CounterSettings(),
        widgets = saved,
    )

    @AfterTest
    fun tearDown() = driver.close()

    private suspend fun file(from: BackupRepositoryImpl = backups) =
        assertIs<Outcome.Success<ByteArray>>(from.export()).value

    private suspend fun widgetsIn(file: ByteArray) = assertIs<BackupReadResult.Ready>(backups.read(file)).data.widgets

    @Test
    fun aBackupFromAPhoneWithoutWidgets_doesNotTouchThoseHere() = runTest {
        backups.restore(data.copy(widgets = emptyList()))
        assertNull(widgets.restored)
    }

    /** Files already saved hold these names, so they can never change. */
    @Test
    fun theWidgetsKeepTheirShapeInTheFile() = runTest {
        backups.restore(data)
        val expected = "\"widgets\":[{\"sections\":[\"LOTUS\",\"JAPA\"],\"homeShortcuts\":false," +
            "\"homeShortcutsAt\":0},{\"sections\":[],\"homeShortcuts\":true,\"homeShortcutsAt\":0}]"
        val file = file().decodeToString()
        assertTrue(expected in file, file)
    }

    @Test
    fun anUnknownSectionAndEqualWidgetsAreKept() = runTest {
        val later = WidgetButtons(listOf("LATER_PAGE"), hasHomeShortcuts = false)
        backups.restore(data.copy(widgets = listOf(later, later)))
        assertEquals(listOf(later, later), widgetsIn(file()))
    }

    @Test
    fun thePlaceOfHomesShortcutsIsKept_andFirstInAFileWithoutIt() = runTest {
        val between = WidgetButtons(listOf("LOTUS", "JAPA"), hasHomeShortcuts = true, homeShortcutsAt = 1)
        backups.restore(data.copy(widgets = listOf(between)))
        val file = file().decodeToString()
        assertEquals(listOf(between), widgetsIn(file.encodeToByteArray()))
        val older = file.replace("\"version\":11", "\"version\":10").replace(",\"homeShortcutsAt\":1", "")
        assertEquals(listOf(between.copy(homeShortcutsAt = 0)), widgetsIn(older.encodeToByteArray()))
    }

    @Test
    fun rejectsWidgetsThatMakeNoSense() = runTest {
        backups.restore(data)
        val good = file().decodeToString()
        suspend fun assertInvalidWith(old: String, new: String) {
            assertTrue(old in good, "$old is not in $good")
            val read = backups.read(good.replaceFirst(old, new).encodeToByteArray())
            assertEquals(BackupReadResult.Rejected(BackupRejection.INVALID), read, new)
        }

        val sections = "[\"LOTUS\",\"JAPA\"]"
        // It would show nothing.
        assertInvalidWith(sections, "[]")
        assertInvalidWith(sections, "[\"JAPA\",\"JAPA\"]")
        assertInvalidWith(sections, "[\"two words\"]")
        assertInvalidWith(sections, "[\"two\\nlines\"]")
        assertInvalidWith(sections, "[\"\"]")
        assertInvalidWith(sections, "[\"${"X".repeat(101)}\"]")
        assertInvalidWith(sections, "[${List(51) { "\"S$it\"" }.joinToString(",")}]")
        assertInvalidWith(sections, "\"JAPA\"")
        assertInvalidWith("\"homeShortcuts\":true", "\"homeShortcuts\":null")
        assertInvalidWith("\"homeShortcuts\":true", "\"homeShortcuts\":true,\"id\":7")
        // Past the end, before the start, and without them.
        val home = "\"homeShortcuts\":true,\"homeShortcutsAt\":"
        assertInvalidWith("${home}0", "${home}1")
        assertInvalidWith("\"homeShortcutsAt\":0", "\"homeShortcutsAt\":-1")
        assertInvalidWith("\"homeShortcutsAt\":0", "\"homeShortcutsAt\":1")
        val more = "{\"sections\":[],\"homeShortcuts\":true},".repeat(MAX_BACKUP_WIDGETS - 1)
        assertInvalidWith("\"widgets\":[", "\"widgets\":[$more")
    }

    @Test
    fun moreWidgetsThanAFileCanHold_stillMakeAFileThatRestores() = runTest {
        val many = FakeWidgetButtons(List(MAX_BACKUP_WIDGETS + 1) { saved.first() })
        assertEquals(MAX_BACKUP_WIDGETS, widgetsIn(file(testBackups(database, widgets = many))).size)
    }

    @Test
    fun whenOnlyTheWidgetsFail_theDataIsRestoredAndTheFailureLogged() = runTest {
        val logger = RecordingLogger()
        val failing = FakeWidgetButtons(failsToRestore = true)

        val outcome = testBackups(database, widgets = failing, logger = logger).restore(data)

        assertEquals(Outcome.Success(Unit), outcome)
        assertEquals(listOf(count), assertIs<BackupReadResult.Ready>(backups.read(file())).data.counts)
        assertEquals(1, logger.errors.size)
    }

    @Test
    fun whenTheDataFails_theWidgetsStayAsTheyAre() = runTest {
        val group = CountGroup(5, "Navaratri", null, 1, null, Instant.fromEpochMilliseconds(1_000))
        assertIs<Outcome.Failure>(backups.restore(data.copy(groups = listOf(group, group))))
        assertNull(widgets.restored)
    }
}
