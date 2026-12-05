package com.shivavashi.prana.feature.counter

import com.shivavashi.prana.domain.usecase.CountListOverview
import com.shivavashi.prana.feature.counter.list.CountListState
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.CountGroup
import com.shivavashi.prana.model.GroupProgress
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate

/** Shared, realistic test data for the counter feature's UI tests. */
internal object Fixtures {
    val started: Instant = Instant.parse("2026-11-03T06:00:00Z")
    val shiva = Count(1, "Om Namah Shivaya", done = 540, goal = 1080, startedAt = started)
    val gayatri = Count(2, "Gayatri", done = 324, goal = null, startedAt = started)
    val over = Count(3, "Hanuman Chalisa", done = 1085, goal = 1080, startedAt = started)
    val finished = Count(4, "Vishnu Sahasranama", done = 108, goal = 108, startedAt = started)

    val navaratriGroup =
        CountGroup(1, "Navaratri Sadhana", "For family well-being", 10_000, LocalDate(2026, 12, 20), started)
    val navaratri = GroupProgress(navaratriGroup, counts = listOf(shiva, over), done = 2_700, daysLeft = 23)
    val doneGroup = GroupProgress(
        group = CountGroup(5, "Kartik Deepam", null, 1_000, null, started),
        counts = listOf(over),
        done = 1_085,
        daysLeft = null,
    )

    val listState = CountListState(
        overview = CountListOverview(
            groups = listOf(navaratri),
            ungrouped = listOf(gayatri, finished),
            completed = listOf(doneGroup),
            all = listOf(shiva, gayatri, over, finished),
        ),
        isLoading = false,
    )
}
