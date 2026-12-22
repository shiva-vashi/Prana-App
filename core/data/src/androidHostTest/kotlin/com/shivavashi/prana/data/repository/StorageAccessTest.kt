package com.shivavashi.prana.data.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.domain.usecase.TimeZoneProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes

/** What happens when the database fails: it is logged, reported or read again, and nothing crashes. */
@OptIn(ExperimentalCoroutinesApi::class)
class StorageAccessTest {

    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY) // the tables are made by the test
    private val logger = RecordingLogger()
    private val storage = testStorage(logger)
    private val counts = CountsRepositoryImpl(PranaDatabase(driver), storage, Clock.System, TimeZoneProvider.System)

    @AfterTest
    fun tearDown() = driver.close()

    @Test
    fun aFailedWrite_isLoggedOnceAndReported() = runTest {
        val failure = assertIs<Outcome.Failure>(counts.create("Secret title", 108))
        val logged = logger.errors.single()
        assertSame(assertIs<AppError.Storage>(failure.error).cause, logged.cause)
        assertFalse("Secret title" in logged.message + logged.cause?.stackTraceToString())
    }

    @Test
    fun aWriteThatWorks_logsNothing() = runTest {
        assertEquals(Outcome.Success(5), storage.catching { 5 })
        assertEquals(emptyList(), logger.errors)
    }

    @Test
    fun aCancelledWrite_isNoFailure() = runTest {
        assertFailsWith<CancellationException> { storage.catching { throw CancellationException("stop") } }
        assertEquals(emptyList(), logger.errors)
    }

    @Test
    fun aFailedRead_isLoggedAndEmitsNothingUntilItRecovers() = runTest {
        val seen = mutableListOf<List<String>>()
        val reading = launch { counts.observeCounts().collect { rows -> seen += rows.map { it.title } } }
        runCurrent()
        assertEquals(1, logger.errors.size)
        assertEquals(emptyList(), seen) // an empty list would look like lost data

        PranaDatabase.Schema.create(driver)
        advanceTimeBy(2_000)
        assertEquals(listOf(emptyList()), seen)
        // It still follows later changes.
        counts.create("Gayatri", null)
        runCurrent()
        assertEquals(listOf("Gayatri"), seen.last())
        assertEquals(1, logger.errors.size)
        reading.cancel()
    }

    @Test
    fun aReadThatKeepsFailing_waitsLongerEachTimeButAtMostHalfAMinute() = runTest {
        val attempts = mutableListOf<Long>()
        val reading = launch {
            storage.guarded(
                flow<Int> {
                    attempts += currentTime
                    error("broken")
                },
            ).collect {}
        }
        advanceTimeBy(20.minutes)
        reading.cancel()
        val waits = attempts.zipWithNext { a, b -> b - a }
        assertEquals(listOf(1_000L, 2_000L, 3_000L), waits.take(3))
        assertEquals(30_000L, waits.max())
        assertEquals(30_000L, waits.last())
    }

    @Test
    fun stoppingARead_isNoFailure() = runTest {
        assertEquals(1, storage.guarded(flowOf(1, 2)).first())
        assertFailsWith<CancellationException> {
            storage.guarded(flow<Int> { throw CancellationException("stop") }).first()
        }
        assertEquals(emptyList(), logger.errors)
    }
}
