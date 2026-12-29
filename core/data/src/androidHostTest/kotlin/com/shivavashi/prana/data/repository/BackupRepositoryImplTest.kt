package com.shivavashi.prana.data.repository

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.domain.usecase.TimeZoneProvider
import com.shivavashi.prana.model.BackupData
import com.shivavashi.prana.model.BackupReadResult
import com.shivavashi.prana.model.BackupRejection
import com.shivavashi.prana.model.BreathChoices
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.CounterViewMode
import com.shivavashi.prana.model.DailyCount
import com.shivavashi.prana.model.DeletedCount
import com.shivavashi.prana.model.GroupInput
import com.shivavashi.prana.model.GroupMember
import com.shivavashi.prana.model.MAX_BACKUP_BYTES
import com.shivavashi.prana.model.SortField
import com.shivavashi.prana.model.SortOption
import com.shivavashi.prana.model.ThemeMode
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowRhythm
import com.shivavashi.prana.model.VowStatus
import com.shivavashi.prana.model.VowTarget
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** Backup and restore against the real queries, and the checks on a picked file. */
class BackupRepositoryImplTest {

    private val clock = backupClock
    private val data = fullBackup

    private val drivers = mutableListOf<JdbcSqliteDriver>()
    private lateinit var backups: BackupRepositoryImpl

    /** What a file from before version 6 has of [data]. */
    private val dataBeforeVersion6 =
        data.copy(breath = null, lastCountedId = null, shortcuts = null, widgets = emptyList())

    /** The ones of [data] that a restore of a file without shortcuts keeps. */
    private val shortcutsKept = listOf("breathe:OM", "silence.insights")

    private fun newDatabase(): PranaDatabase {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        drivers += driver
        PranaDatabase.Schema.create(driver)
        return PranaDatabase(driver)
    }

    private fun repository(database: PranaDatabase) = testBackups(database, clock)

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

