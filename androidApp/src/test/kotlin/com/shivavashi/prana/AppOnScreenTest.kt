package com.shivavashi.prana

import android.app.Activity
import android.app.Application
import android.os.Bundle
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The app is on screen from the start of its first page to the stop of its last. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class AppOnScreenTest {

    private val onScreen = AppOnScreen()

    @Before
    fun register() = RuntimeEnvironment.getApplication().registerActivityLifecycleCallbacks(onScreen)

    @Test
    fun onlyAStartedPage_isOnScreen() {
        val page = Robolectric.buildActivity(Activity::class.java).create()
        assertFalse(onScreen.isOnScreen)
        page.start().resume()
        assertTrue(onScreen.isOnScreen)
        page.pause()
        assertTrue(onScreen.isOnScreen)
        page.saveInstanceState(Bundle()).stop()
        assertFalse(onScreen.isOnScreen)
        page.destroy()
        assertFalse(onScreen.isOnScreen)
    }

    @Test
    fun goingToAnotherPage_staysOnScreen() {
        val first = Robolectric.buildActivity(Activity::class.java).setup()
        val second = Robolectric.buildActivity(Activity::class.java).setup()
        first.pause().stop()
        assertTrue(onScreen.isOnScreen)
        second.pause().stop()
        assertFalse(onScreen.isOnScreen)
    }
}
