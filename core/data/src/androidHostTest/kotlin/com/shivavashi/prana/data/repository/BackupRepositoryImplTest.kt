package com.shivavashi.prana.data.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.model.BackupData
import com.shivavashi.prana.model.BackupReadResult
import com.shivavashi.prana.model.BackupRejection
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.CountGroup
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.CounterViewMode
import com.shivavashi.prana.model.DailyCount
import com.shivavashi.prana.model.GroupMember
import com.shivavashi.prana.model.MAX_BACKUP_BYTES
import com.shivavashi.prana.model.SortField
import com.shivavashi.prana.model.SortOption
import com.shivavashi.prana.model.ThemeMode
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowStatus
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

/** Backup and restore against the real queries, and the checks on a picked file. */
class BackupRepositoryImplTest {

    private val dispatchers = object : DispatcherProvider {
        private val immediate: CoroutineDispatcher = Dispatchers.Unconfined
        override val io = immediate
        override val default = immediate
        override val main = immediate
    }

    private val clock = object : Clock {
        override fun now() = Instant.parse("2026-12-21T10:00:00Z")
    }

    private val drivers = mutableListOf<JdbcSqliteDriver>()
    private lateinit var backups: BackupRepositoryImpl

    /** Every field away from its default, including a finished count and a negative day. */
    private val data = BackupData(
        createdAt = clock.now(),
        counts = listOf(
            Count(
                id = 3,
                title = "गायत्री \"108\"",
                done = 108,
                goal = 108,
                startedAt = Instant.fromEpochMilliseconds(1_000),
                view = CounterViewMode.CLASSIC,
                sound = false,
                haptics = true,
                completedAt = Instant.fromEpochMilliseconds(2_000),
            ),
            Count(id = 7, title = "Hanuman", done = 0, goal = null, startedAt = Instant.fromEpochMilliseconds(3_000)),
        ),
        groups = listOf(
            CountGroup(
                id = 5,
                name = "Navaratri",
                description = "Family",
                target = 1000,
                targetDate = LocalDate(2026, 12, 31),
                createdAt = Instant.fromEpochMilliseconds(4_000),
                collapsed = true,
            ),
            CountGroup(6, "Empty", null, 1, null, Instant.fromEpochMilliseconds(5_000)),
        ),
        members = listOf(GroupMember(5, 3, 2), GroupMember(5, 7, 0)),
        daily = listOf(
            DailyCount(3, LocalDate(2026, 12, 19), 110),
            DailyCount(3, LocalDate(2026, 12, 20), -2),
            DailyCount(12, LocalDate(2026, 12, 20), 11),
        ),
        settings = CounterSettings(
            defaultView = CounterViewMode.BIG_MINUS,
            sound = false,
            haptics = false,
            sort = SortOption(SortField.TITLE, descending = false),
            theme = ThemeMode.DARK,
            keepScreenOn = false,
            volumeKeys = true,
        ),
        vows = listOf(
            // Its count was deleted, but it is still being kept.
            Vow(5, 12, "Shiva", "", 11, 21, LocalDate(2026, 12, 15), restartOnMiss = false),
            Vow(
                id = 2,
                countId = 3,
                countTitle = "Gayatri",
                intention = "For peace",
                dailyAmount = 108,
                lengthDays = 40,
                startDay = LocalDate(2026, 10, 1),
                restartOnMiss = true,
                status = VowStatus.COMPLETED,
                closedDay = LocalDate(2026, 11, 12),
                keptDays = 40,
                missedDays = 2,
            ),
        ),
        lotusCarried = 5_000,
        lotusAdded = -300,
    )

    private fun newDatabase(): PranaDatabase {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        drivers += driver
        PranaDatabase.Schema.create(driver)
        return PranaDatabase(driver)
    }

    private fun repository(database: PranaDatabase) = BackupRepositoryImpl(database, dispatchers, clock)

    @BeforeTest
    fun setUp() {
        backups = repository(newDatabase())
    }

    @AfterTest
    fun tearDown() = drivers.forEach { it.close() }

    private suspend fun exported(from: BackupRepositoryImpl = backups): BackupData {
        val bytes = (from.export() as Outcome.Success).value
        return (from.read(bytes) as BackupReadResult.Ready).data
    }

    private suspend fun json(): String {
        backups.restore(data)
        return (backups.export() as Outcome.Success).value.decodeToString()
    }

    private suspend fun assertRejected(reason: BackupRejection, text: String) =
        assertEquals(BackupReadResult.Rejected(reason), backups.read(text.encodeToByteArray()), text)

    /** A good file with [old] swapped for [new] is rejected as invalid. */
    private suspend fun assertInvalidWith(old: String, new: String) {
        val good = json()
        assertTrue(old in good, "$old is not in $good")
        assertRejected(BackupRejection.INVALID, good.replaceFirst(old, new))
    }

