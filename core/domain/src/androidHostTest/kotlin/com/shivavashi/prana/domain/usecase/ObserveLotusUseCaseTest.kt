package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.domain.repository.PondJapa
import com.shivavashi.prana.model.LotusGrowth
import com.shivavashi.prana.model.MAX_POND_JAPA
import com.shivavashi.prana.model.PondSection
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowStatus
import com.shivavashi.prana.testing.FakeLotusRepository
import com.shivavashi.prana.testing.FakeVowsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ObserveLotusUseCaseTest {

    private fun flowers(japa: Long) = PondSection.entries.map { LotusGrowth(japa).flowers(it) }

    @Test
    fun aSection_clearsIntoOneFlowerOfTheNext() {
        assertEquals(listOf(0L, 0L, 0L, 0L), flowers(107))
        assertEquals(listOf(1L, 0L, 0L, 0L), flowers(108))
        assertEquals(listOf(99L, 0L, 0L, 0L), flowers(10_799))
        assertEquals(listOf(0L, 1L, 0L, 0L), flowers(10_800))
        assertEquals(listOf(0L, 0L, 1L, 0L), flowers(1_080_000))
        assertEquals(listOf(99L, 99L, 99L, 0L), flowers(107_999_999))
        assertEquals(listOf(0L, 0L, 0L, 1L), flowers(108_000_000))
    }

    @Test
    fun violet_neverClears() {
        assertEquals(listOf(0L, 0L, 0L, 250L), flowers(27_000_000_000))
        assertEquals(listOf(0L, 0L, 0L, 0L), flowers(-50))
    }

    @Test
    fun everyFlowerGrowsAtOnceButIsNeverFinishedEarly() {
        val growth = LotusGrowth(5_400)
        assertEquals(0.5f, growth.progress(PondSection.YELLOW))
        assertEquals(0.005f, growth.progress(PondSection.BLUE))
        assertEquals(0f, growth.progress(PondSection.RED))
        assertTrue(PondSection.entries.all { LotusGrowth(107_999_999).progress(it) < 1f })
    }

    @Test
    fun flowersAndTheGrowingRedOne_addUpToTheTotal() {
        listOf(0L, 107, 10_800, 1_234_567, 107_999_999, 27_000_000_123).forEach { japa ->
            val growth = LotusGrowth(japa)
            val sum = PondSection.entries.sumOf(growth::japaInFlowers) + growth.japaTowardsNext(PondSection.RED)
            assertEquals(japa, sum)
        }
    }

    private val lotus = FakeLotusRepository(recorded = 540)
    private val vows = FakeVowsRepository()
    private val observe = ObserveLotusUseCase(lotus, vows)
    private val edit = EditLotusTotalUseCase(lotus)

    @Test
    fun observe_lightsADiyaOnlyForCompletedVows() = runTest {
        val vow = Vow(1, "A", "", listOf("Lamp"), 21, LocalDate(2026, 12, 1), false)
        vows.vows.value = VowStatus.entries.mapIndexed { i, status -> vow.copy(id = i + 1L, status = status) }
        assertEquals(Lotus(LotusGrowth(540, diyas = 1)), observe().first())
    }

    @Test
    fun edit_isAddedToWhatIsRecordedAndCanBeTakenBack() = runTest {
        edit(10_800)
        MarkLotusSeenUseCase(lotus)(10_800)
        assertEquals(Lotus(LotusGrowth(10_800), added = 10_260, seen = 10_800), observe().first())
        edit(null)
        assertEquals(LotusGrowth(540), observe().first().growth)
    }

    @Test
    fun edit_staysWithinItsLimits() = runTest {
        edit(-5)
        assertEquals(0, observe().first().growth.japa)
        edit(Long.MAX_VALUE)
        assertEquals(PondJapa(540, MAX_POND_JAPA - 540), lotus.japa.value)
    }
}
