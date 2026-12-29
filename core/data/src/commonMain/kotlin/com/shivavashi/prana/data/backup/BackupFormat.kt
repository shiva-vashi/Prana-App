package com.shivavashi.prana.data.backup

import com.shivavashi.prana.data.repository.RhythmColumns
import com.shivavashi.prana.data.repository.RhythmName
import com.shivavashi.prana.data.repository.actionsFrom
import com.shivavashi.prana.data.repository.marksOf
import com.shivavashi.prana.data.repository.storedActions
import com.shivavashi.prana.data.repository.toColumns
import com.shivavashi.prana.data.repository.toMarks
import com.shivavashi.prana.model.BackupData
import com.shivavashi.prana.model.BackupReadResult
import com.shivavashi.prana.model.BackupRejection
import com.shivavashi.prana.model.BreathChoices
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.CountGroup
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.CounterViewMode
import com.shivavashi.prana.model.DailyCount
import com.shivavashi.prana.model.DeletedCount
import com.shivavashi.prana.model.GroupMember
import com.shivavashi.prana.model.MAX_BACKUP_BYTES
import com.shivavashi.prana.model.MAX_BACKUP_WIDGETS
import com.shivavashi.prana.model.MAX_GROUP_TARGET
import com.shivavashi.prana.model.MAX_SHORTCUTS
import com.shivavashi.prana.model.MAX_SILENCE_COUNT
import com.shivavashi.prana.model.MAX_SILENCE_MINUTES
import com.shivavashi.prana.model.MAX_VOW_ACTIONS
import com.shivavashi.prana.model.ShortcutTarget
import com.shivavashi.prana.model.SilenceSession
import com.shivavashi.prana.model.SortField
import com.shivavashi.prana.model.SortOption
import com.shivavashi.prana.model.ThemeMode
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowPast
import com.shivavashi.prana.model.VowRhythm
import com.shivavashi.prana.model.VowStatus
import com.shivavashi.prana.model.WidgetButtons
import com.shivavashi.prana.model.isGroupTargetDate
import com.shivavashi.prana.model.turnCount
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.time.Instant

/**
 * The backup file: UTF-8 JSON, described in docs/guides/data-models.md. It has
 * its own classes so a database change can't silently change the file. Raise
 * [VERSION] when the file's shape changes, and keep reading the older versions.
 */
internal object BackupFormat {
    /**
     * 2 added `vows` and `lotusCarried`, 3 added `lotusAdded`, 4 made `vows` lists of actions ([BackupVow]),
     * 5 added `silence`, 6 added `breath` and `lastCountedId`, 7 added `shortcuts`,
     * 8 added `widgets`, 9 left out `collapsed` of `groups` and `baseline` of `members` ([BackupCollapsibleGroup]),
     * 10 added `showEyesClosed` to `settings`, 11 added `homeShortcutsAt` to `widgets`,
     * 12 added the rhythm, target and amounts of a [BackupVow],
     * 13 added `deletedCounts`, with their days and memberships, and the days of count 0,
     * 14 added the `past` of a [BackupVow].
     */
    const val VERSION = 14
    private const val FIRST_WITH_ACTIONS = 4
    private const val FIRST_WITH_CURRENT_GROUPS = 9
    private const val MARKER = "prana-backup"

    private val strict = Json { encodeDefaults = true }

    // Only for the header, so a newer file is recognised before its new fields are rejected.
    private val lenient = Json { ignoreUnknownKeys = true }

    fun encode(data: BackupData): ByteArray =
        strict.encodeToString(currentGroups(BackupVow.serializer()), data.toFile()).encodeToByteArray()

