package com.shivavashi.prana.domain.repository

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.model.CountGroup
import com.shivavashi.prana.model.DayTotal
import com.shivavashi.prana.model.GroupMember
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/** Groups and their many-to-many memberships with counts. */
@Suppress("TooManyFunctions") // one function per repository operation
interface GroupsRepository {
    fun observeGroups(): Flow<List<CountGroup>>

    /** Memberships of counts that still exist. */
    fun observeMembers(): Flow<List<GroupMember>>

    /** Net japa per day across the group's counts, oldest first. */
    fun observeDailyTotals(groupId: Long): Flow<List<DayTotal>>

    /** Like [observeDailyTotals], with the days of members that were deleted since. */
    fun observeDailyTotalsWithDeleted(groupId: Long): Flow<List<DayTotal>>

    /** Creates a group with [countIds]; each brings its full total. */
    suspend fun create(
        name: String,
        description: String?,
        target: Int,
        targetDate: LocalDate?,
        countIds: Set<Long>,
    ): Outcome<Long>

    /** Updates fields and syncs membership: added counts bring their total, removed ones take it away. */
    suspend fun update(
        id: Long,
        name: String,
        description: String?,
        target: Int,
        targetDate: LocalDate?,
        countIds: Set<Long>,
    ): Outcome<Unit>

    suspend fun setCollapsed(id: Long, collapsed: Boolean): Outcome<Unit>

    /** Syncs which groups one count belongs to. */
    suspend fun setGroupsForCount(countId: Long, groupIds: Set<Long>): Outcome<Unit>

    /** Resets every member count to 0 and its baseline in this group to 0. */
    suspend fun reset(id: Long): Outcome<Unit>

    suspend fun delete(id: Long, deleteCounts: Boolean): Outcome<Unit>
}
