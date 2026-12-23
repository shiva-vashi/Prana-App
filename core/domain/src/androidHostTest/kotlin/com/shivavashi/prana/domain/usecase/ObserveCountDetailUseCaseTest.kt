package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.GroupInput
import com.shivavashi.prana.testing.FakeClock
import com.shivavashi.prana.testing.FakeCountsRepository
import com.shivavashi.prana.testing.FakeGroupsRepository
import com.shivavashi.prana.testing.FakeSettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ObserveCountDetailUseCaseTest {

    private val counts = FakeCountsRepository()
    private val groups = FakeGroupsRepository(counts)
    private val settings = FakeSettingsRepository()
    private val observe = ObserveCountDetailUseCase(
        ObserveCountUseCase(counts),
        ObserveCounterSettingsUseCase(settings),
        ObserveGroupProgressUseCase(counts, groups, CurrentDay(FakeClock(LocalDate(2026, 12, 23))) { TimeZone.UTC }),
    )

    @Test
    fun aCount_comesWithTheSettingsAndEveryGroup_alsoThoseWithoutIt() = runTest {
        counts.create("Gayatri", 108)
        counts.create("Hanuman", null)
        counts.setDone(2, 40)
        groups.create(GroupInput("Yearly", null, 1000, null, setOf(2)))
        groups.create(GroupInput("Navaratri", null, 1000, null, setOf(1, 2)))
        settings.update { it.copy(sound = false) }

        val detail = observe(2).first()

        assertEquals(counts.counts.first { it.id == 2L }, detail.count)
        assertEquals(CounterSettings(sound = false), detail.settings)
        assertEquals(listOf("Navaratri" to 40, "Yearly" to 40), detail.groups.map { it.group.name to it.done })
    }

    @Test
    fun aDeletedCount_isNull_andTheRestStays() = runTest {
        counts.create("Gayatri", null)
        groups.create(GroupInput("Navaratri", null, 1000, null, setOf(1)))
        counts.delete(1)

        val detail = observe(1).first()

        assertNull(detail.count)
        assertEquals(listOf("Navaratri"), detail.groups.map { it.group.name })
    }
}
