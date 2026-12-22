package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.model.DayTotal
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowStatus
import com.shivavashi.prana.testing.FakeCountsRepository
import com.shivavashi.prana.testing.FakeGroupsRepository
import com.shivavashi.prana.testing.FakeVowsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VowUseCasesTest {

    private val counts = FakeCountsRepository()
    private val groups = FakeGroupsRepository(counts)
    private val vows = FakeVowsRepository()
    private val start = LocalDate(2026, 12, 1)
    private var today = start
    private val observe = ObserveVowsUseCase(vows, counts, groups)
    private val settle = SettleVowsUseCase(observe, vows) { today }
    private val vow = Vow(0, 1, "Gayatri", "", dailyAmount = 10, lengthDays = 21, startDay = start, false)

    private fun day(number: Int) = start.plus(number - 1, DateTimeUnit.DAY)

    private fun japaOn(days: IntRange) {
        counts.dailyTotals.value = mapOf(1L to days.map { DayTotal(day(it), 10) })
    }

    @Test
    fun observe_joinsTheCountAndItsDays() = runTest {
        counts.create("Gayatri", null)
        vows.create(vow)
        japaOn(1..2)
        val item = observe().first().single()
        assertEquals(1L, item.count?.id)
        assertEquals(2, item.progress(day(3)).keptDays)
        counts.rename(1, "Gayatri 108")
        assertEquals("Gayatri 108", observe().first().single().title)
    }

    @Test
    fun observe_deletedCountKeepsItsTitleAndDays() = runTest {
        counts.create("Gayatri", null)
        vows.create(vow)
        japaOn(1..2)
        counts.delete(1)
        val item = observe().first().single()
        assertNull(item.count)
        assertEquals("Gayatri", item.title)
        assertEquals(2, item.progress(day(3)).keptDays)
    }

    @Test
    fun create_trimsTheIntention() = runTest {
        CreateVowUseCase(vows)(vow.copy(intention = "  For peace \n"))
        assertEquals("For peace", vows.vows.value.single().intention)
    }

    @Test
    fun settle_leavesUnfinishedVowsOpen() = runTest {
        vows.create(vow)
        japaOn(1..20)
        today = day(21)
        settle()
        assertEquals(VowStatus.ACTIVE, vows.vows.value.single().status)
    }

    @Test
    fun settle_completesAFinishedVowAndLaterUndoesDoNotReopenIt() = runTest {
        vows.create(vow)
        japaOn(2..21)
        today = day(21)
        settle()
        val done = vows.vows.value.single()
        assertEquals(VowStatus.COMPLETED, done.status)
        assertEquals(listOf(20, 1), listOf(done.keptDays, done.missedDays))
        assertEquals(day(21), done.closedDay)

        counts.dailyTotals.value = emptyMap()
        settle()
        assertEquals(done, vows.vows.value.single())
    }

    @Test
    fun settle_longAfterTheEndUsesTheLastDay() = runTest {
        vows.create(vow)
        japaOn(1..100)
        today = day(100)
        settle()
        assertEquals(day(21), vows.vows.value.single().closedDay)
    }

    @Test
    fun settle_aVowNeverKeptIsNotCompleted() = runTest {
        vows.create(vow)
        today = day(22)
        settle()
        assertEquals(VowStatus.ENDED, vows.vows.value.single().status)
        assertEquals(21, vows.vows.value.single().missedDays)
    }

    @Test
    fun settle_thatCannotBeSavedTriesAgain() = runTest {
        vows.create(vow)
        japaOn(1..21)
        today = day(21)
        vows.failWrites = true
        settle()
        assertEquals(VowStatus.ACTIVE, vows.vows.value.single().status)
        vows.failWrites = false
        settle()
        assertEquals(VowStatus.COMPLETED, vows.vows.value.single().status)
    }

    @Test
    fun end_storesTheResultSoFar() = runTest {
        vows.create(vow)
        japaOn(1..3)
        today = day(5)
        EndVowUseCase(vows) { today }(observe().first().single())
        val ended = vows.vows.value.single()
        assertEquals(VowStatus.ENDED, ended.status)
        assertEquals(day(5), ended.closedDay)
        assertEquals(listOf(3, 1), listOf(ended.keptDays, ended.missedDays))
    }

    @Test
    fun failures_areReported() = runTest {
        vows.failWrites = true
        assertIs<Outcome.Failure>(CreateVowUseCase(vows)(vow))
        assertIs<Outcome.Failure>(DeleteVowUseCase(vows)(1))
    }

    private val groupVow = vow.copy(countId = 0, countTitle = "Family", groupId = 1)

    private suspend fun makeGroup() {
        counts.create("Gayatri", 10)
        counts.create("Shiva", null)
        counts.create("Not in it", null)
        groups.create("Family", null, 1_000, null, setOf(1, 2))
        groups.dailyTotals.value = mapOf(1L to listOf(DayTotal(day(1), 10), DayTotal(day(2), 9)))
        vows.create(groupVow)
    }

    @Test
    fun observe_aGroupsVowUsesTheGroupsDaysAndCounts() = runTest {
        makeGroup()
        val item = observe().first().single()
        assertEquals("Family", item.title)
        assertNull(item.count)
        assertEquals(listOf("Gayatri", "Shiva"), item.counts.map { it.title })
        assertEquals(listOf(1, 1), item.progress(day(3)).let { listOf(it.keptDays, it.missedDays) })
    }

    @Test
    fun aGroupsVow_canBeCountedUntilEveryCountIsLocked() = runTest {
        makeGroup()
        counts.setDone(1, 10)
        counts.completeReached()
        assertTrue(observe().first().single().canBeCounted)
        counts.delete(2)
        assertFalse(observe().first().single().canBeCounted)
        counts.delete(1)
        assertTrue(observe().first().single().counts.isEmpty())
    }

    @Test
    fun deletingAGroup_endsItsVowWithTheResultSoFar() = runTest {
        makeGroup()
        vows.create(vow)
        today = day(3)
        val delete = DeleteGroupUseCase(groups, observe, vows) { today }
        groups.failWrites = true
        assertIs<Outcome.Failure>(delete(1, deleteCounts = false))
        assertTrue(vows.vows.value.all { it.status == VowStatus.ACTIVE })

        groups.failWrites = false
        delete(1, deleteCounts = false)
        val (other, ended) = vows.vows.value
        assertEquals(VowStatus.ACTIVE, other.status)
        assertEquals(VowStatus.ENDED, ended.status)
        assertEquals(listOf(1, 1), listOf(ended.keptDays, ended.missedDays))
        assertEquals("Family", observe().first().last().title)
    }
}
