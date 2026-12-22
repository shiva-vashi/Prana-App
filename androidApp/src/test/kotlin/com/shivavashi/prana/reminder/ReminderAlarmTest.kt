package com.shivavashi.prana.reminder

import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Looper
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationManagerCompat
import com.shivavashi.prana.MainActivity
import com.shivavashi.prana.R
import com.shivavashi.prana.model.Reminder
import com.shivavashi.prana.testing.FakeReminderRepository
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import org.junit.After
import org.junit.Before
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

/** The reminder's Android side: its alarm, the receivers and the notification. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class ReminderAlarmTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()
    private val alarms get() = shadowOf(context.getSystemService(AlarmManager::class.java))
    private val notificationManager get() = context.getSystemService(NotificationManager::class.java)
    private val shown: List<Notification> get() = shadowOf(notificationManager).allNotifications

    private var now = Instant.parse("2026-12-21T05:00:00-05:00")
    private var zone = TimeZone.of("America/New_York")
    private val repository = FakeReminderRepository(Reminder(isOn = true, time = LocalTime(6, 0)))
    private lateinit var controller: AndroidReminderController

    @Before
    fun setUp() {
        val clock = object : Clock {
            override fun now() = this@ReminderAlarmTest.now
        }
        controller = AndroidReminderController(context, repository, clock) { zone }
        startKoin { modules(module { single { controller } }) }
    }

    @After
    fun tearDown() = stopKoin()

    private fun assertAlarmAt(expected: String?) = assertEquals(
        listOfNotNull(expected).map { Instant.parse(it).toEpochMilliseconds() },
        alarms.scheduledAlarms.map { it.triggerAtMs },
    )

    /** What the alarm sends; fails if nothing was scheduled. */
    private fun pendingAlarm(): PendingIntent = assertNotNull(
        PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, ReminderReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ),
    )

    /** Sends [action] as Android does, to the receivers in the manifest. */
    private fun broadcast(action: String) {
        context.sendBroadcast(Intent(action).setPackage(context.packageName))
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun schedule_setsOneInexactWakingAlarmForTheNextTime() = runBlocking {
        controller.schedule(LocalTime(6, 0))
        controller.schedule(LocalTime(7, 30))
        assertAlarmAt("2026-12-21T07:30:00-05:00")
        val alarm = alarms.scheduledAlarms.single()
        assertEquals(AlarmManager.RTC_WAKEUP, alarm.getType())
        assertTrue(alarm.isAllowWhileIdle)
        assertTrue(pendingAlarm().isImmutable)
    }

    @Test
    fun cancel_removesTheAlarm() = runBlocking {
        controller.schedule(LocalTime(6, 0))
        controller.cancel()
        assertAlarmAt(null)
    }

    @Test
    fun alarm_showsTheReminderAndSetsTomorrows() = runBlocking {
        controller.schedule(LocalTime(6, 0))
        now = Instant.parse("2026-12-21T06:04:00-05:00")
        pendingAlarm().send()
        shadowOf(Looper.getMainLooper()).idle()

        assertAlarmAt("2026-12-22T06:00:00-05:00")
        val notification = shown.single()
        assertEquals(
            context.getString(R.string.reminder_title),
            notification.extras.getString(Notification.EXTRA_TITLE),
        )
        assertEquals(AndroidReminderController.CHANNEL_ID, notification.channelId)
        assertEquals(R.drawable.ic_reminder, notification.smallIcon.resId)
        assertTrue(notification.contentIntent.isImmutable)
        val opens = shadowOf(notification.contentIntent).savedIntent
        assertEquals(MainActivity::class.java.name, opens.component?.className)
    }

    @Test
    fun alarm_afterTurningOff_showsAndSetsNothing() = runBlocking {
        repository.saved.value = Reminder(isOn = false)
        controller.onAlarm()
        assertTrue(shown.isEmpty())
        assertAlarmAt(null)
    }

    @Test
    fun alarm_whenNotAllowed_showsNothingButKeepsGoing() = runBlocking {
        shadowOf(notificationManager).setNotificationsEnabled(false)
        assertFalse(controller.isAllowed())
        controller.onAlarm()
        assertTrue(shown.isEmpty())
        assertAlarmAt("2026-12-21T06:00:00-05:00")
    }

    @Test
    fun isAllowed_isFalseWhenOnlyTheChannelIsOff() = runBlocking {
        assertTrue(controller.isAllowed())
        NotificationManagerCompat.from(context).createNotificationChannel(
            NotificationChannelCompat.Builder(
                AndroidReminderController.CHANNEL_ID,
                NotificationManagerCompat.IMPORTANCE_NONE,
            ).setName("Daily reminder").build(),
        )
        assertFalse(controller.isAllowed())
    }

    @Test
    fun restartUpdateAndClockChanges_setTheAlarmAgain() {
        listOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
        ).forEach { action ->
            runBlocking { controller.cancel() }
            broadcast(action)
            assertAlarmAt("2026-12-21T06:00:00-05:00")
        }
    }

    @Test
    fun zoneChange_movesTheAlarmToTheNewLocalTime() {
        runBlocking { controller.reschedule() }
        zone = TimeZone.of("Asia/Kolkata") // it is 15:30 there
        broadcast(Intent.ACTION_TIMEZONE_CHANGED)
        assertAlarmAt("2026-12-22T06:00:00+05:30")
    }

    @Test
    fun restart_whenOff_setsNothing() {
        repository.saved.value = Reminder(isOn = false)
        broadcast(Intent.ACTION_BOOT_COMPLETED)
        assertAlarmAt(null)
    }

    @Test
    fun rescheduleReceiver_ignoresOtherActions() {
        val receiver: BroadcastReceiver = ReminderRescheduleReceiver()
        receiver.onReceive(context, Intent("com.example.OTHER"))
        assertAlarmAt(null)
    }

    @Test
    fun manifest_receiversAreNotExportedAndNoExactAlarmPermission() {
        val info = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_RECEIVERS or PackageManager.GET_PERMISSIONS,
        )
        val ours = info.receivers.orEmpty().filter { it.name.startsWith("com.shivavashi.prana.reminder.") }
        assertEquals(2, ours.size)
        assertTrue(ours.none { it.exported })
        val permissions = info.requestedPermissions.orEmpty().toList()
        assertTrue("android.permission.POST_NOTIFICATIONS" in permissions)
        assertTrue("android.permission.RECEIVE_BOOT_COMPLETED" in permissions)
        assertNull(permissions.firstOrNull { "EXACT_ALARM" in it })
    }
}
