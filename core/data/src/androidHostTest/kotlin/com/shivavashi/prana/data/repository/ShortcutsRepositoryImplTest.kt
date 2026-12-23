package com.shivavashi.prana.data.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.PranaDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/** Home's shortcuts against the real queries. */
class ShortcutsRepositoryImplTest {

    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    private val repository = ShortcutsRepositoryImpl(PranaDatabase(driver), testStorage())

    @AfterTest
    fun tearDown() = driver.close()

    @Test
    fun shortcuts_keepTheirOrder_andNoneIsNotTheSameAsNeverChosen() = runTest {
        PranaDatabase.Schema.create(driver)
        assertNull(repository.observe().first())
        assertEquals(Outcome.Success(Unit), repository.update { listOf("breathe:OM", "count:7") })
        repository.update { it.orEmpty() + "backup" }
        assertEquals(listOf("breathe:OM", "count:7", "backup"), repository.observe().first())
        repository.update { emptyList() }
        assertEquals(emptyList(), repository.observe().first())
    }

    @Test
    fun update_reportsAStorageError() = runTest {
        assertIs<Outcome.Failure>(repository.update { listOf("backup") }) // the tables were never made
    }
}
