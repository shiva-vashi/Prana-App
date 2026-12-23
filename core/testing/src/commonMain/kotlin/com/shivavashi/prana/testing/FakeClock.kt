package com.shivavashi.prana.testing

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.time.Clock
import kotlin.time.Instant

/** A clock that stands still at [time] until the test moves it. */
class FakeClock(var time: Instant) : Clock {
    /** Starts at midnight UTC of [day]. */
    constructor(day: LocalDate) : this(day.atStartOfDayIn(TimeZone.UTC))

    override fun now(): Instant = time
}
