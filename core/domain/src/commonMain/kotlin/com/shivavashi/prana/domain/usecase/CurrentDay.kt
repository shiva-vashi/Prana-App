package com.shivavashi.prana.domain.usecase

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/**
 * Today's date for pages that stay open. Unlike [TodayProvider], which is asked once, [day] moves on by itself
 * while something runs [follow].
 */
class CurrentDay(private val clock: Clock, private val timeZone: TimeZoneProvider) {

    private val _day = MutableStateFlow(clock.now().toLocalDateTime(timeZone.current()).date)
    val day: StateFlow<LocalDate> = _day.asStateFlow()

    /**
     * Keeps [day] right until it is cancelled: reads it now, then at every midnight. Start it again whenever the app
     * returns to the front, since the wait stands still while the phone sleeps, and the time zone may have changed.
     */
    suspend fun follow() {
        while (true) {
            val zone = timeZone.current()
            val now = clock.now()
            val today = now.toLocalDateTime(zone).date
            _day.value = today
            delay(today.plus(1, DateTimeUnit.DAY).atStartOfDayIn(zone) - now)
        }
    }
}
