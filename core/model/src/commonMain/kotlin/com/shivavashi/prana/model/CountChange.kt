package com.shivavashi.prana.model

/**
 * What adding to a count, or taking from it, did to its done, with the [goal] it had at that moment. [before] and
 * [after] are the same when nothing changed: taking from 0, or a locked count.
 */
data class CountChange(val before: Int, val after: Int, val goal: Int?) {

    /**
     * Whether this completes a mala of the count [id], unless it also reaches the goal or completes one of the count's
     * [groups]: those have their own vibration. [groups] can hold others too.
     */
    fun completesMala(id: Long, groups: List<GroupProgress>): Boolean =
        after / MALA_BEADS > before / MALA_BEADS && !reachesTarget(id, groups)

    /** Like [completesMala], for a quarter of a mala: 27, 54 or 81 beads. The fourth quarter is the mala's own. */
    fun completesQuarter(id: Long, groups: List<GroupProgress>): Boolean = after / MALA_BEADS == before / MALA_BEADS &&
        after / QUARTER_BEADS > before / QUARTER_BEADS &&
        !reachesTarget(id, groups)

    private fun reachesTarget(id: Long, groups: List<GroupProgress>): Boolean =
        (goal != null && before < goal && after >= goal) || groups.any { completes(it, id) }

    /** [progress] can be older or newer than this change, so both totals are worked out from the other members'. */
    private fun completes(progress: GroupProgress, id: Long): Boolean {
        val member = progress.counts.firstOrNull { it.id == id } ?: return false
        val others = progress.done - member.done
        return others + before < progress.group.target && others + after >= progress.group.target
    }
}

private const val QUARTER_BEADS = MALA_BEADS / 4