    /** Treats [bytes] as untrusted: anything unexpected is a rejection, never an exception. */
    fun decode(bytes: ByteArray): BackupReadResult {
        if (bytes.size > MAX_BACKUP_BYTES) return rejected(BackupRejection.TOO_LARGE)
        // SerializationException is an IllegalArgumentException, as are bad dates, enums and UTF-8.
        return try {
            val text = bytes.decodeToString(throwOnInvalidSequence = true)
            val header = lenient.decodeFromString(BackupHeader.serializer(), text)
            when {
                header.format != MARKER || header.version < 1 -> rejected(BackupRejection.INVALID)
                header.version > VERSION -> rejected(BackupRejection.NEWER_VERSION)
                header.version < FIRST_WITH_ACTIONS -> {
                    val file = strict.decodeFromString(collapsibleGroups(BackupJapaVow.serializer()), text)
                    BackupReadResult.Ready(file.withCurrentGroups().withActions().toData())
                }
                header.version < FIRST_WITH_CURRENT_GROUPS -> {
                    val file = strict.decodeFromString(collapsibleGroups(BackupVow.serializer()), text)
                    BackupReadResult.Ready(file.withCurrentGroups().toData())
                }
                else -> {
                    val file = strict.decodeFromString(currentGroups(BackupVow.serializer()), text)
                    BackupReadResult.Ready(file.toData())
                }
            }
        } catch (_: IllegalArgumentException) {
            rejected(BackupRejection.INVALID)
        } catch (_: CharacterCodingException) {
            rejected(BackupRejection.INVALID)
        }
    }

    fun <V> currentGroups(vows: KSerializer<V>) =
        BackupFile.serializer(vows, BackupGroup.serializer(), BackupMember.serializer())

    fun <V> collapsibleGroups(vows: KSerializer<V>) =
        BackupFile.serializer(vows, BackupCollapsibleGroup.serializer(), BackupBaselineMember.serializer())

    fun rejected(reason: BackupRejection) = BackupReadResult.Rejected(reason)

    fun BackupData.toFile() = BackupFile(
        format = MARKER,
        version = VERSION,
        createdAt = createdAt.toEpochMilliseconds(),
        counts = counts.map { it.toFile() },
        groups = groups.map {
            BackupGroup(
                id = it.id,
                name = it.name,
                description = it.description,
                target = it.target,
                targetDate = it.targetDate?.toString(),
                createdAt = it.createdAt.toEpochMilliseconds(),
            )
        },
        members = members.map { BackupMember(it.groupId, it.countId) },
        daily = daily.map { BackupDay(it.countId, it.day.toString(), it.amount) },
        settings = BackupSettings(
            defaultView = settings.defaultView.name,
            sound = settings.sound,
            haptics = settings.haptics,
            sortField = settings.sort.field.name,
            sortDescending = settings.sort.descending,
            theme = settings.theme.name,
            keepScreenOn = settings.keepScreenOn,
            showShortcuts = settings.showShortcuts,
            showEyesClosed = settings.showEyesClosed,
        ),
        vows = vows.map { it.toFile() },
        lotusCarried = lotusCarried,
        lotusAdded = lotusAdded,
        silence = silence.map { it.toFile() },
        breath = breath?.let { BackupBreath(it.pattern, it.boxSeconds, it.omSeconds, it.minutes) },
        lastCountedId = lastCountedId,
        shortcuts = shortcuts,
        widgets = widgets.map { BackupWidget(it.sections, it.hasHomeShortcuts, it.homeShortcutsAt) },
        deletedCounts = deletedCounts.map {
            BackupDeletedCount(it.count.toFile(), it.deletedAt?.toEpochMilliseconds())
        },
    )

    fun SilenceSession.toFile() = BackupSilence(
        id = id,
        startedAt = startedAt.toEpochMilliseconds(),
        day = day.toString(),
        plannedSeconds = plannedSeconds,
        actualSeconds = checkNotNull(actualSeconds),
        thoughts = checkNotNull(thoughts),
        attempts = checkNotNull(attempts),
        note = note,
        taps = taps,
    )

