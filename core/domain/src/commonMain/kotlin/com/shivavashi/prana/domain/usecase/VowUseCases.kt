package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.CountsRepository
import com.shivavashi.prana.domain.repository.VowsRepository
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowProgress
import com.shivavashi.prana.model.VowStatus
import com.shivavashi.prana.model.vowProgress
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

/** A vow with its count, which is null once deleted, and the japa of each day (active vows only). */
data class VowDays(val vow: Vow, val count: Count?, val amounts: Map<LocalDate, Int>) {
    val title: String get() = count?.title ?: vow.countTitle

    fun progress(today: LocalDate): VowProgress = vowProgress(vow, amounts, today)
}

class ObserveVowsUseCase(private val vows: VowsRepository, private val counts: CountsRepository) {
    /** Newest first. */
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<List<VowDays>> = vows.observeVows().flatMapLatest { list ->
        val active = list.filter { it.status == VowStatus.ACTIVE }.map { it.countId }.distinct()
        combine(counts.observeCounts(), amountsOf(active)) { all, amounts ->
            list.map { vow ->
                VowDays(vow, all.find { it.id == vow.countId }, amounts[vow.countId].orEmpty())
            }
        }
    }

    private fun amountsOf(countIds: List<Long>): Flow<Map<Long, Map<LocalDate, Int>>> {
        if (countIds.isEmpty()) return flowOf(emptyMap())
        val each = countIds.map { id ->
            counts.observeDailyTotals(id).map { days -> id to days.associate { it.day to it.amount } }
        }
        return combine(each) { it.toMap() }
    }
}

class CreateVowUseCase(private val vows: VowsRepository) {
    /** Starts today, so japa already done today counts. */
    suspend operator fun invoke(vow: Vow): Outcome<Long> = vows.create(vow.copy(intention = vow.intention.trim()))
}

/**
 * Closes vows whose last day has been kept or has passed. Run when a page that shows vows opens, so that
 * later changes to the count can't undo a finished vow.
 */
class SettleVowsUseCase(
    private val observe: ObserveVowsUseCase,
    private val vows: VowsRepository,
    private val today: TodayProvider,
) {
    suspend operator fun invoke() {
        observe().first().filter { it.vow.status == VowStatus.ACTIVE }.forEach { item ->
            val progress = item.progress(today.today())
            if (progress.isFinished) {
                val status = if (progress.keptDays > 0) VowStatus.COMPLETED else VowStatus.ENDED
                // If this can't be saved, the next opening tries again.
                vows.close(item.closed(status, progress, progress.lastDay))
            }
        }
    }
}

/** Ends a vow before its last day. */
class EndVowUseCase(private val vows: VowsRepository, private val today: TodayProvider) {
    suspend operator fun invoke(item: VowDays): Outcome<Unit> =
        vows.close(item.closed(VowStatus.ENDED, item.progress(today.today()), today.today()))
}

class DeleteVowUseCase(private val vows: VowsRepository) {
    suspend operator fun invoke(id: Long): Outcome<Unit> = vows.delete(id)
}

private fun VowDays.closed(status: VowStatus, progress: VowProgress, day: LocalDate) =
    vow.copy(status = status, closedDay = day, keptDays = progress.keptDays, missedDays = progress.missedDays)
