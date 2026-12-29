package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowPast
import com.shivavashi.prana.model.VowRhythm
import com.shivavashi.prana.model.VowStatus
import com.shivavashi.prana.model.VowTarget
import com.shivavashi.prana.model.shortestLength
import com.shivavashi.prana.model.vowProgress
import com.shivavashi.prana.testing.FakeVowsRepository
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Editing a vow: what changes, and what was kept and missed before stays. */
class VowEditTest {

    private val vows = FakeVowsRepository()

    /** A Tuesday. */
    private val start = LocalDate(2026, 12, 1)
    private var today = day(5)
    private val useCases = VowUseCases(vows) { today }

    /** Day 2 was missed. Today, day 5, has the first of two actions. */
    private val vow = Vow(
        id = 1,
        name = "Morning",
        intention = "",
        actions = listOf("Lamp", "Shloka"),
        length = 21,
        startDay = start,
        restartOnMiss = false,
        done = mapOf(day(1) to setOf(0, 1), day(3) to setOf(0, 1), day(4) to setOf(0, 1), day(5) to setOf(0)),
    )
    private val chanting = VowRhythm.Once(VowTarget(100, unit = null))
    private val verses = VowRhythm.Once(VowTarget(100, "verses"))
    private val reading = vow.copy(actions = emptyList(), done = emptyMap(), rhythm = verses)

    private fun day(number: Int) = start.plus(number - 1, DateTimeUnit.DAY)

    private suspend fun edit(before: Vow, origins: List<Int?> = listOf(0, 1), change: Vow.() -> Vow): Vow {
        vows.vows.value = listOf(before)
        assertEquals(Outcome.Success(Unit), useCases.edit(before.change(), origins))
        return vows.vows.value.single()
    }

    private fun Vow.marks(on: LocalDate = today) = vowProgress(this, on).marks

    @Test
    fun newWords_changeNothingElse() = runTest {
        val edited = edit(vow) { copy(name = " Evening ", intention = "Peace", actions = listOf("Diya", "Shloka")) }
        assertEquals(vow.copy(name = "Evening", intention = "Peace", actions = listOf("Diya", "Shloka")), edited)
    }

    @Test
    fun anotherLength_keepsEveryDay_andYesterdayCanStillBeTicked() = runTest {
        val edited = edit(vow) { copy(length = 40) }
        assertEquals(vow.copy(length = 40), edited)
        assertEquals(day(40), vowProgress(edited, today).lastDay)
    }

    @Test
    fun anAddedAction_countsFromTodayOn() = runTest {
        val edited = edit(vow, listOf(0, 1, null)) { copy(actions = actions + "Walk") }
        assertEquals(listOf(true, false, true, true), edited.marks())
        assertEquals(mapOf(day(5) to setOf(0)), edited.done)
        val progress = vowProgress(edited, today)
        assertEquals(listOf(5, 1), listOf(progress.number, progress.missedTurns))
        assertEquals(day(21), progress.lastDay)

        // Today is kept with all three only.
        val withTwo = edited.copy(done = mapOf(day(5) to setOf(0, 1)))
        assertFalse(vowProgress(withTwo, today).isTodayKept)
        assertTrue(vowProgress(withTwo.copy(done = mapOf(day(5) to setOf(0, 1, 2))), today).isTodayKept)
    }

    @Test
    fun aRemovedAction_takesItsTickAlong_andTheOthersKeepTheirs() = runTest {
        val withThree = vow.copy(actions = vow.actions + "Walk", done = mapOf(day(5) to setOf(0, 2)))
        // The empty one is left out, with its place.
        val edited = edit(withThree, listOf(null, 1, 2)) { copy(actions = listOf(" ", "Shloka", "Walk")) }
        assertEquals(listOf("Shloka", "Walk"), edited.actions)
        assertEquals(mapOf(day(5) to setOf(1)), edited.done)
        assertEquals(List(4) { false }, edited.marks())
    }

    @Test
    fun aDayKeptToday_isOpenAgainWithAnotherAction() = runTest {
        val kept = vow.copy(done = vow.done + (day(5) to setOf(0, 1)))
        val edited = edit(kept, listOf(0, 1, null)) { copy(actions = actions + "Walk") }
        assertEquals(4, edited.past.marks.size)
        assertFalse(vowProgress(edited, today).isTodayKept)
    }

    @Test
    fun aSecondEdit_keepsTheResultsOfTheFirst() = runTest {
        val once = edit(vow, listOf(0)) { copy(actions = listOf("Lamp")) }
        assertEquals(listOf(true, false, true, true, true), once.marks())
        today = day(7)
        val twice = edit(once, listOf(null)) { copy(actions = listOf("Walk")) }
        // Day 6 was missed.
        assertEquals(listOf(true, false, true, true, true, false), twice.marks())
        assertEquals(2, vowProgress(twice, today).missedTurns)
        assertEquals(emptyMap(), twice.done)
    }

