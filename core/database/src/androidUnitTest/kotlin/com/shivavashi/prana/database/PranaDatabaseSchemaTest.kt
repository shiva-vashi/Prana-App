package com.shivavashi.prana.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Migration/schema test (Section 8): verifies the current schema version and
 * that the v1 -> v2 migration (adding the goal table) applies cleanly.
 */
class PranaDatabaseSchemaTest {

    private lateinit var driver: JdbcSqliteDriver

    @BeforeTest
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    }

    @AfterTest
    fun tearDown() = driver.close()

    @Test
    fun schemaIsAtVersionTwo() {
        assertEquals(2L, PranaDatabase.Schema.version)
    }

    @Test
    fun freshSchemaHasBothTables() {
        PranaDatabase.Schema.create(driver)
        val db = PranaDatabase(driver)
        db.japaSessionQueries.ensureRow("2026-11-27")
        db.goalQueries.upsertGoal(108, 21)
        assertEquals(108, db.goalQueries.selectGoal().executeAsOne().dailyTarget.toInt())
    }

    @Test
    fun migrationFromV1AddsGoalTable() {
        // Build a v1 database (counter table only), then migrate to v2.
        driver.execute(
            identifier = null,
            sql = "CREATE TABLE japaSessionEntity (date TEXT NOT NULL PRIMARY KEY, count INTEGER NOT NULL DEFAULT 0);",
            parameters = 0,
        )
        PranaDatabase.Schema.migrate(driver, oldVersion = 1, newVersion = 2)

        val db = PranaDatabase(driver)
        db.goalQueries.upsertGoal(54, 40)
        val goal = db.goalQueries.selectGoal().executeAsOne()
        assertEquals(54, goal.dailyTarget.toInt())
        assertEquals(40, goal.totalDays.toInt())
    }
}
