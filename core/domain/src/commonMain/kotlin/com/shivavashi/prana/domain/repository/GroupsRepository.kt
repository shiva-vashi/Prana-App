package com.shivavashi.prana.domain.repository

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.model.CountGroup
import com.shivavashi.prana.model.DayTotal
import com.shivavashi.prana.model.GroupInput
import com.shivavashi.prana.model.GroupMember
import kotlinx.coroutines.flow.Flow

/** Groups and their many-to-many memberships with counts. */
@Suppress("TooManyFunctions") // one function per repository operation
interface GroupsRepository {
    fun observeGroups(): Flow<List<CountGroup>>

    /** Memberships of counts that still exist. */
    fun observeMembers(): Flow<List<GroupMember>>

    /** Net japa per day across the group's counts, oldest first. */
    fun observeDailyTotals(groupId: Long): Flow<List<DayTotal>>

    /** Creates a group with its counts; each brings its full total. Returns its id. */
    suspend fun create(input: GroupInput): Outcome<Long>

    /** Updates fields and syncs membership: added counts bring their total, removed ones take it away. */
    suspend fun update(id: Long, input: GroupInput): Outcome<Unit>

    suspend fun setCollapsed(id: Long, collapsed: Boolean): Outcome<Unit>

    /** Syncs which groups one count belongs to. */
    suspend fun setGroupsForCount(countId: Long, groupIds: Set<Long>): Outcome<Unit>

    /** Resets every member count to 0 and its baseline in this group to 0. */
    suspend fun reset(id: Long): Outcome<Unit>

    suspend fun delete(id: Long, deleteCounts: Boolean): Outcome<Unit>
}
