@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package com.shivavashi.prana.feature.silence

import com.shivavashi.prana.feature.silence.generated.resources.Res
import com.shivavashi.prana.feature.silence.generated.resources.silence_alarm_text
import com.shivavashi.prana.feature.silence.generated.resources.silence_alarm_title
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import org.jetbrains.compose.resources.getString
import org.koin.dsl.bind
import org.koin.dsl.module
import platform.AVFAudio.AVAudioPlayer
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategorySoloAmbient
import platform.AVFAudio.setActive
import platform.AudioToolbox.AudioServicesPlaySystemSound
import platform.AudioToolbox.kSystemSoundID_Vibrate
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSLibraryDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.Foundation.writeToFile
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusProvisional
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter
import kotlin.coroutines.resume
import kotlin.time.Clock
import kotlin.time.DurationUnit
import kotlin.time.Instant

/** Binds the iOS bell; the iOS entry point adds it to the graph. */
val iosSilenceModule = module {
    single { IosSilenceAlarm(get()) } bind SilenceAlarm::class
}

/**
 * While the app is open it plays the bell itself, and iOS keeps the notification back. Otherwise the
 * notification carries the bell, for the 30 seconds iOS allows. Both follow the silent switch, and then
 * the phone only vibrates.
 */
class IosSilenceAlarm(private val clock: Clock) : SilenceAlarm {

    private val center = UNUserNotificationCenter.currentNotificationCenter()
    private val scope = MainScope()
    private var player: AVAudioPlayer? = null
    private var vibration: Job? = null

    override suspend fun isAllowed(): Boolean = suspendCancellableCoroutine { continuation ->
        center.getNotificationSettingsWithCompletionHandler { settings ->
            val status = settings?.authorizationStatus
            continuation.resume(
                status == UNAuthorizationStatusAuthorized || status == UNAuthorizationStatusProvisional,
            )
        }
    }

    // iOS has no such permission.
    override fun isExact(): Boolean = true

    override fun openExactSettings() = Unit

    override suspend fun schedule(at: Instant) {
        val seconds = (at - clock.now()).toDouble(DurationUnit.SECONDS)
        if (seconds <= 0) return
        bellFile()
        val content = UNMutableNotificationContent().apply {
            setTitle(getString(Res.string.silence_alarm_title))
            setBody(getString(Res.string.silence_alarm_text))
            setSound(UNNotificationSound.soundNamed(BELL))
        }
        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(seconds, repeats = false)
        center.addNotificationRequest(
            UNNotificationRequest.requestWithIdentifier(ID, content, trigger),
            withCompletionHandler = null,
        )
    }

    override suspend fun ring() {
        if (vibration?.isActive == true) return
        // It may have started while the app was closed.
        clearNotification()
        val session = AVAudioSession.sharedInstance()
        session.setCategory(AVAudioSessionCategorySoloAmbient, error = null)
        session.setActive(true, error = null)
        player = AVAudioPlayer(contentsOfURL = NSURL.fileURLWithPath(bellFile()), error = null).apply {
            numberOfLoops = -1
            play()
        }
        vibration = scope.launch {
            while (isActive) {
                AudioServicesPlaySystemSound(kSystemSoundID_Vibrate)
                delay(VIBRATION_GAP_MS)
            }
        }
    }

    override suspend fun stop() {
        clearNotification()
        vibration?.cancel()
        vibration = null
        player?.stop()
        player = null
    }

    private fun clearNotification() {
        center.removePendingNotificationRequestsWithIdentifiers(listOf(ID))
        center.removeDeliveredNotificationsWithIdentifiers(listOf(ID))
    }

    /** The bell, where iOS looks for notification sounds that aren't in the app's bundle. */
    private suspend fun bellFile(): String {
        val library = NSSearchPathForDirectoriesInDomains(NSLibraryDirectory, NSUserDomainMask, true).first()
        val folder = "$library/Sounds"
        val path = "$folder/$BELL"
        val files = NSFileManager.defaultManager
        if (!files.fileExistsAtPath(path)) {
            files.createDirectoryAtPath(folder, withIntermediateDirectories = true, attributes = null, error = null)
            val bytes = Res.readBytes("files/$BELL")
            bytes.usePinned { NSData.create(bytes = it.addressOf(0), length = bytes.size.toULong()) }
                .writeToFile(path, atomically = true)
        }
        return path
    }

    private companion object {
        const val ID = "silence"
        const val BELL = "silence_bell.caf"
        const val VIBRATION_GAP_MS = 2_000L
    }
}
