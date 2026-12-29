package com.shivavashi.prana.feature.crash

import android.app.Application
import android.content.Context
import com.shivavashi.prana.common.logging.DefaultLogger
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowBuild
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock

/** From a crash to the file that an email app is given. FileProvider itself can't be tested on Windows. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class CrashReportFileTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()
    private val handlerBefore = Thread.getDefaultUncaughtExceptionHandler()

    @AfterTest
    fun restoreHandler() = Thread.setDefaultUncaughtExceptionHandler(handlerBefore)

    @Test
    fun theDetails_areTheVersionAndThePhone() {
        ShadowBuild.setManufacturer("google")
        ShadowBuild.setModel("Pixel 8")
        val context = RuntimeEnvironment.getApplication()
        shadowOf(context.packageManager).getInternalMutablePackageInfo(context.packageName).apply {
            versionName = "1.2.3"
            longVersionCode = 45
        }
        assertEquals("Prana 1.2.3 (45)\nAndroid 14 · Google Pixel 8", AndroidCrashReportPlatform(context).details)
    }

    @Test
    fun aCrash_isWrittenToTheFileThatCanBeAttached_andStillReachesAndroid() {
        val reachedAndroid = mutableListOf<Throwable>()
        Thread.setDefaultUncaughtExceptionHandler { _, error -> reachedAndroid += error }
        val reports = CrashReports(AndroidCrashReportPlatform(context), Clock.System, DefaultLogger())
        reports.recordCrashes()

        val crash = IllegalStateException("secret")
        Thread.getDefaultUncaughtExceptionHandler()!!.uncaughtException(Thread.currentThread(), crash)

        assertEquals(listOf<Throwable>(crash), reachedAndroid)
        val attached = crashReportFile(context).readText()
        assertTrue(attached.startsWith("Prana "), attached)
        assertTrue("java.lang.IllegalStateException" in attached, attached)
        assertFalse("secret" in attached, attached)

        reports.delete()
        assertFalse(crashReportFile(context).exists())
    }
}
