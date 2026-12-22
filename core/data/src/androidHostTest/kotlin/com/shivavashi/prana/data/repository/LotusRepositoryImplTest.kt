package com.shivavashi.prana.data.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.model.BackupReadResult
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
        private val lotus = LotusRepositoryImpl(database, dispatchers)
        private val backups = BackupRepositoryImpl(database, dispatchers)

        suspend fun total() = lotus.observeTotalJapa().first()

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
}
