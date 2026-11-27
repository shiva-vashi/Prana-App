package com.shivavashi.prana.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Migration/schema test (Section 8): a fresh database is created from the
 * current schema and must come up at the expected version with a working table.
 * When real migrations are added, extend this to upgrade from each prior
 * version and assert the result.
 */
class PranaDatabaseSchemaTest {

    private lateinit var driver: JdbcSqliteDriver

    @BeforeTest
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        PranaDatabase.Schema.create(driver)
    }

    @AfterTest
    fun tearDown() = driver.close()

    @Test
    fun schemaIsAtVersionOne() {
        assertEquals(1L, PranaDatabase.Schema.version)
    }

    @Test
    fun tableIsUsableAfterCreate() {
        val queries = PranaDatabase(driver).japaSessionQueries
        queries.ensureRow("2026-11-27")
        queries.incrementForDate("2026-11-27")
        assertEquals(1, queries.selectByDate("2026-11-27").executeAsOne().count.toInt())
    }
}
