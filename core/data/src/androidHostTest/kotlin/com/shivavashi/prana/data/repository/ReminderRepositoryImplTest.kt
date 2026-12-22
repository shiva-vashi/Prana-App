package com.shivavashi.prana.data.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.model.BackupReadResult
import com.shivavashi.prana.model.Reminder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalTime
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs

/** The reminder against the real queries, and that backup and restore leave it alone. */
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
    fun isOffAtSixUntilSaved() = runTest {
        assertEquals(Reminder(isOn = false, time = LocalTime(6, 0)), reminders.observe().first())
    }

    @Test
    fun savesAndReplaces() = runTest {
        listOf(
            Reminder(isOn = true, time = LocalTime(23, 59)),
            Reminder(isOn = false, time = LocalTime(0, 0)),
        ).forEach { reminder ->
            assertEquals(Outcome.Success(Unit), reminders.save(reminder))
            assertEquals(reminder, reminders.observe().first())
        }
    }

    @Test
    fun aStorageFailureIsReported() = runTest {
        driver.execute(null, "DROP TABLE reminderEntity", 0)
        val outcome = assertIs<Outcome.Failure>(reminders.save(Reminder()))
        assertIs<AppError.Storage>(outcome.error)
    }

    @Test
    fun backupLeavesItOutAndRestoreLeavesItAlone() = runTest {
        val backups = BackupRepositoryImpl(database, dispatchers)
        val empty = assertIs<Outcome.Success<ByteArray>>(backups.export()).value
        val mine = Reminder(isOn = true, time = LocalTime(5, 15))
        reminders.save(mine)

        val withReminder = assertIs<Outcome.Success<ByteArray>>(backups.export()).value.decodeToString()
        assertFalse("reminder" in withReminder.lowercase(), withReminder)

        val file = assertIs<BackupReadResult.Ready>(backups.read(empty))
        assertEquals(Outcome.Success(Unit), backups.restore(file.data))
        assertEquals(mine, reminders.observe().first())
    }
}
