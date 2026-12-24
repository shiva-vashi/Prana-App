package com.shivavashi.prana

import android.app.Application
import android.content.Intent
import android.net.Uri
import com.shivavashi.prana.feature.counter.groups.IncomingGroupLinks
import com.shivavashi.prana.feature.widget.IncomingShortcuts
import org.junit.After
import org.junit.Before
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** What the app does with the link it is opened with. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class MainActivityTest {

    private val link = "prana://group?n=Navaratri&t=100"
    private val groupLinks = IncomingGroupLinks()

    @Before
    fun setUp() {
        startKoin {
            modules(
                module {
                    single { groupLinks }
                    single { IncomingShortcuts() }
                },
            )
        }
    }

    @After
    fun tearDown() = stopKoin()

    private fun open(flags: Int = 0) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(link)).addFlags(flags)
        Robolectric.buildActivity(MainActivity::class.java, intent).create()
    }

    @Test
    fun aGroupLink_isOffered() {
        open()
        assertEquals(link, groupLinks.pending.value)
    }

    @Test
    fun reopenedFromRecents_theLinkIsNotOfferedAgain() {
        open(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)
        assertNull(groupLinks.pending.value)
    }
}