    /** The file of version 8 with [data], on a phone that has the same data. */
    private suspend fun version8Json(): String {
        backups.restore(data)
        return BACKUP_FILE_VERSION_8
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

    /** One field at a time, so that two fields swapped with each other can't go unnoticed. */
    @Test
    fun everySettingIsSavedBackedUpAndRestoredIntoItsOwnField() = runTest {
        listOf(
            CounterSettings(defaultView = CounterViewMode.CLASSIC),
            CounterSettings(sound = false),
            CounterSettings(haptics = false),
            CounterSettings(sort = SortOption(SortField.COUNT, descending = true)),
            CounterSettings(sort = SortOption(SortField.STARTED, descending = false)),
            CounterSettings(theme = ThemeMode.LIGHT),
            CounterSettings(keepScreenOn = false),
            CounterSettings(showShortcuts = false),
            CounterSettings(showEyesClosed = false),
        ).forEach { changed ->
            val database = newDatabase()
            val settings = SettingsRepositoryImpl(database, testStorage())
            settings.update { changed }
            assertEquals(changed, settings.observe().first())

            val saved = exported(repository(database))
            assertEquals(changed, saved.settings)

            val otherPhone = newDatabase()
            repository(otherPhone).restore(saved)
            assertEquals(changed, SettingsRepositoryImpl(otherPhone, testStorage()).observe().first())
        }
    }

    /** Files already saved hold these names, so they can never change. */
    @Test
    fun theSettingsKeepTheirNamesInTheFile() = runTest {
        val expected = "\"settings\":{\"defaultView\":\"BIG_MINUS\",\"sound\":false,\"haptics\":false," +
            "\"sortField\":\"TITLE\",\"sortDescending\":false,\"theme\":\"DARK\"," +
            "\"keepScreenOn\":false,\"showShortcuts\":false,\"showEyesClosed\":true}"
        val file = json()
        assertTrue(expected in file, file)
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
        // A file without Breathe choices, shortcuts or widgets leaves the phone's own.
        assertEquals(empty.copy(breath = data.breath, shortcuts = shortcutsKept, widgets = data.widgets), exported())
    }

    @Test
    fun restoreReplacesExistingDataAndNewRowsGetNewIds() = runTest {
        val database = newDatabase()
        val counts = CountsRepositoryImpl(database, testStorage(), clock, TimeZoneProvider.System)
        val groups = GroupsRepositoryImpl(database, testStorage(), clock)
        val old = (counts.create("Old", null) as Outcome.Success).value
        counts.adjust(old, 5)
        groups.create(GroupInput("Old group", null, 10, null, setOf(old)))
        backups = repository(database)

        // The file has another count with the id of the last one counted on.
        backups.restore(
            data.copy(counts = data.counts + Count(old, "Other", 0, null, clock.now()), lastCountedId = null),
        )
        assertNull(counts.observeLastCounted().first())
        backups.restore(data)

        assertEquals(data, exported())
        val added = (counts.create("New", null) as Outcome.Success).value
        assertTrue(added > 7, "id $added is taken")
        assertEquals(emptyList(), groups.observeDailyTotals(6).first())
    }

    @Test
    fun aDeletedCountComesBackOnAnotherPhoneWithItsDaysAndGroup() = runTest {
        val database = newDatabase()
        val counts = CountsRepositoryImpl(database, testStorage(), clock, TimeZoneProvider.System)
        val id = (counts.create("A", 108) as Outcome.Success).value
        counts.adjust(id, 9)
        GroupsRepositoryImpl(database, testStorage(), clock).create(GroupInput("G", null, 10, null, setOf(id)))
        val before = counts.observeCount(id).first()
        counts.delete(id)

        val otherPhone = newDatabase()
        repository(otherPhone).restore(exported(repository(database)))

        val restored = CountsRepositoryImpl(otherPhone, testStorage(), clock, TimeZoneProvider.System)
        // A new count never takes over the id, and with it the days, of a deleted one.
        assertTrue((restored.create("New", null) as Outcome.Success).value > id)
        restored.bringBack(id, "unused")
        assertEquals(before, restored.observeCount(id).first())
        assertEquals(9, restored.observeDailyTotals(id).first().single().amount)
        val members = GroupsRepositoryImpl(otherPhone, testStorage(), clock).observeMembers().first()
        assertEquals(listOf(id), members.map { it.countId })
    }

    @Test
    fun deletedCountsAndTheDaysOfErasedOnesSurviveBackupAndRestore() = runTest {
        val day = LocalDate(2026, 12, 18)
        val old = Count(9, "", 4, null, Instant.fromEpochMilliseconds(0))
        val deleted =
            listOf(DeletedCount(data.counts[0].copy(id = 8), deletedAt = clock.now()), DeletedCount(old, null))
        val withDeleted = data.copy(
            deletedCounts = deleted,
            members = data.members + GroupMember(5, 8),
            daily = listOf(DailyCount(0, day, 27)) + data.daily + DailyCount(8, day, 108) + DailyCount(9, day, 4),
        )
        backups.restore(withDeleted)
        assertEquals(withDeleted, exported())
        // Restoring a file without them forgets them.
        backups.restore(data)
        assertEquals(data, exported())
    }

    @Test
    fun rejectsDeletedCountsThatMakeNoSense() = runTest {
        val count = "{\"id\":7,\"title\":\"A\",\"done\":1,\"goal\":null,\"startedAt\":0,\"view\":null," +
            "\"sound\":null,\"haptics\":null,\"completedAt\":null}"
        fun deleted(count: String, deletedAt: Long = 5) =
            "\"deletedCounts\":[{\"count\":$count,\"deletedAt\":$deletedAt}]"
        assertInvalidWith("\"deletedCounts\":[]", deleted(count)) // the id of a count that is there
        assertInvalidWith("\"deletedCounts\":[]", deleted(count.replace("\"id\":7", "\"id\":0")))
        assertInvalidWith("\"deletedCounts\":[]", deleted(count.replace("\"id\":7", "\"id\":8"), deletedAt = -1))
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

    /** Version 9 files were also written while the volume keys could count. */
    @Test
    fun aFileWithTheRemovedVolumeKeysSettingStillRestores() = runTest {
        val good = json()
        listOf(true, false).forEach { on ->
            val old = good.replaceFirst("\"showShortcuts\":", "\"volumeKeys\":$on,\"showShortcuts\":")
            assertTrue("\"volumeKeys\":$on" in old, old)
            assertEquals(BackupReadResult.Ready(data), backups.read(old.encodeToByteArray()))
        }
    }

    @Test
    fun aFileFromBeforeTheNewerSettingsStillRestores() = runTest {
        val newFields = ",\"keepScreenOn\":false,\"volumeKeys\":true,\"showShortcuts\":false"
        val good = version8Json()
        assertTrue(newFields in good, good)

        val read = backups.read(good.replace(newFields, "").encodeToByteArray())

        val expected = data.copy(
            settings = data.settings.copy(keepScreenOn = true, showShortcuts = true),
        )
        assertEquals(BackupReadResult.Ready(expected), read)
    }

    /** The file with version [number], without `vows` and what follows it, and then [end]. */
    private suspend fun olderFile(number: Int, end: String): String {
        val good = version8Json()
        return good.substring(0, good.indexOf(",\"vows\":")).replace("\"version\":8", "\"version\":$number") + end + "}"
    }

    @Test
    fun aVersionOneFileStillRestoresWithoutVowsOrLotus() = runTest {
        val read = backups.read(olderFile(1, end = "").encodeToByteArray())
        val expected = dataBeforeVersion6.copy(
            vows = emptyList(),
            lotusCarried = 0,
            lotusAdded = 0,
            silence = emptyList(),
        )
        assertEquals(BackupReadResult.Ready(expected), read)
    }

    private fun japaVow(
        id: Int,
        countId: Int,
        groupId: Int? = null,
        amount: Int = 108,
        status: String = "\"ACTIVE\",\"closedDay\":null",
    ) = "{\"id\":$id,\"countId\":$countId,\"countTitle\":\"Old\",\"intention\":\"For peace\"," +
        "\"dailyAmount\":$amount,\"lengthDays\":40,\"startDay\":\"2026-12-19\",\"restartOnMiss\":true," +
        "\"status\":$status,\"keptDays\":0,\"missedDays\":0,\"groupId\":$groupId}"

    private suspend fun fileWithJapaVows(vararg vows: String, version: Int = 3) =
        olderFile(version, ",\"vows\":[${vows.joinToString(",")}],\"lotusCarried\":5000")

    private fun actionVow(id: Long, name: String, action: String, vararg kept: Int) = Vow(
        id = id,
        name = name,
        intention = "For peace",
        actions = listOf(action),
        length = 40,
        startDay = LocalDate(2026, 12, 19),
        restartOnMiss = true,
        done = kept.associate { LocalDate(2026, 12, it) to setOf(0) },
    )

    @Test
    fun japaVowsOfOlderFiles_becomeActionsAndKeepTheirDays() = runTest {
        val memberOfDeletedCount = "{\"groupId\":5,\"countId\":12,\"baseline\":0}"
        // Count 3 has 110 on the 19th; count 12 was deleted and is only in the file for its vow and group 5.
        val file = fileWithJapaVows(
            japaVow(id = 1, countId = 3),
            japaVow(id = 2, countId = 12, amount = 11),
            japaVow(id = 4, countId = 0, groupId = 5, amount = 9),
            japaVow(id = 6, countId = 3, status = "\"ENDED\",\"closedDay\":\"2026-12-20\""),
        )
            .replace("\"amount\":-2}", "\"amount\":-2},{\"countId\":12,\"day\":\"2026-12-20\",\"amount\":11}")
            .replace("\"countId\":7,\"baseline\":0}", "\"countId\":7,\"baseline\":0},$memberOfDeletedCount")

        val expected = dataBeforeVersion6.copy(
            vows = listOf(
                actionVow(1, "गायत्री \"108\"", "108 japa", 19),
                actionVow(2, "Old", "11 japa", 20),
                // On the 20th the group has 11 - 2.
                actionVow(4, "Navaratri", "9 japa", 19, 20),
                actionVow(6, "गायत्री \"108\"", "108 japa")
                    .copy(status = VowStatus.ENDED, closedDay = LocalDate(2026, 12, 20)),
            ),
            // The deleted count's days are gone, but the lotus keeps their japa.
            lotusCarried = 5_011,
            lotusAdded = 0,
            silence = emptyList(),
        )
        assertEquals(BackupReadResult.Ready(expected), backups.read(file.encodeToByteArray()))
        assertIs<Outcome.Success<Unit>>(backups.restore(expected))
        val restored = expected.copy(
            vows = expected.vows.reversed(),
            breath = data.breath,
            shortcuts = shortcutsKept,
            widgets = data.widgets,
        )
        assertEquals(restored, exported())
    }

    @Test
    fun rejectsJapaVowsThatMakeNoSense() = runTest {
        suspend fun assertInvalid(vow: String) = assertRejected(BackupRejection.INVALID, fileWithJapaVows(vow))
        assertIs<BackupReadResult.Ready>(backups.read(fileWithJapaVows(japaVow(1, 3)).encodeToByteArray()))
        assertInvalid(japaVow(1, 3, amount = 0))
        assertInvalid(japaVow(1, 3, amount = 100_001))
        // It follows a count or a group, not both or neither.
        assertInvalid(japaVow(1, 3, groupId = 5))
        assertInvalid(japaVow(1, 0))
        assertInvalid(japaVow(1, 3, status = "\"WON\",\"closedDay\":null"))
        // Each version takes only its own kind of vow.
        assertRejected(BackupRejection.INVALID, fileWithJapaVows(japaVow(1, 3), version = 4))
        assertRejected(BackupRejection.INVALID, version8Json().replace("\"version\":8", "\"version\":3"))
    }

    @Test
    fun rejectsVowsThatMakeNoSense() = runTest {
        assertInvalidWith("[\"Lamp\",\"Shloka\"]", "[]")
        assertInvalidWith("[\"Lamp\",\"Shloka\"]", "[\"Lamp\",\" \"]")
        assertInvalidWith("[\"Lamp\",\"Shloka\"]", "[${List(11) { "\"Lamp\"" }.joinToString(",")}]")
        assertInvalidWith("\"actions\":[0,1]", "\"actions\":[0,2]")
        assertInvalidWith("\"actions\":[0,1]", "\"actions\":[1,1]")
        assertInvalidWith("\"actions\":[0,1]", "\"actions\":[]")
        assertInvalidWith("\"day\":\"2026-12-17\"", "\"day\":\"2026-12-15\"")
        assertInvalidWith("\"day\":\"2026-12-17\"", "\"day\":\"2026-02-30\"")
        assertInvalidWith("\"lengthDays\":40", "\"lengthDays\":366")
        assertInvalidWith("\"keptDays\":40", "\"keptDays\":41")
        assertInvalidWith("\"missedDays\":2", "\"missedDays\":-1")
        assertInvalidWith("\"startDay\":\"2026-10-01\"", "\"startDay\":\"soon\"")
        assertInvalidWith("COMPLETED", "WON")
        assertInvalidWith("\"status\":\"ACTIVE\",\"closedDay\":null", "\"status\":\"ENDED\",\"closedDay\":null")
        assertInvalidWith("\"closedDay\":null", "\"closedDay\":\"2026-12-20\"")
        assertInvalidWith("\"id\":5,\"name\":\"Morning\"", "\"id\":2,\"name\":\"Morning\"")
        assertInvalidWith("\"lotusCarried\":5000", "\"lotusCarried\":9000000000000")
        assertInvalidWith("\"lotusAdded\":-300", "\"lotusAdded\":-9000000000000")
    }

