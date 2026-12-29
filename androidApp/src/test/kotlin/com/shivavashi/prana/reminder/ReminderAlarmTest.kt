package com.shivavashi.prana.reminder

import android.app.Activity
import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.os.Looper
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationManagerCompat
import com.shivavashi.prana.AppOnScreen
import com.shivavashi.prana.MainActivity
import com.shivavashi.prana.R
import com.shivavashi.prana.common.di.commonModule
import com.shivavashi.prana.common.logging.AppLogger
import com.shivavashi.prana.domain.repository.ReminderRepository
import com.shivavashi.prana.domain.usecase.CurrentDay
import com.shivavashi.prana.domain.usecase.DeleteReminderUseCase
import com.shivavashi.prana.domain.usecase.ObserveRemindersUseCase
import com.shivavashi.prana.domain.usecase.SaveReminderUseCase
import com.shivavashi.prana.domain.usecase.TimeZoneProvider
import com.shivavashi.prana.domain.usecase.TodayProvider
import com.shivavashi.prana.domain.usecase.VowUseCases
import com.shivavashi.prana.feature.reminder.ReminderController
import com.shivavashi.prana.feature.reminder.ReminderIntent
import com.shivavashi.prana.feature.reminder.ReminderViewModel
import com.shivavashi.prana.feature.silence.SilenceAlarm
import com.shivavashi.prana.model.Reminder
import com.shivavashi.prana.model.ReminderRepeat
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.silence.AndroidSilenceAlarm
import com.shivavashi.prana.silence.androidSilenceModule
import com.shivavashi.prana.testing.FakeReminderRepository
import com.shivavashi.prana.testing.FakeVowsRepository
import com.shivavashi.prana.testing.RecordingLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.junit.After
import org.junit.Before
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

