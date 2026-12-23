package com.shivavashi.prana.data.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.domain.usecase.TimeZoneProvider
import com.shivavashi.prana.model.CountSettings
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.CounterViewMode
import com.shivavashi.prana.model.DayTotal
import com.shivavashi.prana.model.GroupInput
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
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.asTimeZone
import kotlin.coroutines.CoroutineContext
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Instant

/** Exercises the real SQLDelight queries against an in-memory database. */
@OptIn(ExperimentalCoroutinesApi::class)
class CountsRepositoryImplTest {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var repository: CountsRepositoryImpl

    @BeforeTest
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        PranaDatabase.Schema.create(driver)
        repository = CountsRepositoryImpl(PranaDatabase(driver), testStorage(), Clock.System, TimeZoneProvider.System)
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
        repository.updateCountSettings(
            id,
            CountSettings(null, CounterViewMode.BIG_MINUS, sound = false, haptics = null),
        )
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
    fun dailyHistoryUsesTheTimeZoneCurrentAtEachWrite() = runTest {
        val nearMidnight = object : Clock {
            override fun now() = Instant.parse("2026-12-21T23:30:00Z")
        }
        var zone: TimeZone = TimeZone.UTC
        val database = PranaDatabase(driver)
        val travelling = CountsRepositoryImpl(database, testStorage(), nearMidnight) { zone }
        val id = (travelling.create("Gayatri", null) as Outcome.Success).value
        val groups = GroupsRepositoryImpl(database, testStorage(), Clock.System)
        val group = (groups.create(GroupInput("G", null, 100, null, setOf(id))) as Outcome.Success).value

        travelling.adjust(id, 1)
        zone = UtcOffset(hours = 5, minutes = 30).asTimeZone()
        travelling.adjust(id, 1)

        val days = groups.observeDailyTotals(group).first()
        assertEquals(listOf("2026-12-21" to 1, "2026-12-22" to 1), days.map { it.day.toString() to it.amount })
    }

    @Test
    fun dailyTotalsAreOneCountsOwnInDayOrder() = runTest {
        val id = newCount()
        val other = newCount("Shiva")
        var now = Instant.parse("2026-12-21T12:00:00Z")
        val dated = CountsRepositoryImpl(
            PranaDatabase(driver),
            testStorage(),
            clock = object : Clock {
                override fun now() = now
            },
            timeZone = { TimeZone.UTC },
        )
        dated.adjust(id, 5)
        dated.adjust(other, 7)
        now = Instant.parse("2026-12-19T12:00:00Z")
        dated.adjust(id, 2)

        assertEquals(
            listOf(DayTotal(LocalDate(2026, 12, 19), 2), DayTotal(LocalDate(2026, 12, 21), 5)),
            dated.observeDailyTotals(id).first(),
        )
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
            keepScreenOn = false,
            volumeKeys = true,
        )
        repository.updateSettings { custom }
        assertEquals(custom, repository.observeSettings().first())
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

    private fun repositoryOn(io: CoroutineDispatcher): CountsRepositoryImpl {
        val dispatchers = object : DispatcherProvider by testDispatchers {
            override val io = io
        }
        val storage = StorageAccess(dispatchers, RecordingLogger())
        return CountsRepositoryImpl(PranaDatabase(driver), storage, Clock.System, TimeZoneProvider.System)
    }

    @Test
    fun quickSettingsChanges_allTakeEffectInOrder() = runTest {
        val io = NewestFirst()
        val slow = repositoryOn(io)
        launch { slow.updateSettings { it.copy(theme = ThemeMode.DARK) } }
        launch { slow.updateSettings { it.copy(sound = false) } }
        launch { slow.updateSettings { it.copy(theme = ThemeMode.LIGHT) } }
        runCurrent()
        io.runAll(this)
        assertEquals(
            CounterSettings(sound = false, theme = ThemeMode.LIGHT),
            repository.observeSettings().first(),
        )
    }

    @Test
    fun aSettingsChangeThatWaits_isSavedEvenIfThePageCloses() = runTest {
        val io = NewestFirst()
        val slow = repositoryOn(io)
        val page = launch {
            launch { slow.updateSettings { it.copy(sound = false) } }
            launch { slow.updateSettings { it.copy(haptics = false) } }
        }
        runCurrent()
        val closing = launch { page.cancelAndJoin() }
        runCurrent()
        io.runAll(this)
        closing.join()
        assertEquals(CounterSettings(sound = false, haptics = false), repository.observeSettings().first())
    }
}
