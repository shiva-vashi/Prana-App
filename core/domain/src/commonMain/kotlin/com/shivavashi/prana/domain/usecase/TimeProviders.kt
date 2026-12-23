package com.shivavashi.prana.domain.usecase

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

/** Today's date, asked once; a page that stays open follows [CurrentDay]. Injectable so tests choose it. */
fun interface TodayProvider {
    fun today(): LocalDate
}

/** The phone's time zone. Ask each time: it can change while the app runs. */
fun interface TimeZoneProvider {
    fun current(): TimeZone

    companion object {
        val System = TimeZoneProvider { TimeZone.currentSystemDefault() }
    }
}
