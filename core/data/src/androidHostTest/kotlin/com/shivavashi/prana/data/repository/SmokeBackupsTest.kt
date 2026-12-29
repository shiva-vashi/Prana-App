package com.shivavashi.prana.data.repository

import com.shivavashi.prana.data.backup.BackupFormat
import com.shivavashi.prana.model.BackupData
import com.shivavashi.prana.model.BackupReadResult
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.VowPast
import com.shivavashi.prana.model.VowRhythm
import com.shivavashi.prana.model.VowStatus
import kotlinx.serialization.json.Json
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** The backup files that the smoke test restores. When the format changes, they must change with it. */
class SmokeBackupsTest {

    private fun file(name: String) = File("../../deployments/emulator/smoke/backups/$name.json").readBytes()

    private fun read(name: String): BackupData = assertIs<BackupReadResult.Ready>(BackupFormat.decode(file(name))).data

    @Test
    fun theyAreAsTheAppWritesThemNow() {
        listOf("empty", "test-data").forEach { name ->
            val written = BackupFormat.encode(read(name)).decodeToString()
            assertEquals(Json.parseToJsonElement(written), Json.parseToJsonElement(file(name).decodeToString()), name)
        }
    }

    @Test
    fun theEmptyOne_hasNothingOfTheUsersAndTheFirstSettings() {
        val empty = read("empty")
        val expected = BackupData(
            createdAt = empty.createdAt,
            counts = emptyList(),
            groups = emptyList(),
            members = emptyList(),
            daily = emptyList(),
            settings = CounterSettings(),
            // Without these, a restore leaves the phone's own.
            breath = assertNotNull(empty.breath),
            shortcuts = assertNotNull(empty.shortcuts),
            widgets = empty.widgets.also { assertTrue(it.isNotEmpty()) },
        )
        assertEquals(expected, empty)
    }

    @Test
    fun theTestData_hasSomethingOfEveryKind() {
        val data = read("test-data")
        listOf(data.counts, data.deletedCounts, data.groups, data.members, data.daily, data.vows, data.silence)
            .forEach { assertTrue(it.isNotEmpty()) }
        assertTrue(data.widgets.isNotEmpty())
        assertNotEquals(CounterSettings(), data.settings)
        assertNotEquals(read("empty").breath, data.breath)
        assertNotEquals(read("empty").shortcuts, data.shortcuts)
        assertNotNull(data.lastCountedId)
        assertTrue(data.lotusCarried != 0L && data.lotusAdded != 0L)
        assertTrue(data.vows.any { it.status == VowStatus.ACTIVE } && data.vows.any { it.status != VowStatus.ACTIVE })
        assertTrue(data.vows.any { it.rhythm is VowRhythm.Weekly } && data.vows.any { it.target != null })
        assertTrue(data.vows.any { it.past != VowPast() })
    }
}
