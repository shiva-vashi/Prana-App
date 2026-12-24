package com.shivavashi.prana.data.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** Vows against the real queries. */
class VowsRepositoryImplTest {

    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { PranaDatabase.Schema.create(it) }
    private val vows = VowsRepositoryImpl(PranaDatabase(driver), testStorage())
    private val vow = Vow(
        0,
        "Morning",
        "For peace",
        listOf("Lamp", "Shloka"),
        40,
        LocalDate(2026, 12, 1),
        restartOnMiss = true,
    )
    private val today = LocalDate(2026, 12, 1)

    @AfterTest
    fun tearDown() = driver.close()

    private suspend fun all() = vows.observeVows().first()

    @Test
    fun create_storesEveryFieldNewestFirst() = runTest {
        assertEquals(Outcome.Success(1L), vows.create(vow))
        assertEquals(Outcome.Success(2L), vows.create(vow.copy(intention = "")))
        assertEquals(listOf(vow.copy(id = 2, intention = ""), vow.copy(id = 1)), all())
    }

    @Test
    fun close_happensOnlyOnce() = runTest {
        vows.create(vow)
        val done = vow.copy(
            id = 1,
            status = VowStatus.COMPLETED,
            closedDay = LocalDate(2027, 1, 9),
            keptDays = 39,
            missedDays = 1,
        )
        vows.close(done)
        vows.close(done.copy(status = VowStatus.ENDED, keptDays = 0))
        assertEquals(listOf(done), all())
    }

    @Test
    fun delete_removesOnlyThatVow() = runTest {
        vows.create(vow)
        vows.create(vow)
        vows.delete(1)
        assertEquals(listOf(2L), all().map { it.id })
    }

    @Test
    fun storageFailure_isReported() = runTest {
        driver.execute(null, "DROP TABLE sankalpaEntity", 0)
        assertIs<Outcome.Failure>(vows.create(vow))
    }

    @Test
    fun setDone_ticksAndUnticksOneActionOfOneDay() = runTest {
        vows.create(vow)
        vows.create(vow)
        val yesterday = LocalDate(2026, 11, 30)
        // Ticking twice is the same as once.
        listOf(today to 1, today to 0, yesterday to 1, today to 1).forEach { (day, position) ->
            assertEquals(Outcome.Success(Unit), vows.setDone(1, day, position, isDone = true))
        }
        assertEquals(mapOf(today to setOf(0, 1), yesterday to setOf(1)), all().last().done)
        assertEquals(emptyMap(), all().first().done)

        vows.setDone(1, today, position = 0, isDone = false)
        vows.setDone(1, yesterday, position = 1, isDone = false)
        assertEquals(mapOf(today to setOf(1)), all().last().done)
    }

    @Test
    fun setDone_neverChangesAClosedVow() = runTest {
        vows.create(vow)
        vows.setDone(1, today, position = 0, isDone = true)
        vows.close(vow.copy(id = 1, status = VowStatus.ENDED, closedDay = today))
        vows.setDone(1, today, position = 1, isDone = true)
        vows.setDone(1, today, position = 0, isDone = false)
        assertEquals(mapOf(today to setOf(0)), all().single().done)
    }

    @Test
    fun delete_removesTheActionsAndTicksToo() = runTest {
        vows.create(vow)
        vows.setDone(1, today, position = 0, isDone = true)
        vows.delete(1)
        val queries = PranaDatabase(driver).sankalpaQueries
        assertEquals(emptyList(), queries.selectActions().executeAsList())
        assertEquals(emptyList(), queries.selectTicks().executeAsList())
    }

    @Test
    fun restore_bringsBackAnEndedAndARemovedVowAsTheyWere() = runTest {
        repeat(3) { vows.create(vow) }
        vows.setDone(2, today, position = 1, isDone = true)
        val before = all()
        val active = before.single { it.id == 2L }

        vows.close(active.copy(status = VowStatus.ENDED, closedDay = today, missedDays = 1))
        val ended = all()
        assertEquals(Outcome.Success(Unit), vows.restore(active))
        assertEquals(before, all())

        vows.close(ended.single { it.id == 2L })
        vows.delete(2)
        assertEquals(Outcome.Success(Unit), vows.restore(ended.single { it.id == 2L }))
        assertEquals(ended, all())
    }

    @Test
    fun anUnknownStatus_countsAsActiveUntilTheVowIsClosed() = runTest {
        repeat(2) { vows.create(vow) }
        vows.close(vow.copy(id = 1, status = VowStatus.COMPLETED, closedDay = today))
        driver.execute(null, "UPDATE sankalpaEntity SET status = 'PAUSED'", 0)
        assertEquals(mapOf(1L to VowStatus.ENDED, 2L to VowStatus.ACTIVE), all().associate { it.id to it.status })
    }
}
