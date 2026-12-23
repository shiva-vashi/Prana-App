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
    fun schemaIsAtVersionNineteen() {
        assertEquals(21L, PranaDatabase.Schema.version)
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
        val member = db.japaGroupQueries.selectMembers().executeAsOne()
        assertEquals(0L, member.baseline)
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

        val db = PranaDatabase(driver)
        assertEquals(
            CounterSettingsEntity(0, "CLASSIC", 0, 0, "TITLE", 0, "DARK", 1, 0, showShortcuts = 1),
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
        exec("ALTER TABLE counterSettingsEntity ADD COLUMN volumeKeys INTEGER NOT NULL DEFAULT 0;")
        exec("INSERT INTO counterSettingsEntity VALUES (0, 'CLASSIC', 0, 0, 'TITLE', 0, 'DARK', 0, 1);")

        PranaDatabase.Schema.migrate(driver, oldVersion = 9, newVersion = 12)
        PranaDatabase.Schema.migrate(driver, oldVersion = 20, newVersion = 21)

        val db = PranaDatabase(driver)
        assertEquals(
            CounterSettingsEntity(0, "CLASSIC", 0, 0, "TITLE", 0, "DARK", 0, 1, showShortcuts = 1),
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

    private fun insertV14Vow(countId: Int, title: String, groupId: Int?, status: String = "ACTIVE") = exec(
        "INSERT INTO sankalpaEntity(countId, countTitle, intention, dailyAmount, lengthDays, startDay, " +
            "restartOnMiss, status, groupId) " +
            "VALUES ($countId, '$title', 'Peace', 108, 40, '2026-12-02', 1, '$status', $groupId);",
    )

    @Test
    fun migrationFromV10KeepsCountsAndAddsVowsAndTheLotus() {
        createV14()
        exec("INSERT INTO japaCountEntity(title, done, goal, startedAt) VALUES ('Gayatri', 540, 1080, 7);")
        PranaDatabase.Schema.migrate(driver, oldVersion = 14, newVersion = 15)

        val db = PranaDatabase(driver)
        assertEquals("Gayatri", db.japaCountQueries.selectAll().executeAsOne().title)
        db.sankalpaQueries.insertVow("Morning", "", 40, "2026-12-22", 0)
        assertEquals(
            SankalpaEntity(1, "Morning", "", 40, "2026-12-22", 0, "ACTIVE", null, 0, 0),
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
        PranaDatabase.Schema.migrate(driver, oldVersion = 14, newVersion = 15)

        val q = PranaDatabase(driver).sankalpaQueries
        assertEquals(listOf("Deleted", "Family", "Renamed"), q.selectVows().executeAsList().map { it.name })
        assertEquals(
            SankalpaEntity(3, "Deleted", "Peace", 40, "2026-12-02", 1, "ENDED", null, 0, 0),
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
        PranaDatabase.Schema.migrate(driver, oldVersion = 14, newVersion = 15)

        val q = PranaDatabase(driver).sankalpaQueries
        assertEquals(emptyList(), q.selectVows().executeAsList())
        q.insertVow("New", "", 40, "2026-12-22", 0)
        assertEquals(5L, q.selectVows().executeAsOne().id)
    }

    @Test
    fun migratedTablesMatchTheFreshOnes() {
        val names = arrayOf("sankalpaEntity", "sankalpaActionEntity", "sankalpaTickEntity", "lotusEntity")
        createV14()
        PranaDatabase.Schema.migrate(driver, oldVersion = 14, newVersion = 15)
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

    /** Each table's columns, as SQLite describes them. */
    private fun tables(vararg names: String): Map<String, List<String>> = names.associateWith { table ->
        driver.executeQuery(null, "PRAGMA table_info($table)", { cursor ->
            val columns = mutableListOf<String>()
            while (cursor.next().value) columns += (1..5).joinToString { cursor.getString(it).toString() }
            QueryResult.Value(columns)
        }, 0).value
    }

    private companion object {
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
