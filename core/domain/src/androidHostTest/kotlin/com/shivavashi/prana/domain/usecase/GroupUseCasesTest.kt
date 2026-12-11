package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.model.DayTotal
import com.shivavashi.prana.testing.FakeCountsRepository
import com.shivavashi.prana.testing.FakeGroupsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GroupUseCasesTest {

    private val counts = FakeCountsRepository()
    private val groups = FakeGroupsRepository(counts)
    private val save = SaveGroupUseCase(groups)
    private val today = LocalDate(2026, 11, 27)
    private val progress = ObserveGroupProgressUseCase(counts, groups) { today }

    @Test
    fun save_updatesExistingGroupWithTrimmedFields() = runTest {
        val id = (save(null, GroupInput("Navaratri", null, 1000, null, emptySet())) as Outcome.Success).value
        val updated = save(id, GroupInput("  Navaratri Sadhana ", "  ", 0, today, emptySet()))
        assertEquals(Outcome.Success(id), updated)
        val group = groups.groups.single()
        assertEquals("Navaratri Sadhana", group.name)
        assertNull(group.description)
        assertEquals(1, group.target)
        assertEquals(today, group.targetDate)
    }

    @Test
    fun save_passesUpdateFailureThrough() = runTest {
        val id = (save(null, GroupInput("Navaratri", null, 1000, null, emptySet())) as Outcome.Success).value
        groups.failWrites = true
        assertIs<Outcome.Failure>(save(id, GroupInput("Navaratri", null, 500, null, emptySet())))
    }

    @Test
    fun setCollapsed_storesTheFlag() = runTest {
        val id = (save(null, GroupInput("Navaratri", null, 1000, null, emptySet())) as Outcome.Success).value
        SetGroupCollapsedUseCase(groups)(id, true)
        assertTrue(groups.groups.single().collapsed)
    }

    @Test
    fun insights_combineProgressAndDailyTotals() = runTest {
        val id = (save(null, GroupInput("Navaratri", null, 1000, null, emptySet())) as Outcome.Success).value
        val days = listOf(DayTotal(today, 108))
        groups.dailyTotals.value = mapOf(id to days)
        val insights = ObserveGroupInsightsUseCase(progress, groups)(id).first()
        assertEquals("Navaratri", insights.progress?.group?.name)
        assertEquals(days, insights.days)
        assertNull(ObserveGroupInsightsUseCase(progress, groups)(99).first().progress)
    }

    @Test
    fun import_passesCreateFailureThrough() = runTest {
        groups.failWrites = true
        val result = ImportGroupUseCase(groups)("prana://group?n=Ekadashi&t=1008")
        assertIs<AppError.Storage>((result as Outcome.Failure).error)
    }
}
