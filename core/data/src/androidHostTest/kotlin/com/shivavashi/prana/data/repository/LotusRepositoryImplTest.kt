package com.shivavashi.prana.data.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.model.BackupReadResult
import com.shivavashi.prana.model.JapaSource
import com.shivavashi.prana.model.Vow
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The lotus's total against the real queries, and that a backup neither loses nor doubles any of it. */
class LotusRepositoryImplTest {

    private val dispatchers = object : DispatcherProvider {
        private val immediate: CoroutineDispatcher = Dispatchers.Unconfined
        override val io = immediate
        override val default = immediate
        override val main = immediate
    }
    private val drivers = mutableListOf<JdbcSqliteDriver>()

    private inner class Phone {
        private val database = PranaDatabase(
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also {
                drivers += it
                PranaDatabase.Schema.create(it)
            },
        )
        val counts = CountsRepositoryImpl(database, dispatchers)
        val vows = VowsRepositoryImpl(database, dispatchers)
        val groups = GroupsRepositoryImpl(database, dispatchers)
        val lotus = LotusRepositoryImpl(database, dispatchers)
        private val backups = BackupRepositoryImpl(database, dispatchers)

        suspend fun total(source: JapaSource = JapaSource.All) = lotus.observeTotalJapa(source).first()

        suspend fun countWith(japa: Int): Long =
            (counts.create("A", null) as Outcome.Success).value.also { counts.adjust(it, japa) }

        suspend fun backup() = (backups.export() as Outcome.Success).value

        suspend fun restore(file: ByteArray) = assertEquals(
            Outcome.Success(Unit),
            backups.restore((backups.read(file) as BackupReadResult.Ready).data),
        )
    }

    @AfterTest
    fun tearDown() = drivers.forEach { it.close() }

    @Test
    fun total_isEmptyAtFirst() = runTest { assertEquals(0L, Phone().total()) }

    @Test
    fun total_keepsDeletedAndResetCountsButFollowsUndo() = runTest {
        val phone = Phone()
        val deleted = phone.countWith(100)
        val kept = phone.countWith(50)
        phone.counts.delete(deleted)
        phone.counts.setDone(kept, 0)
        assertEquals(150L, phone.total())
        phone.counts.adjust(kept, 10)
        phone.counts.adjust(kept, -1)
        assertEquals(159L, phone.total())
    }

    @Test
    fun restore_onANewPhoneKeepsTheTotal() = runTest {
        val old = Phone()
        old.counts.delete(old.countWith(1_000))
        old.countWith(50)

        val new = Phone()
        new.countWith(7) // replaced by the backup
        new.restore(old.backup())
        assertEquals(1_050L, new.total())
    }

    @Test
    fun restore_overAndOverNeverCountsTwice() = runTest {
        val phone = Phone()
        phone.counts.delete(phone.countWith(1_000))
        val kept = phone.countWith(50)
        repeat(3) { phone.restore(phone.backup()) }
        assertEquals(1_050L, phone.total())

        phone.counts.delete(kept)
        phone.restore(phone.backup())
        assertEquals(1_050L, phone.total())
    }

    @Test
    fun daysOfADeletedCountKeptForAVow_areNotCountedTwice() = runTest {
        val phone = Phone()
        val id = phone.countWith(108)
        phone.vows.create(Vow(0, id, "A", "", 108, 21, LocalDate(2026, 12, 1), restartOnMiss = false))
        phone.counts.delete(id)
        val new = Phone()
        new.restore(phone.backup())
        assertEquals(108L, new.total())
    }

    @Test
    fun totals_ofACountAndAGroupKeepDeletedCounts() = runTest {
        val phone = Phone()
        val first = phone.countWith(100)
        val second = phone.countWith(30)
        phone.countWith(7)
        val group = (phone.groups.create("G", null, 1_000, null, setOf(first, second)) as Outcome.Success).value
        phone.counts.delete(second)
        assertEquals(100L, phone.total(JapaSource.OfCount(first)))
        assertEquals(130L, phone.total(JapaSource.OfGroup(group)))
        assertEquals(137L, phone.total())
        assertEquals(0L, phone.total(JapaSource.OfGroup(99)))
    }

    @Test
    fun choice_isKeptUntilARestore() = runTest {
        val phone = Phone()
        assertEquals(JapaSource.All, phone.lotus.observeSource().first())
        listOf(JapaSource.OfCount(3), JapaSource.OfGroup(4), JapaSource.All, JapaSource.OfCount(3)).forEach {
            assertEquals(Outcome.Success(Unit), phone.lotus.choose(it))
            assertEquals(it, phone.lotus.observeSource().first())
        }
        phone.restore(phone.backup())
        assertEquals(JapaSource.All, phone.lotus.observeSource().first())
    }

    @Test
    fun aGroupsVow_keepsItsDaysThroughADeletedCountAndABackup() = runTest {
        val phone = Phone()
        val deleted = phone.countWith(60)
        val kept = phone.countWith(48)
        val group = (phone.groups.create("G", null, 1_000, null, setOf(deleted, kept)) as Outcome.Success).value
        phone.vows.create(Vow(0, 0, "G", "", 108, 21, LocalDate(2026, 12, 1), restartOnMiss = false, groupId = group))
        phone.counts.delete(deleted)
        assertEquals(108, phone.groups.observeDailyTotalsWithDeleted(group).first().single().amount)
        assertEquals(48, phone.groups.observeDailyTotals(group).first().single().amount)

        val new = Phone()
        new.restore(phone.backup())
        assertEquals(108, new.groups.observeDailyTotalsWithDeleted(group).first().single().amount)
        assertEquals(group, new.vows.observeVows().first().single().groupId)
        assertEquals(108L, new.total())
        // Neither a new count nor a new group may take over what was deleted.
        assertEquals(3L, new.countWith(5))
    }

    @Test
    fun aNewGroup_neverTakesTheIdOfADeletedOne() = runTest {
        val phone = Phone()
        val ended = Vow(0, 0, "G", "", 108, 21, LocalDate(2026, 12, 1), restartOnMiss = false, groupId = 9)
        phone.vows.create(ended)
        val new = Phone()
        new.restore(phone.backup())
        assertEquals(Outcome.Success(10L), new.groups.create("New", null, 10, null, emptySet()))
    }
}
