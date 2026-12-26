package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.model.CountGroup
import com.shivavashi.prana.model.DayTotal
import com.shivavashi.prana.model.GroupInput
import com.shivavashi.prana.model.GroupProgress
import com.shivavashi.prana.model.GroupShare
import com.shivavashi.prana.model.MAX_GROUP_DESCRIPTION
import com.shivavashi.prana.model.MAX_GROUP_NAME
import com.shivavashi.prana.model.SharedGroup
import com.shivavashi.prana.testing.FakeClock
import com.shivavashi.prana.testing.FakeCountsRepository
import com.shivavashi.prana.testing.FakeGroupsRepository
import com.shivavashi.prana.testing.FakeSettingsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class GroupUseCasesTest {

    private val counts = FakeCountsRepository()
    private val groups = FakeGroupsRepository(counts)
    private val useCases = GroupUseCases(groups)
    private val today = LocalDate(2026, 11, 27)
    private val clock = FakeClock(today)
    private val currentDay = CurrentDay(clock) { TimeZone.UTC }
    private val progress = ObserveGroupProgressUseCase(counts, groups, currentDay)

    @Test
    fun save_updatesExistingGroupWithTrimmedFields() = runTest {
        val id = (useCases.save(null, GroupInput("Navaratri", null, 1000, null, emptySet())) as Outcome.Success).value
        val updated = useCases.save(id, GroupInput("  Navaratri Sadhana ", "  ", 0, today, emptySet()))
        assertEquals(Outcome.Success(id), updated)
        val group = groups.groups.single()
        assertEquals("Navaratri Sadhana", group.name)
        assertNull(group.description)
        assertEquals(1, group.target)
        assertEquals(today, group.targetDate)
    }

    @Test
    fun save_passesUpdateFailureThrough() = runTest {
        val id = (useCases.save(null, GroupInput("Navaratri", null, 1000, null, emptySet())) as Outcome.Success).value
        groups.failWrites = true
        assertIs<Outcome.Failure>(useCases.save(id, GroupInput("Navaratri", null, 500, null, emptySet())))
    }

    @Test
    fun groups_followTheDateWithoutAnyChangeToThem() = runTest {
        useCases.save(null, GroupInput("Navaratri", null, 100, today.plus(1, DateTimeUnit.DAY), emptySet()))
        val lists = mutableListOf<CountListOverview>()
        val groupsShown = mutableListOf<GroupProgress>()
        backgroundScope.launch {
            ObserveCountListUseCase(counts, groups, FakeSettingsRepository(), currentDay)().toList(lists)
        }
        backgroundScope.launch { progress().collect { groupsShown += it } }
        backgroundScope.launch { currentDay.follow() }
        runCurrent()
        assertEquals(listOf(1, 50), groupsShown.last().let { listOf(it.daysLeft, it.dailyPace) })
        assertEquals(listOf(1), lists.last().groups.map { it.daysLeft })

        clock.time += 1.days
        advanceTimeBy(1.days + 1.minutes)
        assertEquals(listOf(0, 100), groupsShown.last().let { listOf(it.daysLeft, it.dailyPace) })
        assertEquals(listOf(0), lists.last().groups.map { it.daysLeft })

        clock.time += 1.days
        advanceTimeBy(1.days)
        assertTrue(groupsShown.last().isEnded)
        assertEquals(emptyList(), lists.last().groups)
        assertEquals(listOf("Navaratri"), lists.last().completed.map { it.group.name })
    }

    @Test
    fun insights_combineProgressAndDailyTotals() = runTest {
        val id = (useCases.save(null, GroupInput("Navaratri", null, 1000, null, emptySet())) as Outcome.Success).value
        val days = listOf(DayTotal(today, 108))
        groups.dailyTotals.value = mapOf(id to days)
        val insights = ObserveGroupInsightsUseCase(progress, groups)(id).first()
        assertEquals("Navaratri", insights.progress?.group?.name)
        assertEquals(days, insights.days)
        assertNull(ObserveGroupInsightsUseCase(progress, groups)(99).first().progress)
    }

    @Test
    fun link_cutsTextsLongerThanTheDialogTakes() {
        val link = GroupShare.webLink(SharedGroup("n".repeat(61), "s".repeat(200), 1008, null))
        val expected = SharedGroup("n".repeat(MAX_GROUP_NAME), "s".repeat(MAX_GROUP_DESCRIPTION), 1008, null)
        assertEquals(expected, GroupShare.parse(link))
    }

    @Test
    fun link_isReadAlsoWithPunctuationAfterIt() {
        val byDate = SharedGroup("Navaratri", null, 1008, LocalDate(2027, 1, 31))
        listOf(byDate, byDate.copy(targetDate = null)).forEach { group ->
            val link = GroupShare.webLink(group)
            listOf("$link.", "($link)", "\"$link\"", "$link, join us", "$link!").forEach { text ->
                assertEquals(group, GroupShare.parse(text), text)
            }
        }
    }

    @Test
    fun groupLink_isReadWithoutAddingTheGroup() = runTest {
        val link = "prana://group?n=Ekadashi&t=1008"
        assertEquals(GroupLinkResult.New(SharedGroup("Ekadashi", null, 1008, null)), useCases.readLink(link))
        assertEquals(emptyList(), groups.groups)
        useCases.save(null, GroupInput("ekadashi", null, 1000, null, emptySet()))
        assertEquals(GroupLinkResult.AlreadyExists("Ekadashi"), useCases.readLink(link))
    }

    @Test
    fun groupLink_leavesOutWhatTheGroupDialogWouldNotTake() = runTest {
        listOf("%2B12027-01-31", "-0001-01-31", "soon").forEach { date ->
            val expected = GroupLinkResult.New(SharedGroup("Far", null, 1008, targetDate = null))
            assertEquals(expected, useCases.readLink("prana://group?n=Far&t=1008&d=$date"), date)
        }
        assertIs<GroupLinkResult.New>(useCases.readLink("prana://group?n=Big&t=99999999"))
        listOf("100000000", "2147483647", "0", "-5").forEach { target ->
            assertEquals(GroupLinkResult.NotALink, useCases.readLink("prana://group?n=Big&t=$target"), target)
        }
    }

    @Test
    fun dailyPace_ofAHugeTargetDoesNotOverflow() {
        val group = CountGroup(1, "Big", null, Int.MAX_VALUE, today.plus(1, DateTimeUnit.DAY), Instant.DISTANT_PAST)
        assertEquals(1_073_741_824, GroupProgress.of(group, emptyList(), emptyMap(), today).dailyPace)
    }
}
