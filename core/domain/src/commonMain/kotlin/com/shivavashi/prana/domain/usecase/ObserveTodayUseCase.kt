package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.domain.repository.CountsRepository
import com.shivavashi.prana.domain.repository.VowsRepository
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
        combine(counts.observeTotalOf(day), vows.observeVows()) { japa, vows ->
            Today(japa.coerceAtLeast(0), actionsLeft(vows, day))
        }
    }
}

private fun actionsLeft(vows: List<Vow>, today: LocalDate): Int? = vows
    .filter { it.status == VowStatus.ACTIVE && it.target == null }
    .mapNotNull { vow ->
        // What can also be done on a later day isn't left for today.
        val turn = vowProgress(vow, today).todayTurn?.takeIf { it.last == today }
        turn?.let { vow.actions.size - vow.doneIn(it).size }
    }
    .takeIf { it.isNotEmpty() }
    ?.sum()
