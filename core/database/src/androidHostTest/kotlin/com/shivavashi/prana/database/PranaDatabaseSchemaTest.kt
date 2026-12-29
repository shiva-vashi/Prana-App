package com.shivavashi.prana.database

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Migration/schema test: current version, and that the v1 -> v3
 * path carries the old daily counter over as a "My Japa" count.
 */
class PranaDatabaseSchemaTest {

    private lateinit var driver: JdbcSqliteDriver

    @BeforeTest
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    }

    @AfterTest
    fun tearDown() = driver.close()

    private fun exec(sql: String) = driver.execute(identifier = null, sql = sql, parameters = 0)

    @Test
    fun schemaIsAtVersionTwentySix() {
        assertEquals(26L, PranaDatabase.Schema.version)
    }

    @Test
    fun freshSchemaStartsEmpty() {
        PranaDatabase.Schema.create(driver)
        val db = PranaDatabase(driver)
        assertTrue(db.japaCountQueries.selectAll().executeAsList().isEmpty())
        db.japaCountQueries.insertCount("Gayatri", 108, 0)
        assertEquals("Gayatri", db.japaCountQueries.selectAll().executeAsOne().title)
    }

    @Test
    fun migrationFromV1CarriesCounterOver() {
        exec("CREATE TABLE japaSessionEntity (date TEXT NOT NULL PRIMARY KEY, count INTEGER NOT NULL DEFAULT 0);")
        exec("INSERT INTO japaSessionEntity VALUES ('2026-11-03', 108), ('2026-11-27', 54);")
        PranaDatabase.Schema.migrate(driver, oldVersion = 1, newVersion = 11)

        val count = PranaDatabase(driver).japaCountQueries.selectAll().executeAsOne()
        assertEquals("My Japa", count.title)
        assertEquals(54L, count.done)
        assertEquals(108L, count.goal)
        assertEquals(1_793_664_000_000L, count.startedAt) // 2026-11-03T00:00Z
    }

    @Test
    fun migrationFromV2KeepsCustomGoal() {
        exec("CREATE TABLE japaSessionEntity (date TEXT NOT NULL PRIMARY KEY, count INTEGER NOT NULL DEFAULT 0);")
        exec(
            "CREATE TABLE goalEntity (id INTEGER NOT NULL PRIMARY KEY, " +
                "dailyTarget INTEGER NOT NULL DEFAULT 108, totalDays INTEGER NOT NULL DEFAULT 21);",
        )
        exec("INSERT INTO japaSessionEntity VALUES ('2026-11-27', 10);")
        exec("INSERT INTO goalEntity VALUES (0, 1080, 40);")
        PranaDatabase.Schema.migrate(driver, oldVersion = 2, newVersion = 11)

        val count = PranaDatabase(driver).japaCountQueries.selectAll().executeAsOne()
        assertEquals(10L, count.done)
        assertEquals(1080L, count.goal)
    }

    @Test
    fun migrationWithNoHistoryCreatesNothing() {
        exec("CREATE TABLE japaSessionEntity (date TEXT NOT NULL PRIMARY KEY, count INTEGER NOT NULL DEFAULT 0);")
        PranaDatabase.Schema.migrate(driver, oldVersion = 1, newVersion = 11)
        assertTrue(PranaDatabase(driver).japaCountQueries.selectAll().executeAsList().isEmpty())
    }

    @Test
    fun migrationFromV3AddsGroupsAndKeepsCounts() {
        exec(V3_COUNT_TABLE)
        exec("CREATE TABLE counterSettingsEntity (id INTEGER NOT NULL PRIMARY KEY);")
        exec("INSERT INTO japaCountEntity(title, done, startedAt) VALUES ('Gayatri', 40, 0);")
        PranaDatabase.Schema.migrate(driver, oldVersion = 3, newVersion = 11)

        val db = PranaDatabase(driver)
        db.japaGroupQueries.insertGroup("Navaratri", null, 1000, "2026-12-20", 0)
        db.japaGroupQueries.enroll(groupId = 1, countId = 1)
        assertEquals(GroupMemberEntity(1, 1), db.japaGroupQueries.selectMembers().executeAsOne())
    }

    @Test
    fun migrationFromV4AddsThemeDefaultingToSystem() {
        exec(
            "CREATE TABLE counterSettingsEntity (id INTEGER NOT NULL PRIMARY KEY, " +
                "defaultView TEXT NOT NULL DEFAULT 'BIG_PLUS', sound INTEGER NOT NULL DEFAULT 1, " +
                "haptics INTEGER NOT NULL DEFAULT 1, sortField TEXT NOT NULL DEFAULT 'STARTED', " +
                "sortDescending INTEGER NOT NULL DEFAULT 1);",
        )
        exec("CREATE TABLE groupMemberEntity (groupId INTEGER, countId INTEGER, baseline INTEGER);")
        exec(V3_COUNT_TABLE)
        exec("INSERT INTO counterSettingsEntity(id, defaultView) VALUES (0, 'CLASSIC');")
        PranaDatabase.Schema.migrate(driver, oldVersion = 4, newVersion = 11)
        PranaDatabase.Schema.migrate(driver, oldVersion = 20, newVersion = 21)
        PranaDatabase.Schema.migrate(driver, oldVersion = 22, newVersion = 23)

        val row = PranaDatabase(driver).counterSettingsQueries.selectSettings().executeAsOne()
        assertEquals("CLASSIC", row.defaultView)
        assertEquals("SYSTEM", row.themeMode)
    }

    @Test
    fun migrationFromV5CountsFullTotals() {
        exec(
            "CREATE TABLE groupMemberEntity (groupId INTEGER NOT NULL, countId INTEGER NOT NULL, " +
                "baseline INTEGER NOT NULL DEFAULT 0, PRIMARY KEY (groupId, countId));",
        )
        exec("INSERT INTO groupMemberEntity VALUES (1, 1, 33);")
        exec(V3_COUNT_TABLE)
        exec(SETTINGS_TABLE)
        PranaDatabase.Schema.migrate(driver, oldVersion = 5, newVersion = 11)
        val baseline = driver.executeQuery(null, "SELECT baseline FROM groupMemberEntity", { c ->
            c.next()
            QueryResult.Value(c.getLong(0))
        }, 0).value
        assertEquals(0L, baseline)
    }

    @Test
    fun migrationFromV6LocksReachedCountsOnlyWhenCompleted() {
        exec(V3_COUNT_TABLE)
        exec(
            "INSERT INTO japaCountEntity(title, done, goal, startedAt) " +
                "VALUES ('Done', 108, 108, 0), ('Open', 5, 108, 0);",
        )
        exec(SETTINGS_TABLE)
        PranaDatabase.Schema.migrate(driver, oldVersion = 6, newVersion = 11)
        val q = PranaDatabase(driver).japaCountQueries

        q.adjust(delta = 1, id = 1) // still open until the user is back on the list
        q.completeReached(now = 42)
        q.adjust(delta = 1, id = 1) // locked now
        q.adjust(delta = 1, id = 2)

        val (done, open) = q.selectAll().executeAsList()
        assertEquals(109L, done.done)
        assertEquals(42L, done.completedAt)
        assertEquals(6L, open.done)
        assertEquals(null, open.completedAt)
    }

    @Test
    fun migrationFromV7AddsDailyTotalsPerGroup() {
        exec(V3_COUNT_TABLE)
        exec("ALTER TABLE japaCountEntity ADD COLUMN completedAt INTEGER;")
        exec(
            "CREATE TABLE groupMemberEntity (groupId INTEGER NOT NULL, countId INTEGER NOT NULL, " +
                "baseline INTEGER NOT NULL DEFAULT 0, PRIMARY KEY (groupId, countId));",
        )
        exec("INSERT INTO japaCountEntity(title, done, startedAt) VALUES ('A', 0, 0), ('B', 0, 0);")
        exec("INSERT INTO groupMemberEntity(groupId, countId) VALUES (1, 1), (1, 2);")
        exec(SETTINGS_TABLE)
        PranaDatabase.Schema.migrate(driver, oldVersion = 7, newVersion = 11)
        val q = PranaDatabase(driver).japaCountQueries

        listOf(1L to 5L, 2L to 3L, 1L to -1L).forEach { (id, amount) ->
            q.ensureDaily(countId = id, day = "2026-11-28")
            q.addDaily(amount = amount, countId = id, day = "2026-11-28")
        }

        val days = q.dailyForGroup(1).executeAsList()
        assertEquals(listOf("2026-11-28"), days.map { it.day })
        assertEquals(7L, days.single().total)
    }

    @Test
    fun migrationFromV8KeepsSettingsAndCountsAndAddsDefaults() {
        exec(V3_COUNT_TABLE)
        exec("ALTER TABLE japaCountEntity ADD COLUMN completedAt INTEGER;")
        exec("INSERT INTO japaCountEntity(title, done, goal, startedAt) VALUES ('Gayatri', 540, 1080, 7);")
        exec(SETTINGS_TABLE)
        exec("INSERT INTO counterSettingsEntity VALUES (0, 'CLASSIC', 0, 0, 'TITLE', 0, 'DARK');")

        PranaDatabase.Schema.migrate(driver, oldVersion = 8, newVersion = 11)
        PranaDatabase.Schema.migrate(driver, oldVersion = 20, newVersion = 21)
        PranaDatabase.Schema.migrate(driver, oldVersion = 22, newVersion = 23)

        val db = PranaDatabase(driver)
        assertEquals(
            CounterSettingsEntity(0, "CLASSIC", 0, 0, "TITLE", 0, "DARK", 1, showShortcuts = 1, showEyesClosed = 1),
            db.counterSettingsQueries.selectSettings().executeAsOne(),
        )
        val count = db.japaCountQueries.selectAll().executeAsOne()
        assertEquals(listOf("Gayatri", 540L, 1080L, 7L), listOf(count.title, count.done, count.goal, count.startedAt))
    }

    @Test
    fun migrationFromV9KeepsEverythingAndAddsTheReminder() {
        // The v9 tables the reminder's migration must leave as they are.
        exec(V3_COUNT_TABLE)
        exec("ALTER TABLE japaCountEntity ADD COLUMN completedAt INTEGER;")
        exec("INSERT INTO japaCountEntity(title, done, goal, startedAt) VALUES ('Gayatri', 540, 1080, 7);")
        exec(SETTINGS_TABLE)
        exec("ALTER TABLE counterSettingsEntity ADD COLUMN keepScreenOn INTEGER NOT NULL DEFAULT 1;")
        exec("INSERT INTO counterSettingsEntity VALUES (0, 'CLASSIC', 0, 0, 'TITLE', 0, 'DARK', 0);")

        PranaDatabase.Schema.migrate(driver, oldVersion = 9, newVersion = 12)
        PranaDatabase.Schema.migrate(driver, oldVersion = 20, newVersion = 21)
        PranaDatabase.Schema.migrate(driver, oldVersion = 22, newVersion = 23)

        val db = PranaDatabase(driver)
        assertEquals(
            CounterSettingsEntity(0, "CLASSIC", 0, 0, "TITLE", 0, "DARK", 0, showShortcuts = 1, showEyesClosed = 1),
            db.counterSettingsQueries.selectSettings().executeAsOne(),
        )
        assertEquals("Gayatri", db.japaCountQueries.selectAll().executeAsOne().title)
        assertEquals(emptyList(), db.reminderQueries.selectReminders().executeAsList())
        db.reminderQueries.insertReminder(1, minuteOfDay = 390, days = 3, vowId = null, 45, 1_260)
        assertEquals(ReminderEntity(1, 1, 390, 3, null, 45, 1_260), db.reminderQueries.selectReminders().executeAsOne())
    }

    @Test
    fun migrationFromV11KeepsTheReminderOnEveryDay() {
        exec(V10_REMINDER_TABLE)
        exec("INSERT INTO reminderEntity VALUES (0, 1, 390);")
        PranaDatabase.Schema.migrate(driver, oldVersion = 11, newVersion = 12)
        val migrated = tables("reminderEntity")
        assertEquals(
            ReminderEntity(1, 1, 390, days = 127, vowId = null, everyMinutes = null, untilMinuteOfDay = null),
            PranaDatabase(driver).reminderQueries.selectReminders().executeAsOne(),
        )
        exec("DROP TABLE reminderEntity;")
        PranaDatabase.Schema.create(driver)
        assertEquals(migrated, tables("reminderEntity"))
    }

    /** The tables of v14 that the step to v15 reads, made by the migrations where they make them. */
    private fun createV14() {
        exec(V3_COUNT_TABLE)
        exec("ALTER TABLE japaCountEntity ADD COLUMN completedAt INTEGER;")
        exec(GROUP_TABLE)
        exec(MEMBER_TABLE)
        exec(DAILY_TABLE)
        exec(V10_REMINDER_TABLE)
        PranaDatabase.Schema.migrate(driver, oldVersion = 10, newVersion = 14)
    }

    /** Only the steps that change the tables of the vows. */
    private fun migrateVowsFromV14() {
        PranaDatabase.Schema.migrate(driver, oldVersion = 14, newVersion = 15)
        PranaDatabase.Schema.migrate(driver, oldVersion = 23, newVersion = 24)
        PranaDatabase.Schema.migrate(driver, oldVersion = 25, newVersion = 26)
    }

    private fun insertV14Vow(countId: Int, title: String, groupId: Int?, status: String = "ACTIVE") = exec(
        "INSERT INTO sankalpaEntity(countId, countTitle, intention, dailyAmount, lengthDays, startDay, " +
            "restartOnMiss, status, groupId) " +
            "VALUES ($countId, '$title', 'Peace', 108, 40, '2026-12-02', 1, '$status', $groupId);",
    )

    @Test
    fun migrationFromV10KeepsCountsAndAddsVowsAndTheLotus() {
        createV14()
        exec("INSERT INTO japaCountEntity(title, done, goal, startedAt) VALUES ('Gayatri', 540, 1080, 7);")
        migrateVowsFromV14()

        val db = PranaDatabase(driver)
        assertEquals("Gayatri", db.japaCountQueries.selectAll().executeAsOne().title)
        db.sankalpaQueries.insertVow("Morning", "", 40, "2026-12-22", 0, "DAILY", 0, null, null, 0)
        assertEquals(
            dailyVow(1, "Morning", "", 40, "2026-12-22", 0, "ACTIVE", null, 0, 0),
            db.sankalpaQueries.selectVows().executeAsOne(),
        )
        db.lotusQueries.restoreLotus(carried = 7, added = 5)
        assertEquals(LotusEntity(0, carried = 7, added = 5, seen = null), db.lotusQueries.selectLotus().executeAsOne())
    }

    @Test
    fun migrationFromV12KeepsTheLotus() {
        PranaDatabase.Schema.migrate(driver, oldVersion = 10, newVersion = 11)
        exec("INSERT INTO lotusEntity VALUES (0, 7);")
        PranaDatabase.Schema.migrate(driver, oldVersion = 12, newVersion = 14)
        assertEquals(
            LotusEntity(0, carried = 7, added = 0, seen = null),
            PranaDatabase(driver).lotusQueries.selectLotus().executeAsOne(),
        )
    }

    @Test
    fun migrationFromV14TurnsJapaVowsIntoActionsAndKeepsTheirDays() {
        createV14()
        exec("INSERT INTO japaCountEntity(id, title, startedAt) VALUES (1, 'Renamed', 0), (2, 'B', 0);")
        exec("INSERT INTO japaGroupEntity(id, name, target, createdAt) VALUES (5, 'Family', 1, 0);")
        exec("INSERT INTO groupMemberEntity(groupId, countId) VALUES (5, 1), (5, 2);")
        exec(
            "INSERT INTO dailyCountEntity VALUES (1, '2026-12-01', 500), (1, '2026-12-02', 108), " +
                "(1, '2026-12-03', 107), (2, '2026-12-03', 1), (2, '2026-12-04', 60);",
        )
        insertV14Vow(countId = 1, title = "Gayatri", groupId = null)
        insertV14Vow(countId = 0, title = "Family", groupId = 5)
        insertV14Vow(countId = 9, title = "Deleted", groupId = null, status = "ENDED")
        migrateVowsFromV14()

        val q = PranaDatabase(driver).sankalpaQueries
        assertEquals(listOf("Deleted", "Family", "Renamed"), q.selectVows().executeAsList().map { it.name })
        assertEquals(
            dailyVow(3, "Deleted", "Peace", 40, "2026-12-02", 1, "ENDED", null, 0, 0),
            q.selectVows().executeAsList().first(),
        )
        assertEquals((1L..3L).map { SankalpaActionEntity(it, 0, "108 japa") }, q.selectActions().executeAsList())
        assertEquals(
            listOf(
                SankalpaTickEntity(1, "2026-12-02", 0),
                SankalpaTickEntity(2, "2026-12-02", 0),
                SankalpaTickEntity(2, "2026-12-03", 0),
            ),
            q.selectTicks().executeAsList(),
        )
    }

    @Test
    fun migrationFromV14NeverGivesARemovedVowsIdToANewOne() {
        createV14()
        // Its sankalpa was removed, but the reminder still points at it.
        exec("INSERT INTO reminderEntity(isOn, minuteOfDay, vowId) VALUES (1, 390, 4);")
        migrateVowsFromV14()

        val q = PranaDatabase(driver).sankalpaQueries
        assertEquals(emptyList(), q.selectVows().executeAsList())
        q.insertVow("New", "", 40, "2026-12-22", 0, "DAILY", 0, null, null, 0)
        assertEquals(5L, q.selectVows().executeAsOne().id)
    }

    @Test
    fun migratedTablesMatchTheFreshOnes() {
        val names = arrayOf(
            "sankalpaEntity",
            "sankalpaActionEntity",
            "sankalpaTickEntity",
            "sankalpaAmountEntity",
            "lotusEntity",
        )
        createV14()
        migrateVowsFromV14()
        val migrated = tables(*names)
        val old = names.toList() +
            listOf("japaCountEntity", "japaGroupEntity", "groupMemberEntity", "dailyCountEntity", "reminderEntity")
        old.forEach { exec("DROP TABLE $it;") }
        PranaDatabase.Schema.create(driver)
        assertEquals(migrated, tables(*names))
    }

    @Test
    fun migrationFromV15AddsTheSilenceTable() {
        PranaDatabase.Schema.migrate(driver, oldVersion = 15, newVersion = 18)
        val migrated = tables("silenceEntity")
        exec("DROP TABLE silenceEntity;")
        exec("DROP TABLE breathEntity;")
        PranaDatabase.Schema.create(driver)
        assertEquals(migrated, tables("silenceEntity"))
    }

    @Test
    fun migrationFromV16AddsTheBreathTable() {
        PranaDatabase.Schema.migrate(driver, oldVersion = 16, newVersion = 17)
        val migrated = tables("breathEntity")
        exec("DROP TABLE breathEntity;")
        PranaDatabase.Schema.create(driver)
        assertEquals(migrated, tables("breathEntity"))
    }

    @Test
    fun migrationFromV17KeepsTheSilencesWithoutTaps() {
        PranaDatabase.Schema.migrate(driver, oldVersion = 15, newVersion = 16)
        exec("INSERT INTO silenceEntity VALUES (1, 7, '2026-12-22', 600, 480, 4, 2, 'calm');")
        PranaDatabase.Schema.migrate(driver, oldVersion = 17, newVersion = 18)
        assertEquals(
            SilenceEntity(1, 7, "2026-12-22", 600, 480, 4, 2, "calm", taps = ""),
            PranaDatabase(driver).silenceQueries.selectSessions().executeAsOne(),
        )
    }

    @Test
    fun migrationFromV18AddsTheLastCountedTable() {
        PranaDatabase.Schema.migrate(driver, oldVersion = 18, newVersion = 19)
        val migrated = tables("lastCountedEntity")
        exec("DROP TABLE lastCountedEntity;")
        PranaDatabase.Schema.create(driver)
        assertEquals(migrated, tables("lastCountedEntity"))
    }

    @Test
    fun migrationFromV19AddsTheShortcutsTable() {
        PranaDatabase.Schema.migrate(driver, oldVersion = 19, newVersion = 20)
        val migrated = tables("shortcutsEntity")
        exec("DROP TABLE shortcutsEntity;")
        PranaDatabase.Schema.create(driver)
        assertEquals(migrated, tables("shortcutsEntity"))
    }

    /** A database of v21, made by every migration since the first version. */
    private fun createV21() {
        exec(V1_SESSION_TABLE)
        PranaDatabase.Schema.migrate(driver, oldVersion = 1, newVersion = 21)
    }

    /** Every table with a row, groups that share members, and the members of a deleted count and group. */
    private fun fillV21() {
        exec(
            "INSERT INTO japaCountEntity(id, title, done, goal, startedAt, viewMode, sound, haptics, completedAt) " +
                "VALUES (1, 'गायत्री', 108, 108, 7, 'CLASSIC', 0, 1, 9), (2, 'B', 5, NULL, 8, NULL, NULL, NULL, NULL);",
        )
        exec(
            "INSERT INTO japaGroupEntity(id, name, description, target, targetDate, createdAt, collapsed) VALUES " +
                "(2, 'నవరాత్రి ''నవ''', '$LONG_TEXT', 99999999, '2026-12-31', 1797847200000, 0), " +
                "(5, 'Shared', NULL, 1, NULL, 0, 1), (6, '', '', 0, NULL, 3, 0), (9, 'Newest', NULL, 1, NULL, 4, 0);",
        )
        // Not in the order of the ids: a group shows its counts in the order they joined.
        exec(
            "INSERT INTO groupMemberEntity(groupId, countId, baseline) VALUES " +
                "(5, 2, 0), (5, 1, 0), (2, 1, 0), (2, 77, 0), (9, 1, 0);",
        )
        exec("DELETE FROM groupMemberEntity WHERE groupId = 9;")
        exec("DELETE FROM japaGroupEntity WHERE id = 9;")
        exec("INSERT INTO dailyCountEntity VALUES (1, '2026-12-22', 108), (77, '2026-12-22', -3);")
        exec("INSERT INTO lastCountedEntity VALUES (0, 2);")
        exec("INSERT INTO counterSettingsEntity VALUES (0, 'CLASSIC', 0, 0, 'TITLE', 0, 'DARK', 0, 0);")
        exec(
            "INSERT INTO sankalpaEntity(id, name, intention, lengthDays, startDay, restartOnMiss) " +
                "VALUES (4, 'V', '', 9, '2026-12-22', 0);",
        )
        exec("INSERT INTO sankalpaActionEntity VALUES (4, 0, 'Lamp');")
        exec("INSERT INTO sankalpaTickEntity VALUES (4, '2026-12-22', 0);")
        exec("INSERT INTO lotusEntity VALUES (0, 7, 5, 12);")
        exec("INSERT INTO reminderEntity VALUES (3, 1, 390, 127, 4, 45, 1260);")
        exec("INSERT INTO silenceEntity VALUES (1, 7, '2026-12-22', 600, 480, 4, 2, 'calm', '7,300');")
        exec("INSERT INTO breathEntity VALUES (0, 'OM', 6, 21, 0.5);")
        exec("INSERT INTO shortcutsEntity VALUES (0, 'group:2 group:9');")
    }

    @Test
    fun migrationFromV21KeepsEveryRowAndValue() {
        createV21()
        fillV21()
        val before = tableNames(driver).associateWith { rows(it, columnsOf(it) - setOf("collapsed", "baseline")) }
        assertEquals(emptySet(), before.filterValues { it.isEmpty() }.keys, "every table needs a row")

        PranaDatabase.Schema.migrate(driver, oldVersion = 21, newVersion = 22)

        // Also sqlite_sequence, which holds the last id given out for each table.
        assertEquals(before.toSortedMap(), tableNames(driver).associateWith { rows(it, columnsOf(it)) }.toSortedMap())
        val q = PranaDatabase(driver).japaGroupQueries
        assertEquals(
            listOf(
                JapaGroupEntity(2, "నవరాత్రి 'నవ'", LONG_TEXT, 99_999_999, "2026-12-31", 1_797_847_200_000),
                JapaGroupEntity(5, "Shared", null, 1, null, 0),
                JapaGroupEntity(6, "", "", 0, null, 3),
            ),
            q.selectGroups().executeAsList(),
        )
        assertEquals(
            listOf(GroupMemberEntity(5, 2), GroupMemberEntity(5, 1), GroupMemberEntity(2, 1)),
            q.selectMembers().executeAsList(),
        )
        // Undoing the delete of count 77 brings it back into its group.
        exec("INSERT INTO japaCountEntity(id, title, startedAt) VALUES (77, 'Back', 0);")
        assertTrue(GroupMemberEntity(2, 77) in q.selectMembers().executeAsList())
    }

    @Test
    fun migrationFromV21NeverGivesADeletedGroupsIdToANewOne() {
        createV21()
        fillV21()
        PranaDatabase.Schema.migrate(driver, oldVersion = 21, newVersion = 22)
        assertEquals(10L, idOfANewGroup())
        assertEquals(11L, idOfANewGroup())
    }

    @Test
    fun migrationFromV21RemembersTheLastIdWithoutAnyGroupLeft() {
        createV21()
        fillV21()
        exec("DELETE FROM japaGroupEntity;")
        PranaDatabase.Schema.migrate(driver, oldVersion = 21, newVersion = 22)
        assertEquals(10L, idOfANewGroup())
    }

    @Test
    fun migrationFromV21OfAnEmptyDatabaseStartsLikeANewOne() {
        createV21()
        PranaDatabase.Schema.migrate(driver, oldVersion = 21, newVersion = 22)
        // SQLite may keep a last id of 0 in its own table.
        val tables = tableNames(driver) - "sqlite_sequence"
        assertEquals(emptyList(), tables.filter { rows(it, columnsOf(it)).isNotEmpty() })
        assertEquals(1L, idOfANewGroup())
    }

    @Test
    fun migrationFromV22KeepsTheSettingsAndShowsTheEyesClosedButton() {
        createV21()
        fillV21()
        PranaDatabase.Schema.migrate(driver, oldVersion = 21, newVersion = 22)
        PranaDatabase.Schema.migrate(driver, oldVersion = 22, newVersion = 23)
        assertEquals(
            CounterSettingsEntity(0, "CLASSIC", 0, 0, "TITLE", 0, "DARK", 0, showShortcuts = 0, showEyesClosed = 1),
            PranaDatabase(driver).counterSettingsQueries.selectSettings().executeAsOne(),
        )
    }

    @Test
    fun migrationFromV23KeepsAVowDaily() {
        createV21()
        fillV21()
        PranaDatabase.Schema.migrate(driver, oldVersion = 21, newVersion = 23)
        PranaDatabase.Schema.migrate(driver, oldVersion = 23, newVersion = 24)
        // Its queries need the newest columns.
        PranaDatabase.Schema.migrate(driver, oldVersion = 24, newVersion = 26)
        val q = PranaDatabase(driver).sankalpaQueries
        assertEquals(
            dailyVow(4, "V", "", 9, "2026-12-22", 0, "ACTIVE", null, 0, 0),
            q.selectVows().executeAsOne(),
        )
        assertEquals(SankalpaTickEntity(4, "2026-12-22", 0), q.selectTicks().executeAsOne())
        assertEquals(emptyList(), q.selectAmounts().executeAsList())
    }

    /** A daily vow that was never edited. */
    @Suppress("LongParameterList")
    private fun dailyVow(
        id: Long,
        name: String,
        intention: String,
        lengthDays: Long,
        startDay: String,
        restartOnMiss: Long,
        status: String,
        closedDay: String?,
        keptDays: Long,
        missedDays: Long,
    ) = SankalpaEntity(
        id, name, intention, lengthDays, startDay, restartOnMiss, status, closedDay, keptDays, missedDays,
        rhythm = "DAILY", weekdays = 0, monthDay = null, target = null, countsJapa = 0,
        pastMarks = "", pastMissed = 0, resumeDay = null, earlierKept = 0, earlierMissed = 0,
    )

    @Test
    fun migrationFromV24MakesDeletedCountsRecoverable_andKeepsAllJapa() {
        createV21()
        fillV21()
        exec("INSERT INTO dailyCountEntity VALUES (50, '2026-12-20', 30), (50, '2026-12-22', 10);")
        PranaDatabase.Schema.migrate(driver, oldVersion = 21, newVersion = 24)

        PranaDatabase.Schema.migrate(driver, oldVersion = 24, newVersion = 25)

        val q = PranaDatabase(driver).japaCountQueries
        // Count 77 has less than nothing to bring back.
        val startedAt = 1_797_768_000_000 // noon of 2026-12-20, in UTC
        assertEquals(
            DeletedCountEntity(50, "", 40, null, startedAt, null, null, null, null, deletedAt = null),
            q.selectDeleted().executeAsOne(),
        )
        assertEquals(
            listOf(
                DailyCountEntity(0, "2026-12-22", -3),
                DailyCountEntity(1, "2026-12-22", 108),
                DailyCountEntity(50, "2026-12-20", 30),
                DailyCountEntity(50, "2026-12-22", 10),
            ),
            q.selectDaily().executeAsList(),
        )
        q.bringBack(title = "Japa", id = 50)
        assertEquals("Japa", q.selectAll().executeAsList().single { it.id == 50L }.title)
    }

    /** Test builds of 1.1.0 made this column, and nothing removes it from them. */
    @Test
    fun aLeftoverVolumeKeysColumnDoesNoHarm() {
        PranaDatabase.Schema.create(driver)
        exec("ALTER TABLE counterSettingsEntity ADD COLUMN volumeKeys INTEGER NOT NULL DEFAULT 0;")
        val settings = PranaDatabase(driver).counterSettingsQueries
        settings.upsertSettings("CLASSIC", 0, 0, "TITLE", 0, "DARK", 0, showShortcuts = 1, showEyesClosed = 0)
        assertEquals(
            CounterSettingsEntity(0, "CLASSIC", 0, 0, "TITLE", 0, "DARK", 0, showShortcuts = 1, showEyesClosed = 0),
            settings.selectSettings().executeAsOne(),
        )
    }

    private fun idOfANewGroup(): Long {
        val q = PranaDatabase(driver).japaGroupQueries
        q.insertGroup("New", null, 1, null, 0)
        return q.lastInsertId().executeAsOne()
    }

    @Test
    fun aMigratedDatabaseHasTheSchemaOfANewOne() {
        createV21()
        fillV21()
        PranaDatabase.Schema.migrate(driver, oldVersion = 21, newVersion = PranaDatabase.Schema.version)
        val fresh = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        try {
            PranaDatabase.Schema.create(fresh)
            assertEquals(schemaOf(fresh), schemaOf(driver))
            // The rebuilt tables are the same to the letter, AUTOINCREMENT included.
            listOf("japaGroupEntity", "groupMemberEntity").forEach {
                assertEquals(sqlOf(fresh, it), sqlOf(driver, it))
            }
        } finally {
            fresh.close()
        }
    }

    @Test
    fun migrationFromTheOldestVersionToTheNewestKeepsCountsAndGroups() {
        exec(V1_SESSION_TABLE)
        exec("INSERT INTO japaSessionEntity VALUES ('2026-11-03', 108), ('2026-11-27', 54);")
        // Groups came with v4, where a member could still have a baseline.
        PranaDatabase.Schema.migrate(driver, oldVersion = 1, newVersion = 4)
        exec("INSERT INTO japaGroupEntity(name, target, createdAt) VALUES ('Family', 1000, 5), ('Deleted', 1, 6);")
        exec("INSERT INTO groupMemberEntity(groupId, countId, baseline) VALUES (1, 1, 33);")
        exec("DELETE FROM japaGroupEntity WHERE id = 2;")

        PranaDatabase.Schema.migrate(driver, oldVersion = 4, newVersion = PranaDatabase.Schema.version)

        val db = PranaDatabase(driver)
        val count = db.japaCountQueries.selectAll().executeAsOne()
        assertEquals(listOf<Any?>(1L, "My Japa", 54L, 108L), listOf(count.id, count.title, count.done, count.goal))
        assertEquals(
            JapaGroupEntity(1, "Family", null, 1_000, null, 5),
            db.japaGroupQueries.selectGroups().executeAsOne(),
        )
        assertEquals(GroupMemberEntity(1, 1), db.japaGroupQueries.selectMembers().executeAsOne())
        assertEquals(3L, idOfANewGroup())
    }

    /** The first [columns] of every row that [sql] gives. */
    private fun texts(from: JdbcSqliteDriver, sql: String, columns: Int = 1): List<List<String?>> =
        from.executeQuery(null, sql, { cursor ->
            val rows = mutableListOf<List<String?>>()
            while (cursor.next().value) rows += List(columns) { cursor.getString(it) }
            QueryResult.Value(rows)
        }, 0).value

    /** Every table, with SQLite's own sqlite_sequence. */
    private fun tableNames(from: JdbcSqliteDriver): List<String> =
        texts(from, "SELECT name FROM sqlite_master WHERE type = 'table'").map { checkNotNull(it.single()) }

    private fun columnsOf(table: String): Set<String> =
        texts(driver, "SELECT name FROM pragma_table_info('$table')").map { checkNotNull(it.single()) }.toSet()

    /** The [columns] of every row in [table], in the order they were added, with each value's type. */
    private fun rows(table: String, columns: Set<String>): List<List<String?>> {
        // The rows of sqlite_sequence have no order of their own.
        val order = if (table == "sqlite_sequence") "name" else "rowid"
        val values = columns.joinToString { "typeof($it) || ':' || quote($it)" }
        return texts(driver, "SELECT $values FROM $table ORDER BY $order", columns.size)
    }

    /** Every table and index with its columns, defaults and keys, as SQLite describes them. */
    private fun schemaOf(from: JdbcSqliteDriver): Map<String, List<List<String?>>> {
        val names = texts(from, "SELECT type, name, tbl_name FROM sqlite_master ORDER BY type, name", 3)
        return names.associate { (type, name, table) ->
            "$type $name on $table" to if (type == "index") {
                texts(from, "PRAGMA index_xinfo($name)", INDEX_INFO_COLUMNS)
            } else {
                texts(from, "PRAGMA table_info($name)", TABLE_INFO_COLUMNS)
            }
        }
    }

    private fun sqlOf(from: JdbcSqliteDriver, table: String) =
        texts(from, "SELECT sql FROM sqlite_master WHERE name = '$table'").single().single()

    /** Each table's columns, as SQLite describes them. */
    private fun tables(vararg names: String): Map<String, List<String>> = names.associateWith { table ->
        driver.executeQuery(null, "PRAGMA table_info($table)", { cursor ->
            val columns = mutableListOf<String>()
            while (cursor.next().value) columns += (1..5).joinToString { cursor.getString(it).toString() }
            QueryResult.Value(columns)
        }, 0).value
    }

    private companion object {
        const val TABLE_INFO_COLUMNS = 6
        const val INDEX_INFO_COLUMNS = 6

        /** As long as a backup file takes, over two lines. */
        val LONG_TEXT = "ॐ नमः शिवाय \n".repeat(800)

        /** The only table of the first version. */
        const val V1_SESSION_TABLE =
            "CREATE TABLE japaSessionEntity (date TEXT NOT NULL PRIMARY KEY, count INTEGER NOT NULL DEFAULT 0);"

        const val GROUP_TABLE =
            "CREATE TABLE japaGroupEntity (id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, " +
                "description TEXT, target INTEGER NOT NULL, targetDate TEXT, createdAt INTEGER NOT NULL, " +
                "collapsed INTEGER NOT NULL DEFAULT 0);"

        const val MEMBER_TABLE =
            "CREATE TABLE groupMemberEntity (groupId INTEGER NOT NULL, countId INTEGER NOT NULL, " +
                "baseline INTEGER NOT NULL DEFAULT 0, PRIMARY KEY (groupId, countId));"

        const val DAILY_TABLE =
            "CREATE TABLE dailyCountEntity (countId INTEGER NOT NULL, day TEXT NOT NULL, " +
                "amount INTEGER NOT NULL DEFAULT 0, PRIMARY KEY (countId, day));"

        /** The reminder's table in v10 and v11. */
        const val V10_REMINDER_TABLE =
            "CREATE TABLE reminderEntity (id INTEGER NOT NULL PRIMARY KEY, isOn INTEGER NOT NULL DEFAULT 0, " +
                "minuteOfDay INTEGER NOT NULL DEFAULT 360 CHECK (minuteOfDay BETWEEN 0 AND 1439));"

        /** The settings table from v5 to v8. */
        const val SETTINGS_TABLE =
            "CREATE TABLE counterSettingsEntity (id INTEGER NOT NULL PRIMARY KEY, " +
                "defaultView TEXT NOT NULL DEFAULT 'BIG_PLUS', sound INTEGER NOT NULL DEFAULT 1, " +
                "haptics INTEGER NOT NULL DEFAULT 1, sortField TEXT NOT NULL DEFAULT 'STARTED', " +
                "sortDescending INTEGER NOT NULL DEFAULT 1, themeMode TEXT NOT NULL DEFAULT 'SYSTEM');"

        const val V3_COUNT_TABLE =
            "CREATE TABLE japaCountEntity (id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, " +
                "done INTEGER NOT NULL DEFAULT 0, goal INTEGER, startedAt INTEGER NOT NULL, viewMode TEXT, " +
                "sound INTEGER, haptics INTEGER);"
    }
}
