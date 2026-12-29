package com.shivavashi.prana.data.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.model.GroupInput
import com.shivavashi.prana.model.GroupMember
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

/** Real SQLDelight queries for groups and memberships. */
class GroupsRepositoryImplTest {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var counts: CountsRepositoryImpl
    private lateinit var groups: GroupsRepositoryImpl

    @BeforeTest
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        PranaDatabase.Schema.create(driver)
        val db = PranaDatabase(driver)
        // A fixed moment, so a test that crosses midnight still records one day.
        val noon = object : Clock {
            override fun now() = Instant.parse("2026-12-21T12:00:00Z")
        }
        counts = CountsRepositoryImpl(db, testStorage(), noon) { TimeZone.UTC }
        groups = GroupsRepositoryImpl(db, testStorage(), Clock.System)
    }

    @AfterTest
    fun tearDown() = driver.close()

    private suspend fun count(title: String, done: Int): Long {
        val id = (counts.create(title, null) as Outcome.Success).value
        counts.setDone(id, done)
        return id
    }

    @Test
    fun createEnrollsWithFullTotalAndRoundTripsFields() = runTest {
        val a = count("Gayatri", 50)
        val id = (
            groups.create(
                GroupInput("Navaratri", "Family", 1000, LocalDate(2026, 12, 20), setOf(a)),
            ) as Outcome.Success
            ).value
        val group = groups.observeGroups().first().single()
        assertEquals(id, group.id)
        assertEquals("Family", group.description)
        assertEquals(LocalDate(2026, 12, 20), group.targetDate)
        assertEquals(GroupMember(id, a), groups.observeMembers().first().single())
    }

    @Test
    fun aCountCreatedInAGroupIsAMemberFromTheStart() = runTest {
        val g = (groups.create(GroupInput("G", null, 10, null, emptySet())) as Outcome.Success).value
        val id = (counts.create("Gayatri", 108, groupId = g) as Outcome.Success).value
        assertEquals(GroupMember(g, id), groups.observeMembers().first().single())
        assertEquals(108, counts.observeCount(id).first()!!.goal)
    }

    @Test
    fun aCountThatCannotJoinItsGroupIsNotCreatedAtAll() = runTest {
        val g = (groups.create(GroupInput("G", null, 10, null, emptySet())) as Outcome.Success).value
        driver.execute(
            identifier = null,
            sql = "CREATE TRIGGER refuse BEFORE INSERT ON groupMemberEntity " +
                "BEGIN SELECT RAISE(ABORT, 'refused'); END",
            parameters = 0,
        )

        assertIs<Outcome.Failure>(counts.create("Gayatri", null, groupId = g))

        assertTrue(counts.observeCounts().first().isEmpty())
        assertTrue(groups.observeMembers().first().isEmpty())
        // Outside a group it still works, so it was the group that failed.
        assertIs<Outcome.Success<Long>>(counts.create("Gayatri", null))
    }

    @Test
    fun updateAndSetGroupsForCountSyncMembership() = runTest {
        val a = count("A", 5)
        val b = count("B", 7)
        val g1 = (groups.create(GroupInput("G1", null, 10, null, setOf(a))) as Outcome.Success).value
        val g2 = (groups.create(GroupInput("G2", null, 10, null, emptySet())) as Outcome.Success).value
        groups.update(g1, GroupInput("G1", null, 20, null, setOf(b)))
        groups.setGroupsForCount(a, setOf(g2))
        val members = groups.observeMembers().first().map { it.groupId to it.countId }.toSet()
        assertEquals(setOf(g1 to b, g2 to a), members)
        assertEquals(20, groups.observeGroups().first().first { it.id == g1 }.target)
    }

    @Test
    fun resetZeroesCountsAndKeepsThemInTheGroup() = runTest {
        val a = count("A", 30)
        val g = (groups.create(GroupInput("G", null, 10, null, setOf(a))) as Outcome.Success).value
        groups.reset(g)
        assertEquals(0, counts.observeCount(a).first()!!.done)
        assertEquals(GroupMember(g, a), groups.observeMembers().first().single())
    }

    @Test
    fun resetUnlocksFinishedCountsSoTheyCanBeCountedAgain() = runTest {
        val a = (counts.create("A", 10) as Outcome.Success).value
        counts.setDone(a, 10)
        counts.completeReached()
        val g = (groups.create(GroupInput("G", null, 10, null, setOf(a))) as Outcome.Success).value
        assertTrue(counts.observeCount(a).first()!!.isCompleted)

        groups.reset(g)

        val reset = counts.observeCount(a).first()!!
        assertEquals(0, reset.done)
        assertFalse(reset.isCompleted)
        counts.adjust(a, 1)
        assertEquals(1, counts.observeCount(a).first()!!.done)
    }

    @Test
    fun deleteKeepsOrDeletesCounts() = runTest {
        val a = count("A", 1)
        val b = count("B", 1)
        val g1 = (groups.create(GroupInput("G1", null, 10, null, setOf(a))) as Outcome.Success).value
        val g2 = (groups.create(GroupInput("G2", null, 10, null, setOf(b))) as Outcome.Success).value
        groups.delete(g1, deleteCounts = false)
        groups.delete(g2, deleteCounts = true)
        assertEquals(listOf("A"), counts.observeCounts().first().map { it.title })
        assertTrue(groups.observeGroups().first().isEmpty())
        assertTrue(groups.observeMembers().first().isEmpty())
    }

    @Test
    fun deletedCountDropsFromMembersButUndoRestoresIt() = runTest {
        val a = count("A", 3)
        groups.create(GroupInput("G", null, 10, null, setOf(a)))
        val before = counts.observeCount(a).first()!!
        counts.delete(a)
        assertTrue(groups.observeMembers().first().isEmpty())
        counts.restore(before)
        assertEquals(1, groups.observeMembers().first().size)
    }

    @Test
    fun dailyTotalsSumMemberChangesButIgnoreResets() = runTest {
        val a = count("Gayatri", 50)
        val b = count("Hanuman", 0)
        val id = (groups.create(GroupInput("Navaratri", null, 1000, null, setOf(a, b))) as Outcome.Success).value
        counts.adjust(b, 10)
        counts.adjust(b, -2)
        counts.reset(a) // the japa was done all the same
        val days = groups.observeDailyTotals(id).first()
        assertEquals(58, days.single().amount)
    }

    @Test
    fun countsDeletedWithTheirGroup_canBeBroughtBack() = runTest {
        val a = count("A", 3)
        val kept = count("B", 4)
        val id = (groups.create(GroupInput("G", null, 10, null, setOf(a))) as Outcome.Success).value
        groups.delete(id, deleteCounts = true)
        assertEquals(listOf(a), counts.observeDeleted().first().map { it.count.id })
        counts.bringBack(a, "unused")
        assertEquals(setOf(a, kept), counts.observeCounts().first().map { it.id }.toSet())
    }
}