    @Test
    fun theRestartRule_countsOnlyMissesFromNowOn() = runTest {
        val edited = edit(vow) { copy(restartOnMiss = true) }
        assertEquals(listOf(true, false, true, true), edited.marks())
        assertEquals(0, vowProgress(edited, today).missedTurns)

        // Today passes with one of two.
        val progress = vowProgress(edited, day(6))
        assertEquals(listOf(emptyList<Boolean>(), 1, 1), listOf(progress.marks, progress.missedTurns, progress.number))
        assertEquals(day(26), progress.lastDay)
    }

    @Test
    fun withoutTheRestartRule_theMissesStay() = runTest {
        val edited = edit(vow.copy(restartOnMiss = true)) { copy(restartOnMiss = false) }
        // It started again after day 2.
        assertEquals(listOf(true, true), edited.marks())
        assertEquals(1, vowProgress(edited, today).missedTurns)
    }

    @Test
    fun anotherRhythm_beginsAgain_andKeepsTheEarlierResult() = runTest {
        val weekly = VowRhythm.Weekly(setOf(DayOfWeek.SATURDAY))
        val edited = edit(vow) { copy(rhythm = weekly, length = 8, startDay = today) }
        assertEquals(VowPast(earlierKept = 3, earlierMissed = 1), edited.past)
        assertEquals(emptyMap(), edited.done)
        assertEquals(listOf(0, 1), vowProgress(edited, today).run { listOf(marks.size, number) })

        // Once more, two weeks later, of which none was kept.
        today = day(19)
        val again = edit(edited) { copy(rhythm = VowRhythm.Daily, length = 21, startDay = today) }
        assertEquals(VowPast(earlierKept = 3, earlierMissed = 3), again.past)
    }

    @Test
    fun aLaterFirstDay_beginsAgainThen() = runTest {
        val edited = edit(vow) { copy(startDay = day(10)) }
        assertEquals(VowPast(earlierKept = 3, earlierMissed = 1), edited.past)
        assertFalse(edited.hasStarted(today))
        // Before it starts, everything can change and there is nothing to add.
        val again = edit(edited) { copy(startDay = day(8), rhythm = VowRhythm.Monthly(null), length = 3) }
        assertEquals(edited.copy(startDay = day(8), rhythm = VowRhythm.Monthly(null), length = 3), again)
    }

    @Test
    fun anOpenMonth_keepsWhatWasTickedInIt() = runTest {
        val monthly = vow.copy(rhythm = VowRhythm.Monthly(null), length = 3, done = mapOf(day(2) to setOf(1)))
        val edited = edit(monthly, listOf(1, null)) { copy(actions = listOf("Shloka", "Walk")) }
        assertEquals(mapOf(day(2) to setOf(0)), edited.done)
        assertEquals(LocalDate(2027, 2, 28), vowProgress(edited, today).lastDay)
    }

    @Test
    fun weeks_goOnAfterAnEdit() = runTest {
        val days = setOf(DayOfWeek.TUESDAY, DayOfWeek.FRIDAY)
        val weekly = vow.copy(rhythm = VowRhythm.Weekly(days), length = 3, done = mapOf(day(1) to setOf(0, 1)))
        val edited = edit(weekly, listOf(0)) { copy(actions = listOf("Lamp")) }
        val progress = vowProgress(edited, today)
        assertEquals(listOf(true, false), progress.marks)
        assertEquals(listOf(2, day(18)), listOf(progress.number, progress.lastDay))
        assertEquals(2, edited.shortestLength(today))
    }

    @Test
    fun onceByADate_keepsItsTicks() = runTest {
        val once = vow.copy(rhythm = VowRhythm.Once(), done = mapOf(day(2) to setOf(1)))
        val edited = edit(once, listOf(1, null)) { copy(actions = listOf("Shloka", "Walk"), length = 30) }
        assertEquals(mapOf(day(2) to setOf(0)), edited.done)
        assertEquals(VowPast(), edited.past)
        assertEquals(5, once.shortestLength(today))
    }

    @Test
    fun aNumber_keepsItsTotal_howeverItIsCounted() = runTest {
        val read = reading.copy(amounts = mapOf(day(2) to 30))
        val more = edit(read) { copy(rhythm = VowRhythm.Once(VowTarget(300, "pages")), length = 60) }
        assertEquals(read.copy(rhythm = VowRhythm.Once(VowTarget(300, "pages")), length = 60), more)
        assertEquals(30, edit(read) { copy(rhythm = chanting, startDay = today) }.total)

        val chanted = reading.copy(rhythm = chanting, japa = mapOf(day(2) to 40L, day(3) to -5L, day(5) to 10L))
        assertEquals(mapOf(day(2) to 40, day(5) to 10), edit(chanted) { copy(rhythm = verses) }.amounts)
        // From today on it is counted by itself.
        val later = edit(chanted) { copy(startDay = today) }
        assertEquals(mapOf(day(2) to 40, day(3) to -5), later.amounts)
    }

