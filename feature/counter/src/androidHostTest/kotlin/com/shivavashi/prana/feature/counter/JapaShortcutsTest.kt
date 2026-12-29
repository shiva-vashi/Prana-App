package com.shivavashi.prana.feature.counter

import com.shivavashi.prana.designsystem.shortcut.ShortcutName
import com.shivavashi.prana.domain.usecase.CountsUseCases
import com.shivavashi.prana.domain.usecase.CurrentDay
import com.shivavashi.prana.domain.usecase.ObserveCountListUseCase
import com.shivavashi.prana.feature.counter.navigation.CountListRoute
import com.shivavashi.prana.feature.counter.navigation.CounterRoute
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
import kotlin.test.assertNotEquals

class JapaShortcutsTest {

    private val counts = FakeCountsRepository()
    private val groups = FakeGroupsRepository(counts)
    private val day = CurrentDay(FakeClock(LocalDate(2026, 12, 23))) { TimeZone.UTC }
    private val source = JapaShortcuts(
        ObserveCountListUseCase(counts, groups, FakeSettingsRepository(), day),
        CountsUseCases(counts),
    )

    /** Offered whatever counts and groups there are. */
    private val pages = listOf("japa.last", "japa", "japa.insights", "japa.deleted")

    private suspend fun offered() = source.observe().first()

    @Test
    fun lastCount_followsTheCount_andOpensTheListWithoutOne() = runTest {
        counts.create("Gayatri", 108, null)
        val before = offered().first()
        assertEquals(CountListRoute, before.route)
        assertEquals(before.name, before.homeName)
        counts.adjust(1, 1)
        val after = offered().first()
        assertEquals(before.id, after.id)
        assertEquals(CounterRoute(1), after.route)
        assertEquals(ShortcutName.Own("Gayatri"), after.homeName)
        assertNotEquals(after.homeName, after.name)
    }

    @Test
    fun countsAndGroups_areOfferedWithTheirInsights_untilACountIsLocked() = runTest {
        counts.create("Gayatri", 1, null)
        groups.create(GroupInput("Family", null, 108, null, emptySet()))
        assertEquals(
            pages + listOf("count:1", "group:1", "count-insights:1", "group-insights:1"),
            offered().map { it.id },
        )
        counts.adjust(1, 1)
        counts.completeReached()
        assertEquals(
            pages + listOf("group:1", "group-insights:1"),
            offered().map { it.id },
        )
    }
}
