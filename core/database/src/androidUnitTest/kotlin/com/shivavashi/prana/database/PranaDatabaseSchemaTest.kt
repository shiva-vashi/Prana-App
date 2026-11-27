package com.shivavashi.prana.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Migration/schema test (Section 8): current version, and that the v1 -> v3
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
    fun schemaIsAtVersionThree() {
        assertEquals(3L, PranaDatabase.Schema.version)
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
        PranaDatabase.Schema.migrate(driver, oldVersion = 1, newVersion = 3)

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
        PranaDatabase.Schema.migrate(driver, oldVersion = 2, newVersion = 3)

        val count = PranaDatabase(driver).japaCountQueries.selectAll().executeAsOne()
        assertEquals(10L, count.done)
        assertEquals(1080L, count.goal)
    }

    @Test
    fun migrationWithNoHistoryCreatesNothing() {
        exec("CREATE TABLE japaSessionEntity (date TEXT NOT NULL PRIMARY KEY, count INTEGER NOT NULL DEFAULT 0);")
        PranaDatabase.Schema.migrate(driver, oldVersion = 1, newVersion = 3)
        assertTrue(PranaDatabase(driver).japaCountQueries.selectAll().executeAsList().isEmpty())
    }
}
