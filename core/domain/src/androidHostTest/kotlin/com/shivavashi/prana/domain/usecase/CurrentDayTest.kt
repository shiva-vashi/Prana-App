package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.testing.FakeClock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.asTimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class CurrentDayTest {

    private val india = UtcOffset(hours = 5, minutes = 30).asTimeZone()

    /** A clock that moves on with the test's virtual time. */
    private fun TestScope.clockFrom(start: String) = object : Clock {
        override fun now() = Instant.parse(start) + currentTime.milliseconds
    }

    @Test
    fun follow_movesOnAtEveryMidnightWhereThePhoneIs() = runTest {
        // 23:00 on 21 December in India.
        val currentDay = CurrentDay(clockFrom("2026-12-21T17:30:00Z")) { india }
        backgroundScope.launch { currentDay.follow() }
        advanceTimeBy(1.hours)
        assertEquals(LocalDate(2026, 12, 21), currentDay.day.value)
        runCurrent()
        assertEquals(LocalDate(2026, 12, 22), currentDay.day.value)
        advanceTimeBy(1.days + 1.minutes)
        assertEquals(LocalDate(2026, 12, 23), currentDay.day.value)
    }

    @Test
    fun follow_startedAgain_readsTheDateAndTheTimeZoneAfresh() = runTest {
        val clock = FakeClock(LocalDate(2026, 12, 21))
        var zone: TimeZone = TimeZone.UTC
        val currentDay = CurrentDay(clock) { zone }
        suspend fun returnToTheApp() {
            val following = launch { currentDay.follow() }
            runCurrent()
            following.cancelAndJoin()
        }

        clock.time += 47.hours
        returnToTheApp()
        assertEquals(LocalDate(2026, 12, 22), currentDay.day.value)
        zone = india
        returnToTheApp()
        assertEquals(LocalDate(2026, 12, 23), currentDay.day.value)
    }
}