    private val rhythms = listOf(
        VowRhythm.Weekly(setOf(DayOfWeek.MONDAY, DayOfWeek.SUNDAY)),
        VowRhythm.Monthly(day = 31),
        VowRhythm.Monthly(day = null),
        VowRhythm.Once(),
        VowRhythm.Once(VowTarget(700, "verses")),
        VowRhythm.Once(VowTarget(100_000, unit = null)),
    )

    @Test
    fun everyRhythmSurvivesBackupAndRestore() = runTest {
        val vows = rhythms.mapIndexed { index, rhythm ->
            val hasTarget = rhythm is VowRhythm.Once && rhythm.target != null
            Vow(
                id = rhythms.size - index.toLong(),
                name = "Vow $index",
                intention = "",
                actions = if (hasTarget) emptyList() else listOf("Lamp"),
                length = 12,
                startDay = LocalDate(2027, 1, 1),
                restartOnMiss = false,
                rhythm = rhythm,
                amounts = if (hasTarget) mapOf(LocalDate(2027, 1, 2) to 12) else emptyMap(),
            )
        }
        backups.restore(data.copy(vows = vows, shortcuts = emptyList()))
        assertEquals(vows, exported().vows)
        // A target has its unit where the others have their actions, as in every file of version 12.
        val file = (backups.export() as Outcome.Success).value.decodeToString()
        listOf("[\"verses\"]" to 1, "[\"japa\"]" to 1, "[\"Lamp\"]" to 4).forEach { (actions, count) ->
            assertEquals(count, file.split("\"actions\":$actions").size - 1, actions)
        }
    }

