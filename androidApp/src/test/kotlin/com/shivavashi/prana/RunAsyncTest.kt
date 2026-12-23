package com.shivavashi.prana

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Looper
import com.shivavashi.prana.common.di.commonModule
import com.shivavashi.prana.common.logging.AppLogger
import com.shivavashi.prana.testing.RecordingLogger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Before
import org.junit.runner.RunWith
import org.koin.core.component.KoinComponent
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** A broadcast whose work goes wrong is logged, always finishes and never closes the app. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class RunAsyncTest {

    private class Receiver(private val work: suspend () -> Unit) :
        BroadcastReceiver(),
        KoinComponent {
        override fun onReceive(context: Context, intent: Intent) = runAsync(work)
    }

    private val recorder = RecordingLogger()
    private var isFinished = false

    @Before
    fun setUp() {
        startKoin { modules(commonModule, module { single<AppLogger> { recorder } }) }
    }

    @After
    fun tearDown() = stopKoin()

    /** Android calls the last receiver of an ordered broadcast once the ones before it have finished. */
    private fun broadcastTo(work: suspend () -> Unit) {
        val context = RuntimeEnvironment.getApplication()
        context.registerReceiver(Receiver(work), IntentFilter(ACTION), Context.RECEIVER_NOT_EXPORTED)
        val last = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                isFinished = true
            }
        }
        context.sendOrderedBroadcast(Intent(ACTION), null, last, null, 0, null, null)
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun workThatSucceeds_finishesQuietly() {
        var isDone = false
        broadcastTo { isDone = true }
        assertTrue(isDone)
        assertTrue(isFinished)
        assertEquals(emptyList(), recorder.errors)
    }

    @Test
    fun workThatFails_isLoggedAndStillFinishes() {
        broadcastTo { error("broken") }
        assertEquals("broken", recorder.errors.single()?.message)
        assertTrue(isFinished)
    }

    @Test
    fun workThatNeverEnds_isStoppedBeforeAndroidComplains() {
        broadcastTo { awaitCancellation() }
        assertFalse(isFinished)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(9))
        assertTrue(isFinished)
        assertEquals(1, recorder.errors.size)
    }

    /** As a stuck database write is: `StorageAccess` never cancels one. */
    @Test
    fun workThatCannotBeCancelled_doesNotHoldUpTheBroadcast() {
        val write = CompletableDeferred<Unit>()
        var isWritten = false
        try {
            broadcastTo {
                withContext(NonCancellable) {
                    write.await()
                    isWritten = true
                }
            }
            assertFalse(isFinished)
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(9))
            assertTrue(isFinished)
            assertFalse(isWritten)
        } finally {
            write.complete(Unit)
            shadowOf(Looper.getMainLooper()).idle()
        }
        assertTrue(isWritten)
        assertEquals(1, recorder.errors.size)
    }

    private companion object {
        const val ACTION = "com.shivavashi.prana.TEST"
    }
}