    fun Vow.toFile(columns: RhythmColumns = rhythm.toColumns()) = BackupVow(
        id = id,
        name = name,
        intention = intention,
        actions = storedActions,
        lengthDays = length,
        startDay = startDay.toString(),
        restartOnMiss = restartOnMiss,
        status = status.name,
        closedDay = closedDay?.toString(),
        keptDays = keptTurns,
        missedDays = missedTurns,
        done = done.map { (day, positions) -> BackupVowDay(day.toString(), positions.toList()) },
        rhythm = columns.name.name,
        weekdays = columns.weekdays.map { it.isoDayNumber },
        monthDay = columns.monthDay,
        target = columns.target,
        countsJapa = columns.countsJapa,
        amounts = amounts.map { (day, amount) -> BackupVowAmount(day.toString(), amount) },
        past = past.takeIf { it != VowPast() }?.toFile(),
    )

    fun CurrentGroupsFile<BackupVow>.toData(): BackupData {
        val countIds = counts.map { it.id }.requireUnique()
        val allCountIds = (counts + deletedCounts.map { it.count }).map { it.id }.requireUnique()
        val groupIds = groups.map { it.id }.requireUnique()
        members.map { it.groupId to it.countId }.requireUnique()
        daily.map { it.countId to it.day }.requireUnique()
        // A sum of net changes, so it can be negative.
        require(lotusCarried in -MAX_JAPA..MAX_JAPA)
        require(lotusAdded in -MAX_LOTUS_ADDED..MAX_LOTUS_ADDED)
        vows.map { it.id }.requireUnique()
        silence.map { it.id }.requireUnique()
        require(members.all { it.groupId in groupIds && it.countId in allCountIds })
        require(daily.all { it.countId in allCountIds || it.countId == NO_COUNT })
        require(lastCountedId == null || lastCountedId in countIds)
        shortcuts?.requireUnique()
        require(shortcuts == null || shortcuts.size <= MAX_SHORTCUTS && shortcuts.all(SHORTCUT_NAME::matches))
        require(widgets.size <= MAX_BACKUP_WIDGETS)
        return BackupData(
            createdAt = instant(createdAt),
            counts = counts.map { it.toDomain() },
            groups = groups.map { it.toDomain() },
            members = members.map { GroupMember(it.groupId, it.countId) },
            // A day's amount is a net change, so it can be negative.
            daily = daily.map { DailyCount(it.countId, date(it.day), it.amount) },
            settings = CounterSettings(
                defaultView = CounterViewMode.valueOf(settings.defaultView),
                sound = settings.sound,
                haptics = settings.haptics,
                sort = SortOption(SortField.valueOf(settings.sortField), settings.sortDescending),
                theme = ThemeMode.valueOf(settings.theme),
                keepScreenOn = settings.keepScreenOn,
                showShortcuts = settings.showShortcuts,
                showEyesClosed = settings.showEyesClosed,
            ),
            vows = vows.map { it.toDomain() },
            lotusCarried = lotusCarried,
            lotusAdded = lotusAdded,
            silence = silence.map { it.toDomain() },
            breath = breath?.toDomain(),
            lastCountedId = lastCountedId,
            shortcuts = shortcuts?.withoutDeleted(countIds, groupIds, vows.map { it.id }.toSet()),
            widgets = widgets.map { it.toDomain() },
            deletedCounts = deletedCounts.map { DeletedCount(it.count.toDomain(), it.deletedAt?.let(::instant)) },
        )
    }

    /** A new count, group or vow could get the id of a deleted one, and its shortcut with it. */
    fun List<String>.withoutDeleted(counts: Set<Long>, groups: Set<Long>, vows: Set<Long>) = filter { id ->
        ShortcutTarget.entries.all { target ->
            val existing = when (target) {
                ShortcutTarget.COUNT, ShortcutTarget.COUNT_INSIGHTS -> counts
                ShortcutTarget.GROUP, ShortcutTarget.GROUP_INSIGHTS -> groups
                ShortcutTarget.VOW -> vows
            }
            target.thingIn(id)?.let(existing::contains) ?: true
        }
    }

    fun BackupCount.toDomain(): Count {
        require(id in 1..MAX_ID && title.length <= MAX_TEXT && done >= 0 && (goal == null || goal >= 0))
        return Count(
            id = id,
            title = title,
            done = done,
            goal = goal,
            startedAt = instant(startedAt),
            view = view?.let(CounterViewMode::valueOf),
            sound = sound,
            haptics = haptics,
            completedAt = completedAt?.let(::instant),
        )
    }

