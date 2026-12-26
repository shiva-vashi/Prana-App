package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowRhythm
import com.shivavashi.prana.model.VowStatus
import com.shivavashi.prana.model.VowTarget
import com.shivavashi.prana.testing.FakeVowsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class VowUseCasesTest {

    private val vows = FakeVowsRepository()
    private val start = LocalDate(2026, 12, 1)
    private var today = start
    private val useCases = VowUseCases(vows) { today }
    private val vow = Vow(0, "Morning", "", listOf("Lamp"), length = 21, startDay = start, false)

    private fun day(number: Int) = start.plus(number - 1, DateTimeUnit.DAY)

    private suspend fun createKeptOn(days: IntRange) = vows.create(
        vow.copy(
            done = days.associate {
                day(it) to setOf(0)
            },
        ),
    )

    private suspend fun saved() = useCases.observe().first().single()

    @Test
    fun create_trimsTheTextsAndLeavesOutEmptyActions() = runTest {
        useCases.create(
            vow.copy(name = " Morning ", intention = "  For peace \n", actions = listOf(" Lamp ", "", "  ", "Shloka")),
        )
        assertEquals(listOf("Morning", "For peace"), listOf(saved().name, saved().intention))
        assertEquals(listOf("Lamp", "Shloka"), saved().actions)
    }

    @Test
    fun setDone_ticksAndUnticksTodayAndYesterday() = runTest {
        createKeptOn(IntRange.EMPTY)
        today = day(3)
        useCases.setActionDone(saved(), day(3), position = 0, isDone = true)
        useCases.setActionDone(saved(), day(2), position = 0, isDone = true)
        assertEquals(mapOf(day(3) to setOf(0), day(2) to setOf(0)), saved().done)
        useCases.setActionDone(saved(), day(3), position = 0, isDone = false)
        assertEquals(mapOf(day(2) to setOf(0)), saved().done)
    }

    @Test
    fun setDone_leavesOlderAndComingDaysAndUnknownActionsAlone() = runTest {
        createKeptOn(IntRange.EMPTY)
        today = day(3)
        listOf(day(1) to 0, day(4) to 0, day(3) to 1, day(3) to -1).forEach { (day, position) ->
            assertEquals(Outcome.Success(Unit), useCases.setActionDone(saved(), day, position, isDone = true))
        }
        assertEquals(emptyMap(), saved().done)
    }

    @Test
    fun end_leavesAVowThatHasNotStartedAlone() = runTest {
        vows.create(vow)
        today = day(0)
        assertEquals(Outcome.Success(Unit), useCases.end(saved()))
        assertEquals(listOf(VowStatus.ACTIVE, null), listOf(saved().status, saved().closedDay))
    }

    private val monthly = vow.copy(rhythm = VowRhythm.Monthly(day = null), length = 2)
    private val reading = vow.copy(actions = emptyList(), rhythm = VowRhythm.Once(VowTarget(100, "verses")))

    @Test
    fun setDone_unticksAnyDayOfTheMonth() = runTest {
        vows.create(monthly)
        today = day(3)
        useCases.setActionDone(saved(), day(3), position = 0, isDone = true)
        assertEquals(setOf(day(3)), saved().done.keys)
        today = day(20)
        useCases.setActionDone(saved(), day(20), position = 0, isDone = false)
        assertEquals(emptyMap(), saved().done)
        // Not ahead of time.
        useCases.setActionDone(saved(), day(25), position = 0, isDone = true)
        assertEquals(emptyMap(), saved().done)
    }

    @Test
    fun setAmount_changesOnlyOpenDaysOfANumberTheUserCounts() = runTest {
        vows.create(reading)
        useCases.setAmount(saved(), day(1), 40)
        useCases.setAmount(saved(), day(2), 40)
        assertEquals(mapOf(day(1) to 40), saved().amounts)
        useCases.setAmount(saved(), day(1), -5)
        assertEquals(emptyMap(), saved().amounts)

        // It has no actions to tick.
        useCases.setActionDone(saved(), day(1), position = 0, isDone = true)
        assertEquals(emptyMap(), saved().done)

        today = day(23)
        useCases.setAmount(saved(), day(21), 40)
        assertEquals(emptyMap(), saved().amounts)
        vows.vows.value = listOf(reading.copy(id = 1, rhythm = VowRhythm.Once(VowTarget(100, unit = null))))
        today = day(1)
        useCases.setAmount(saved(), day(1), 40)
        assertEquals(emptyMap(), saved().amounts)
    }

    @Test
    fun settle_closesANumberOnTheDayItWasReached_withItsJapa() = runTest {
        vows.create(
            reading.copy(
                rhythm = VowRhythm.Once(VowTarget(100, unit = null)),
                amounts = mapOf(day(1) to 10),
                japa = mapOf(day(1) to 50L, day(3) to 45L, day(4) to 9L),
            ),
        )
        today = day(5)
        useCases.settle()
        assertEquals(listOf(VowStatus.COMPLETED, day(3)), listOf(saved().status, saved().closedDay))
        assertEquals(mapOf(day(1) to 60, day(3) to 45, day(4) to 9), saved().amounts)
        assertEquals(emptyMap(), saved().japa)
    }

    @Test
    fun settle_endsWhatWasNotDoneByItsDate_oneDayLater() = runTest {
        vows.create(vow.copy(rhythm = VowRhythm.Once()))
        today = day(22)
        useCases.settle()
        assertEquals(VowStatus.ACTIVE, saved().status)
        today = day(23)
        useCases.settle()
        assertEquals(listOf(VowStatus.ENDED, day(21)), listOf(saved().status, saved().closedDay))
    }

    @Test
    fun settle_leavesUnfinishedVowsOpen() = runTest {
        createKeptOn(1..20)
        today = day(21)
        useCases.settle()
        assertEquals(VowStatus.ACTIVE, saved().status)
    }

    @Test
    fun settle_completesAFinishedVowAndItNeverChangesAgain() = runTest {
        createKeptOn(2..21)
        today = day(21)
        useCases.settle()
        val done = saved()
        assertEquals(VowStatus.COMPLETED, done.status)
        assertEquals(listOf(20, 1), listOf(done.keptTurns, done.missedTurns))
        assertEquals(day(21), done.closedDay)

        useCases.setActionDone(done, day(21), position = 0, isDone = false)
        useCases.settle()
        assertEquals(done, saved())
    }

    @Test
    fun settle_waitsADayForAMissedLastDay() = runTest {
        createKeptOn(1..20)
        today = day(22)
        useCases.settle()
        assertEquals(VowStatus.ACTIVE, saved().status)
        today = day(23)
        useCases.settle()
        assertEquals(VowStatus.COMPLETED, saved().status)
        assertEquals(day(21), saved().closedDay)
    }

    @Test
    fun settle_longAfterTheEndUsesTheLastDay() = runTest {
        createKeptOn(1..21)
        today = day(100)
        useCases.settle()
        assertEquals(day(21), saved().closedDay)
    }

    @Test
    fun settle_aVowNeverKeptIsNotCompleted() = runTest {
        createKeptOn(IntRange.EMPTY)
        today = day(23)
        useCases.settle()
        assertEquals(VowStatus.ENDED, saved().status)
        assertEquals(21, saved().missedTurns)
    }

    @Test
    fun settle_thatCannotBeSavedTriesAgain() = runTest {
        createKeptOn(1..21)
        today = day(21)
        vows.failWrites = true
        useCases.settle()
        assertEquals(VowStatus.ACTIVE, saved().status)
        vows.failWrites = false
        useCases.settle()
        assertEquals(VowStatus.COMPLETED, saved().status)
    }

    @Test
    fun end_storesTheResultSoFar() = runTest {
        createKeptOn(1..3)
        today = day(5)
        useCases.end(saved())
        assertEquals(VowStatus.ENDED, saved().status)
        assertEquals(day(5), saved().closedDay)
        assertEquals(listOf(3, 1), listOf(saved().keptTurns, saved().missedTurns))
    }

    @Test
    fun restore_makesAnEndedVowActiveAgain() = runTest {
        createKeptOn(1..3)
        today = day(5)
        val before = saved()
        useCases.end(before)
        assertEquals(Outcome.Success(Unit), useCases.restore(before))
        assertEquals(before, saved())
    }

    @Test
    fun failures_areReported() = runTest {
        createKeptOn(IntRange.EMPTY)
        vows.failWrites = true
        assertIs<Outcome.Failure>(useCases.create(vow))
        assertIs<Outcome.Failure>(useCases.setActionDone(saved(), start, position = 0, isDone = true))
        assertIs<Outcome.Failure>(useCases.delete(1))
        assertIs<Outcome.Failure>(useCases.restore(saved()))
    }
}
