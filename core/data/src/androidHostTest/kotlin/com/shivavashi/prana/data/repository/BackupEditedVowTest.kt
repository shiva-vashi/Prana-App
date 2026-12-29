package com.shivavashi.prana.data.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.model.BackupReadResult
import com.shivavashi.prana.model.BackupRejection
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowPast
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** What a backup file has of a vow that was edited. */
class BackupEditedVowTest {

    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { PranaDatabase.Schema.create(it) }
    private val database = PranaDatabase(driver)
    private val backups = testBackups(database, backupClock)

    @AfterTest
    fun tearDown() = driver.close()

    private val editedVow = Vow(
        id = 1,
        name = "Edited",
        intention = "",
        actions = listOf("Lamp"),
        length = 40,
        startDay = LocalDate(2026, 12, 1),
        restartOnMiss = false,
        past = VowPast(listOf(true, false), 1, resumeDay = LocalDate(2026, 12, 3), earlierKept = 4, earlierMissed = 2),
    )

    @Test
    fun theResultsFromBeforeAnEditSurviveBackupAndRestore() = runTest {
        backups.restore(fullBackup.copy(vows = listOf(editedVow), shortcuts = emptyList()))
        val file = (backups.export() as Outcome.Success).value
        assertEquals(listOf(editedVow), assertIs<BackupReadResult.Ready>(backups.read(file)).data.vows)
        assertEquals(listOf(editedVow), VowsRepositoryImpl(database, testStorage()).observeVows().first())
    }

    @Test
    fun rejectsResultsFromBeforeAnEditThatMakeNoSense() = runTest {
        backups.restore(fullBackup.copy(vows = listOf(editedVow), shortcuts = emptyList()))
        val file = (backups.export() as Outcome.Success).value.decodeToString()
        listOf(
            "\"marks\":\"10\"" to "\"marks\":\"1x\"",
            "\"marks\":\"10\"" to "\"marks\":\"${"1".repeat(41)}\"",
            "\"missed\":1" to "\"missed\":-1",
            "\"earlierKept\":4" to "\"earlierKept\":-4",
            "\"earlierMissed\":2" to "\"earlierMissed\":-2",
            "\"resumeDay\":\"2026-12-03\"" to "\"resumeDay\":null",
            "\"resumeDay\":\"2026-12-03\"" to "\"resumeDay\":\"2026-11-30\"",
        ).forEach { (good, bad) ->
            assertTrue(good in file, good)
            val read = backups.read(file.replace(good, bad).encodeToByteArray())
            assertEquals(BackupReadResult.Rejected(BackupRejection.INVALID), read, bad)
        }
    }
}
