package com.shivavashi.prana.silence

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.shivavashi.prana.MainActivity
import com.shivavashi.prana.R
import com.shivavashi.prana.feature.silence.SilenceAlarm
import com.shivavashi.prana.feature.silence.SilenceKeeper
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.bind
import org.koin.dsl.module
import kotlin.time.Instant

/** Binds the Android bell; [com.shivavashi.prana.PranaApplication] adds it to the graph. */
val androidSilenceModule = module {
    single { AndroidSilenceAlarm(androidContext()) } bind SilenceAlarm::class
}

/**
 * The bell on Android. Its sound belongs to a notification, so the phone goes on ringing even if Android
 * stops the app, and mutes it on silent. The app vibrates by itself, because on silent Android would
 * leave a notification's vibration out too.
 */
@Suppress("TooManyFunctions") // one per thing Android needs for a bell
class AndroidSilenceAlarm(context: Context) : SilenceAlarm {

    private val context = context.applicationContext
    private val alarms = this.context.getSystemService(AlarmManager::class.java)
    private val notifications = NotificationManagerCompat.from(this.context)
    private val vibrator: Vibrator = this.context.getSystemService(VibratorManager::class.java).defaultVibrator

    // By name: a channel keeps this address for ever, and an app update can change the number in R.
    private val bell = Uri.parse("android.resource://${this.context.packageName}/raw/silence_bell")
    private var isRinging = false

    /** Only while notifications are off. */
    private var ringing: Job? = null
    private val scope = MainScope()

    override suspend fun isAllowed(): Boolean = notifications.areNotificationsEnabled() &&
        notifications.getNotificationChannelCompat(CHANNEL_ID)?.importance != NotificationManagerCompat.IMPORTANCE_NONE

    override fun isExact(): Boolean = alarms.canScheduleExactAlarms()

    override fun openExactSettings() = try {
        val intent =
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.fromParts("package", context.packageName, null))
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        // Nothing to open; the page already says what to change.
    }

    override suspend fun schedule(at: Instant) {
        val time = at.toEpochMilliseconds()
        try {
            if (isExact()) {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, alarmIntent())
                return
            }
        } catch (_: SecurityException) {
            // The user took the permission back just now.
        }
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, alarmIntent())
    }

    override suspend fun ring() {
        if (isRinging) return
        isRinging = true
        if (isAllowed()) show() else playInApp()
        vibrate()
    }

    override suspend fun stop() {
        alarms.cancel(alarmIntent())
        silence()
    }

    /** Ends the ringing only, as when the user swipes the notification away. */
    fun silence() {
        notifications.cancel(NOTIFICATION_ID)
        ringing?.cancel()
        ringing = null
        if (isRinging) vibrator.cancel()
        isRinging = false
    }

    private fun vibrate() {
        // Long enough for the whole ringing, so it needs no running app. Android lets an app in the
        // background vibrate only for something like an alarm.
        val pairs = (SilenceKeeper.RING_TIME.inWholeMilliseconds / (PULSE_MS + PAUSE_MS)).toInt()
        val timings = LongArray(pairs * 2) { if (it % 2 == 0) PULSE_MS else PAUSE_MS }
        val strengths = IntArray(pairs * 2) { if (it % 2 == 0) VibrationEffect.DEFAULT_AMPLITUDE else 0 }
        val effect = VibrationEffect.createWaveform(timings, strengths, -1)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(effect, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
        }
    }

    @Suppress("MissingPermission") // only called when isAllowed
    private fun show() {
        notifications.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_HIGH)
                .setName(context.getString(R.string.silence_channel_name))
                .setDescription(context.getString(R.string.silence_channel_description))
                .setSound(bell, soundAttributes)
                .setVibrationEnabled(false)
                .build(),
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_reminder)
            .setContentTitle(context.getString(R.string.silence_alarm_title))
            .setContentText(context.getString(R.string.silence_alarm_text))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openAppIntent())
            .setDeleteIntent(receiverIntent(SilenceAlarmReceiver.ACTION_DISMISSED))
            .setTimeoutAfter(SilenceKeeper.RING_TIME.inWholeMilliseconds)
            .setAutoCancel(true)
            .build()
        // Repeats the sound until the notification is gone.
        notification.flags = notification.flags or android.app.Notification.FLAG_INSISTENT
        notifications.notify(NOTIFICATION_ID, notification)
    }

    /**
     * Plays the bell again and again for its minute. It isn't set to loop: Android can pause the app in the
     * background, and a looping sound would then go on until the app is opened.
     */
    private fun playInApp() {
        val ringtone = RingtoneManager.getRingtone(context, bell) ?: return
        ringtone.audioAttributes = soundAttributes
        ringing = scope.launch {
            try {
                withTimeoutOrNull(SilenceKeeper.RING_TIME) {
                    while (true) {
                        if (!ringtone.isPlaying) ringtone.play()
                        delay(REPLAY_CHECK_MS)
                    }
                }
            } finally {
                ringtone.stop()
            }
        }
    }

    private fun alarmIntent() = receiverIntent(SilenceAlarmReceiver.ACTION_RING)

    private fun receiverIntent(action: String): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, SilenceAlarmReceiver::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** The same intent as the launcher's, so an open app comes back on the page it was on. */
    private fun openAppIntent(): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java).setAction(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    companion object {
        const val CHANNEL_ID = "silence_bell"

        /** Reminders use 1. */
        const val NOTIFICATION_ID = 2
        private const val PULSE_MS = 600L
        private const val PAUSE_MS = 1_400L
        private const val REPLAY_CHECK_MS = 250L

        /** Not an alarm's: that would ring aloud on silent. */
        private val soundAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
    }
}
