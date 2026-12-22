package com.shivavashi.prana.data.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowStatus
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** Vows against the real queries. */
class VowsRepositoryImplTest {

    private val dispatchers = object : DispatcherProvider {
        private val immediate: CoroutineDispatcher = Dispatchers.Unconfined
        override val io = immediate
        override val default = immediate
        override val main = immediate
    }
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { PranaDatabase.Schema.create(it) }
    private val vows = VowsRepositoryImpl(PranaDatabase(driver), dispatchers)
    private val vow = Vow(0, 7, "Gayatri", "For peace", 108, 40, LocalDate(2026, 12, 1), restartOnMiss = true)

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
    fun aGroupsVow_isStoredWithItsGroup() = runTest {
        val forGroup = vow.copy(id = 1, countId = 0, groupId = 5)
        vows.create(forGroup)
        assertEquals(listOf(forGroup), all())
    }
}
