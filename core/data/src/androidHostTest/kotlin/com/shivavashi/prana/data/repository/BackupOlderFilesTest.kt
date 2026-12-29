package com.shivavashi.prana.data.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.domain.usecase.TimeZoneProvider
import com.shivavashi.prana.model.BackupReadResult
import com.shivavashi.prana.model.BackupRejection
import com.shivavashi.prana.model.GroupProgress
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Backup files of versions 1 to 8, whose groups and memberships had two more fields. */
class BackupOlderFilesTest {

    private val drivers = mutableListOf<JdbcSqliteDriver>()
    private lateinit var backups: BackupRepositoryImpl

    private fun newDatabase(): PranaDatabase {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        drivers += driver
        PranaDatabase.Schema.create(driver)
        return PranaDatabase(driver)
    }

    private fun repository(database: PranaDatabase) = testBackups(database, backupClock)

    @BeforeTest
    fun setUp() {
        backups = repository(newDatabase())
    }

    @AfterTest
    fun tearDown() = drivers.forEach { it.close() }

    /** What the app writes now, with [fullBackup] in it. */
    private suspend fun json(): String {
        backups.restore(fullBackup)
        return (backups.export() as Outcome.Success).value.decodeToString()
    }

    private suspend fun assertInvalid(file: String, old: String, new: String) {
        assertTrue(old in file, "$old is not in $file")
        val edited = file.replaceFirst(old, new)
        val expected = BackupReadResult.Rejected(BackupRejection.INVALID)
        assertEquals(expected, backups.read(edited.encodeToByteArray()), edited)
    }

    /** The groups as the app shows them. */
    private fun groupTotals(database: PranaDatabase) = runBlocking {
        val counts = CountsRepositoryImpl(database, testStorage(), backupClock, TimeZoneProvider.System)
        val groups = GroupsRepositoryImpl(database, testStorage(), backupClock)
        val byId = counts.observeCounts().first().associateBy { it.id }
        val members = groups.observeMembers().first()
        groups.observeGroups().first().associate {
            it.name to GroupProgress.of(it, members, byId, LocalDate(2026, 12, 23)).done
        }
    }

    @Test
    fun aVersionEightFileStillRestoresWithTheSameTotals() = runTest {
        val phone = newDatabase()

        val read = backups.read(BACKUP_FILE_VERSION_8.encodeToByteArray())
        assertEquals(BackupReadResult.Ready(fullBackup), read)
        val restored = repository(phone)
        restored.restore((read as BackupReadResult.Ready).data)

        val saved = (restored.export() as Outcome.Success).value
        assertEquals(BackupReadResult.Ready(fullBackup), backups.read(saved))
        assertEquals(mapOf("Navaratri" to 108, "Empty" to 0), groupTotals(phone))
    }

    @Test
    fun olderFilesRestoreWithTheSameTotals() = runTest {
        // Files before version 4 can't have the vows of a newer one, so theirs go, with all that follows.
        (1..7).forEach { version ->
            val content = if (version < 4) {
                BACKUP_FILE_VERSION_8.substringBefore(",\"vows\":") + "}"
            } else {
                BACKUP_FILE_VERSION_8
            }
            val file = content.replace("\"version\":8", "\"version\":$version")
            val phone = newDatabase()
            val read = assertIs<BackupReadResult.Ready>(backups.read(file.encodeToByteArray())).data
            assertEquals(fullBackup.groups, read.groups, "version $version")
            assertEquals(fullBackup.members, read.members, "version $version")
            assertIs<Outcome.Success<Unit>>(repository(phone).restore(read))
            assertEquals(mapOf("Navaratri" to 108, "Empty" to 0), groupTotals(phone), "version $version")
        }
    }

    @Test
    fun aNewFileHasNoneOfTheRemovedFields() = runTest {
        val file = json()
        assertTrue(file.startsWith("{\"format\":\"prana-backup\",\"version\":14,"), file)
        assertFalse("collapsed" in file, file)
        assertFalse("baseline" in file, file)
        assertFalse("volumeKeys" in file, file)
        // That, the version, one new setting, the place of Home's shortcuts, the rhythm of a vow, its results
        // from before an edit and the deleted counts are all that changed.
        val old = BACKUP_FILE_VERSION_8.replace("\"version\":8", "\"version\":14")
            .replace("\"showShortcuts\":false", "\"showShortcuts\":false,\"showEyesClosed\":true")
            .replace(Regex("\"homeShortcuts\":\\w+"), "$0,\"homeShortcutsAt\":0")
            .replace(Regex(",\"(collapsed|baseline|volumeKeys)\":\\w+"), "")
            .replace(Regex("\"done\":\\[(\\{[^}]*\\},?)*]"), "$0,$dailyRhythm")
            .dropLast(1) + ",\"deletedCounts\":[]}"
        assertEquals(old, file)
    }

    private val dailyRhythm = "\"rhythm\":\"DAILY\",\"weekdays\":[],\"monthDay\":null,\"target\":null," +
        "\"countsJapa\":false,\"amounts\":[],\"past\":null"

    /** The app only ever wrote 0, so the group counts the whole total, as it does for every other count. */
    @Test
    fun anEditedBaselineIsIgnored() = runTest {
        val file = BACKUP_FILE_VERSION_8.replaceFirst("\"baseline\":0", "\"baseline\":8")
        val phone = newDatabase()

        val read = assertIs<BackupReadResult.Ready>(backups.read(file.encodeToByteArray())).data
        repository(phone).restore(read)

        assertEquals(fullBackup, read)
        assertEquals(108, groupTotals(phone)["Navaratri"])
    }

    @Test
    fun rejectsCollapsedAndBaselineThatMakeNoSenseInOlderFiles() = runTest {
        suspend fun assertInvalidOldFile(old: String, new: String) = assertInvalid(BACKUP_FILE_VERSION_8, old, new)
        assertInvalidOldFile("\"baseline\":0", "\"baseline\":-1")
        assertInvalidOldFile("\"baseline\":0", "\"baseline\":99999999999")
        assertInvalidOldFile("\"baseline\":0", "\"baseline\":null")
        assertInvalidOldFile(",\"baseline\":0", "")
        assertInvalidOldFile("\"collapsed\":true", "\"collapsed\":2")
        assertInvalidOldFile(",\"collapsed\":true", "")
        // Other unknown fields are refused as before.
        assertInvalidOldFile("\"baseline\":0", "\"baseline\":0,\"extra\":1")
        assertInvalidOldFile("\"collapsed\":true", "\"collapsed\":true,\"extra\":1")
    }

    @Test
    fun rejectsCollapsedAndBaselineInANewFile() = runTest {
        assertInvalid(json(), "\"createdAt\":4000", "\"createdAt\":4000,\"collapsed\":false")
        assertInvalid(json(), "\"groupId\":5,\"countId\":3", "\"groupId\":5,\"countId\":3,\"baseline\":0")
        assertInvalid(BACKUP_FILE_VERSION_8, "\"version\":8", "\"version\":9")
    }
}