    @Test
    fun rejectsRhythmsThatMakeNoSense() = runTest {
        val daily = "\"rhythm\":\"DAILY\",\"weekdays\":[],\"monthDay\":null,\"target\":null"
        fun terms(rhythm: String, weekdays: String = "", monthDay: Int? = null, target: Int? = null) =
            "\"rhythm\":\"$rhythm\",\"weekdays\":[$weekdays],\"monthDay\":$monthDay,\"target\":$target"
        assertInvalidWith(daily, terms("YEARLY"))
        assertInvalidWith(daily, terms("WEEKLY"))
        assertInvalidWith(daily, terms("WEEKLY", weekdays = "8"))
        assertInvalidWith(daily, terms("WEEKLY", weekdays = "1,1"))
        assertInvalidWith(daily, terms("DAILY", weekdays = "1"))
        assertInvalidWith(daily, terms("MONTHLY", monthDay = 32))
        assertInvalidWith(daily, terms("WEEKLY", weekdays = "1", monthDay = 3))
        // The first vow has two actions, and a number needs exactly one.
        assertInvalidWith(daily, terms("ONCE", target = 5))
        assertInvalidWith(daily, terms("MONTHLY", target = 5))
        assertInvalidWith("\"countsJapa\":false", "\"countsJapa\":true")
        assertInvalidWith("\"amounts\":[]", "\"amounts\":[{\"day\":\"2026-12-15\",\"amount\":3}]")
    }

