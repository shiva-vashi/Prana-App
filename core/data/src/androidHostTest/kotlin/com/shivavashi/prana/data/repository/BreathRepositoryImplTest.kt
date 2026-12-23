package com.shivavashi.prana.data.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.model.BreathChoices
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/** The last choices for breathing against the real queries. */
class BreathRepositoryImplTest {

    private val logger = RecordingLogger()
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    private val repository = BreathRepositoryImpl(PranaDatabase(driver), testStorage(logger))
    private val om = BreathChoices("OM", boxSeconds = 6, omSeconds = 21, minutes = 0.1)

    @AfterTest
    fun tearDown() = driver.close()

    @Test
    fun choices_keepOnlyTheLastOnes() = runTest {
        PranaDatabase.Schema.create(driver)
        assertNull(repository.choices())
        assertEquals(Outcome.Success(Unit), repository.saveChoices(om.copy(pattern = "BOX", minutes = 5.0)))
        repository.saveChoices(om)
        assertEquals(om, repository.choices())
    }

    @Test
    fun saveChoices_reportsAStorageError() = runTest {
        assertIs<Outcome.Failure>(repository.saveChoices(om)) // the tables were never made
    }

    @Test
    fun choices_areNoneAfterAStorageError() = runTest {
        assertNull(repository.choices()) // the tables were never made
        assertEquals(1, logger.errors.size)
    }
}
