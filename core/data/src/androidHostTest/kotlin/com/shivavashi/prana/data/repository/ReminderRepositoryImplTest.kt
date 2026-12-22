package com.shivavashi.prana.data.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.model.BackupReadResult
import com.shivavashi.prana.model.Reminder
import com.shivavashi.prana.model.ReminderRepeat
import com.shivavashi.prana.model.Vow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull

/** The reminders against the real queries, and that backup and restore leave them alone. */
class ReminderRepositoryImplTest {

    private val dispatchers = object : DispatcherProvider {
        override val io = Dispatchers.Unconfined
        override val default = Dispatchers.Unconfined
        override val main = Dispatchers.Unconfined
    }

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: PranaDatabase
    private lateinit var reminders: ReminderRepositoryImpl

    @BeforeTest
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        PranaDatabase.Schema.create(driver)
        database = PranaDatabase(driver)
        reminders = ReminderRepositoryImpl(database, dispatchers)
    }

    @AfterTest
    fun tearDown() = driver.close()

    @Test
    fun startsWithNone() = runTest { assertEquals(emptyList(), reminders.observe().first()) }

    @Test
    fun addsChangesAndDeletes_earliestFirst() = runTest {
        val late = Reminder(isOn = true, time = LocalTime(23, 59), days = setOf(DayOfWeek.MONDAY, DayOfWeek.SUNDAY))
        val early = Reminder(
            isOn = false,
            time = LocalTime(0, 0),
            vowId = 7,
            repeat = ReminderRepeat(45, until = LocalTime(21, 30)),
        )
        assertEquals(Outcome.Success(1L), reminders.save(late))
        assertEquals(Outcome.Success(2L), reminders.save(early))
        assertEquals(listOf(early.copy(id = 2), late.copy(id = 1)), reminders.observe().first())

        val changed = Reminder(2, isOn = true, LocalTime(6, 5), setOf(DayOfWeek.WEDNESDAY), vowId = null)
        assertEquals(Outcome.Success(2L), reminders.save(changed))
        assertEquals(Outcome.Success(Unit), reminders.delete(1))
        assertEquals(listOf(changed), reminders.observe().first())
        // An old alarm can still name a deleted reminder, so its id must not come back.
        reminders.delete(2)
        assertEquals(Outcome.Success(3L), reminders.save(late))
    }

    @Test
    fun aStorageFailureIsReported() = runTest {
        driver.execute(null, "DROP TABLE reminderEntity", 0)
        assertIs<AppError.Storage>(assertIs<Outcome.Failure>(reminders.save(Reminder())).error)
        assertIs<AppError.Storage>(assertIs<Outcome.Failure>(reminders.delete(1)).error)
    }

    private val backups by lazy { BackupRepositoryImpl(database, dispatchers) }

    private suspend fun export() = assertIs<Outcome.Success<ByteArray>>(backups.export()).value

    private suspend fun restore(file: ByteArray) =
        assertEquals(Outcome.Success(Unit), backups.restore(assertIs<BackupReadResult.Ready>(backups.read(file)).data))

    @Test
    fun backupLeavesThemOutAndRestoreLeavesThemAlone() = runTest {
        val empty = export()
        reminders.save(Reminder(isOn = true, time = LocalTime(5, 15)))
        val mine = reminders.observe().first()
        val withReminder = export().decodeToString()
        assertFalse("reminder" in withReminder.lowercase(), withReminder)
        restore(empty)
        assertEquals(mine, reminders.observe().first())
    }

    @Test
    fun restore_keepsAReminderOnlyWithTheSameSankalpa() = runTest {
        val vows = VowsRepositoryImpl(database, dispatchers)
        val vow = Vow(0, "Morning", "", listOf("Lamp"), 40, LocalDate(2026, 12, 1), restartOnMiss = false)
        vows.create(vow)
        reminders.save(Reminder(vowId = 1))
        val mine = export()
        restore(mine)
        assertEquals(1L, reminders.observe().first().single().vowId)

        // Another phone's file, in which vow 1 is a different one.
        restore(mine.decodeToString().replace("2026-12-01", "2026-11-01").encodeToByteArray())
        assertNull(reminders.observe().first().single().vowId)
    }
}
