package com.shivavashi.prana.data.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.DeletedCountEntity
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.domain.usecase.TimeZoneProvider
import com.shivavashi.prana.model.AllJapa
import com.shivavashi.prana.model.CountChange
import com.shivavashi.prana.model.CountSettings
import com.shivavashi.prana.model.CounterViewMode
import com.shivavashi.prana.model.DayTotal
import com.shivavashi.prana.model.GroupInput
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.asTimeZone
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

/** Exercises the real SQLDelight queries against an in-memory database. */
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
    fun adjusting_returnsWhatItChanged_withTheGoalAtThatMoment() = runTest {
        val id = newCount(goal = 3)
        suspend fun adjust(delta: Int, of: Long = id) = (repository.adjust(of, delta) as Outcome.Success).value
        assertEquals(CountChange(0, 0, 3), adjust(-1))
        assertEquals(CountChange(0, 2, 3), adjust(2))
        repository.updateCountSettings(id, CountSettings(goal = null, view = null, sound = null, haptics = null))
        assertEquals(CountChange(2, 0, null), adjust(-5))
        assertNull(adjust(1, of = id + 1))
    }

    @Test
    fun adjustingALockedCount_changesNothing() = runTest {
        val id = newCount(goal = 3)
        repository.setDone(id, 3)
        repository.completeReached()
        assertEquals(Outcome.Success(CountChange(3, 3, 3)), repository.adjust(id, 1))
        assertEquals(3, recorded(id))
    }

    @Test
    fun lastCounted_followsAddingOnly_andHidesADeletedOrLockedCount() = runTest {
        val first = newCount(goal = 2)
        val second = newCount("Shiva")
        suspend fun last() = repository.observeLastCounted().first()?.id
        assertNull(last())
        repository.adjust(first, 1)
        repository.adjust(second, 1)
        repository.adjust(first, -1)
        repository.setDone(first, 1)
        assertEquals(second, last())

        val deleted = repository.observeCount(second).first()!!
        repository.delete(second)
        assertNull(last())
        repository.restore(deleted)
        assertEquals(second, last())

        repository.adjust(first, 1)
        assertEquals(first, last())
        repository.completeReached()
        assertNull(last())
    }

    @Test
    fun totalOfADay_addsUpAllCounts_deletedOnesIncluded() = runTest {
        val clock = object : Clock {
            override fun now() = Instant.parse("2026-12-21T12:00:00Z")
        }
        val dated = CountsRepositoryImpl(PranaDatabase(driver), testStorage(), clock) { TimeZone.UTC }
        val first = newCount()
        val second = newCount("Shiva")
        dated.adjust(first, 5)
        dated.adjust(second, 7)
        dated.delete(second)
        assertEquals(12L, dated.observeTotalOf(LocalDate(2026, 12, 21)).first())
        assertEquals(0L, dated.observeTotalOf(LocalDate(2026, 12, 20)).first())
    }

    private suspend fun recorded(id: Long) = repository.observeDailyTotals(id).first().sumOf { it.amount }

    @Test
    fun correctingDone_recordsTheDifference_alsoDownTo0() = runTest {
        val id = newCount(goal = null)
        repository.setDone(id, 5000)
        assertEquals(5000, recorded(id))
        repository.setDone(id, 1)
        assertEquals(1, recorded(id))
        repository.setDone(id, 0)
        assertEquals(0, recorded(id))
    }

    @Test
    fun resetAndItsUndo_leaveTheHistoryAsItIs() = runTest {
        val id = newCount(goal = null)
        repository.setDone(id, 5000)

        repository.reset(id)
        assertEquals(0, repository.observeCount(id).first()!!.done)
        assertEquals(5000, recorded(id))

        // What was counted before Undo was tapped stays.
        repository.adjust(id, 2)
        repository.undoReset(id, 5000)
        assertEquals(5002, repository.observeCount(id).first()!!.done)
        assertEquals(5002, recorded(id))
    }

    @Test
    fun undoingAReset_worksOnACountThatWasLockedSince() = runTest {
        val id = newCount(goal = 3)
        repository.setDone(id, 2)
        repository.reset(id)
        repository.adjust(id, 3)
        repository.completeReached()

        repository.undoReset(id, 2)

        val count = repository.observeCount(id).first()!!
        assertEquals(5, count.done)
        assertTrue(count.isCompleted)
        assertEquals(5, recorded(id))
    }

    @Test
    fun aHigherGoalOrNone_opensALockedCountAgain() = runTest {
        suspend fun isLockedAfter(goal: Int?): Boolean {
            val id = newCount(goal = 3)
            repository.setDone(id, 3)
            repository.completeReached()
            repository.updateCountSettings(id, CountSettings(goal, null, null, null))
            return repository.observeCount(id).first()!!.isCompleted
        }
        assertTrue(isLockedAfter(goal = 3))
        assertTrue(isLockedAfter(goal = 2))
        assertFalse(isLockedAfter(goal = 4))
        assertFalse(isLockedAfter(goal = null))
    }

    @Test
    fun aLockedCount_isNotReset() = runTest {
        val id = newCount(goal = 3)
        repository.setDone(id, 3)
        repository.completeReached()
        repository.reset(id)
        assertEquals(3, repository.observeCount(id).first()!!.done)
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
    fun aDeletedCount_canBeBroughtBackAsItWas() = runTest {
        val id = newCount(goal = 108)
        repository.adjust(id, 20)
        repository.updateCountSettings(
            id,
            CountSettings(goal = 20, view = CounterViewMode.BIG_MINUS, sound = false, haptics = true),
        )
        repository.completeReached()
        val before = repository.observeCount(id).first()!!
        assertNotNull(before.completedAt)
        repository.delete(id)
        assertEquals(listOf(before), repository.observeDeleted().first().map { it.count })
        assertTrue(repository.observeDeleted().first().single().hasName)

        repository.bringBack(id, "unused")

        assertEquals(before, repository.observeCount(id).first())
        assertEquals(20, recorded(id))
        assertEquals(emptyList(), repository.observeDeleted().first())
    }

    /** Counts deleted before version 25 of the database have no name. */
    @Test
    fun aDeletedCountWithoutAName_getsTheGivenOne() = runTest {
        PranaDatabase(driver).japaCountQueries.insertDeleted(
            DeletedCountEntity(50, "", 40, null, 1_000, null, null, null, null, deletedAt = null),
        )

        repository.bringBack(50, "Japa")

        val count = repository.observeCount(50).first()!!
        assertEquals(listOf<Any>("Japa", 40), listOf(count.title, count.done))
        assertEquals(emptyList(), repository.observeDeleted().first())
    }

    @Test
    fun bringingBackACountThatIsNotDeleted_changesNothing() = runTest {
        val id = newCount()
        repository.bringBack(id, "Other")
        repository.bringBack(99, "Other")
        assertEquals(listOf(id), repository.observeCounts().first().map { it.id })
    }

    @Test
    fun undoingADelete_leavesNothingInTheDeletedOnes() = runTest {
        val id = newCount()
        val count = repository.observeCount(id).first()!!
        repository.delete(id)
        repository.restore(count)
        assertEquals(emptyList(), repository.observeDeleted().first())
    }

    @Test
    fun allJapa_addsUpEveryCount_deletedOnesIncluded() = runTest {
        assertEquals(AllJapa(0, emptyList()), repository.observeAllJapa().first())
        val first = newCount(goal = null)
        val second = newCount("Shiva")
        repository.adjust(first, 5)
        repository.adjust(second, 7)
        repository.delete(second)
        val all = repository.observeAllJapa().first()
        assertEquals(12L, all.total)
        assertEquals(listOf(12), all.days.map { it.amount })
    }
}