    @Test
    fun aJapaTargetKeepsItsTotalAlsoWithoutADeletedCount() = runTest {
        val day = LocalDate(2026, 12, 21)
        val phone = newDatabase()
        val counts = CountsRepositoryImpl(phone, testStorage(), clock, TimeZoneProvider.System)
        val rhythm = VowRhythm.Once(VowTarget(1_000, unit = null))
        val vow = Vow(0, "Japa", "", emptyList(), 30, day, restartOnMiss = false, rhythm = rhythm)
        VowsRepositoryImpl(phone, testStorage()).create(vow)
        listOf(100, 8).forEach { counts.adjust((counts.create("A", null) as Outcome.Success).value, it) }
        counts.delete(1)

        val otherPhone = newDatabase()
        val saved = exported(repository(phone))
        // The days of the deleted count are in the file, so nothing has to travel with the vow.
        assertEquals(emptyMap(), saved.vows.single().amounts)
        repository(otherPhone).restore(saved)

        val restored = VowsRepositoryImpl(otherPhone, testStorage()).observeVows().first().single()
        assertEquals(108L, restored.total)
        // Again, so that nothing is counted twice.
        assertEquals(saved.vows, exported(repository(otherPhone)).vows)
    }

    @Test
    fun aBackupLeavesOutASittingThatIsNotSaved() = runTest {
        val database = newDatabase()
        database.silenceQueries.startSession(1_000, "2026-12-21", 600)
        assertEquals(emptyList(), exported(repository(database)).silence)
    }

    @Test
    fun aVersionFourFileStillRestoresWithoutSilence() = runTest {
        backups.restore(data)
        val good = version8Json()
        val old = good.substring(0, good.indexOf(",\"silence\":")).replace("\"version\":8", "\"version\":4") + "}"
        assertEquals(
            dataBeforeVersion6.copy(silence = emptyList()),
            assertIs<BackupReadResult.Ready>(backups.read(old.encodeToByteArray())).data,
        )
    }

    @Test
    fun aVersionFiveFileStillRestoresAndKeepsThePhonesBreathChoices() = runTest {
        val good = version8Json()
        val old = good.substring(0, good.indexOf(",\"breath\":")).replace("\"version\":8", "\"version\":5") + "}"

        val read = assertIs<BackupReadResult.Ready>(backups.read(old.encodeToByteArray())).data
        assertEquals(dataBeforeVersion6, read)
        backups.restore(read)

        val expected =
            dataBeforeVersion6.copy(breath = data.breath, shortcuts = shortcutsKept, widgets = data.widgets)
        assertEquals(expected, exported())
    }

