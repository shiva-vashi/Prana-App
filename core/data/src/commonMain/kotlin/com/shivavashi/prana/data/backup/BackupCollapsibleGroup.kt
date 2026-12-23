package com.shivavashi.prana.data.backup

import kotlinx.serialization.Serializable

/** A group in a file before version 9. Nothing set [collapsed] any more, so it is read and left out. */
@Serializable
internal data class BackupCollapsibleGroup(
    val id: Long,
    val name: String,
    val description: String?,
    val target: Int,
    val targetDate: String?,
    val createdAt: Long,
    val collapsed: Boolean,
)

/**
 * A membership in a file before version 9. The app always wrote 0 as its [baseline], the part of the count that the
 * group leaves out. Another number can only come from an edited file; the group then counts the whole total too.
 */
@Serializable
internal data class BackupBaselineMember(val groupId: Long, val countId: Long, val baseline: Int)

/** The same file with its groups and memberships as they are now, like migration `21.sqm`. */
internal fun <V> BackupFile<V, BackupCollapsibleGroup, BackupBaselineMember>.withCurrentGroups(): CurrentGroupsFile<V> {
    require(members.all { it.baseline >= 0 })
    return BackupFile(
        format = format,
        version = version,
        createdAt = createdAt,
        counts = counts,
        groups = groups.map { BackupGroup(it.id, it.name, it.description, it.target, it.targetDate, it.createdAt) },
        members = members.map { BackupMember(it.groupId, it.countId) },
        daily = daily,
        settings = settings,
        vows = vows,
        lotusCarried = lotusCarried,
        lotusAdded = lotusAdded,
        silence = silence,
        breath = breath,
        lastCountedId = lastCountedId,
        shortcuts = shortcuts,
        widgets = widgets,
    )
}
