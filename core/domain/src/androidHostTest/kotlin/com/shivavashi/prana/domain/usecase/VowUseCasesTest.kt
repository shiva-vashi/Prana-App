package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowStatus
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
    private val observe = ObserveVowsUseCase(vows)
    private val settle = SettleVowsUseCase(observe, vows) { today }
    private val setDone = SetVowActionDoneUseCase(vows) { today }
    private val vow = Vow(0, "Morning", "", listOf("Lamp"), lengthDays = 21, startDay = start, false)

    private fun day(number: Int) = start.plus(number - 1, DateTimeUnit.DAY)

    private suspend fun createKeptOn(days: IntRange) = vows.create(
        vow.copy(
            done = days.associate {
                day(it) to setOf(0)
            },
        ),
    )

    private suspend fun saved() = observe().first().single()

    @Test
    fun create_trimsTheTextsAndLeavesOutEmptyActions() = runTest {
        CreateVowUseCase(vows)(
            vow.copy(name = " Morning ", intention = "  For peace \n", actions = listOf(" Lamp ", "", "  ", "Shloka")),
        )
        assertEquals(listOf("Morning", "For peace"), listOf(saved().name, saved().intention))
        assertEquals(listOf("Lamp", "Shloka"), saved().actions)
    }

    @Test
    fun setDone_ticksAndUnticksTodayAndYesterday() = runTest {
        createKeptOn(IntRange.EMPTY)
        today = day(3)
        setDone(saved(), day(3), position = 0, isDone = true)
        setDone(saved(), day(2), position = 0, isDone = true)
        assertEquals(mapOf(day(3) to setOf(0), day(2) to setOf(0)), saved().done)
        setDone(saved(), day(3), position = 0, isDone = false)
        assertEquals(mapOf(day(2) to setOf(0)), saved().done)
    }

    @Test
    fun setDone_leavesOlderAndComingDaysAndUnknownActionsAlone() = runTest {
        createKeptOn(IntRange.EMPTY)
        today = day(3)
        listOf(day(1) to 0, day(4) to 0, day(3) to 1, day(3) to -1).forEach { (day, position) ->
            assertEquals(Outcome.Success(Unit), setDone(saved(), day, position, isDone = true))
        }
        assertEquals(emptyMap(), saved().done)
    }

    @Test
    fun settle_leavesUnfinishedVowsOpen() = runTest {
        createKeptOn(1..20)
        today = day(21)
        settle()
        assertEquals(VowStatus.ACTIVE, saved().status)
    }

    @Test
    fun settle_completesAFinishedVowAndItNeverChangesAgain() = runTest {
        createKeptOn(2..21)
        today = day(21)
        settle()
        val done = saved()
        assertEquals(VowStatus.COMPLETED, done.status)
        assertEquals(listOf(20, 1), listOf(done.keptDays, done.missedDays))
        assertEquals(day(21), done.closedDay)

        setDone(done, day(21), position = 0, isDone = false)
        settle()
        assertEquals(done, saved())
    }

    @Test
    fun settle_waitsADayForAMissedLastDay() = runTest {
        createKeptOn(1..20)
        today = day(22)
        settle()
        assertEquals(VowStatus.ACTIVE, saved().status)
        today = day(23)
        settle()
        assertEquals(VowStatus.COMPLETED, saved().status)
        assertEquals(day(21), saved().closedDay)
    }

    @Test
    fun settle_longAfterTheEndUsesTheLastDay() = runTest {
        createKeptOn(1..21)
        today = day(100)
        settle()
        assertEquals(day(21), saved().closedDay)
    }

    @Test
    fun settle_aVowNeverKeptIsNotCompleted() = runTest {
        createKeptOn(IntRange.EMPTY)
        today = day(23)
        settle()
        assertEquals(VowStatus.ENDED, saved().status)
        assertEquals(21, saved().missedDays)
    }

    @Test
    fun settle_thatCannotBeSavedTriesAgain() = runTest {
        createKeptOn(1..21)
        today = day(21)
        vows.failWrites = true
        settle()
        assertEquals(VowStatus.ACTIVE, saved().status)
        vows.failWrites = false
        settle()
        assertEquals(VowStatus.COMPLETED, saved().status)
    }

    @Test
    fun end_storesTheResultSoFar() = runTest {
        createKeptOn(1..3)
        today = day(5)
        EndVowUseCase(vows) { today }(saved())
        assertEquals(VowStatus.ENDED, saved().status)
        assertEquals(day(5), saved().closedDay)
        assertEquals(listOf(3, 1), listOf(saved().keptDays, saved().missedDays))
    }

    @Test
    fun restore_makesAnEndedVowActiveAgain() = runTest {
        createKeptOn(1..3)
        today = day(5)
        val before = saved()
        EndVowUseCase(vows) { today }(before)
        assertEquals(Outcome.Success(Unit), RestoreVowUseCase(vows)(before))
        assertEquals(before, saved())
    }

    @Test
    fun failures_areReported() = runTest {
        createKeptOn(IntRange.EMPTY)
        vows.failWrites = true
        assertIs<Outcome.Failure>(CreateVowUseCase(vows)(vow))
        assertIs<Outcome.Failure>(setDone(saved(), start, position = 0, isDone = true))
        assertIs<Outcome.Failure>(DeleteVowUseCase(vows)(1))
        assertIs<Outcome.Failure>(RestoreVowUseCase(vows)(saved()))
    }
}
