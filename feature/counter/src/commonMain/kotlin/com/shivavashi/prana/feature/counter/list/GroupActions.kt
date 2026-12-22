package com.shivavashi.prana.feature.counter.list

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.usecase.DeleteGroupUseCase
import com.shivavashi.prana.domain.usecase.GroupLinkResult
import com.shivavashi.prana.domain.usecase.ReadGroupLinkUseCase
import com.shivavashi.prana.domain.usecase.ResetGroupUseCase
import com.shivavashi.prana.domain.usecase.SaveGroupUseCase
import com.shivavashi.prana.domain.usecase.SetGroupCollapsedUseCase
import com.shivavashi.prana.domain.usecase.SetGroupsForCountUseCase
import com.shivavashi.prana.model.GroupInput
import com.shivavashi.prana.model.SharedGroup

/** What the list and the group page can do to groups. */
class GroupActions(
    private val save: SaveGroupUseCase,
    private val setCollapsed: SetGroupCollapsedUseCase,
    private val reset: ResetGroupUseCase,
    private val delete: DeleteGroupUseCase,
    private val setGroupsForCount: SetGroupsForCountUseCase,
    private val read: ReadGroupLinkUseCase,
) {
    suspend fun apply(change: GroupChange): Outcome<*> = when (change) {
        is CountListIntent.SaveGroup -> save(change.id, change.input)
        is CountListIntent.SetGroupCollapsed -> setCollapsed(change.id, change.collapsed)
        is CountListIntent.ConfirmResetGroup -> reset(change.id)
        is CountListIntent.DeleteGroup -> delete(change.id, change.deleteCounts)
        is CountListIntent.SaveCountGroups -> setGroupsForCount(change.countId, change.groupIds)
    }

    suspend fun readLink(text: String): GroupLinkResult = read(text)

    /** Creates the group of a share link, without counts. */
    suspend fun addShared(group: SharedGroup): Outcome<Long> =
        save(null, with(group) { GroupInput(name, description, target, targetDate, countIds = emptySet()) })
}
