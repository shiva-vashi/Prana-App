package com.shivavashi.prana.feature.crash

import android.app.Application
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.common.logging.DefaultLogger
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Clock

/** The question after a crash, and the page with the report. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class CrashReportScreenTest {

    private val files = mutableMapOf<String, String>()
    private val reports = CrashReports(
        object : CrashReportPlatform {
            override val details = "Prana 1.0.0 (1)"
            override fun read(name: String) = files[name]
            override fun write(name: String, text: String) {
                files[name] = text
            }
            override fun delete(name: String) {
                files.remove(name)
            }
        },
        Clock.System,
        DefaultLogger(),
    )
    private val immediate = object : DispatcherProvider {
        override val main: CoroutineDispatcher = Dispatchers.Unconfined
        override val default: CoroutineDispatcher = Dispatchers.Unconfined
        override val io: CoroutineDispatcher = Dispatchers.Unconfined
    }

    private fun viewModel() = CrashReportViewModel(reports, immediate)

    @Test
    fun withoutACrash_nothingIsAsked() = runComposeUiTest {
        val viewModel = viewModel()
        setContent { CrashReportQuestion("help@example.org", onView = {}, viewModel = viewModel) }
        onNodeWithTag(CrashTags.ASK_SEND).assertDoesNotExist()
    }

    @Test
    fun afterACrash_isAskedOnce_andNotNowKeepsTheReport() = runComposeUiTest {
        reports.record(IllegalStateException())
        val viewModel = viewModel()
        setContent { CrashReportQuestion("help@example.org", onView = {}, viewModel = viewModel) }
        onNodeWithText("Prana closed unexpectedly").assertExists()
        onNodeWithTag(CrashTags.ASK_NOT_NOW).performClick()
        onNodeWithTag(CrashTags.ASK_SEND).assertDoesNotExist()
        assertEquals(true, viewModel().report.value?.isAsked)
    }

    @Test
    fun view_leavesForTheReport() = runComposeUiTest {
        reports.record(IllegalStateException())
        val viewModel = viewModel()
        var views = 0
        setContent { CrashReportQuestion("help@example.org", onView = { views++ }, viewModel = viewModel) }
        onNodeWithTag(CrashTags.ASK_VIEW).performClick()
        onNodeWithTag(CrashTags.ASK_VIEW).assertDoesNotExist()
        assertEquals(1, views)
    }

    @Test
    fun thePage_showsTheReport_andDeletesIt() = runComposeUiTest {
        reports.record(IllegalStateException())
        val viewModel = viewModel()
        var backs = 0
        setContent { CrashReportScreen("help@example.org", onBack = { backs++ }, viewModel = viewModel) }
        onNodeWithTag(CrashTags.TEXT).assertTextContains("Prana 1.0.0 (1)", substring = true)
        onNodeWithTag(CrashTags.DELETE).performClick()
        assertEquals(1, backs)
        assertNull(reports.latest.value)
        assertEquals(emptyMap(), files)
    }
}
