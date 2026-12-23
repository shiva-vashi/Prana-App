package com.shivavashi.prana.data.backup

import com.shivavashi.prana.model.VowStatus
import kotlinx.serialization.Serializable

/** A vow in a file before version 4: at least [dailyAmount] japa of one count or group every day. */
@Serializable
internal data class BackupJapaVow(
    val id: Long,
    val countId: Long,
    val countTitle: String,
    val intention: String,
    val dailyAmount: Int,
    val lengthDays: Int,
    val startDay: String,
    val restartOnMiss: Boolean,
    val status: String,
    val closedDay: String?,
    val keptDays: Int,
    val missedDays: Int,
    val groupId: Long?,
)

/**
 * The same file with each vow as a single action such as "108 japa", like migration `14.sqm`. The days and
 * memberships of deleted counts that were only there for a vow go; their japa stays in the lotus.
 */
internal fun CurrentGroupsFile<BackupJapaVow>.withActions(): CurrentGroupsFile<BackupVow> {
    vows.forEach {
        // It follows a group or a count, not both.
        require(if (it.groupId == null) it.countId > 0 else it.countId == 0L)
        require(it.dailyAmount in 1..MAX_DAILY_AMOUNT)
    }
    val countIds = counts.map { it.id }.toSet()
    val active = vows.filter { it.status == VowStatus.ACTIVE.name }
    val vowGroupIds = active.mapNotNull { it.groupId }.toSet()
    val (oldMembers, keptMembers) = members.partition { it.countId !in countIds && it.groupId in vowGroupIds }
    val vowCountIds = (active.map { it.countId } + oldMembers.map { it.countId }).toSet()
    val (oldDays, keptDays) = daily.partition { it.countId !in countIds && it.countId in vowCountIds }
    return BackupFile(
        format = format,
        version = version,
        createdAt = createdAt,
        counts = counts,
        groups = groups,
        members = keptMembers,
        daily = keptDays,
        settings = settings,
        vows = vows.map { it.withAction(this) },
        lotusCarried = lotusCarried + oldDays.sumOf { it.amount.toLong() },
        lotusAdded = lotusAdded,
    )
}

private fun BackupJapaVow.withAction(file: CurrentGroupsFile<BackupJapaVow>) = BackupVow(
    id = id,
    name = file.groups.find { it.id == groupId }?.name ?: file.counts.find { it.id == countId }?.title ?: countTitle,
    intention = intention,
    actions = listOf("$dailyAmount japa"),
    lengthDays = lengthDays,
    startDay = startDay,
    restartOnMiss = restartOnMiss,
    status = status,
    closedDay = closedDay,
    keptDays = keptDays,
    missedDays = missedDays,
    done = if (status == VowStatus.ACTIVE.name) keptDaysIn(file).map { BackupVowDay(it, listOf(0)) } else emptyList(),
)

/** The days on which its japa reached the daily amount. Days are yyyy-MM-dd, so their text sorts by date. */
private fun BackupJapaVow.keptDaysIn(file: CurrentGroupsFile<BackupJapaVow>): List<String> {
    val followed = file.members.filter { it.groupId == groupId }.map { it.countId }.toSet() + countId
    return file.daily.filter { it.countId in followed && it.day >= startDay }
        .groupBy { it.day }
        .filterValues { days -> days.sumOf { it.amount.toLong() } >= dailyAmount }
        .keys.sorted()
}

private const val MAX_DAILY_AMOUNT = 100_000