/** The reminders' Android side: their alarms, the receivers and the notification. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class ReminderAlarmTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()
    private val alarms get() = shadowOf(context.getSystemService(AlarmManager::class.java))
    private val notificationManager get() = context.getSystemService(NotificationManager::class.java)
    private val shown: List<Notification> get() = shadowOf(notificationManager).allNotifications

    private var now = Instant.parse("2026-12-21T05:00:00-05:00")
    private var zone = TimeZone.of("America/New_York")
    private val six = Reminder(id = 1, isOn = true, time = LocalTime(6, 0))
    private val repository = FakeReminderRepository(six)
    private val vows = FakeVowsRepository()
    private val recorder = RecordingLogger()
    private val appOnScreen = AppOnScreen()

    /** How many of the next alarms can't be set. */
    private var failures = 0
    private lateinit var controller: AndroidReminderController

    @Before
    fun setUp() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        controller = controller()
        startKoin {
            modules(
                commonModule,
                module {
                    single<AppLogger> { recorder }
                    single { controller }
                },
            )
        }
    }

    private fun controller(
        context: Context = this.context,
        from: ReminderRepository = repository,
    ): AndroidReminderController {
        val clock = object : Clock {
            override fun now() = this@ReminderAlarmTest.now
        }
        val timeZone = TimeZoneProvider {
            if (failures > 0) {
                failures--
                error("broken")
            }
            zone
        }
        return AndroidReminderController(context, observe(from), clock, timeZone, recorder, appOnScreen)
    }

    private val today = TodayProvider { now.toLocalDateTime(zone).date }

    private fun observe(from: ReminderRepository = repository) =
        ObserveRemindersUseCase(from, VowUseCases(vows, today), CurrentDay(Clock.System) { zone }, today)

    @After
    fun tearDown() = stopKoin()

    private fun assertAlarmAt(expected: String?) = assertEquals(
        listOfNotNull(expected).map { Instant.parse(it).toEpochMilliseconds() },
        alarms.scheduledAlarms.map { it.triggerAtMs },
    )

    /** What the alarm of reminder 1 sends; fails if nothing was scheduled. */
    private fun pendingAlarm(): PendingIntent = assertNotNull(
        PendingIntent.getBroadcast(
            context,
            1,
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
    fun theModules_bindTheAndroidRemindersAndBellOnceForTheWholeApp() {
        val koin = koinApplication {
            androidContext(context)
            modules(
                androidReminderModule,
                androidSilenceModule,
                module {
                    single { observe() }
                    single<Clock> { Clock.System }
                    single { TimeZoneProvider { zone } }
                    single<AppLogger> { recorder }
                },
            )
        }.koin
        assertSame<Any>(koin.get<AndroidReminderController>(), koin.get<ReminderController>())
        assertSame<Any>(koin.get<AndroidSilenceAlarm>(), koin.get<SilenceAlarm>())
    }

    @Test
    fun schedule_setsOneWakingAlarmForTheNextTime() = runBlocking {
        controller.schedule(six)
        controller.schedule(six.copy(time = LocalTime(7, 30)))
        assertAlarmAt("2026-12-21T07:30:00-05:00")
        val alarm = alarms.scheduledAlarms.single()
        assertEquals(AlarmManager.RTC_WAKEUP, alarm.getType())
        assertTrue(alarm.isAllowWhileIdle)
        assertTrue(pendingAlarm().isImmutable)
    }

    @Test
    fun schedule_isExactOnlyWhenThePhoneAllowsIt() = runBlocking {
        assertTrue(controller.isExact())
        controller.schedule(six)
        assertEquals(0L, alarms.scheduledAlarms.single().windowLengthMs)

        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        assertFalse(controller.isExact())
        controller.schedule(six)
        assertNotEquals(0L, alarms.scheduledAlarms.single().windowLengthMs)
    }

    @Test
    fun allowingExactAlarms_makesThemExactAndKeepsOneThatIsLate() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        controller.schedule(six)
        now = Instant.parse("2026-12-21T06:10:00-05:00")

        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        broadcast(AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED)

        assertAlarmAt("2026-12-21T06:00:00-05:00")
        assertEquals(0L, alarms.scheduledAlarms.single().windowLengthMs)
    }

    @Test
    fun alarm_whileTheAppIsOnScreen_showsNothingAndSetsTheNextOne() = runBlocking {
        RuntimeEnvironment.getApplication().registerActivityLifecycleCallbacks(appOnScreen)
        val page = Robolectric.buildActivity(Activity::class.java).setup()
        now = Instant.parse("2026-12-21T06:00:00-05:00")
        controller.onAlarm(1)
        assertTrue(shown.isEmpty())
        assertAlarmAt("2026-12-22T06:00:00-05:00")

        page.pause().stop()
        now = Instant.parse("2026-12-22T06:00:00-05:00")
        controller.onAlarm(1)
        assertEquals(1, shown.size)
    }

    @Test
    fun cancel_removesTheAlarm() = runBlocking {
        controller.schedule(six)
        controller.cancel(1)
        assertAlarmAt(null)
    }

    @Test
    fun alarm_showsTheReminderAndSetsTomorrows() = runBlocking {
        controller.schedule(six)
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
        repository.saved.value = listOf(six.copy(isOn = false))
        controller.onAlarm(1)
        assertTrue(shown.isEmpty())
        assertAlarmAt(null)
    }

    @Test
    fun eachReminderHasItsOwnAlarmOnItsOwnDays() = runBlocking {
        val sunday = Reminder(id = 2, time = LocalTime(18, 0), days = setOf(DayOfWeek.SUNDAY))
        repository.saved.value = listOf(six, sunday, six.copy(id = 3, isOn = false))
        controller.reschedule()
        assertEquals(
            setOf("2026-12-21T06:00:00-05:00", "2026-12-27T18:00:00-05:00")
                .map { Instant.parse(it).toEpochMilliseconds() }.toSet(),
            alarms.scheduledAlarms.map { it.triggerAtMs }.toSet(),
        )
        controller.cancel(2)
        assertAlarmAt("2026-12-21T06:00:00-05:00")
    }

    @Test
    fun alarm_ofARepeatingReminder_setsTheNextOneOfTheDay() = runBlocking {
        repository.saved.value = listOf(six.copy(repeat = ReminderRepeat(45, until = LocalTime(9, 0))))
        now = Instant.parse("2026-12-21T06:04:00-05:00")
        controller.onAlarm(1)
        assertEquals(1, shown.size)
        assertAlarmAt("2026-12-21T06:45:00-05:00")
    }

    @Test
    fun alarm_heldBackPastTheLastTime_showsNothing() = runBlocking {
        repository.saved.value = listOf(six.copy(repeat = ReminderRepeat(45, until = LocalTime(21, 0))))
        now = Instant.parse("2026-12-21T23:50:00-05:00")
        controller.onAlarm(1)
        assertTrue(shown.isEmpty())
        assertAlarmAt("2026-12-22T06:00:00-05:00")
    }

    @Test
    fun alarm_ofADeletedReminder_doesNothing() = runBlocking {
        controller.onAlarm(99)
        assertTrue(shown.isEmpty())
        assertAlarmAt(null)
    }

    @Test
    fun alarm_forASankalpa_isLeftOutOnceTodayIsDone() = runBlocking {
        val today = LocalDate(2026, 12, 21)
        vows.create(Vow(0, "Morning", "", listOf("Lamp"), 21, today, restartOnMiss = false))
        repository.saved.value = listOf(six.copy(vowId = 1))
        vows.setDone(1, today, position = 0, isDone = true)
        controller.onAlarm(1)
        assertTrue(shown.isEmpty())
        assertAlarmAt("2026-12-21T06:00:00-05:00")

        vows.setDone(1, today, position = 0, isDone = false)
        controller.onAlarm(1)
        assertEquals(
            context.getString(R.string.reminder_vow_title),
            shown.single().extras.getString(Notification.EXTRA_TITLE),
        )
    }

    @Test
    fun alarm_forASankalpaThatIsOver_stops() = runBlocking {
        repository.saved.value = listOf(six.copy(vowId = 1))
        controller.schedule(six)
        controller.reschedule()
        assertAlarmAt(null)
        controller.onAlarm(1)
        assertTrue(shown.isEmpty())
        assertAlarmAt(null)
    }

    @Test
    fun alarm_whenNotAllowed_showsNothingButKeepsGoing() = runBlocking {
        shadowOf(notificationManager).setNotificationsEnabled(false)
        assertFalse(controller.isAllowed())
        controller.onAlarm(1)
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
            ).setName("Reminders").build(),
        )
        assertFalse(controller.isAllowed())
    }

    @Test
    fun alarm_whenTheReminderCannotBeRead_comesAgainALittleLater() = runBlocking {
        val broken = object : ReminderRepository by repository {
            override fun observe(): Flow<List<Reminder>> = flow { awaitCancellation() }
        }
        now = Instant.parse("2026-12-21T06:04:00-05:00")
        withTimeoutOrNull(50.milliseconds) { controller(from = broken).onAlarm(1) }
        assertAlarmAt("2026-12-21T06:19:00-05:00")

        // That one works as usual.
        now = Instant.parse("2026-12-21T06:19:00-05:00")
        controller.onAlarm(1)
        assertEquals(1, shown.size)
        assertAlarmAt("2026-12-22T06:00:00-05:00")
    }

    @Test
    fun alarm_whenShowingItFails_hasSetTheNextOne() = runBlocking {
        val broken = object : ContextWrapper(context) {
            override fun getApplicationContext(): Context = this
            override fun getResources(): Resources = error("no resources")
        }
        now = Instant.parse("2026-12-21T06:04:00-05:00")
        assertFailsWith<IllegalStateException> { controller(broken).onAlarm(1) }
        assertAlarmAt("2026-12-22T06:00:00-05:00")
    }

    /** Runs [test] while the controller follows the reminders, as in the running app. */
    private fun whileInStep(test: suspend () -> Unit) = runBlocking {
        val following = launch(Dispatchers.Unconfined) { controller.keepInStep() }
        test()
        following.cancel()
    }

    @Test
    fun inStep_setsAndRemovesAlarmsAsTheRemindersChange() = whileInStep {
        assertAlarmAt("2026-12-21T06:00:00-05:00")
        repository.save(six.copy(time = LocalTime(7, 30)))
        assertAlarmAt("2026-12-21T07:30:00-05:00")
        repository.save(six.copy(isOn = false))
        assertAlarmAt(null)
        repository.save(six)
        assertAlarmAt("2026-12-21T06:00:00-05:00")
        repository.delete(1)
        assertAlarmAt(null)
    }

    @Test
    fun inStep_aSankalpaThatComesBack_getsItsAlarmBack() = whileInStep {
        repository.saved.value = listOf(six.copy(vowId = 1))
        controller.onAlarm(1)
        assertTrue(shown.isEmpty())
        assertAlarmAt(null)
        // As when a backup is restored.
        vows.create(Vow(0, "Morning", "", listOf("Lamp"), 1, LocalDate(2026, 12, 21), restartOnMiss = false))
        assertAlarmAt("2026-12-21T06:00:00-05:00")
        // Its only day is done, so it is over until that is unticked.
        vows.setDone(1, LocalDate(2026, 12, 21), position = 0, isDone = true)
        assertAlarmAt(null)
        vows.setDone(1, LocalDate(2026, 12, 21), position = 0, isDone = false)
        assertAlarmAt("2026-12-21T06:00:00-05:00")
    }

    @Test
    fun inStep_anAlarmThatIsDueButLate_isNotSkippedByAnotherChange() = whileInStep {
        now = Instant.parse("2026-12-21T06:10:00-05:00")
        repository.save(Reminder(id = 0, isOn = true, time = LocalTime(18, 0)))
        assertEquals(
            setOf("2026-12-21T06:00:00-05:00", "2026-12-21T18:00:00-05:00")
                .map { Instant.parse(it).toEpochMilliseconds() }.toSet(),
            alarms.scheduledAlarms.map { it.triggerAtMs }.toSet(),
        )
    }

    @Test
    fun inStep_anAlarmThatFails_isLoggedAndTheNextChangeIsStillFollowed() = whileInStep {
        failures = 1
        repository.save(six.copy(time = LocalTime(7, 30)))
        assertAlarmAt("2026-12-21T06:00:00-05:00")
        assertEquals("broken", recorder.errors.single()?.message)

        repository.save(six.copy(time = LocalTime(8, 0)))
        assertAlarmAt("2026-12-21T08:00:00-05:00")
    }

    @Test
    fun oneAlarmThatFails_doesNotStopTheOthers() = runBlocking {
        repository.saved.value = listOf(six, six.copy(id = 2, time = LocalTime(18, 0)))
        failures = 1
        controller.reschedule()
        assertAlarmAt("2026-12-21T18:00:00-05:00")

        controller.cancel(2)
        failures = 1
        startNewProcess()
        assertAlarmAt("2026-12-21T18:00:00-05:00")
    }

    @Test
    fun newProcess_anEditAfterAFailure_replacesTheOldTime() = runBlocking {
        controller.schedule(six)
        failures = 1
        controller = controller()
        whileInStep {
            assertAlarmAt("2026-12-21T06:00:00-05:00")
            repository.save(six.copy(time = LocalTime(18, 0)))
            assertAlarmAt("2026-12-21T18:00:00-05:00")
        }
    }

    private fun viewModel() = ReminderViewModel(
        observe(),
        VowUseCases(vows, today),
        SaveReminderUseCase(repository),
        DeleteReminderUseCase(repository),
        controller,
    )

    private fun ReminderViewModel.act(intent: ReminderIntent) {
        onIntent(intent)
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun page_onlySaves_andTheAlarmsFollowWhatIsSaved() {
        repository.saved.value = emptyList()
        val page = viewModel()
        page.act(ReminderIntent.Add(LocalTime(6, 0)))
        assertEquals(listOf(six), repository.saved.value)
        assertAlarmAt(null)

        whileInStep {
            assertAlarmAt("2026-12-21T06:00:00-05:00")
            // The new one is open.
            page.act(ReminderIntent.SetTime(LocalTime(7, 30)))
            assertAlarmAt("2026-12-21T06:00:00-05:00")
            page.act(ReminderIntent.Save)
            assertAlarmAt("2026-12-21T07:30:00-05:00")
            page.act(ReminderIntent.SetOn(six, false))
            assertAlarmAt(null)
            page.act(ReminderIntent.SetOn(six, true))
            assertAlarmAt("2026-12-21T07:30:00-05:00")
            page.act(ReminderIntent.Delete(1))
            assertAlarmAt(null)
        }
    }

    @Test
    fun page_aLateAlarmTurnedOffAndOnAgain_startsAfresh() = whileInStep {
        val page = viewModel()
        now = Instant.parse("2026-12-21T06:10:00-05:00")
        page.act(ReminderIntent.SetOn(six, false))
        page.act(ReminderIntent.SetOn(six, true))
        assertAlarmAt("2026-12-22T06:00:00-05:00")
    }

    /** Follows the reminders as a new process does, which knows of no alarm yet, until it has set them all. */
    private suspend fun startNewProcess() {
        withTimeoutOrNull(50.milliseconds) { controller().keepInStep() }
    }

    @Test
    fun newProcess_anAlarmThatIsDueButLate_isNotSkipped() = runBlocking {
        controller.schedule(six)
        now = Instant.parse("2026-12-21T06:10:00-05:00")
        startNewProcess()
        assertAlarmAt("2026-12-21T06:00:00-05:00")

        // Once it has come, a new process must not bring it again.
        controller.onAlarm(1)
        startNewProcess()
        assertEquals(1, shown.size)
        assertAlarmAt("2026-12-22T06:00:00-05:00")
    }

    @Test
    fun newProcess_keepsTheSecondTryOfAReminderThatCouldNotBeRead() = runBlocking {
        val broken = object : ReminderRepository by repository {
            override fun observe(): Flow<List<Reminder>> = flow { awaitCancellation() }
        }
        now = Instant.parse("2026-12-21T06:04:00-05:00")
        withTimeoutOrNull(50.milliseconds) { controller(from = broken).onAlarm(1) }
        startNewProcess()
        assertAlarmAt("2026-12-21T06:19:00-05:00")
    }

    @Test
    fun newProcess_anAlarmDroppedLongAgo_isSetForItsNextTime() = runBlocking {
        controller.schedule(six)
        now = Instant.parse("2026-12-21T09:00:00-05:00")
        startNewProcess()
        assertAlarmAt("2026-12-22T06:00:00-05:00")
    }

    @Test
    fun newProcess_aReminderTurnedOffAndOnAgain_startsAfresh() = runBlocking {
        controller.schedule(six)
        controller.cancel(1)
        now = Instant.parse("2026-12-21T06:10:00-05:00")
        startNewProcess()
        assertAlarmAt("2026-12-22T06:00:00-05:00")
    }

    @Test
    fun restartUpdateAndClockChanges_setTheAlarmAgain() {
        listOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
        ).forEach { action ->
            runBlocking { controller.cancel(1) }
            broadcast(action)
            assertAlarmAt("2026-12-21T06:00:00-05:00")
        }
    }

    @Test
    fun updateAndClockChange_keepAnAlarmThatIsLate() {
        listOf(Intent.ACTION_MY_PACKAGE_REPLACED, Intent.ACTION_TIME_CHANGED).forEach { action ->
            now = Instant.parse("2026-12-21T05:00:00-05:00")
            controller.schedule(six)
            now = Instant.parse("2026-12-21T06:10:00-05:00")
            broadcast(action)
            assertAlarmAt("2026-12-21T06:00:00-05:00")
        }
    }

    @Test
    fun restart_doesNotMakeUpForAMissedReminder() {
        controller.schedule(six)
        now = Instant.parse("2026-12-21T06:10:00-05:00")
        broadcast(Intent.ACTION_BOOT_COMPLETED)
        assertAlarmAt("2026-12-22T06:00:00-05:00")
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
        repository.saved.value = listOf(six.copy(isOn = false))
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
    fun manifest_receiversAreNotExportedAndTheExactAlarmPermissionIsTheUsersChoice() {
        val info = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_RECEIVERS or PackageManager.GET_PERMISSIONS,
        )
        val ours = info.receivers.orEmpty().filter {
            it.name.startsWith("com.shivavashi.prana.reminder.") || it.name.startsWith("com.shivavashi.prana.silence.")
        }
        assertEquals(3, ours.size)
        assertTrue(ours.none { it.exported })
        val permissions = info.requestedPermissions.orEmpty().toList()
        assertTrue("android.permission.POST_NOTIFICATIONS" in permissions)
        assertTrue("android.permission.RECEIVE_BOOT_COMPLETED" in permissions)
        // For the bell of a silence and the reminders. USE_EXACT_ALARM would be given without asking, but Google Play
        // keeps it for alarm clocks and calendars.
        assertTrue("android.permission.SCHEDULE_EXACT_ALARM" in permissions)
        assertFalse("android.permission.USE_EXACT_ALARM" in permissions)
    }
}