    @Test
    fun everyFieldSurvivesBackupAndRestoreIntoAnotherPhone() = runTest {
        backups.restore(data)
        val bytes = (backups.export() as Outcome.Success).value

        val other = repository(newDatabase())
        other.restore((other.read(bytes) as BackupReadResult.Ready).data)

        assertEquals(data, exported(other))
        assertContentEquals(bytes, (other.export() as Outcome.Success).value)
    }

    @Test
    fun anEmptyAppBacksUpAndRestores() = runTest {
        val empty = exported()
        assertEquals(
            BackupData(clock.now(), emptyList(), emptyList(), emptyList(), emptyList(), CounterSettings()),
            empty,
        )
        backups.restore(data)
        backups.restore(empty)
        assertEquals(empty, exported())
    }

    @Test
    fun restoreReplacesExistingDataAndNewRowsGetNewIds() = runTest {
        val database = newDatabase()
        val counts = CountsRepositoryImpl(database, dispatchers, clock)
        val groups = GroupsRepositoryImpl(database, dispatchers, clock)
        val old = (counts.create("Old", null) as Outcome.Success).value
        counts.adjust(old, 5)
        groups.create("Old group", null, 10, null, setOf(old))
        backups = repository(database)

        backups.restore(data)

        assertEquals(data, exported())
        val added = (counts.create("New", null) as Outcome.Success).value
        assertTrue(added > 12, "id $added would take over the japa of a deleted count's vow")
        assertEquals(emptyList(), groups.observeDailyTotals(6).first())
    }

    @Test
    fun aBackupLeavesOutRowsOfDeletedCounts() = runTest {
        val database = newDatabase()
        val counts = CountsRepositoryImpl(database, dispatchers, clock)
        val id = (counts.create("A", null) as Outcome.Success).value
        counts.adjust(id, 1)
        GroupsRepositoryImpl(database, dispatchers, clock).create("G", null, 10, null, setOf(id))
        counts.delete(id)

        val saved = exported(repository(database))

        assertEquals(emptyList(), saved.members)
        assertEquals(emptyList(), saved.daily)
    }

    @Test
    fun aFailureMidwayChangesNothing() = runTest {
        backups.restore(data)
        // The counts and the first group are written before the repeated group id fails.
        val broken = data.copy(
            counts = listOf(data.counts[1]),
            groups = listOf(data.groups[0], data.groups[0]),
        )

        val outcome = backups.restore(broken)

        assertIs<Outcome.Failure>(outcome)
        assertEquals(data, exported())
    }

    @Test
    fun aFileFromBeforeTheScreenAndVolumeKeySettingsStillRestores() = runTest {
        val newFields = ",\"keepScreenOn\":false,\"volumeKeys\":true"
        val good = json()
        assertTrue(newFields in good, good)

        val read = backups.read(good.replace(newFields, "").encodeToByteArray())

        val expected = data.copy(settings = data.settings.copy(keepScreenOn = true, volumeKeys = false))
        assertEquals(BackupReadResult.Ready(expected), read)
    }

    @Test
    fun aVersionOneFileStillRestoresWithoutVowsOrLotus() = runTest {
        val good = json()
        val vows = good.substring(good.indexOf(",\"vows\":"), good.length - 1)
        val old = good.replace(vows, "")
            .replace("\"version\":3", "\"version\":1")
            .replace(",{\"countId\":12,\"day\":\"2026-12-20\",\"amount\":11}", "")

        val read = backups.read(old.encodeToByteArray())

        val expected = data.copy(
            vows = emptyList(),
            lotusCarried = 0,
            lotusAdded = 0,
            daily = data.daily.filter { it.countId == 3L },
        )
        assertEquals(BackupReadResult.Ready(expected), read)
    }

    @Test
    fun aVersionTwoFileStillRestoresWithNothingAddedToTheLotus() = runTest {
        val added = ",\"lotusAdded\":-300"
        val good = json()
        assertTrue(added in good, good)

        val read = backups.read(
            good.replace(added, "").replace("\"version\":3", "\"version\":2").encodeToByteArray(),
        )

        assertEquals(BackupReadResult.Ready(data.copy(lotusAdded = 0)), read)
    }

