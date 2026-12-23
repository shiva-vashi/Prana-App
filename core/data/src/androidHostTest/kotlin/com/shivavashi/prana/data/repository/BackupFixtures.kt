package com.shivavashi.prana.data.repository

import com.shivavashi.prana.model.BackupData
import com.shivavashi.prana.model.BreathChoices
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.CountGroup
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.CounterViewMode
import com.shivavashi.prana.model.DailyCount
import com.shivavashi.prana.model.GroupMember
import com.shivavashi.prana.model.SilenceSession
import com.shivavashi.prana.model.SortField
import com.shivavashi.prana.model.SortOption
import com.shivavashi.prana.model.ThemeMode
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowStatus
import com.shivavashi.prana.model.WidgetButtons
import kotlinx.datetime.LocalDate
import kotlin.time.Clock
import kotlin.time.Instant

internal val backupClock = object : Clock {
    override fun now() = Instant.parse("2026-12-21T10:00:00Z")
}

/** Every field away from its default, including a finished count and a negative day. */
internal val fullBackup = BackupData(
    createdAt = backupClock.now(),
    counts = listOf(
        Count(
            id = 3,
            title = "गायत्री \"108\"",
            done = 108,
            goal = 108,
            startedAt = Instant.fromEpochMilliseconds(1_000),
            view = CounterViewMode.CLASSIC,
            sound = false,
            haptics = true,
            completedAt = Instant.fromEpochMilliseconds(2_000),
        ),
        Count(id = 7, title = "Hanuman", done = 0, goal = null, startedAt = Instant.fromEpochMilliseconds(3_000)),
    ),
    groups = listOf(
        CountGroup(
            id = 5,
            name = "Navaratri",
            description = "Family",
            target = 1000,
            targetDate = LocalDate(2026, 12, 31),
            createdAt = Instant.fromEpochMilliseconds(4_000),
        ),
        CountGroup(6, "Empty", null, 1, null, Instant.fromEpochMilliseconds(5_000)),
    ),
    members = listOf(GroupMember(5, 3), GroupMember(5, 7)),
    daily = listOf(
        DailyCount(3, LocalDate(2026, 12, 19), 110),
        DailyCount(3, LocalDate(2026, 12, 20), -2),
    ),
    settings = CounterSettings(
        defaultView = CounterViewMode.BIG_MINUS,
        sound = false,
        haptics = false,
        sort = SortOption(SortField.TITLE, descending = false),
        theme = ThemeMode.DARK,
        keepScreenOn = false,
        volumeKeys = true,
        showShortcuts = false,
    ),
    vows = listOf(
        Vow(
            id = 5,
            name = "Morning",
            intention = "",
            actions = listOf("Lamp", "Shloka"),
            lengthDays = 21,
            startDay = LocalDate(2026, 12, 15),
            restartOnMiss = false,
            done = mapOf(LocalDate(2026, 12, 15) to setOf(0, 1), LocalDate(2026, 12, 17) to setOf(1)),
        ),
        Vow(
            id = 2,
            name = "Gayatri",
            intention = "For peace",
            actions = listOf("108 japa"),
            lengthDays = 40,
            startDay = LocalDate(2026, 10, 1),
            restartOnMiss = true,
            status = VowStatus.COMPLETED,
            closedDay = LocalDate(2026, 11, 12),
            keptDays = 40,
            missedDays = 2,
        ),
    ),
    lotusCarried = 5_000,
    lotusAdded = -300,
    silence = listOf(
        SilenceSession(
            4,
            backupClock.now(),
            LocalDate(2026, 12, 21),
            600,
            510,
            thoughts = 9,
            attempts = 5,
            note = "Windy",
        ),
        SilenceSession(
            2,
            Instant.fromEpochMilliseconds(6_000),
            LocalDate(2026, 12, 20),
            300,
            300,
            0,
            0,
            taps = listOf(7, 300),
        ),
    ),
    breath = BreathChoices("OM", boxSeconds = 6, omSeconds = 21, minutes = 0.5),
    lastCountedId = 7,
    shortcuts = listOf("sankalpa:5", "breathe:OM", "count:7", "silence.insights"),
    widgets = listOf(
        WidgetButtons(listOf("LOTUS", "JAPA"), hasHomeShortcuts = false),
        WidgetButtons(emptyList(), hasHomeShortcuts = true),
    ),
)

/**
 * A backup file as the last app with version 8 wrote it, byte for byte once its lines are joined. Never make it with
 * the current code: it stands for the files that people have. It holds [fullBackup].
 */
internal val BACKUP_FILE_VERSION_8 = """
    {"format":"prana-backup","version":8,"createdAt":1797847200000,
    "counts":[
    {"id":3,"title":"गायत्री \"108\"","done":108,"goal":108,"startedAt":1000,"view":"CLASSIC","sound":false,
    "haptics":true,"completedAt":2000},
    {"id":7,"title":"Hanuman","done":0,"goal":null,"startedAt":3000,"view":null,"sound":null,"haptics":null,
    "completedAt":null}],
    "groups":[
    {"id":5,"name":"Navaratri","description":"Family","target":1000,"targetDate":"2026-12-31",
    "createdAt":4000,"collapsed":true},
    {"id":6,"name":"Empty","description":null,"target":1,"targetDate":null,"createdAt":5000,
    "collapsed":false}],
    "members":[
    {"groupId":5,"countId":3,"baseline":0},
    {"groupId":5,"countId":7,"baseline":0}],
    "daily":[
    {"countId":3,"day":"2026-12-19","amount":110},
    {"countId":3,"day":"2026-12-20","amount":-2}],
    "settings":{"defaultView":"BIG_MINUS","sound":false,"haptics":false,"sortField":"TITLE",
    "sortDescending":false,"theme":"DARK","keepScreenOn":false,"volumeKeys":true,"showShortcuts":false},
    "vows":[
    {"id":5,"name":"Morning","intention":"","actions":["Lamp","Shloka"],"lengthDays":21,
    "startDay":"2026-12-15","restartOnMiss":false,"status":"ACTIVE","closedDay":null,"keptDays":0,
    "missedDays":0,"done":[
    {"day":"2026-12-15","actions":[0,1]},
    {"day":"2026-12-17","actions":[1]}]},
    {"id":2,"name":"Gayatri","intention":"For peace","actions":["108 japa"],"lengthDays":40,
    "startDay":"2026-10-01","restartOnMiss":true,"status":"COMPLETED","closedDay":"2026-11-12",
    "keptDays":40,"missedDays":2,"done":[]}],
    "lotusCarried":5000,"lotusAdded":-300,
    "silence":[
    {"id":4,
    "startedAt":1797847200000,"day":"2026-12-21","plannedSeconds":600,"actualSeconds":510,"thoughts":9,
    "attempts":5,"note":"Windy","taps":[]},
    {"id":2,"startedAt":6000,"day":"2026-12-20","plannedSeconds":300,"actualSeconds":300,"thoughts":0,
    "attempts":0,"note":"","taps":[7,300]}],
    "breath":{"pattern":"OM","boxSeconds":6,"omSeconds":21,"minutes":0.5},
    "lastCountedId":7,
    "shortcuts":["sankalpa:5","breathe:OM","count:7","silence.insights"],
    "widgets":[
    {"sections":["LOTUS","JAPA"],"homeShortcuts":false},
    {"sections":[],"homeShortcuts":true}]}
""".trimIndent().replace("\n", "")
