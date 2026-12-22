package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.CountsRepository
import com.shivavashi.prana.domain.repository.GroupsRepository
import com.shivavashi.prana.domain.repository.VowsRepository
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.DayTotal
import com.shivavashi.prana.model.GroupProgress
import com.shivavashi.prana.model.GroupShare
import com.shivavashi.prana.model.VowStatus
import com.shivavashi.prana.model.sortedBy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

/** Today's date; injectable so tests control "days left". */
fun interface TodayProvider {
    fun today(): LocalDate

    companion object {
        val System = TodayProvider { Clock.System.todayIn(TimeZone.currentSystemDefault()) }
    }
}

/** Everything the count list shows, already split into sections. */
data class CountListOverview(
    /** Active groups (not completed, not ended), by name. */
    val groups: List<GroupProgress>,
    /** Counts in no group, in the chosen sort order. */
    val ungrouped: List<Count>,
    /** Completed or ended groups, by name. */
    val completed: List<GroupProgress>,
    /** Every count, sorted. */
    val all: List<Count>,
)

/** Combines counts, groups, memberships and settings into the list's sections. */
class ObserveCountListUseCase(
    private val counts: CountsRepository,
    private val groups: GroupsRepository,
    private val today: TodayProvider,
) {
    operator fun invoke(): Flow<CountListOverview> = combine(
        counts.observeCounts(),
        counts.observeSettings(),
        groups.observeGroups(),
        groups.observeMembers(),
    ) { allCounts, settings, allGroups, members ->
        val sorted = allCounts.sortedBy(settings.sort)
        val order = sorted.withIndex().associate { (i, c) -> c.id to i }
        val byId = allCounts.associateBy { it.id }
        val date = today.today()
        val progress = allGroups
            .map { GroupProgress.of(it, members, byId, date) }
            .map { p -> p.copy(counts = p.counts.sortedBy { order[it.id] ?: Int.MAX_VALUE }) }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.group.name })
        val grouped = members.map { it.countId }.toSet()
        CountListOverview(
            groups = progress.filterNot { it.isFinished },
            ungrouped = sorted.filterNot { it.id in grouped },
            completed = progress.filter { it.isFinished },
            all = sorted,
        )
    }
}

/** Every group's progress (by name), for the counter screen and the enroll dialog. */
class ObserveGroupProgressUseCase(
    private val counts: CountsRepository,
    private val groups: GroupsRepository,
    private val today: TodayProvider,
) {
    operator fun invoke(): Flow<List<GroupProgress>> = combine(
        counts.observeCounts(),
        groups.observeGroups(),
        groups.observeMembers(),
    ) { allCounts, allGroups, members ->
        val byId = allCounts.associateBy { it.id }
        val date = today.today()
        allGroups.map { GroupProgress.of(it, members, byId, date) }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.group.name })
    }
}

/** Fields shared by create and edit. */
data class GroupInput(
    val name: String,
    val description: String?,
    val target: Int,
    val targetDate: LocalDate?,
    val countIds: Set<Long>,
)

class SaveGroupUseCase(private val repository: GroupsRepository) {
    /** Creates when [id] is null, otherwise updates. Returns the group id. */
    suspend operator fun invoke(id: Long?, input: GroupInput): Outcome<Long> {
        val name = input.name.trim()
        val description = input.description?.trim()?.takeIf { it.isNotEmpty() }
        val target = input.target.coerceAtLeast(1)
        return if (id == null) {
            repository.create(name, description, target, input.targetDate, input.countIds)
        } else {
            when (val outcome = repository.update(id, name, description, target, input.targetDate, input.countIds)) {
                is Outcome.Success -> Outcome.Success(id)
                is Outcome.Failure -> outcome
            }
        }
    }
}

class SetGroupCollapsedUseCase(private val repository: GroupsRepository) {
    suspend operator fun invoke(id: Long, collapsed: Boolean): Outcome<Unit> = repository.setCollapsed(id, collapsed)
}

class SetGroupsForCountUseCase(private val repository: GroupsRepository) {
    suspend operator fun invoke(countId: Long, groupIds: Set<Long>): Outcome<Unit> =
        repository.setGroupsForCount(countId, groupIds)
}

class ResetGroupUseCase(private val repository: GroupsRepository) {
    suspend operator fun invoke(id: Long): Outcome<Unit> = repository.reset(id)
}

class DeleteGroupUseCase(
    private val repository: GroupsRepository,
    private val observeVows: ObserveVowsUseCase,
    private val vows: VowsRepository,
    private val today: TodayProvider,
) {
    /** Also closes the group's vows, with the result so far: their days can't be worked out without the group. */
    suspend operator fun invoke(id: Long, deleteCounts: Boolean): Outcome<Unit> {
        val open = observeVows().first().filter { it.vow.groupId == id && it.vow.status == VowStatus.ACTIVE }
        val deleted = repository.delete(id, deleteCounts)
        if (deleted is Outcome.Success) open.forEach { vows.close(it.closedOn(today.today())) }
        return deleted
    }
}

/** One group's progress plus its japa per day; null progress once the group is gone. */
data class GroupInsights(val progress: GroupProgress?, val days: List<DayTotal>)

class ObserveGroupInsightsUseCase(
    private val progress: ObserveGroupProgressUseCase,
    private val groups: GroupsRepository,
) {
    operator fun invoke(groupId: Long): Flow<GroupInsights> =
        combine(progress(), groups.observeDailyTotals(groupId)) { all, days ->
            GroupInsights(all.firstOrNull { it.group.id == groupId }, days)
        }
}

/** Result of adding a group from a share link. */
sealed interface ImportResult {
    data class Imported(val name: String) : ImportResult
    data class AlreadyExists(val name: String) : ImportResult
    data object NotALink : ImportResult
}

/** Adds the group in a share link, unless one with the same name (any case) already exists. */
class ImportGroupUseCase(private val repository: GroupsRepository) {
    @Suppress("ReturnCount")
    suspend operator fun invoke(text: String): Outcome<ImportResult> {
        val shared = GroupShare.parse(text) ?: return Outcome.Success(ImportResult.NotALink)
        val existing = repository.observeGroups().first()
        if (existing.any { it.name.equals(shared.name, ignoreCase = true) }) {
            return Outcome.Success(ImportResult.AlreadyExists(shared.name))
        }
        val created = repository.create(shared.name, shared.description, shared.target, shared.targetDate, emptySet())
        return when (created) {
            is Outcome.Success -> Outcome.Success(ImportResult.Imported(shared.name))
            is Outcome.Failure -> created
        }
    }
}
