package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.model.DayTotal
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowStatus
import com.shivavashi.prana.testing.FakeClock
import com.shivavashi.prana.testing.FakeCountsRepository
import com.shivavashi.prana.testing.FakeVowsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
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
        lengthDays = length,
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
    fun actionsLeft_isZeroWhenAllIsTicked_andNullWithoutAVowForToday() = runTest {
        vows.vows.value = listOf(vow(1).copy(done = mapOf(day to setOf(0, 1))))
        assertEquals(0, observe().first().actionsLeft)
        vows.vows.value = listOf(vow(1, status = VowStatus.COMPLETED))
        assertNull(observe().first().actionsLeft)
    }

    @Test
    fun lastCount_isTheOneCountedOn() = runTest {
        counts.create("Gayatri", null, null)
        counts.create("Shiva", null, null)
        counts.adjust(1, 1)
        assertEquals("Gayatri", observe().first().lastCount?.title)
    }
}
