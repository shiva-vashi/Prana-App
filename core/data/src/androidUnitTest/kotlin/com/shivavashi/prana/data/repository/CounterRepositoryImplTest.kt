package com.shivavashi.prana.data.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.database.PranaDatabase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Exercises the real SQLDelight queries against an in-memory database. */
class CounterRepositoryImplTest {

    private val dispatchers = object : DispatcherProvider {
        private val immediate: CoroutineDispatcher = Dispatchers.Unconfined
        override val io = immediate
        override val default = immediate
        override val main = immediate
    }

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var repository: CounterRepositoryImpl

    @BeforeTest
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        PranaDatabase.Schema.create(driver)
        repository = CounterRepositoryImpl(PranaDatabase(driver), dispatchers)
    }

    @AfterTest
    fun tearDown() {
        driver.close()
    }

    @Test
    fun todayStartsAtZero() = runTest {
        assertEquals(0, repository.observeToday().first().count)
    }

    @Test
    fun incrementPersistsCount() = runTest {
        repository.increment()
        repository.increment()
        repository.increment()
        assertEquals(3, repository.observeToday().first().count)
    }

    @Test
    fun decrementClampsAtZero() = runTest {
        repository.decrement()
        assertEquals(0, repository.observeToday().first().count)
        repository.increment()
        repository.decrement()
        assertEquals(0, repository.observeToday().first().count)
    }

    @Test
    fun incrementClampsAtDailyTarget() = runTest {
        repository.setGoal(dailyTarget = 2, totalDays = 7)
        repeat(5) { repository.increment() }
        assertEquals(2, repository.observeToday().first().count)
    }

    @Test
    fun goalDefaultsThenPersists() = runTest {
        val default = repository.observeGoal().first()
        assertEquals(108, default.dailyTarget)
        assertEquals(21, default.totalDays)
        repository.setGoal(dailyTarget = 54, totalDays = 40)
        val saved = repository.observeGoal().first()
        assertEquals(54, saved.dailyTarget)
        assertEquals(40, saved.totalDays)
    }

    @Test
    fun resetReturnsToZero() = runTest {
        repository.increment()
        repository.reset()
        assertEquals(0, repository.observeToday().first().count)
    }
}
