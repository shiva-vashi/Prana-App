package com.shivavashi.prana.data.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.domain.usecase.TimeZoneProvider
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.CounterViewMode
import com.shivavashi.prana.model.SortField
import com.shivavashi.prana.model.SortOption
import com.shivavashi.prana.model.ThemeMode
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.coroutines.CoroutineContext
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock

/** The app's settings in the real queries, against an in-memory database. */
@OptIn(ExperimentalCoroutinesApi::class)
class SettingsRepositoryImplTest {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var repository: SettingsRepositoryImpl

    @BeforeTest
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        PranaDatabase.Schema.create(driver)
        repository = SettingsRepositoryImpl(PranaDatabase(driver), testStorage())
    }

    @AfterTest
    fun tearDown() = driver.close()

    @Test
    fun defaultsThenPersist() = runTest {
        assertEquals(CounterSettings(), repository.observe().first())
        val custom = CounterSettings(
            CounterViewMode.CLASSIC,
            sound = false,
            haptics = true,
            sort = SortOption(SortField.TITLE, false),
            theme = ThemeMode.DARK,
            keepScreenOn = false,
            showShortcuts = false,
            showEyesClosed = false,
        )
        repository.update { custom }
        assertEquals(custom, repository.observe().first())
    }

    /** IO threads can finish in any order. This one starts the newest work first, when [runAll] is called. */
    private class NewestFirst : CoroutineDispatcher() {
        private val waiting = mutableListOf<Runnable>()

        override fun dispatch(context: CoroutineContext, block: Runnable) {
            waiting += block
        }

        fun runAll(scope: TestScope) {
            while (waiting.isNotEmpty()) {
                waiting.removeAt(waiting.lastIndex).run()
                scope.runCurrent()
            }
        }
    }

    private fun storageOn(io: CoroutineDispatcher): StorageAccess {
        val dispatchers = object : DispatcherProvider by testDispatchers {
            override val io = io
        }
        return StorageAccess(dispatchers, RecordingLogger())
    }

    private fun repositoryOn(io: CoroutineDispatcher) = SettingsRepositoryImpl(PranaDatabase(driver), storageOn(io))

    @Test
    fun quickSettingsChanges_allTakeEffectInOrder() = runTest {
        val io = NewestFirst()
        val slow = repositoryOn(io)
        launch { slow.update { it.copy(theme = ThemeMode.DARK) } }
        launch { slow.update { it.copy(sound = false) } }
        launch { slow.update { it.copy(theme = ThemeMode.LIGHT) } }
        runCurrent()
        io.runAll(this)
        assertEquals(
            CounterSettings(sound = false, theme = ThemeMode.LIGHT),
            repository.observe().first(),
        )
    }

    /** The order holds for every repository, since all of them write through [StorageAccess]. */
    @Test
    fun quickCorrectionsOfACount_endWithTheLastOne() = runTest {
        val database = PranaDatabase(driver)
        fun countsOn(storage: StorageAccess) =
            CountsRepositoryImpl(database, storage, Clock.System, TimeZoneProvider.System)
        val fast = countsOn(testStorage())
        val id = (fast.create("Gayatri", null) as Outcome.Success).value
        val io = NewestFirst()
        val slow = countsOn(storageOn(io))
        val page = launch { listOf(5, 50, 7).forEach { launch { slow.setDone(id, it) } } }
        runCurrent()
        page.cancel()
        io.runAll(this)
        assertEquals(7, fast.observeCount(id).first()?.done)
    }

    @Test
    fun aSettingsChangeThatWaits_isSavedEvenIfThePageCloses() = runTest {
        val io = NewestFirst()
        val slow = repositoryOn(io)
        val page = launch {
            launch { slow.update { it.copy(sound = false) } }
            launch { slow.update { it.copy(haptics = false) } }
        }
        runCurrent()
        val closing = launch { page.cancelAndJoin() }
        runCurrent()
        io.runAll(this)
        closing.join()
        assertEquals(CounterSettings(sound = false, haptics = false), repository.observe().first())
    }
}
