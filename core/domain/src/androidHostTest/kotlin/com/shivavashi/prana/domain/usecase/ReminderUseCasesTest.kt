package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.model.Reminder
import com.shivavashi.prana.testing.FakeReminderRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/** When the next reminder is due, and the reminder use cases. */
class ReminderUseCasesTest {

    private val newYork = TimeZone.of("America/New_York")
    private val kolkata = TimeZone.of("Asia/Kolkata")
    private val sixAm = LocalTime(6, 0)

    private fun assertNext(expected: String, now: String, time: LocalTime = sixAm, zone: TimeZone = newYork) =
        assertEquals(Instant.parse(expected), nextReminder(Instant.parse(now), time, zone))

    @Test
    fun beforeTheTime_isToday() = assertNext("2026-12-21T06:00:00-05:00", now = "2026-12-21T05:59:59-05:00")

    @Test
    fun atTheTime_isTomorrow() = assertNext("2026-12-22T06:00:00-05:00", now = "2026-12-21T06:00:00-05:00")

    @Test
    fun afterTheTime_isTomorrowAcrossTheYearEnd() =
        assertNext("2027-01-01T06:00:00-05:00", now = "2026-12-31T06:00:01-05:00")

    @Test
    fun midnightAndTheLastMinuteWork() {
        assertNext("2026-12-22T00:00:00-05:00", now = "2026-12-21T00:00:00-05:00", time = LocalTime(0, 0))
        assertNext("2026-12-21T23:59:00-05:00", now = "2026-12-21T23:58:00-05:00", time = LocalTime(23, 59))
    }

    @Test
    fun acrossAClockChange_keepsTheLocalTime() {
        // US clocks go forward on 14 March 2027 and back on 7 November 2027, both at 2:00.
        assertNext("2027-03-14T06:00:00-04:00", now = "2027-03-13T07:00:00-05:00")
        assertNext("2027-11-07T06:00:00-05:00", now = "2027-11-06T07:00:00-04:00")
    }

    @Test
    fun whenClocksSkipTheTime_isLaterThatDayAndOnlyOnce() {
        val halfPastTwo = LocalTime(2, 30)
        assertNext("2027-03-14T03:30:00-04:00", now = "2027-03-14T01:00:00-05:00", time = halfPastTwo)
        assertNext("2027-03-15T02:30:00-04:00", now = "2027-03-14T03:30:00-04:00", time = halfPastTwo)
    }

    @Test
    fun whenTheTimeComesTwice_isTheFirstOneOnly() {
        val halfPastOne = LocalTime(1, 30)
        assertNext("2027-11-07T01:30:00-04:00", now = "2027-11-07T00:00:00-04:00", time = halfPastOne)
        assertNext("2027-11-08T01:30:00-05:00", now = "2027-11-07T01:30:00-04:00", time = halfPastOne)
        // During the second 1:00 to 2:00 hour.
        assertNext("2027-11-08T01:30:00-05:00", now = "2027-11-07T01:15:00-05:00", time = halfPastOne)
    }

    @Test
    fun afterAZoneChange_followsTheNewLocalTime() {
        val now = "2026-12-21T00:00:00Z"
        assertNext("2026-12-21T06:00:00-05:00", now = now, zone = newYork)
        assertNext("2026-12-21T06:00:00+05:30", now = now, zone = kolkata)
    }

    @Test
    fun useCases_saveAndObserve() = runTest {
        val repository = FakeReminderRepository()
        assertEquals(Reminder(isOn = false, time = sixAm), ObserveReminderUseCase(repository)().first())
        val evening = Reminder(isOn = true, time = LocalTime(19, 30))
        SaveReminderUseCase(repository)(evening)
        assertEquals(evening, ObserveReminderUseCase(repository)().first())
    }
}
