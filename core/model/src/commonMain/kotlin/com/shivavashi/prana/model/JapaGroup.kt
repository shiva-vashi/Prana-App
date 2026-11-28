package com.shivavashi.prana.model

import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

/** A shared target across several counts, optionally by a date. */
data class JapaGroup(
    val id: Long,
    val name: String,
    val description: String?,
    val target: Int,
    val targetDate: LocalDate?,
    val createdAt: Instant,
    val collapsed: Boolean = false,
)

/** Japa done on one day. */
data class DayTotal(val day: LocalDate, val amount: Int)

/**
 * A count's membership in a group. Groups count each member's full total, so
 * [baseline] is 0 (kept in storage from an earlier design; subtracted if set).
 */
data class GroupMember(val groupId: Long, val countId: Long, val baseline: Int)

/** A group with its members and everything derived for display. */
data class GroupProgress(
    val group: JapaGroup,
    val counts: List<JapaCount>,
    /** Sum of the member counts' totals. */
    val done: Int,
    /** Days from today to the target date; null without a date. Negative once passed. */
    val daysLeft: Int?,
) {
    val isCompleted: Boolean get() = done >= group.target
    val isEnded: Boolean get() = !isCompleted && daysLeft != null && daysLeft < 0

    /** Finished groups move to the Completed section. */
    val isFinished: Boolean get() = isCompleted || isEnded
    val remaining: Int get() = (group.target - done).coerceAtLeast(0)

    /** Japa per day needed to finish on time, counting today; null when not applicable. */
    val dailyPace: Int?
        get() {
            val days = daysLeft ?: return null
            if (isCompleted || days < 0) return null
            val daysIncludingToday = days + 1
            return (remaining + daysIncludingToday - 1) / daysIncludingToday
        }

    val progress: Float
        get() = if (group.target > 0) (done.toFloat() / group.target).coerceIn(0f, 1f) else 0f

    companion object {
        fun of(
            group: JapaGroup,
            members: List<GroupMember>,
            countsById: Map<Long, JapaCount>,
            today: LocalDate,
        ): GroupProgress {
            val enrolled = members.filter { it.groupId == group.id }
                .mapNotNull { member -> countsById[member.countId]?.let { it to member.baseline } }
            return GroupProgress(
                group = group,
                counts = enrolled.map { it.first },
                done = enrolled.sumOf { (count, baseline) -> (count.done - baseline).coerceAtLeast(0) },
                daysLeft = group.targetDate?.let { today.daysUntil(it) },
            )
        }
    }
}