    fun BackupGroup.toDomain(): CountGroup {
        require(id in 1..MAX_ID && name.length <= MAX_TEXT && (description?.length ?: 0) <= MAX_TEXT && target >= 0)
        return CountGroup(
            id = id,
            name = name,
            description = description,
            target = target,
            // A link could once set a year that the file's dates can't hold. Such a backup still restores.
            targetDate = targetDate?.let(LocalDate::parse)?.takeIf { it.isGroupTargetDate },
            createdAt = instant(createdAt),
        )
    }

    fun BackupVow.toDomain(): Vow {
        require(id in 1..MAX_ID && name.length <= MAX_TEXT && intention.length <= MAX_TEXT)
        require(actions.size in 1..MAX_VOW_ACTIONS && actions.all { it.isNotBlank() && it.length <= MAX_TEXT })
        done.map { it.day }.requireUnique()
        require(done.all { it.actions.isNotEmpty() && it.actions.requireUnique().all(actions.indices::contains) })
        val vowStatus = VowStatus.valueOf(status)
        require((vowStatus == VowStatus.ACTIVE) == (closedDay == null))
        val rhythm = rhythm()
        val vow = Vow(
            id = id,
            name = name,
            intention = intention,
            actions = rhythm.actionsFrom(actions),
            length = lengthDays,
            startDay = date(startDay),
            restartOnMiss = restartOnMiss,
            status = vowStatus,
            closedDay = closedDay?.let(::date),
            keptTurns = keptDays,
            missedTurns = missedDays,
            done = done.associate { date(it.day) to it.actions.toSet() },
            rhythm = rhythm,
            amounts = amounts(),
            past = past?.toDomain() ?: VowPast(),
        )
        require(vow.past.marks.size <= vow.turnCount && vow.past.resumeDay.let { it == null || it >= vow.startDay })
        require(lengthDays in 1..vow.rhythm.maxLength && keptDays in 0..vow.turnCount && missedDays >= 0)
        return vow
    }

    /** Those of japa are net changes, so they can be negative. */
    fun BackupVow.amounts(): Map<LocalDate, Int> {
        amounts.map { it.day }.requireUnique()
        require(amounts.isEmpty() || target != null)
        require(countsJapa || amounts.all { it.amount in 0..MAX_GROUP_TARGET })
        return amounts.associate { date(it.day) to it.amount }
    }

    fun BackupSilence.toDomain(): SilenceSession {
        require(id in 1..MAX_ID && note.length <= MAX_TEXT)
        require(plannedSeconds in 1..MAX_SILENCE_MINUTES * SECONDS_PER_MINUTE && actualSeconds in 1..plannedSeconds)
        require(thoughts in 0..MAX_SILENCE_COUNT && attempts in 0..MAX_SILENCE_COUNT)
        require(taps.size <= MAX_SILENCE_COUNT && taps.all { it in 0..plannedSeconds })
        return SilenceSession(
            id = id,
            startedAt = instant(startedAt),
            day = date(day),
            plannedSeconds = plannedSeconds,
            actualSeconds = actualSeconds,
            thoughts = thoughts,
            attempts = attempts,
            note = note,
            taps = taps,
        )
    }

    /** The Breathe page knows the rhythms and falls back to its usual one, so any name is fine here. */
    fun BackupBreath.toDomain(): BreathChoices {
        require(pattern.length <= MAX_TEXT && boxSeconds in 1..MAX_BREATH && omSeconds in 1..MAX_BREATH)
        require(minutes > 0 && minutes <= MAX_BREATH)
        return BreathChoices(pattern, boxSeconds, omSeconds, minutes)
    }

