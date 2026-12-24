package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.model.DayTotal
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowRhythm
import com.shivavashi.prana.model.VowStatus
import com.shivavashi.prana.model.VowTarget
import com.shivavashi.prana.testing.FakeClock
import com.shivavashi.prana.testing.FakeCountsRepository
import com.shivavashi.prana.testing.FakeVowsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ObserveTodayUseCaseTest {

    private val day = LocalDate(2026, 12, 23)
    private val counts = FakeCountsRepository()
    private val vows = FakeVowsRepository()
    private val observe = ObserveTodayUseCase(counts, vows, CurrentDay(FakeClock(day)) { TimeZone.UTC })

    private fun vow(id: Long, start: LocalDate = day, length: Int = 21, status: VowStatus = VowStatus.ACTIVE) = Vow(
        id = id,
        name = "Vow $id",
        intention = "",
        actions = listOf("Lamp", "Prayer"),
        length = length,
        startDay = start,
        restartOnMiss = false,
        status = status,
    )

    @Test
    fun withoutAnyPractice_thereIsNothingToShow() = runTest {
        assertEquals(Today(), observe().first())
    }

    @Test
    fun japa_addsUpTodayOnly_andIsNeverBelowZero() = runTest {
        val yesterday = LocalDate(2026, 12, 22)
        counts.dailyTotals.value =
            mapOf(1L to listOf(DayTotal(yesterday, 500), DayTotal(day, 100)), 2L to listOf(DayTotal(day, 8)))
        assertEquals(108L, observe().first().japa)
        counts.dailyTotals.value = mapOf(1L to listOf(DayTotal(day, -3)))
        assertEquals(0L, observe().first().japa)
    }

    @Test
    fun actionsLeft_addsUpTheVowsThatAskForSomethingToday() = runTest {
        vows.vows.value = listOf(
            vow(1).copy(done = mapOf(day to setOf(0))),
            vow(2),
            vow(3, status = VowStatus.ENDED),
            // Its last day has passed, but it isn't closed yet.
            vow(4, start = LocalDate(2026, 12, 20), length = 2),
        )
        assertEquals(3, observe().first().actionsLeft)
    }

    @Test
    fun actionsLeft_leavesOutWhatCanWait_andNumbers() = runTest {
        // 23 December 2026 is a Wednesday.
        val waiting = listOf(
            vow(1).copy(rhythm = VowRhythm.Weekly(setOf(DayOfWeek.THURSDAY))),
            vow(2).copy(rhythm = VowRhythm.Monthly(day = null)),
            vow(3).copy(rhythm = VowRhythm.Once()),
            vow(4, length = 1).copy(rhythm = VowRhythm.Once(VowTarget(5, countsJapa = false))),
            vow(5, start = LocalDate(2026, 12, 24)),
        )
        vows.vows.value = waiting
        assertNull(observe().first().actionsLeft)
        vows.vows.value = waiting + listOf(
            vow(6).copy(rhythm = VowRhythm.Weekly(setOf(DayOfWeek.WEDNESDAY))),
            // Its last day.
            vow(7, length = 1).copy(rhythm = VowRhythm.Once()),
        )
        assertEquals(4, observe().first().actionsLeft)
    }

    @Test
    fun actionsLeft_isZeroWhenAllIsTicked_andNullWithoutAVowForToday() = runTest {
        vows.vows.value = listOf(vow(1).copy(done = mapOf(day to setOf(0, 1))))
        assertEquals(0, observe().first().actionsLeft)
        vows.vows.value = listOf(vow(1, status = VowStatus.COMPLETED))
        assertNull(observe().first().actionsLeft)
    }
}
