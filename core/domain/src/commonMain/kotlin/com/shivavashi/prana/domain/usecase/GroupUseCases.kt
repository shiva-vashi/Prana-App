package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.CountsRepository
import com.shivavashi.prana.domain.repository.GroupsRepository
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.DayTotal
import com.shivavashi.prana.model.GroupInput
import com.shivavashi.prana.model.GroupProgress
import com.shivavashi.prana.model.GroupShare
import com.shivavashi.prana.model.SharedGroup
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

/** The phone's time zone. Ask each time: it can change while the app runs. */
fun interface TimeZoneProvider {
    fun current(): TimeZone

    companion object {
        val System = TimeZoneProvider { TimeZone.currentSystemDefault() }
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

class SaveGroupUseCase(private val repository: GroupsRepository) {
    /** Creates when [id] is null, otherwise updates. Returns the group id. */
    suspend operator fun invoke(id: Long?, input: GroupInput): Outcome<Long> {
        val cleaned = input.copy(
            name = input.name.trim(),
            description = input.description?.trim()?.takeIf { it.isNotEmpty() },
            target = input.target.coerceAtLeast(1),
        )
        return if (id == null) {
            repository.create(cleaned)
        } else {
            when (val outcome = repository.update(id, cleaned)) {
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

class DeleteGroupUseCase(private val repository: GroupsRepository) {
    suspend operator fun invoke(id: Long, deleteCounts: Boolean): Outcome<Unit> = repository.delete(id, deleteCounts)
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

/** What a share link holds. */
sealed interface GroupLinkResult {
    /** A group the user can add. */
    data class New(val group: SharedGroup) : GroupLinkResult
    data class AlreadyExists(val name: String) : GroupLinkResult
    data object NotALink : GroupLinkResult
}

/**
 * Reads the group in a share link, and whether one with the same name (any case) already exists. Adds nothing:
 * any web page can open such a link, so the user is asked first.
 */
class ReadGroupLinkUseCase(private val repository: GroupsRepository) {
    suspend operator fun invoke(text: String): GroupLinkResult {
        val shared = GroupShare.parse(text) ?: return GroupLinkResult.NotALink
        val exists = repository.observeGroups().first().any { it.name.equals(shared.name, ignoreCase = true) }
        return if (exists) GroupLinkResult.AlreadyExists(shared.name) else GroupLinkResult.New(shared)
    }
}