    /** The widget leaves out a name that it doesn't know, so any will do, like the ids of Home's shortcuts. */
    fun BackupWidget.toDomain(): WidgetButtons {
        require(homeShortcuts || sections.isNotEmpty())
        require(sections.size <= MAX_SECTIONS && sections.requireUnique().all(SHORTCUT_NAME::matches))
        require(homeShortcutsAt in 0..(if (homeShortcuts) sections.size else 0))
        return WidgetButtons(sections, homeShortcuts, homeShortcutsAt)
    }

    fun <T> List<T>.requireUnique(): Set<T> = toSet().also { require(it.size == size) }

    fun instant(millis: Long): Instant {
        require(millis in 0..MAX_MILLIS)
        return Instant.fromEpochMilliseconds(millis)
    }

    fun date(text: String): LocalDate {
        require(text.length == DATE_LENGTH)
        return LocalDate.parse(text)
    }

    /** Has the days of counts that are gone for good. */
    private const val NO_COUNT = 0L

    // Far above anything real, and leaves the database room to number new rows.
    private const val MAX_ID = 1_000_000_000_000L

    // More than anyone can chant.
    private const val MAX_JAPA = 1_000_000_000_000L

    // What brings any recorded total to any the user may type in.
    private const val MAX_LOTUS_ADDED = 2 * MAX_JAPA

    // 9999-12-31T23:59:59.999Z
    private const val MAX_MILLIS = 253_402_300_799_999L
    private const val MAX_TEXT = 10_000
    private const val DATE_LENGTH = 10

    // The Breathe page takes two digits for its seconds and minutes.
    private const val MAX_BREATH = 99
    private const val SECONDS_PER_MINUTE = 60

    // More than the app will ever have.
    private const val MAX_SECTIONS = 50

    // Not only the known ones: a shortcut or a section can go away in a later version.
    private val SHORTCUT_NAME = Regex("[A-Za-z0-9.:_-]{1,100}")
}

fun Count.toFile() = BackupCount(
    id = id,
    title = title,
    done = done,
    goal = goal,
    startedAt = startedAt.toEpochMilliseconds(),
    view = view?.name,
    sound = sound,
    haptics = haptics,
    completedAt = completedAt?.toEpochMilliseconds(),
)

/** Only for saved sessions, which have every answer. */

@Serializable
private data class BackupHeader(val format: String, val version: Int)

/** Vows, groups and memberships had another shape in older files, so [V], [G] and [M] are what a version has. */
@Serializable
data class BackupFile<V, G, M>(
    val format: String,
    val version: Int,
    val createdAt: Long,
    val counts: List<BackupCount>,
    val groups: List<G>,
    val members: List<M>,
    val daily: List<BackupDay>,
    val settings: BackupSettings,
    // Defaults, because older files don't have them.
    val vows: List<V> = emptyList(),
    val lotusCarried: Long = 0,
    val lotusAdded: Long = 0,
    val silence: List<BackupSilence> = emptyList(),
    val breath: BackupBreath? = null,
    val lastCountedId: Long? = null,
    val shortcuts: List<String>? = null,
    val widgets: List<BackupWidget> = emptyList(),
    val deletedCounts: List<BackupDeletedCount> = emptyList(),
)

/** A file with the groups and memberships of today. */
typealias CurrentGroupsFile<V> = BackupFile<V, BackupGroup, BackupMember>

@Serializable
data class BackupCount(
    val id: Long,
    val title: String,
    val done: Int,
    val goal: Int?,
    val startedAt: Long,
    val view: String?,
    val sound: Boolean?,
    val haptics: Boolean?,
    val completedAt: Long?,
)

/** Without [deletedAt] the count was deleted before names were kept, and has none. */
@Serializable
data class BackupDeletedCount(val count: BackupCount, val deletedAt: Long?)

@Serializable
data class BackupGroup(
    val id: Long,
    val name: String,
    val description: String?,
    val target: Int,
    val targetDate: String?,
    val createdAt: Long,
)

@Serializable
data class BackupMember(val groupId: Long, val countId: Long)

