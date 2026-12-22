package com.shivavashi.prana.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.JapaGroupEntity
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.domain.repository.GroupsRepository
import com.shivavashi.prana.model.CountGroup
import com.shivavashi.prana.model.DayTotal
import com.shivavashi.prana.model.GroupMember
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlin.time.Clock
import kotlin.time.Instant

/** SQLDelight-backed [GroupsRepository]. */
@Suppress("TooManyFunctions") // one function per repository operation
class GroupsRepositoryImpl(
    database: PranaDatabase,
    private val dispatchers: DispatcherProvider,
    private val clock: Clock = Clock.System,
) : GroupsRepository {

    private val queries = database.japaGroupQueries
    private val countQueries = database.japaCountQueries

    override fun observeGroups(): Flow<List<CountGroup>> = queries.selectGroups()
        .asFlow()
        .mapToList(dispatchers.io)
        .map { rows -> rows.map { it.toDomain() } }

    override fun observeMembers(): Flow<List<GroupMember>> = queries.selectMembers(::toMember)
        .asFlow()
        .mapToList(dispatchers.io)

    override fun observeDailyTotals(groupId: Long): Flow<List<DayTotal>> = countQueries.dailyForGroup(groupId)
        .asFlow()
        .mapToList(dispatchers.io)
        .map { rows -> rows.map { DayTotal(LocalDate.parse(it.day), it.total.toInt()) } }

    override fun observeDailyTotalsWithDeleted(groupId: Long): Flow<List<DayTotal>> =
        countQueries.dailyForGroupWithDeleted(groupId)
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { DayTotal(LocalDate.parse(it.day), it.total.toInt()) } }

    override suspend fun create(
        name: String,
        description: String?,
        target: Int,
        targetDate: LocalDate?,
        countIds: Set<Long>,
    ): Outcome<Long> = storageCatching {
        queries.transactionWithResult {
            queries.insertGroup(
                name,
                description,
                target.toLong(),
                targetDate?.toString(),
                clock.now().toEpochMilliseconds(),
            )
            val id = queries.lastInsertId().executeAsOne()
            countIds.forEach { queries.enroll(id, it) }
            id
        }
    }

    override suspend fun update(
        id: Long,
        name: String,
        description: String?,
        target: Int,
        targetDate: LocalDate?,
        countIds: Set<Long>,
    ) = storageCatching {
        queries.transaction {
            queries.updateGroup(name, description, target.toLong(), targetDate?.toString(), id)
            val current = queries.selectMembers(::toMember).executeAsList()
                .filter { it.groupId == id }
                .map { it.countId }
                .toSet()
            (current - countIds).forEach { queries.unenroll(id, it) }
            (countIds - current).forEach { queries.enroll(id, it) }
        }
    }

    override suspend fun setCollapsed(id: Long, collapsed: Boolean): Outcome<Unit> =
        storageCatching { queries.setCollapsed(if (collapsed) 1L else 0L, id) }

    override suspend fun setGroupsForCount(countId: Long, groupIds: Set<Long>) = storageCatching {
        queries.transaction {
            val current = queries.selectMembers(::toMember).executeAsList()
                .filter { it.countId == countId }
                .map { it.groupId }
                .toSet()
            (current - groupIds).forEach { queries.unenroll(it, countId) }
            (groupIds - current).forEach { queries.enroll(it, countId) }
        }
    }

    override suspend fun reset(id: Long) = storageCatching {
        queries.transaction {
            queries.resetCountsOfGroup(id)
            queries.resetBaselinesOfGroup(id)
        }
    }

    override suspend fun delete(id: Long, deleteCounts: Boolean) = storageCatching {
        queries.transaction {
            if (deleteCounts) queries.deleteCountsOfGroup(id)
            queries.deleteMembersOfGroup(id)
            queries.deleteGroup(id)
        }
    }

    private suspend inline fun <T> storageCatching(crossinline block: () -> T): Outcome<T> =
        withContext(dispatchers.io) {
            @Suppress("TooGenericExceptionCaught")
            try {
                Outcome.Success(block())
            } catch (error: Exception) {
                Outcome.Failure(AppError.Storage(error))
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

internal fun toMember(groupId: Long, countId: Long, baseline: Long) = GroupMember(groupId, countId, baseline.toInt())
