package com.shivavashi.prana.data.repository

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.JapaGroupEntity
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.domain.repository.GroupsRepository
import com.shivavashi.prana.model.CountGroup
import com.shivavashi.prana.model.DayTotal
import com.shivavashi.prana.model.GroupInput
import com.shivavashi.prana.model.GroupMember
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlin.time.Clock
import kotlin.time.Instant

/** SQLDelight-backed [GroupsRepository]. */
class GroupsRepositoryImpl(database: PranaDatabase, private val storage: StorageAccess, private val clock: Clock) :
    GroupsRepository {

    private val queries = database.japaGroupQueries
    private val countQueries = database.japaCountQueries

    override fun observeGroups(): Flow<List<CountGroup>> = storage.observeList(queries.selectGroups()) { it.toDomain() }

    override fun observeMembers(): Flow<List<GroupMember>> =
        storage.observeList(queries.selectMembers(::toMember)) { it }

    override fun observeDailyTotals(groupId: Long): Flow<List<DayTotal>> =
        storage.observeList(countQueries.dailyForGroup(groupId)) { DayTotal(LocalDate.parse(it.day), it.total.toInt()) }

    override suspend fun create(input: GroupInput): Outcome<Long> = storage.catching {
        queries.transactionWithResult {
            queries.insertGroup(
                input.name,
                input.description,
                input.target.toLong(),
                input.targetDate?.toString(),
                clock.now().toEpochMilliseconds(),
            )
            val id = queries.lastInsertId().executeAsOne()
            input.countIds.forEach { queries.enroll(id, it) }
            id
        }
    }

    override suspend fun update(id: Long, input: GroupInput) = storage.catching {
        queries.transaction {
            queries.updateGroup(
                input.name,
                input.description,
                input.target.toLong(),
                input.targetDate?.toString(),
                id,
            )
            val current = queries.selectMembers(::toMember).executeAsList()
                .filter { it.groupId == id }
                .map { it.countId }
                .toSet()
            (current - input.countIds).forEach { queries.unenroll(id, it) }
            (input.countIds - current).forEach { queries.enroll(id, it) }
        }
    }

    override suspend fun setGroupsForCount(countId: Long, groupIds: Set<Long>) = storage.catching {
        queries.transaction {
            val current = queries.selectMembers(::toMember).executeAsList()
                .filter { it.countId == countId }
                .map { it.groupId }
                .toSet()
            (current - groupIds).forEach { queries.unenroll(it, countId) }
            (groupIds - current).forEach { queries.enroll(it, countId) }
        }
    }

    override suspend fun reset(id: Long) = storage.catching {
        queries.transaction {
            queries.resetCountsOfGroup(id)
            queries.resetBaselinesOfGroup(id)
        }
    }

    override suspend fun delete(id: Long, deleteCounts: Boolean) = storage.catching {
        queries.transaction {
            if (deleteCounts) queries.deleteCountsOfGroup(id)
            queries.deleteMembersOfGroup(id)
            queries.deleteGroup(id)
        }
    }
}

internal fun JapaGroupEntity.toDomain() = CountGroup(
    id = id,
    name = name,
    description = description,
    target = target.toInt(),
    targetDate = targetDate?.let(LocalDate::parse),
    createdAt = Instant.fromEpochMilliseconds(createdAt),
    collapsed = collapsed != 0L,
)

internal fun CountGroup.toEntity() = JapaGroupEntity(
    id = id,
    name = name,
    description = description,
    target = target.toLong(),
    targetDate = targetDate?.toString(),
    createdAt = createdAt.toEpochMilliseconds(),
    collapsed = collapsed.toLong(),
)

internal fun toMember(groupId: Long, countId: Long, baseline: Long) = GroupMember(groupId, countId, baseline.toInt())
