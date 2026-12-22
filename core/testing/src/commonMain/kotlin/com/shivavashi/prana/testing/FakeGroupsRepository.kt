package com.shivavashi.prana.testing

import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.GroupsRepository
import com.shivavashi.prana.model.CountGroup
import com.shivavashi.prana.model.DayTotal
import com.shivavashi.prana.model.GroupMember
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/** In-memory [GroupsRepository]; groups count each member's full total, like the real one. */
@Suppress("TooManyFunctions") // one function per repository operation
class FakeGroupsRepository(
    private val counts: FakeCountsRepository,
    private val now: Instant = Instant.fromEpochMilliseconds(1_764_201_600_000),
) : GroupsRepository {

    var failWrites: Boolean = false

    private val groupsState = MutableStateFlow(emptyList<CountGroup>())
    private val membersState = MutableStateFlow(emptyList<GroupMember>())
    private var nextId = 1L

    val groups: List<CountGroup> get() = groupsState.value
    val members: List<GroupMember> get() = membersState.value

    override fun observeGroups(): Flow<List<CountGroup>> = groupsState

    override fun observeMembers(): Flow<List<GroupMember>> =
        combine(membersState, counts.observeCounts()) { members, all ->
            val ids = all.map { it.id }.toSet()
            members.filter { it.countId in ids }
        }

    /** Daily totals per group, set directly by tests. */
    val dailyTotals = MutableStateFlow(emptyMap<Long, List<DayTotal>>())

    override fun observeDailyTotals(groupId: Long): Flow<List<DayTotal>> = dailyTotals.map { it[groupId].orEmpty() }

    override fun observeDailyTotalsWithDeleted(groupId: Long) = observeDailyTotals(groupId)

    override suspend fun create(
        name: String,
        description: String?,
        target: Int,
        targetDate: LocalDate?,
        countIds: Set<Long>,
    ): Outcome<Long> {
        if (failWrites) return Outcome.Failure(AppError.Storage())
        val id = nextId++
        groupsState.value += CountGroup(id, name, description, target, targetDate, now)
        countIds.forEach { enroll(id, it) }
        return Outcome.Success(id)
    }

    override suspend fun update(
        id: Long,
        name: String,
        description: String?,
        target: Int,
        targetDate: LocalDate?,
        countIds: Set<Long>,
    ) = write {
        groupsState.value = groupsState.value.map {
            if (it.id == id) {
                it.copy(
                    name = name,
                    description = description,
                    target = target,
                    targetDate = targetDate,
                )
            } else {
                it
            }
        }
        val current = membersState.value.filter { it.groupId == id }.map { it.countId }.toSet()
        (current - countIds).forEach { unenroll(id, it) }
        (countIds - current).forEach { enroll(id, it) }
    }

    override suspend fun setCollapsed(id: Long, collapsed: Boolean) = write {
        groupsState.value = groupsState.value.map { if (it.id == id) it.copy(collapsed = collapsed) else it }
    }

    override suspend fun setGroupsForCount(countId: Long, groupIds: Set<Long>) = write {
        val current = membersState.value.filter { it.countId == countId }.map { it.groupId }.toSet()
        (current - groupIds).forEach { unenroll(it, countId) }
        (groupIds - current).forEach { enroll(it, countId) }
    }

    override suspend fun reset(id: Long): Outcome<Unit> {
        if (failWrites) return Outcome.Failure(AppError.Storage())
        membersState.value.filter { it.groupId == id }.forEach { counts.reset(it.countId) }
        membersState.value = membersState.value.map { if (it.groupId == id) it.copy(baseline = 0) else it }
        return Outcome.Success(Unit)
    }

    override suspend fun delete(id: Long, deleteCounts: Boolean): Outcome<Unit> {
        if (failWrites) return Outcome.Failure(AppError.Storage())
        if (deleteCounts) membersState.value.filter { it.groupId == id }.forEach { counts.delete(it.countId) }
        membersState.value = membersState.value.filterNot { it.groupId == id }
        groupsState.value = groupsState.value.filterNot { it.id == id }
        return Outcome.Success(Unit)
    }

    private fun enroll(groupId: Long, countId: Long) {
        if (membersState.value.any { it.groupId == groupId && it.countId == countId }) return
        if (counts.counts.none { it.id == countId }) return
        membersState.value += GroupMember(groupId, countId, baseline = 0)
    }

    private fun unenroll(groupId: Long, countId: Long) {
        membersState.value = membersState.value.filterNot { it.groupId == groupId && it.countId == countId }
    }

    private inline fun write(block: () -> Unit): Outcome<Unit> {
        if (failWrites) return Outcome.Failure(AppError.Storage())
        block()
        return Outcome.Success(Unit)
    }
}
