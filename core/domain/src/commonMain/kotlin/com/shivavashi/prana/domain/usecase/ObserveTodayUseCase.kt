package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.domain.repository.CountsRepository
import com.shivavashi.prana.domain.repository.VowsRepository
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowStatus
import com.shivavashi.prana.model.vowProgress
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.datetime.LocalDate

/** Where the user's practice stands today, for the Home page. */
data class Today(
    /** The count to go on with; see [CountsRepository.observeLastCounted]. */
    val lastCount: Count? = null,
    /** Net japa over all counts; never below 0. */
    val japa: Long = 0,
    /** Actions not ticked yet, over all sankalpas that ask for something today; null when none does. */
    val actionsLeft: Int? = null,
)

class ObserveTodayUseCase(
    private val counts: CountsRepository,
    private val vows: VowsRepository,
    private val currentDay: CurrentDay,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<Today> = currentDay.day.flatMapLatest { day ->
        combine(counts.observeLastCounted(), counts.observeTotalOf(day), vows.observeVows()) { count, japa, vows ->
            Today(count, japa.coerceAtLeast(0), actionsLeft(vows, day))
        }
    }
}

private fun actionsLeft(vows: List<Vow>, today: LocalDate): Int? = vows
    .filter { it.status == VowStatus.ACTIVE && today in vowProgress(it, today).openDays }
    .takeIf { it.isNotEmpty() }
    ?.sumOf { it.actions.size - it.done[today].orEmpty().size }
