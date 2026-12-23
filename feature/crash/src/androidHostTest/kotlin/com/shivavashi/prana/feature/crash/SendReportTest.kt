package com.shivavashi.prana.feature.crash

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The email with the report: what is in it, and which app it opens in. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class SendReportTest {

    private val email = ReportEmail("help@example.org", "Crash", "Body text")
    private val report = Uri.parse("content://prana/report.txt")

    @Test
    fun theDraft_hasTheAddressAndTheFile() {
        val draft = draft(email, report)
        assertEquals(Intent.ACTION_SEND, draft.action)
        assertEquals(listOf("help@example.org"), draft.getStringArrayExtra(Intent.EXTRA_EMAIL)!!.toList())
        assertEquals(report, draft.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java))
        assertEquals(report, draft.clipData!!.getItemAt(0).uri)
        assertTrue(draft.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
    }

    /** Registers an app that opens mailto links and takes files, as email apps do. */
    private fun addEmailApp(name: String) {
        val app = ComponentName(name, "Compose")
        shadowOf(RuntimeEnvironment.getApplication().packageManager).apply {
            addActivityIfNotPresent(app)
            addIntentFilterForActivity(
                app,
                IntentFilter(Intent.ACTION_SENDTO).apply {
                    addCategory(Intent.CATEGORY_DEFAULT)
                    addDataScheme("mailto")
                },
            )
            addIntentFilterForActivity(
                app,
                IntentFilter(Intent.ACTION_SEND).apply {
                    addCategory(Intent.CATEGORY_DEFAULT)
                    addDataType("text/plain")
                },
            )
        }
    }

    @Test
    fun itOpensInTheEmailApp_orAChoiceOfThem_orTheShareMenu() {
        val context = RuntimeEnvironment.getApplication()
        val draft = draft(email, report)

        val shared = inEmailApp(context, draft)
        assertEquals(Intent.ACTION_CHOOSER, shared.action)
        assertNull(shared.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)!!.component)

        addEmailApp("org.example.mail")
        assertEquals(ComponentName("org.example.mail", "Compose"), inEmailApp(context, draft).component)

        addEmailApp("org.example.post")
        val choice = inEmailApp(context, draft)
        val drafts = choice.getParcelableArrayExtra(Intent.EXTRA_INITIAL_INTENTS, Intent::class.java)!! +
            choice.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)!!
        assertEquals(setOf("org.example.mail", "org.example.post"), drafts.map { it.component?.packageName }.toSet())
    }
}
