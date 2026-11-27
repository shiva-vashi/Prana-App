package com.shivavashi.prana.model

/**
 * The japa goal: reach [dailyTarget] chants each day, for [totalDays] days.
 */
data class Goal(
    val dailyTarget: Int = DEFAULT_DAILY_TARGET,
    val totalDays: Int = DEFAULT_TOTAL_DAYS,
) {
    companion object {
        const val DEFAULT_DAILY_TARGET: Int = 108
        const val DEFAULT_TOTAL_DAYS: Int = 21
    }
}
