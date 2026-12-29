package com.shivavashi.prana.feature.settings

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.provider.Settings
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowBuild
import org.robolectric.shadows.ShadowPackageManager
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The Android side of the More page: each action fires the right intent. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class PlatformActionsTest {

    private fun nextIntent(): Intent = shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity

    /** Registers an app that opens https links only, so market links have no handler. */
    private fun ShadowPackageManager.addBrowser() {
        val browser = ComponentName("org.example.browser", "Browser")
        addActivityIfNotPresent(browser)
        addIntentFilterForActivity(
            browser,
            IntentFilter(Intent.ACTION_VIEW).apply {
                addCategory(Intent.CATEGORY_DEFAULT)
                addDataScheme("https")
            },
        )
    }

    private fun withActions(block: (PlatformActions) -> Unit) = runComposeUiTest {
        lateinit var actions: PlatformActions
        setContent { actions = rememberPlatformActions() }
        waitForIdle()
        block(actions)
    }

    @Test
    fun sendEmail_opensMailtoDraftWithSubject() = withActions { actions ->
        val sent = actions.sendEmail("help@example.org", "Prana feedback", "Body text")
        val intent = nextIntent()
        assertTrue(sent)
        assertEquals(Intent.ACTION_SENDTO, intent.action)
        assertEquals("mailto:", intent.dataString)
        assertEquals("Prana feedback", intent.getStringExtra(Intent.EXTRA_SUBJECT))
    }

    @Test
    fun openUrl_viewsTheUrl() = withActions { actions ->
        actions.openUrl(AppInfo.RELEASES_URL)
        val intent = nextIntent()
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals(AppInfo.RELEASES_URL, intent.dataString)
    }

    @Test
    fun openStoreListing_opensMarketLink() = withActions { actions ->
        actions.openStoreListing()
        assertEquals("market://details?id=${AppInfo.PACKAGE}", nextIntent().dataString)
    }

    @Test
    fun openStoreListing_withoutPlayStore_opensTheWebPage() = withActions { actions ->
        shadowOf(RuntimeEnvironment.getApplication()).checkActivities(true)
        shadowOf(RuntimeEnvironment.getApplication().packageManager).addBrowser()
        actions.openStoreListing()
        assertEquals(AppInfo.PLAY_URL, nextIntent().dataString)
    }

    @Test
    fun openLanguageSettings_opensThisAppsLanguages() = withActions { actions ->
        assertTrue(actions.canChooseLanguage)
        actions.openLanguageSettings()
        val intent = nextIntent()
        assertEquals(Settings.ACTION_APP_LOCALE_SETTINGS, intent.action)
        assertEquals("package:${RuntimeEnvironment.getApplication().packageName}", intent.dataString)
    }

    @Test
    @Config(sdk = [32])
    fun canChooseLanguage_notOnAndroid12() = withActions { actions -> assertFalse(actions.canChooseLanguage) }

    @Test
    fun shareText_opensChooserWithText() = withActions { actions ->
        actions.shareText("Try Prana")
        val chooser = nextIntent()
        val send = chooser.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)!!
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        assertEquals("Try Prana", send.getStringExtra(Intent.EXTRA_TEXT))
    }

    @Test
    fun versionAndDevice_areFilledIn() {
        ShadowBuild.setManufacturer("google")
        ShadowBuild.setModel("Pixel 8")
        val context = RuntimeEnvironment.getApplication()
        shadowOf(context.packageManager).getInternalMutablePackageInfo(context.packageName).apply {
            versionName = "1.2.3"
            longVersionCode = 45
        }
        withActions { actions ->
            assertEquals("1.2.3 (45)", actions.appVersion)
            assertEquals("Android 14 · Google Pixel 8", actions.deviceInfo)
        }
    }

    @Test
    fun feedbackBody_includesVersionAndDevice() {
        val fake = object : PlatformActions {
            override val appVersion = "1.0.0 (1)"
            override val deviceInfo = "Android 14 · Google Pixel 8"
            override val downloadUrl = "https://example.org"
            override fun sendEmail(to: String, subject: String, body: String) = true
            override fun openStoreListing() = Unit
            override fun openUrl(url: String) = Unit
            override val canChooseLanguage = true
            override fun openLanguageSettings() = Unit
            override fun shareText(text: String) = Unit
        }
        val body = feedbackBody(
            "App: Prana ${fake.appVersion}\nDevice: ${fake.deviceInfo}\n(You can delete these details before sending.)",
        )
        assertTrue("App: Prana 1.0.0 (1)" in body)
        assertTrue("Device: Android 14 · Google Pixel 8" in body)
    }
}
