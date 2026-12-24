package com.shivavashi.prana.silence

import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.os.Looper
import android.os.VibratorManager
import android.provider.Settings
import com.shivavashi.prana.MainActivity
import com.shivavashi.prana.common.di.commonModule
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.common.logging.AppLogger
import com.shivavashi.prana.common.logging.DefaultLogger
import com.shivavashi.prana.domain.repository.SilenceRepository
import com.shivavashi.prana.domain.usecase.EndSilenceUseCase
import com.shivavashi.prana.domain.usecase.ObserveSilenceUseCase
import com.shivavashi.prana.feature.counter.groups.IncomingGroupLinks
import com.shivavashi.prana.feature.widget.IncomingShortcuts
import com.shivavashi.prana.feature.widget.Shortcut
import com.shivavashi.prana.feature.widget.WidgetTarget
import com.shivavashi.prana.model.SilenceSession
import com.shivavashi.prana.testing.FakeSilenceRepository
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Before
import org.junit.runner.RunWith
import org.koin.core.context.loadKoinModules
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** The bell's Android side: its alarm, its notification and the vibration. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class SilenceAlarmTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()
    private val alarms get() = shadowOf(context.getSystemService(AlarmManager::class.java))
    private val notificationManager get() = context.getSystemService(NotificationManager::class.java)
    private val shown: List<Notification> get() = shadowOf(notificationManager).allNotifications
    private val vibrator get() = shadowOf(context.getSystemService(VibratorManager::class.java).defaultVibrator)

    private val end = Instant.parse("2026-12-22T06:10:00Z")
    private val repository = FakeSilenceRepository()
    private lateinit var alarm: AndroidSilenceAlarm
    private val now = Instant.parse("2026-12-22T06:30:00Z")
    private val clock = object : Clock {
        override fun now() = this@SilenceAlarmTest.now
    }

    @Before
    fun setUp() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        alarm = AndroidSilenceAlarm(context)
        repository.sessions.value = listOf(SilenceSession(1, end, LocalDate(2026, 12, 22), 600))
        startKoin {
            modules(
                commonModule,
                module {
                    single<AppLogger> { DefaultLogger() }
                    single { alarm }
                    single { ObserveSilenceUseCase(repository) }
                    single<Clock> { clock }
                    single { EndSilenceUseCase(repository, clock) }
                },
            )
        }
    }

    @After
    fun tearDown() = stopKoin()

    private fun broadcast(action: String) {
        context.sendBroadcast(Intent(context, SilenceAlarmReceiver::class.java).setAction(action))
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun schedule_isExactWhenThePhoneAllowsIt() = runBlocking {
        alarm.schedule(end)
        with(alarms.scheduledAlarms.single()) {
            assertEquals(end.toEpochMilliseconds(), triggerAtMs)
            assertEquals(0L, windowLengthMs)
            assertTrue(isAllowWhileIdle)
        }
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        assertFalse(alarm.isExact())
        alarm.schedule(end)
        assertNotEquals(0L, alarms.scheduledAlarms.single().windowLengthMs)
    }

    @Test
    fun alarm_ringsUntilItIsStopped() = runBlocking {
        broadcast(SilenceAlarmReceiver.ACTION_RING)
        val notification = shown.single()
        assertNotEquals(0, notification.flags and Notification.FLAG_INSISTENT)
        assertEquals(60_000L, notification.timeoutAfter)
        assertTrue(vibrator.isVibrating)
        alarm.stop()
        assertEquals(emptyList(), shown)
        assertTrue(vibrator.isCancelled)
    }

    @Test
    fun theBellsSound_followsTheRingerAndLeavesVibratingToTheApp() = runBlocking {
        alarm.ring()
        with(notificationManager.getNotificationChannel(AndroidSilenceAlarm.CHANNEL_ID)) {
            assertEquals(AudioAttributes.USAGE_NOTIFICATION_RINGTONE, audioAttributes.usage)
            assertTrue(sound.toString().endsWith("/raw/silence_bell"))
            assertFalse(shouldVibrate())
        }
    }

    @Test
    fun alarm_isSilentWhenTheSittingIsOver() = runBlocking {
        repository.end(1, 60)
        broadcast(SilenceAlarmReceiver.ACTION_RING)
        assertEquals(emptyList(), shown)
        assertFalse(vibrator.isVibrating)
    }

    @Test
    fun swipingItAway_stopsTheVibration() = runBlocking {
        alarm.ring()
        broadcast(SilenceAlarmReceiver.ACTION_DISMISSED)
        assertTrue(vibrator.isCancelled)
    }

    @Test
    fun withoutNotifications_itStillVibrates() = runBlocking {
        shadowOf(notificationManager).setNotificationsEnabled(false)
        assertFalse(alarm.isAllowed())
        alarm.ring()
        assertEquals(emptyList(), shown)
        assertTrue(vibrator.isVibrating)
        alarm.stop()
    }

    @Test
    fun openExactSettings_opensThisAppsPage() {
        alarm.openExactSettings()
        val intent = shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity
        assertEquals(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, intent.action)
        assertEquals("package:${context.packageName}", intent.dataString)
    }

    /** A sitting of ten minutes that ends this long from now. */
    private fun sittingThatEndsIn(time: Duration) {
        repository.sessions.value = listOf(SilenceSession(1, now + time - 10.minutes, LocalDate(2026, 12, 22), 600))
    }

    @Test
    fun swipingItAway_closesTheSittingSoItDoesNotRingAgain() = runBlocking {
        sittingThatEndsIn((-20).seconds)
        alarm.ring()
        broadcast(SilenceAlarmReceiver.ACTION_DISMISSED)
        assertEquals(600, repository.sessions.value.single().actualSeconds)
    }

    /** What a tap on the bell's notification opens. */
    private fun tapTheBell() {
        shown.single().contentIntent.send()
        val opened = shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity
        Robolectric.buildActivity(MainActivity::class.java, opened).create()
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun tappingIt_stopsTheVibrationClosesTheSittingAndOpensTheSilencePage() = runBlocking {
        val shortcuts = IncomingShortcuts()
        loadKoinModules(
            module {
                single { shortcuts }
                single { IncomingGroupLinks() }
            },
        )
        sittingThatEndsIn((-20).seconds)
        alarm.ring()
        tapTheBell()
        assertTrue(vibrator.isCancelled)
        assertEquals(emptyList(), shown)
        assertEquals(600, repository.sessions.value.single().actualSeconds)
        assertEquals<WidgetTarget?>(Shortcut.SILENCE, shortcuts.pending.value)
    }

    /** Otherwise the opening app would find an open sitting with a silent bell, and ring it again. */
    @Test
    fun closingIt_endsTheSittingBeforeTheRinging() = runBlocking {
        var wasRinging = false
        val watched = object : SilenceRepository by repository {
            override suspend fun end(id: Long, actualSeconds: Int): Outcome<Unit> {
                wasRinging = !vibrator.isCancelled
                return repository.end(id, actualSeconds)
            }
        }
        loadKoinModules(module { single { EndSilenceUseCase(watched, clock) } })
        sittingThatEndsIn((-20).seconds)
        alarm.ring()
        broadcast(SilenceAlarmReceiver.ACTION_DISMISSED)
        assertTrue(wasRinging)
        assertTrue(vibrator.isCancelled)
    }

    @Test
    fun aLateSwipe_leavesASittingThatStillCountsDown() = runBlocking {
        sittingThatEndsIn(5.minutes)
        broadcast(SilenceAlarmReceiver.ACTION_DISMISSED)
        assertTrue(repository.sessions.value.single().isRunning)
    }

    @Test
    fun afterARestartOrAnUpdate_theBellIsSetAgain() = runBlocking {
        sittingThatEndsIn(5.minutes)
        listOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED).forEach { action ->
            broadcast(action)
            assertEquals((now + 5.minutes).toEpochMilliseconds(), alarms.scheduledAlarms.single().triggerAtMs, action)
            alarm.stop()
        }
    }

    @Test
    fun afterARestart_aBellThatIsLongOverStaysQuiet() = runBlocking {
        sittingThatEndsIn((-2).minutes)
        broadcast(Intent.ACTION_BOOT_COMPLETED)
        assertEquals(emptyList(), alarms.scheduledAlarms)
    }
}
