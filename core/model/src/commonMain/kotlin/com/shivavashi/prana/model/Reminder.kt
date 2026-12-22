package com.shivavashi.prana.model

import kotlinx.datetime.LocalTime

/** The daily reminder: whether it is on, and the local time it is shown at. Belongs to the phone, not to a backup. */
data class Reminder(val isOn: Boolean = false, val time: LocalTime = DEFAULT_TIME) {
    companion object {
        val DEFAULT_TIME = LocalTime(hour = 6, minute = 0)
    }
}
