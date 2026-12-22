package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.CountsRepository
import com.shivavashi.prana.domain.repository.GroupsRepository
import com.shivavashi.prana.domain.repository.VowsRepository
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.CountGroup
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

/**
 * A vow with what it follows, and the japa of each day (active vows only). [count] is null once deleted, and
 * for a group's vow, which has [group] and its [members] instead.
 */
data class VowDays(
    val vow: Vow,
    val count: Count?,
    val amounts: Map<LocalDate, Int>,
    val group: CountGroup? = null,
    val members: List<Count> = emptyList(),
) {
    val title: String get() = group?.name ?: count?.title ?: vow.countTitle

    /** The counts whose japa is added to it. */
    val counts: List<Count> get() = if (vow.groupId == null) listOfNotNull(count) else members

    /** One of its counts isn't locked. */
    val canBeCounted: Boolean get() = counts.any { !it.isCompleted }

    fun progress(today: LocalDate): VowProgress = vowProgress(vow, amounts, today)
}

class ObserveVowsUseCase(
    private val vows: VowsRepository,
    private val counts: CountsRepository,
    private val groups: GroupsRepository,
) {
    /** Newest first. */
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<List<VowDays>> = vows.observeVows().flatMapLatest { list ->
        combine(
            counts.observeCounts(),
            groups.observeGroups(),
            groups.observeMembers(),
            amountsOf(list.filter { it.status == VowStatus.ACTIVE }),
        ) { allCounts, allGroups, members, amounts ->
            list.map { vow ->
                val memberIds = members.filter { it.groupId == vow.groupId }.map { it.countId }.toSet()
                VowDays(
                    vow = vow,
                    count = allCounts.find { it.id == vow.countId },
                    amounts = amounts[vow.id].orEmpty(),
                    group = allGroups.find { it.id == vow.groupId },
                    members = allCounts.filter { it.id in memberIds },
                )
            }
        }
    }

    /** The days of each vow, by its id. */
    private fun amountsOf(active: List<Vow>): Flow<Map<Long, Map<LocalDate, Int>>> {
        if (active.isEmpty()) return flowOf(emptyMap())
        val each = active.map { vow ->
            val days = vow.groupId?.let(groups::observeDailyTotalsWithDeleted) ?: counts.observeDailyTotals(vow.countId)
            days.map { list -> vow.id to list.associate { it.day to it.amount } }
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
            // If this can't be saved, the next opening tries again.
            if (item.progress(today.today()).isFinished) vows.close(item.closedOn(today.today()))
        }
    }
}

/** Ends a vow before its last day. */
class EndVowUseCase(private val vows: VowsRepository, private val today: TodayProvider) {
    suspend operator fun invoke(item: VowDays): Outcome<Unit> = vows.close(item.closedOn(today.today()))
}

class DeleteVowUseCase(private val vows: VowsRepository) {
    suspend operator fun invoke(id: Long): Outcome<Unit> = vows.delete(id)
}

/** The vow with its result: complete if its last day is settled and it was ever kept, otherwise ended [today]. */
internal fun VowDays.closedOn(today: LocalDate): Vow {
    val progress = progress(today)
    return vow.copy(
        status = if (progress.isFinished && progress.keptDays > 0) VowStatus.COMPLETED else VowStatus.ENDED,
        closedDay = if (progress.isFinished) progress.lastDay else today,
        keptDays = progress.keptDays,
        missedDays = progress.missedDays,
    )
}
