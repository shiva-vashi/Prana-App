package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.CountChange
import com.shivavashi.prana.model.CountGroup
import com.shivavashi.prana.model.GroupProgress
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

/** Which taps complete a mala or a quarter of one, and which leave the vibration to a goal or a group. */
class CountChangeTest {

    private val start = Instant.fromEpochMilliseconds(0)

    private fun tapTo(after: Int, goal: Int? = null) = CountChange(after - 1, after, goal)

    /** A group of the count 1 with [own] japa and, unless it is 0, the count 2 with [others]. */
    private fun group(target: Int, own: Int, others: Int = 0) = GroupProgress(
        group = CountGroup(1, "Navaratri", null, target, null, start),
        counts = listOf(1L to own, 2L to others).map { (id, done) -> Count(id, "Count $id", done, null, start) },
        done = own + others,
        daysLeft = null,
    )

    @Test
    fun everyTap_completesAtMostAMalaOrAQuarter() {
        val taps = (1..243).map(::tapTo)
        assertEquals(listOf(108, 216), taps.filter { it.completesMala(1, emptyList()) }.map { it.after })
        assertEquals(
            listOf(27, 54, 81, 135, 162, 189, 243),
            taps.filter { it.completesQuarter(1, emptyList()) }.map { it.after },
        )
    }

    @Test
    fun noChangeOrGoingDown_completesNothing() {
        val changes = listOf(CountChange(0, 0, null), CountChange(108, 108, 108), CountChange(108, 107, null))
        (changes + CountChange(27, 26, null)).forEach {
            assertFalse(it.completesMala(1, emptyList()), "$it")
            assertFalse(it.completesQuarter(1, emptyList()), "$it")
        }
    }

    @Test
    fun reachingTheGoal_takesTheVibration_butNotOnceItIsPassed() {
        assertFalse(tapTo(108, goal = 108).completesMala(1, emptyList()))
        assertFalse(tapTo(27, goal = 27).completesQuarter(1, emptyList()))
        listOf(107, 109).forEach { goal ->
            assertTrue(tapTo(108, goal).completesMala(1, emptyList()), "goal $goal")
        }
    }

    @Test
    fun completingAGroup_takesTheVibration_howeverOldOrNewTheGroupIs() {
        // The count's own part of the group's total can be from before this tap, or from after later ones.
        listOf(105, 107, 108, 110).forEach { own ->
            val completed = listOf(group(target = 120, own, others = 12))
            assertFalse(tapTo(108).completesMala(1, completed), "own $own")
            assertTrue(tapTo(216).completesMala(1, completed), "own $own")
            assertFalse(tapTo(27).completesQuarter(1, listOf(group(target = 39, own, others = 12))), "own $own")
        }
    }

    @Test
    fun aGroupWithoutTheCount_changesNothing() {
        assertTrue(tapTo(108).completesMala(3, listOf(group(target = 108, own = 107))))
    }
}
