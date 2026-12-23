package com.shivavashi.prana.feature.reminder

import com.shivavashi.prana.testing.RecordingLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** How both platforms follow the reminders: an error is logged and never ends it. */
@OptIn(ExperimentalCoroutinesApi::class)
class FollowRemindersTest {

    private val logger = RecordingLogger()

    @Test
    fun aChangeThatFails_isLoggedAndTheNextIsStillFollowed() = runTest {
        val followed = mutableListOf<Int>()
        flowOf(1, 2, 3).follow(logger) { if (it == 2) error("broken") else followed += it }
        assertEquals(listOf(1, 3), followed)
        assertEquals(listOf("broken"), logger.errors.map { it?.message })
    }

    @Test
    fun aFlowThatFails_isLoggedAndStartedAgainALittleLater() = runTest {
        var starts = 0
        val followed = mutableListOf<Int>()
        flow {
            starts++
            emit(starts)
            if (starts < 3) error("broken $starts")
        }.follow(logger) { followed += it }
        assertEquals(listOf(1, 2, 3), followed)
        assertEquals(listOf("broken 1", "broken 2"), logger.errors.map { it?.message })
        // One second, then two: a flow that keeps failing must not keep the phone busy.
        assertEquals(3_000, currentTime)
    }

    @Test
    fun cancellation_isNeitherLoggedNorSwallowed() = runTest {
        assertFailsWith<CancellationException> {
            flowOf(1).follow(logger) { throw CancellationException("stop") }
        }
        assertFailsWith<CancellationException> {
            flow<Int> { throw CancellationException("stop") }.follow(logger) {}
        }
        assertEquals(emptyList(), logger.errors)
    }
}
