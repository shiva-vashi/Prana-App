package com.shivavashi.prana.data.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.CounterViewMode
import com.shivavashi.prana.model.SortField
import com.shivavashi.prana.model.SortOption
import com.shivavashi.prana.model.ThemeMode
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Exercises the real SQLDelight queries against an in-memory database. */
class CountsRepositoryImplTest {

    private val dispatchers = object : DispatcherProvider {
        private val immediate: CoroutineDispatcher = Dispatchers.Unconfined
        override val io = immediate
        override val default = immediate
        override val main = immediate
    }

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var repository: CountsRepositoryImpl

    @BeforeTest
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        PranaDatabase.Schema.create(driver)
        repository = CountsRepositoryImpl(PranaDatabase(driver), dispatchers)
    }

    @AfterTest
    fun tearDown() = driver.close()

    private suspend fun newCount(title: String = "Gayatri", goal: Int? = 3): Long =
        (repository.create(title, goal) as Outcome.Success).value

    @Test
    fun createStartsAtZeroWithGoal() = runTest {
        val id = newCount()
        val count = repository.observeCount(id).first()!!
        assertEquals("Gayatri", count.title)
        assertEquals(0, count.done)
        assertEquals(3, count.goal)
    }

    @Test
    fun countingContinuesPastGoalAndNeverBelowZero() = runTest {
        val id = newCount(goal = 2)
        repeat(4) { repository.adjust(id, 1) }
        assertEquals(4, repository.observeCount(id).first()!!.done)
        repository.setDone(id, 0)
        repository.adjust(id, -1)
        assertEquals(0, repository.observeCount(id).first()!!.done)
    }

    @Test
    fun overridesRoundTripAndClear() = runTest {
        val id = newCount()
        repository.updateCountSettings(id, goal = null, view = CounterViewMode.BIG_MINUS, sound = false, haptics = null)
        val count = repository.observeCount(id).first()!!
        assertNull(count.goal)
        assertEquals(CounterViewMode.BIG_MINUS, count.view)
        assertEquals(false, count.sound)
        assertNull(count.haptics)
    }

    @Test
    fun deleteThenRestoreBringsCountBack() = runTest {
        val id = newCount()
        repository.adjust(id, 1)
        val before = repository.observeCount(id).first()!!
        repository.delete(id)
        assertNull(repository.observeCount(id).first())
        repository.restore(before)
        assertEquals(before, repository.observeCount(id).first())
    }

    @Test
    fun settingsDefaultThenPersist() = runTest {
        assertEquals(CounterSettings(), repository.observeSettings().first())
        val custom = CounterSettings(
            CounterViewMode.CLASSIC,
            sound = false,
            haptics = true,
            sort = SortOption(SortField.TITLE, false),
            theme = ThemeMode.DARK,
        )
        repository.updateSettings(custom)
        assertEquals(custom, repository.observeSettings().first())
    }
}
