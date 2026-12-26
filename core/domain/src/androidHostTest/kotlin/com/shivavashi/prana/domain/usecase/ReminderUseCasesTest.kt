package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.model.Reminder
import com.shivavashi.prana.model.ReminderRepeat
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowRhythm
import com.shivavashi.prana.model.VowStatus
import com.shivavashi.prana.testing.FakeClock
import com.shivavashi.prana.testing.FakeReminderRepository
import com.shivavashi.prana.testing.FakeVowsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/** When the next reminder is due, and the reminder use cases. */
class ReminderUseCasesTest {

    private val newYork = TimeZone.of("America/New_York")
    private val kolkata = TimeZone.of("Asia/Kolkata")
    private val sixAm = LocalTime(6, 0)

    private val everyDay = DayOfWeek.entries.toSet()

    private fun assertNext(
        expected: String,
        now: String,
        time: LocalTime = sixAm,
        zone: TimeZone = newYork,
        days: Set<DayOfWeek> = everyDay,
        repeat: ReminderRepeat? = null,
    ) {
        val reminder = Reminder(time = time, days = days, repeat = repeat)
        assertEquals(Instant.parse(expected), nextReminder(Instant.parse(now), reminder, zone))
    }

    @Test
    fun repeating_goesOnUntilItsLastTime() {
        val every45 = ReminderRepeat(45, until = LocalTime(8, 0))
        assertEquals(listOf(360, 405, 450), Reminder(repeat = every45).minutes)
        assertNext("2026-12-21T06:45:00-05:00", now = "2026-12-21T06:00:00-05:00", repeat = every45)
        // After a late one, the times that were missed are left out.
        assertNext("2026-12-21T07:30:00-05:00", now = "2026-12-21T06:50:00-05:00", repeat = every45)
        assertNext("2026-12-22T06:00:00-05:00", now = "2026-12-21T07:30:00-05:00", repeat = every45)
    }

    @Test
    fun repeating_neverPassesMidnight() {
        // However late it starts, it ends the same day, and the next one is tomorrow's first.
        val late = Reminder(time = LocalTime(22, 30), repeat = ReminderRepeat.startingAt(LocalTime(22, 30)))
        assertEquals(listOf(1350, 1410), late.minutes)
        assertNext("2026-12-22T22:30:00-05:00", "2026-12-21T23:30:00-05:00", late.time, repeat = late.repeat)
        val moved = Reminder(repeat = ReminderRepeat(45, LocalTime(9, 0))).startingAt(LocalTime(10, 0))
        assertEquals(ReminderRepeat(45, LocalTime(21, 0)), moved.repeat)
        assertEquals(
            LocalTime(9, 0),
            Reminder(repeat = ReminderRepeat(45, LocalTime(9, 0))).startingAt(sixAm).repeat?.until,
        )
    }

    @Test
    fun repeating_heldBackPastItsHours_isLeftOut() {
        val reminder = Reminder(time = sixAm, repeat = ReminderRepeat(60, until = LocalTime(21, 0)))
        fun isPast(time: String, of: Reminder = reminder) =
            isPastItsHours(of, Instant.parse("2026-12-21T$time:00-05:00"), newYork)
        assertFalse(isPast("06:00"))
        assertFalse(isPast("21:10"))
        assertTrue(isPast("21:11"))
        assertTrue(isPast("00:30"))
        assertFalse(isPast("06:50", of = Reminder(time = sixAm)))
    }

    @Test
    fun onChosenDays_isTheNextOfThem() {
        // 21 December 2026 is a Monday.
        val weekend = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
        assertNext("2026-12-26T06:00:00-05:00", now = "2026-12-21T05:00:00-05:00", days = weekend)
        assertNext("2026-12-27T06:00:00-05:00", now = "2026-12-26T06:00:00-05:00", days = weekend)
    }

