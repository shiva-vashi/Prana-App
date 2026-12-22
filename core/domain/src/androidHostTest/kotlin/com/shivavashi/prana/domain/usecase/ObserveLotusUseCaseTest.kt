package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.model.JapaSource
import com.shivavashi.prana.model.LotusGrowth
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowStatus
import com.shivavashi.prana.testing.FakeCountsRepository
import com.shivavashi.prana.testing.FakeGroupsRepository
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

    private val counts = FakeCountsRepository()
    private val groups = FakeGroupsRepository(counts)
    private val vows = FakeVowsRepository()
    private val lotus = FakeLotusRepository(
        JapaSource.All to 540,
        JapaSource.OfCount(1) to 216,
        JapaSource.OfGroup(1) to 324,
    )
    private val observe = ObserveLotusUseCase(lotus, vows, counts, groups)
    private val vow = Vow(1, 1, "A", "", 108, 21, LocalDate(2026, 12, 1), false)

    @Test
    fun observe_countsOnlyCompletedVowsAsGolden() = runTest {
        vows.vows.value = VowStatus.entries.mapIndexed { i, status -> vow.copy(id = i + 1L, status = status) }
        assertEquals(LotusGrowth(540, goldenFlowers = 1), observe().first().growth)
    }

    @Test
    fun observe_followsTheChosenCountOrGroup() = runTest {
        counts.create("Shiva", null)
        counts.create("Gayatri", null)
        groups.create("Family", null, 1_000, null, setOf(1, 2))
        val done = vow.copy(status = VowStatus.COMPLETED)
        vows.vows.value = listOf(done, done.copy(id = 2), done.copy(id = 3, countId = 0, groupId = 1))

        assertEquals(LotusGrowth(540, goldenFlowers = 3), observe().first().growth)
        assertEquals(listOf("Gayatri", "Shiva"), observe().first().counts.map { it.title })
        ChooseLotusSourceUseCase(lotus)(JapaSource.OfCount(1))
        assertEquals(LotusGrowth(216, goldenFlowers = 2), observe().first().growth)
        ChooseLotusSourceUseCase(lotus)(JapaSource.OfGroup(1))
        assertEquals(LotusGrowth(324, goldenFlowers = 1), observe().first().growth)
    }

    @Test
    fun observe_aDeletedChoiceFallsBackToAllJapa() = runTest {
        listOf(JapaSource.OfCount(1), JapaSource.OfGroup(1)).forEach {
            lotus.source.value = it
            assertEquals(JapaSource.All, observe().first().source)
            assertEquals(540, observe().first().growth.japa)
        }
    }
}
