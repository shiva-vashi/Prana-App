package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.model.LotusGrowth
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowStatus
import com.shivavashi.prana.testing.FakeLotusRepository
import com.shivavashi.prana.testing.FakeVowsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class ObserveLotusUseCaseTest {

    private fun LotusGrowth.parts() = listOf(flowers, openPetals.toLong(), beads.toLong())

    @Test
    fun growth_turnsMalasIntoPetalsAndFlowers() {
        assertEquals(listOf(0L, 0L, 0L), LotusGrowth(0, 0).parts())
        assertEquals(listOf(0L, 0L, 107L), LotusGrowth(107, 0).parts())
        assertEquals(listOf(0L, 1L, 0L), LotusGrowth(108, 0).parts())
        assertEquals(listOf(0L, 107L, 107L), LotusGrowth(108L * 108 - 1, 0).parts())
        assertEquals(listOf(1L, 0L, 0L), LotusGrowth(108L * 108, 0).parts())
    }

    @Test
    fun growth_isNeverNegativeAndHoldsHugeTotals() {
        assertEquals(listOf(0L, 0L, 0L), LotusGrowth(-50, 0).parts())
        assertEquals(1_000_000_000_000 / 11_664, LotusGrowth(1_000_000_000_000, 0).flowers)
    }

    @Test
    fun observe_countsOnlyCompletedVowsAsGolden() = runTest {
        val lotus = FakeLotusRepository().apply { totalJapa.value = 216 }
        val vows = FakeVowsRepository()
        val vow = Vow(1, 1, "A", "", 108, 21, LocalDate(2026, 12, 1), false)
        vows.vows.value = VowStatus.entries.mapIndexed { i, status -> vow.copy(id = i + 1L, status = status) }
        assertEquals(LotusGrowth(216, goldenFlowers = 1), ObserveLotusUseCase(lotus, vows)().first())
    }
}