    @Test
    fun onOneDay_isTodayOrAWeekFromToday() {
        val monday = setOf(DayOfWeek.MONDAY)
        assertNext("2026-12-21T06:00:00-05:00", now = "2026-12-21T05:00:00-05:00", days = monday)
        assertNext("2026-12-28T06:00:00-05:00", now = "2026-12-21T06:00:00-05:00", days = monday)
    }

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

    // --- What a reminder is for ---

    private val start = LocalDate(2026, 12, 1)
    private var today = start
    private val vows = FakeVowsRepository()

    private val clock = FakeClock(start)
    private val currentDay = CurrentDay(clock) { TimeZone.UTC }

    /** The state of a reminder for vow [vowId]; every use case takes part. */
    private suspend fun itemFor(vowId: Long?): ReminderItem {
        val repository = FakeReminderRepository()
        val observe = ObserveRemindersUseCase(repository, VowUseCases(vows) { today }, currentDay) { today }
        assertEquals(Outcome.Success(1L), SaveReminderUseCase(repository)(Reminder(vowId = vowId)))
        val item = observe().first().single()
        DeleteReminderUseCase(repository)(1)
        assertTrue(observe().first().isEmpty())
        return item
    }

    @Test
    fun aGeneralReminder_alwaysComes() = runTest {
        val item = itemFor(vowId = null)
        assertTrue(item.isActive)
        assertFalse(item.isKeptToday)
        assertNull(item.vow)
    }

    @Test
    fun aVowsReminder_knowsWhetherTodayIsKept() = runTest {
        vows.create(Vow(0, "Morning", "", listOf("Lamp"), length = 2, startDay = start, false))
        assertTrue(itemFor(vowId = 1).isActive)
        assertFalse(itemFor(vowId = 1).isKeptToday)
        vows.setDone(1, start, position = 0, isDone = true)
        assertTrue(itemFor(vowId = 1).isActive)
        assertTrue(itemFor(vowId = 1).isKeptToday)
    }

    @Test
    fun aVowsReminder_isQuietOnADayItDoesNotAskFor() = runTest {
        // 1 December 2026 is a Tuesday.
        val rhythm = VowRhythm.Weekly(setOf(DayOfWeek.WEDNESDAY))
        vows.create(Vow(0, "Fast", "", listOf("Fast"), length = 4, startDay = start, false, rhythm = rhythm))
        assertTrue(itemFor(vowId = 1).isActive)
        assertTrue(itemFor(vowId = 1).isKeptToday)
        today = LocalDate(2026, 12, 2)
        assertFalse(itemFor(vowId = 1).isKeptToday)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun aNewDay_showsTodaysStateByItself() = runTest(UnconfinedTestDispatcher()) {
        vows.create(Vow(0, "Morning", "", listOf("Lamp"), length = 2, startDay = start, false))
        vows.setDone(1, start, position = 0, isDone = true)
        val reminders = FakeReminderRepository()
        reminders.save(Reminder(vowId = 1))
        val seen = mutableListOf<Boolean>()
        val observe = ObserveRemindersUseCase(reminders, VowUseCases(vows) { today }, currentDay) { today }
        backgroundScope.launch { observe().collect { seen += it.single().isKeptToday } }

        today = LocalDate(2026, 12, 2)
        clock.time += 1.days
        backgroundScope.launch { currentDay.follow() }
        assertEquals(listOf(true, false), seen)
    }

    @Test
    fun aVowsReminder_isOverWithTheVow() = runTest {
        val vow = Vow(0, "Morning", "", listOf("Lamp"), length = 2, startDay = start, false)
        vows.create(vow)
        // Its days have passed, though no page has saved that yet.
        today = LocalDate(2026, 12, 3)
        assertTrue(itemFor(vowId = 1).isOver)
        today = start
        vows.close(vow.copy(id = 1, status = VowStatus.ENDED))
        assertTrue(itemFor(vowId = 1).isOver)
        assertFalse(itemFor(vowId = 1).isActive)
        assertTrue(itemFor(vowId = 99).isOver)
    }
}