    /** Of 40 japa on day 2 and 10 today. */
    private suspend fun editedThereAndBack(there: Vow.() -> Vow): Vow {
        vows.recordedJapa = mapOf(day(2) to 40L, day(5) to 10L)
        val chanted = reading.copy(rhythm = chanting, japa = mapOf(day(2) to 40L, day(5) to 10L))
        // It counts no japa by itself then.
        val between = edit(chanted, change = there).copy(japa = emptyMap())
        assertEquals(50, between.total)
        return edit(between) { copy(rhythm = chanting, startDay = today) }
    }

    /** Today's japa is counted by itself again then, so it can't also be among what was added. */
    @Test
    fun aNumberThatCountsJapaAgain_countsTodaysOnlyOnce() = runTest {
        assertEquals(mapOf(day(2) to 40), editedThereAndBack { copy(rhythm = verses) }.amounts)
        assertEquals(mapOf(day(2) to 40), editedThereAndBack { copy(startDay = day(10)) }.amounts)
    }

    @Test
    fun aNumberThatStartsToCountJapa_keepsWhatWasAddedBeyondTodaysJapa() = runTest {
        vows.recordedJapa = mapOf(day(5) to 10L)
        val kept = listOf(30, 10, 4).map { added ->
            edit(reading.copy(amounts = mapOf(day(5) to added))) { copy(rhythm = chanting, startDay = today) }.amounts
        }
        assertEquals(listOf(mapOf(day(5) to 20), emptyMap(), emptyMap()), kept)
    }

    /** An active vow has there the japa whose history was erased. */
    @Test
    fun aNumberThatGoesOnCountingJapa_keepsItsAmounts() = runTest {
        vows.recordedJapa = mapOf(day(5) to 10L)
        val erased = reading.copy(rhythm = chanting, amounts = mapOf(day(5) to 30))
        assertEquals(erased.amounts, edit(erased) { copy(name = "Evening") }.amounts)
    }

    @Test
    fun japaThatCannotBeRead_leavesTheVowAsItIs() = runTest {
        vows.recordedJapa = null
        vows.vows.value = listOf(reading)
        assertIs<Outcome.Failure>(useCases.edit(reading.copy(rhythm = chanting), emptyList()))
        assertEquals(reading, vows.vows.value.single())
        // It isn't needed for any other edit.
        assertEquals("Evening", edit(reading) { copy(name = "Evening") }.name)
    }

    @Test
    fun fromANumberToActions_itBeginsAgainWithoutTheNumber() = runTest {
        val read = reading.copy(amounts = mapOf(day(2) to 30), past = VowPast(earlierKept = 2))
        val edited = edit(read, listOf(null)) {
            copy(actions = listOf("Lamp"), rhythm = VowRhythm.Daily, startDay = today)
        }
        assertEquals(emptyMap(), edited.amounts)
        assertEquals(VowPast(earlierKept = 2), edited.past)
    }

    @Test
    fun aVowUnderWay_neverEndsBeforeToday() {
        assertEquals(5, vow.shortestLength(today))
        assertEquals(1, vow.shortestLength(day(0)))
        val progress = vowProgress(vow.copy(length = 5), today)
        assertEquals(listOf(today, false), listOf(progress.lastDay, progress.isFinished))
    }

    @Test
    fun aClosedOrRemovedVow_staysAsItIs() = runTest {
        val closed = vow.copy(status = VowStatus.ENDED, closedDay = day(4))
        assertEquals(closed, edit(closed) { copy(name = "Evening") })
        vows.vows.value = emptyList()
        assertEquals(Outcome.Success(Unit), useCases.edit(vow, listOf(0, 1)))
        assertTrue(vows.vows.value.isEmpty())
    }

    @Test
    fun anEditedVow_completesWithTheTurnsFromBefore() = runTest {
        val edited = edit(vow.copy(length = 5), listOf(0)) { copy(actions = listOf("Lamp")) }
        today = day(7)
        useCases.settle()
        val closed = vows.vows.value.single()
        assertEquals(edited.id, closed.id)
        assertEquals(
            listOf(VowStatus.COMPLETED, day(5), 4, 1),
            listOf(closed.status, closed.closedDay, closed.keptTurns, closed.missedTurns),
        )
    }
}
