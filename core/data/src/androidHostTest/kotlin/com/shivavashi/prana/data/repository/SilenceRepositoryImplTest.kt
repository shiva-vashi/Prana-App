package com.shivavashi.prana.data.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.model.SilenceSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Instant

/** The sittings against the real queries. */
class SilenceRepositoryImplTest {

    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    private val dispatchers = object : DispatcherProvider {
        override val io = Dispatchers.Unconfined
        override val default = Dispatchers.Unconfined
        override val main = Dispatchers.Unconfined
    }
    private val at = Instant.fromEpochMilliseconds(1_000)
    private val day = LocalDate(2026, 12, 22)
    private lateinit var repository: SilenceRepositoryImpl

    @BeforeTest
    fun setUp() {
        PranaDatabase.Schema.create(driver)
        repository = SilenceRepositoryImpl(PranaDatabase(driver), dispatchers)
    }

    @AfterTest
    fun tearDown() = driver.close()

    private suspend fun sessions() = repository.observeSessions().first()

    @Test
    fun aSitting_isStartedEndedSavedAndEdited() = runTest {
        repository.start(at, day, 600)
        assertEquals(SilenceSession(1, at, day, 600), sessions().single())
        repository.end(1, 480)
        repository.save(1, thoughts = 4, attempts = 2, note = "calm")
        repository.save(1, thoughts = 5, attempts = 3, note = "")
        assertEquals(SilenceSession(1, at, day, 600, 480, 5, 3), sessions().single())
    }

    @Test
    fun onlyOneSittingIsOpenAtATime() = runTest {
        repository.start(at, day, 600)
        repository.start(at, day, 300)
        repository.end(1, 600)
        repository.start(at, day, 300)
        assertEquals(1, sessions().size)
        repository.save(1, 0, 0, "")
        repository.start(at, day, 300)
        assertEquals(listOf(300, 600), sessions().map { it.plannedSeconds })
    }

    @Test
    fun aRunningSittingHasNoForm_andAnEndedOneKeepsItsLength() = runTest {
        repository.start(at, day, 600)
        repository.save(1, 4, 2, "")
        assertEquals(null, sessions().single().thoughts)
        repository.end(1, 480)
        repository.end(1, 600)
        assertEquals(480, sessions().single().actualSeconds)
    }

    @Test
    fun taps_keepTheirMomentAndCountOnlyWhileItRuns() = runTest {
        repository.start(at, day, 600)
        listOf(0, 95, 95).forEach { repository.addTap(1, it) }
        repository.end(1, 480)
        repository.addTap(1, 500)
        repository.save(1, 3, 0, "")
        assertEquals(listOf(0, 95, 95), sessions().single().taps)
    }

    @Test
    fun delete_removesIt() = runTest {
        repository.start(at, day, 600)
        repository.delete(1)
        assertEquals(emptyList(), sessions())
    }

    @Test
    fun aStorageError_isAFailure() = runTest {
        driver.execute(null, "DROP TABLE silenceEntity", 0)
        assertIs<Outcome.Failure>(repository.start(at, day, 600))
    }
}