    @Test
    fun aVersionSixFileStillRestoresAndKeepsThePhonesOwnShortcuts() = runTest {
        val good = version8Json()
        val old = good.substring(0, good.indexOf(",\"shortcuts\":")).replace("\"version\":8", "\"version\":6") + "}"

        val read = assertIs<BackupReadResult.Ready>(backups.read(old.encodeToByteArray())).data
        assertEquals(data.copy(shortcuts = null, widgets = emptyList()), read)
        fun shortcutsAfter(chosen: List<String>) = runBlocking {
            backups.restore(data.copy(shortcuts = chosen))
            backups.restore(read)
            exported().shortcuts
        }

        // One to a count could be to another count with the same id.
        assertEquals(listOf("silence.insights"), shortcutsAfter(listOf("count:7", "silence.insights")))
        assertNull(shortcutsAfter(listOf("count:7", "sankalpa:5")))
        assertEquals(emptyList(), shortcutsAfter(emptyList()))
    }

    @Test
    fun aVersionSevenFileStillRestoresAndLeavesThePhonesWidgetsAlone() = runTest {
        val good = version8Json()
        val old = good.substring(0, good.indexOf(",\"widgets\":")).replace("\"version\":8", "\"version\":7") + "}"

        val read = assertIs<BackupReadResult.Ready>(backups.read(old.encodeToByteArray())).data
        assertEquals(data.copy(widgets = emptyList()), read)
        backups.restore(read)

        assertEquals(data, exported())
    }

    @Test
    fun choosingNoShortcuts_isKept() = runTest {
        backups.restore(data.copy(shortcuts = emptyList()))
        assertEquals(emptyList(), exported().shortcuts)
    }

    @Test
    fun shortcutsToDeletedThingsAreLeftOut_andUnknownOnesKept() = runTest {
        val ids = listOf("count-insights:99", "group:99", "sankalpa:99", "later.page", "count:7")
        backups.restore(data.copy(shortcuts = ids))
        assertEquals(listOf("later.page", "count:7"), exported().shortcuts)
    }

    @Test
    fun rejectsShortcutsThatMakeNoSense() = runTest {
        assertInvalidWith("\"breathe:OM\"", "\"count:7\"")
        assertInvalidWith("\"breathe:OM\"", "\"two words\"")
        assertInvalidWith("\"breathe:OM\"", "\"\"")
        assertInvalidWith("\"breathe:OM\"", "\"a\",\"b\",\"c\"")
    }

    @Test
    fun theLastCountAndBreathChoicesComeBackOnAnotherPhone() = runTest {
        val phone = newDatabase()
        val counts = CountsRepositoryImpl(phone, testStorage(), clock, TimeZoneProvider.System)
        val id = (counts.create("A", null) as Outcome.Success).value
        counts.create("B", null)
        counts.adjust(id, 1)
        val choices = BreathChoices("BOX", boxSeconds = 5, omSeconds = 14, minutes = 7.5)
        BreathRepositoryImpl(phone, testStorage()).saveChoices(choices)

        val otherPhone = newDatabase()
        repository(otherPhone).restore(exported(repository(phone)))

        val restored = CountsRepositoryImpl(otherPhone, testStorage(), clock, TimeZoneProvider.System)
        assertEquals("A", restored.observeLastCounted().first()?.title)
        assertEquals(choices, BreathRepositoryImpl(otherPhone, testStorage()).choices())
    }

    @Test
    fun aDeletedLastCountIsLeftOut() = runTest {
        val database = newDatabase()
        val counts = CountsRepositoryImpl(database, testStorage(), clock, TimeZoneProvider.System)
        val id = (counts.create("A", null) as Outcome.Success).value
        counts.adjust(id, 1)
        counts.delete(id)
        assertNull(exported(repository(database)).lastCountedId)
    }

    @Test
    fun rejectsBreathChoicesAndALastCountThatMakeNoSense() = runTest {
        assertInvalidWith("\"boxSeconds\":6", "\"boxSeconds\":0")
        assertInvalidWith("\"omSeconds\":21", "\"omSeconds\":100")
        assertInvalidWith("\"minutes\":0.5", "\"minutes\":0.0")
        assertInvalidWith("\"minutes\":0.5", "\"minutes\":99.5")
        assertInvalidWith("\"minutes\":0.5", "\"minutes\":NaN")
        assertInvalidWith("\"lastCountedId\":7", "\"lastCountedId\":99")
    }

