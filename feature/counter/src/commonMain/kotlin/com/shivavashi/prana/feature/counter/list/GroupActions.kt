package com.shivavashi.prana.feature.counter.list

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.usecase.GroupLinkResult
import com.shivavashi.prana.domain.usecase.GroupUseCases
import com.shivavashi.prana.model.GroupInput
import com.shivavashi.prana.model.SharedGroup

/** What the list and the group page can do to groups. */
class GroupActions(private val groups: GroupUseCases) {
    suspend fun apply(change: GroupChange): Outcome<*> = when (change) {
        is CountListIntent.SaveGroup -> groups.save(change.id, change.input)
        is CountListIntent.ConfirmResetGroup -> groups.reset(change.id)
        is CountListIntent.DeleteGroup -> groups.delete(change.id, change.deleteCounts)
        is CountListIntent.SaveCountGroups -> groups.setGroupsForCount(change.countId, change.groupIds)
    }

    suspend fun readLink(text: String): GroupLinkResult = groups.readLink(text)

    /** Creates the group of a share link, without counts. */
    suspend fun addShared(group: SharedGroup): Outcome<Long> =
        groups.save(null, with(group) { GroupInput(name, description, target, targetDate, countIds = emptySet()) })
}