    @Test
    fun rejectsVowsThatMakeNoSense() = runTest {
        assertInvalidWith("\"dailyAmount\":11", "\"dailyAmount\":0")
        assertInvalidWith("\"dailyAmount\":11", "\"dailyAmount\":100001")
        assertInvalidWith("\"lengthDays\":40", "\"lengthDays\":366")
        assertInvalidWith("\"keptDays\":40", "\"keptDays\":41")
        assertInvalidWith("\"missedDays\":2", "\"missedDays\":-1")
        assertInvalidWith("\"startDay\":\"2026-10-01\"", "\"startDay\":\"soon\"")
        assertInvalidWith("COMPLETED", "WON")
        assertInvalidWith("\"status\":\"ACTIVE\",\"closedDay\":null", "\"status\":\"ENDED\",\"closedDay\":null")
        assertInvalidWith("\"closedDay\":null", "\"closedDay\":\"2026-12-20\"")
        assertInvalidWith("\"id\":5,\"countId\":12", "\"id\":2,\"countId\":12")
        assertInvalidWith("\"lotusCarried\":5000", "\"lotusCarried\":9000000000000")
        assertInvalidWith("\"lotusAdded\":-300", "\"lotusAdded\":-9000000000000")
        // A vow follows a count or a group, not both or neither.
        assertInvalidWith("\"missedDays\":2,\"groupId\":null", "\"missedDays\":2,\"groupId\":5")
        assertInvalidWith("\"id\":2,\"countId\":3", "\"id\":2,\"countId\":0")
        // Days without a count are allowed only for the vow that needs them.
        assertInvalidWith("\"id\":5,\"countId\":12", "\"id\":5,\"countId\":3")
    }

    @Test
    fun rejectsFilesThatAreNotABackup() = runTest {
        val good = json()
        listOf("", "hello", "{}", "[]", "[".repeat(100_000), "{\"a\":".repeat(100_000), good.dropLast(10))
            .forEach { assertRejected(BackupRejection.INVALID, it) }
        assertInvalidWith("prana-backup", "other-app")
        assertInvalidWith("\"version\":3", "\"version\":0")
        assertInvalidWith("\"counts\":", "\"extra\":1,\"counts\":")
        assertInvalidWith("\"done\":108,", "")
        val notUtf8 = good.encodeToByteArray().also { it[good.indexOf("Hanuman")] = 0xFF.toByte() }
        assertEquals(BackupReadResult.Rejected(BackupRejection.INVALID), backups.read(notUtf8))
    }

    @Test
    fun rejectsANewerVersionEvenWithUnknownFields() = runTest {
        assertRejected(
            BackupRejection.NEWER_VERSION,
            json().replaceFirst("\"version\":3", "\"version\":4,\"panchang\":[[{}]]"),
        )
    }

    @Test
    fun rejectsATooLargeFile() = runTest {
        assertEquals(
            BackupReadResult.Rejected(BackupRejection.TOO_LARGE),
            backups.read(ByteArray(MAX_BACKUP_BYTES + 1)),
        )
    }

    @Test
    fun rejectsValuesOutOfRange() = runTest {
        assertInvalidWith("\"id\":3", "\"id\":0")
        assertInvalidWith("\"id\":5", "\"id\":9223372036854775807")
        assertInvalidWith("\"done\":108", "\"done\":-1")
        assertInvalidWith("\"done\":108", "\"done\":99999999999")
        assertInvalidWith("\"goal\":108", "\"goal\":-1")
        assertInvalidWith("\"target\":1000", "\"target\":-1")
        assertInvalidWith("\"baseline\":2", "\"baseline\":-1")
        assertInvalidWith("\"startedAt\":1000", "\"startedAt\":-1")
        assertInvalidWith("\"completedAt\":2000", "\"completedAt\":999999999999999999")
        assertInvalidWith("\"title\":\"Hanuman\"", "\"title\":\"${"x".repeat(10_001)}\"")
        assertInvalidWith("\"description\":\"Family\"", "\"description\":\"${"x".repeat(10_001)}\"")
    }

    @Test
    fun rejectsBadDatesAndNames() = runTest {
        assertInvalidWith("\"targetDate\":\"2026-12-31\"", "\"targetDate\":\"2026-02-30\"")
        assertInvalidWith("\"day\":\"2026-12-19\"", "\"day\":\"19/12/2026\"")
        assertInvalidWith("\"day\":\"2026-12-19\"", "\"day\":\"+999999-01-01\"")
        assertInvalidWith("CLASSIC", "ROUND")
        assertInvalidWith("BIG_MINUS", "ROUND")
        assertInvalidWith("TITLE", "SIZE")
        assertInvalidWith("DARK", "BLUE")
    }

    @Test
    fun rejectsDuplicatesAndBrokenReferences() = runTest {
        assertInvalidWith("\"id\":7", "\"id\":3")
        assertInvalidWith("\"id\":6", "\"id\":5")
        assertInvalidWith("{\"groupId\":5,\"countId\":7", "{\"groupId\":5,\"countId\":3")
        assertInvalidWith("\"day\":\"2026-12-20\"", "\"day\":\"2026-12-19\"")
        assertInvalidWith("{\"groupId\":5", "{\"groupId\":99")
        assertInvalidWith("\"countId\":7", "\"countId\":99")
        assertInvalidWith("{\"countId\":3,\"day\"", "{\"countId\":99,\"day\"")
    }
}
