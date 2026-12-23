package com.shivavashi.prana.feature.silence

import com.shivavashi.prana.domain.usecase.EndSilenceUseCase
import com.shivavashi.prana.domain.usecase.ObserveSilenceUseCase
import com.shivavashi.prana.model.SilenceSession
import com.shivavashi.prana.testing.FakeSilenceRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

internal class FakeSilenceAlarm : SilenceAlarm {
    var allowed = true
    var exact = true
    var settingsOpened = 0
    var scheduled: Instant? = null
    var isRinging = false
    var timesScheduled = 0

    override suspend fun isAllowed() = allowed
    override fun isExact() = exact
    override fun openExactSettings() {
        settingsOpened++
    }

    override suspend fun schedule(at: Instant) {
        scheduled = at
        timesScheduled++
    }

    override suspend fun ring() {
        isRinging = true
    }

    override suspend fun stop() {
        scheduled = null
        isRinging = false
    }
}

internal val T0 = Instant.parse("2026-12-22T06:00:00Z")

/** A clock that moves with the test's virtual time. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun TestScope.testClock() = object : Clock {
    override fun now() = Instant.fromEpochMilliseconds(T0.toEpochMilliseconds() + currentTime)
}

/** When the bell rings and when it stops, on a clock the test moves. */
@OptIn(ExperimentalCoroutinesApi::class)
class SilenceKeeperTest {

    private val repository = FakeSilenceRepository()
    private val alarm = FakeSilenceAlarm()
    private val session get() = repository.sessions.value.single()

    private fun TestScope.keepSittingStarted(ago: Duration) {
        repository.sessions.value = listOf(SilenceSession(1, T0 - ago, LocalDate(2026, 12, 22), plannedSeconds = 600))
        val clock = testClock()
        val keeper =
            SilenceKeeper(ObserveSilenceUseCase(repository), EndSilenceUseCase(repository, clock), alarm, clock)
        backgroundScope.launch { keeper.run() }
        runCurrent()
    }

    private fun TestScope.pass(time: Duration) {
        advanceTimeBy(time)
        runCurrent()
    }

    @Test
    fun theBell_ringsAtTheEndForAMinuteAndThenLeavesTheForm() = runTest {
        keepSittingStarted(ago = Duration.ZERO)
        assertEquals(T0 + 10.minutes, alarm.scheduled)
        pass(10.minutes - 1.seconds)
        assertFalse(alarm.isRinging)
        pass(1.seconds)
        assertTrue(alarm.isRinging)
        pass(59.seconds)
        assertTrue(alarm.isRinging && session.isRunning)
        pass(1.seconds)
        assertFalse(alarm.isRinging)
        assertEquals(600, session.actualSeconds)
    }

    @Test
    fun endingEarlyOrDiscarding_takesTheBellBack() = runTest {
        keepSittingStarted(ago = Duration.ZERO)
        repository.end(1, 60)
        runCurrent()
        assertEquals(null, alarm.scheduled)
        pass(20.minutes)
        assertFalse(alarm.isRinging)
    }

    @Test
    fun aTappedThought_leavesTheBellAsItIs() = runTest {
        keepSittingStarted(ago = Duration.ZERO)
        repeat(3) {
            repository.addTap(1, second = it)
            runCurrent()
        }
        assertEquals(3, session.taps.size)
        assertEquals(1, alarm.timesScheduled)
        pass(10.minutes)
        assertTrue(alarm.isRinging)
    }

    @Test
    fun closingTheBell_stopsIt() = runTest {
        keepSittingStarted(ago = 9.minutes)
        pass(1.minutes)
        assertTrue(alarm.isRinging)
        repository.end(1, 600)
        runCurrent()
        assertFalse(alarm.isRinging)
    }

    @Test
    fun openingTheAppWhileItRings_ringsOnlyForWhatIsLeft() = runTest {
        keepSittingStarted(ago = 10.minutes + 40.seconds)
        assertTrue(alarm.isRinging)
        pass(20.seconds)
        assertFalse(alarm.isRinging)
        assertFalse(session.isRunning)
    }

    @Test
    fun openingTheAppLongAfterwards_goesStraightToTheForm() = runTest {
        keepSittingStarted(ago = 60.minutes)
        assertFalse(alarm.isRinging)
        assertEquals(600, session.actualSeconds)
    }
}