    /** A new table needs a decision: put it in the backup, or list it here with the reason in data-models.md. */
    @Test
    fun everyTableIsInTheBackupOrLeftOutOnPurpose() {
        newDatabase()
        val tables = drivers.last().executeQuery(
            identifier = null,
            sql = "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%'",
            mapper = { cursor ->
                val names = mutableSetOf<String>()
                while (cursor.next().value) names += checkNotNull(cursor.getString(0))
                QueryResult.Value(names)
            },
            parameters = 0,
        ).value
        val backedUp = setOf(
            "japaCountEntity", "deletedCountEntity", "dailyCountEntity", "lastCountedEntity", "japaGroupEntity",
            "groupMemberEntity",
            "counterSettingsEntity", "sankalpaEntity", "sankalpaActionEntity", "sankalpaTickEntity",
            "sankalpaAmountEntity", "lotusEntity", "silenceEntity", "breathEntity", "shortcutsEntity",
        )
        val leftOut = setOf("reminderEntity")
        assertEquals(backedUp + leftOut, tables)
    }

    @Test
    fun aFileFromBeforeTapsStillRestores() = runTest {
        val old = version8Json().replace(Regex(",\"taps\":\\[[^]]*]"), "")
        assertEquals(
            data.silence.map { it.copy(taps = emptyList()) },
            assertIs<BackupReadResult.Ready>(backups.read(old.encodeToByteArray())).data.silence,
        )
    }

    @Test
    fun rejectsSittingsThatMakeNoSense() = runTest {
        backups.restore(data)
        assertInvalidWith("\"actualSeconds\":510", "\"actualSeconds\":601")
        assertInvalidWith("\"actualSeconds\":510", "\"actualSeconds\":0")
        assertInvalidWith("\"plannedSeconds\":600", "\"plannedSeconds\":10801")
        assertInvalidWith("\"thoughts\":9", "\"thoughts\":-1")
        assertInvalidWith("\"attempts\":5", "\"attempts\":10000")
        assertInvalidWith("\"taps\":[7,300]", "\"taps\":[7,301]")
        assertInvalidWith("\"taps\":[7,300]", "\"taps\":[-1]")
        assertInvalidWith("{\"id\":4,\"startedAt\"", "{\"id\":2,\"startedAt\"")
    }

    @Test
    fun rejectsFilesThatAreNotABackup() = runTest {
        val good = json()
        listOf("", "hello", "{}", "[]", "[".repeat(100_000), "{\"a\":".repeat(100_000), good.dropLast(10))
            .forEach { assertRejected(BackupRejection.INVALID, it) }
        assertInvalidWith("prana-backup", "other-app")
        assertInvalidWith("\"version\":14", "\"version\":0")
        assertInvalidWith("\"counts\":", "\"extra\":1,\"counts\":")
        assertInvalidWith("\"done\":108,", "")
        val notUtf8 = good.encodeToByteArray().also { it[good.indexOf("Hanuman")] = 0xFF.toByte() }
        assertEquals(BackupReadResult.Rejected(BackupRejection.INVALID), backups.read(notUtf8))
    }

    @Test
    fun rejectsANewerVersionEvenWithUnknownFields() = runTest {
        assertRejected(
            BackupRejection.NEWER_VERSION,
            json().replaceFirst("\"version\":14", "\"version\":15,\"panchang\":[[{}]]"),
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
        assertInvalidWith("\"startedAt\":1000", "\"startedAt\":-1")
        assertInvalidWith("\"completedAt\":2000", "\"completedAt\":999999999999999999")
        assertInvalidWith("\"title\":\"Hanuman\"", "\"title\":\"${"x".repeat(10_001)}\"")
        assertInvalidWith("\"description\":\"Family\"", "\"description\":\"${"x".repeat(10_001)}\"")
    }

    @Test
    fun aGroupDescriptionLongerThanTheDialogTakes_isRestoredWhole() = runTest {
        // Older versions took up to 200 characters from a group link.
        val long = "x".repeat(200)
        val file = json().replace("\"description\":\"Family\"", "\"description\":\"$long\"")
        val read = assertIs<BackupReadResult.Ready>(backups.read(file.encodeToByteArray()))
        assertEquals(long, read.data.groups.first().description)
    }

    @Test
    fun aTargetDateTheFileCannotHold_isLeftOutInsteadOfRefusingTheBackup() = runTest {
        // Older versions took such a date from a group link and wrote it into every backup.
        val file = json().replace("\"targetDate\":\"2026-12-31\"", "\"targetDate\":\"+12027-01-31\"")
        val read = assertIs<BackupReadResult.Ready>(backups.read(file.encodeToByteArray()))
        assertEquals(data.groups.map { it.copy(targetDate = null) }, read.data.groups)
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
