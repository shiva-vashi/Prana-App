package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.model.CountSettings
import com.shivavashi.prana.model.CounterViewMode
import com.shivavashi.prana.model.SortField
import com.shivavashi.prana.model.SortOption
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

class CountsUseCasesTest {

    private val repository = FakeCountsRepository()
    private val groups = FakeGroupsRepository(repository)
    private val settings = FakeSettingsRepository()
    private val observe = ObserveCountListUseCase(
        repository,
        groups,
        settings,
        CurrentDay(FakeClock(LocalDate(2026, 12, 21))) { TimeZone.UTC },
    )

    private suspend fun seed() {
        val create = CreateCountUseCase(repository)
        create("gayatri", null) // id 1, done 5
        create("Om Namah Shivaya", 108) // id 2, done 50
        create("Hanuman", null) // id 3, done 1
        repository.setDone(1, 5)
        repository.setDone(2, 50)
        repository.setDone(3, 1)
    }

    private suspend fun titles(sort: SortOption): List<String> {
        settings.update { it.copy(sort = sort) }
        return observe().first().all.map { it.title }
    }

    @Test
    fun sortsByCountTitleAndStarted() = runTest {
        seed()
        assertEquals(
            listOf("Om Namah Shivaya", "gayatri", "Hanuman"),
            titles(SortOption(SortField.COUNT, descending = true)),
        )
        assertEquals(
            listOf("gayatri", "Hanuman", "Om Namah Shivaya"),
            titles(SortOption(SortField.TITLE, descending = false)),
        )
        // Same start time in the fake -> ties break newest id first.
        assertEquals(
            listOf("Hanuman", "Om Namah Shivaya", "gayatri"),
            titles(SortOption(SortField.STARTED, descending = true)),
        )
    }

    @Test
    fun createTrimsTitleAndDropsNonPositiveGoal() = runTest {
        CreateCountUseCase(repository).invoke("  Japa  ", 0)
        val count = repository.counts.single()
        assertEquals("Japa", count.title)
        assertEquals(null, count.goal)
    }

    @Test
    fun countSettingsDropANonPositiveGoalAndKeepTheRest() = runTest {
        CreateCountUseCase(repository).invoke("Japa", 108)
        UpdateCountSettingsUseCase(repository).invoke(1, CountSettings(0, CounterViewMode.CLASSIC, true, false))
        val count = repository.counts.single()
        assertEquals(
            CountSettings(null, CounterViewMode.CLASSIC, true, false),
            CountSettings(count.goal, count.view, count.sound, count.haptics),
        )
    }
}