@Serializable
data class BackupDay(val countId: Long, val day: String, val amount: Int)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class BackupSettings(
    val defaultView: String,
    val sound: Boolean,
    val haptics: Boolean,
    val sortField: String,
    val sortDescending: Boolean,
    val theme: String,
    // Defaults, because files saved before these settings existed don't have them.
    val keepScreenOn: Boolean = true,
    /** A removed setting. Never written, but accepted so that files that have it still restore. */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val volumeKeys: Boolean = false,
    val showShortcuts: Boolean = true,
    val showEyesClosed: Boolean = true,
)

@Serializable
data class BackupVow(
    val id: Long,
    val name: String,
    val intention: String,
    val actions: List<String>,
    val lengthDays: Int,
    val startDay: String,
    val restartOnMiss: Boolean,
    val status: String,
    val closedDay: String?,
    val keptDays: Int,
    val missedDays: Int,
    /** Only days with at least one ticked action. */
    val done: List<BackupVowDay>,
    // Defaults, because every vow was daily before version 12.
    val rhythm: String = RhythmName.DAILY.name,
    /** 1 is Monday. Only for a weekly one. */
    val weekdays: List<Int> = emptyList(),
    val monthDay: Int? = null,
    val target: Int? = null,
    val countsJapa: Boolean = false,
    /** What was added towards the target. For an active vow that counts japa, only what `daily` doesn't have. */
    val amounts: List<BackupVowAmount> = emptyList(),
    /** The results from before it was edited. Missing before version 14. */
    val past: BackupVowPast? = null,
)

/** [marks] has 1 for each kept turn and 0 for each missed one. See [VowPast]. */
@Serializable
data class BackupVowPast(
    val marks: String,
    val missed: Int,
    val resumeDay: String?,
    val earlierKept: Int,
    val earlierMissed: Int,
)

fun VowPast.toFile() = BackupVowPast(marks.toMarks(), missedTurns, resumeDay?.toString(), earlierKept, earlierMissed)

fun BackupVowPast.toDomain(): VowPast {
    require(marks.all { it == '0' || it == '1' } && missed >= 0 && earlierKept >= 0 && earlierMissed >= 0)
    // Turns that are over ended before some day.
    require(marks.isEmpty() || resumeDay != null)
    return VowPast(marksOf(marks), missed, resumeDay?.let(BackupFormat::date), earlierKept, earlierMissed)
}

@Serializable
data class BackupVowAmount(val day: String, val amount: Int)

fun BackupVow.rhythm(): VowRhythm {
    val name = RhythmName.valueOf(rhythm)
    require(weekdays.toSet().size == weekdays.size && weekdays.all { it in 1..DayOfWeek.entries.size })
    require((name == RhythmName.WEEKLY) == weekdays.isNotEmpty())
    require(monthDay == null || name == RhythmName.MONTHLY && monthDay in 1..MAX_MONTH_DAY)
    require(target == null || name == RhythmName.ONCE && target in 1..MAX_GROUP_TARGET && actions.size == 1)
    require(!countsJapa || target != null)
    return RhythmColumns(name, weekdays.map(::DayOfWeek).toSet(), monthDay, target, countsJapa).toRhythm(actions)
}

private const val MAX_MONTH_DAY = 31

/** The [actions] ticked on [day], as positions in the vow's list from 0. */
@Serializable
data class BackupVowDay(val day: String, val actions: List<Int>)

@Serializable
data class BackupSilence(
    val id: Long,
    val startedAt: Long,
    val day: String,
    val plannedSeconds: Int,
    val actualSeconds: Int,
    val thoughts: Int,
    val attempts: Int,
    val note: String,
    /** Seconds from the start; missing in files made before thoughts could be tapped. */
    val taps: List<Int> = emptyList(),
)

@Serializable
data class BackupBreath(val pattern: String, val boxSeconds: Int, val omSeconds: Int, val minutes: Double)

@Serializable
data class BackupWidget(
    val sections: List<String>,
    val homeShortcuts: Boolean,
    /** Missing in files before version 11, where Home's shortcuts always came first. */
    val homeShortcutsAt: Int = 0,
)
