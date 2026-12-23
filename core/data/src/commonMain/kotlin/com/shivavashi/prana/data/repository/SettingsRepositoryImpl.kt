package com.shivavashi.prana.data.repository

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.CounterSettingsEntity
import com.shivavashi.prana.database.CounterSettingsQueries
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.domain.repository.SettingsRepository
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.CounterViewMode
import com.shivavashi.prana.model.SortField
import com.shivavashi.prana.model.SortOption
import com.shivavashi.prana.model.ThemeMode
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** [SettingsRepository] over a table with at most one row. */
class SettingsRepositoryImpl(database: PranaDatabase, private val storage: StorageAccess) : SettingsRepository {

    private val settings = database.counterSettingsQueries

    /** Gives waiting changes their turn in the order they were made, which IO threads alone wouldn't. */
    private val changes = Mutex()

    override fun observe(): Flow<CounterSettings> = storage.observeOne(settings.selectSettings()) { it.orDefaults() }

    // Not cancellable: leaving the page must not drop a change that is waiting for the one before it.
    override suspend fun update(change: (CounterSettings) -> CounterSettings): Outcome<Unit> =
        withContext(NonCancellable) {
            changes.withLock {
                storage.catching {
                    settings.transaction {
                        settings.save(change(settings.selectSettings().executeAsOneOrNull().orDefaults()))
                    }
                }
            }
        }
}

/** There is no row until a setting is changed. */
internal fun CounterSettingsEntity?.orDefaults(): CounterSettings = this?.toDomain() ?: CounterSettings()

private fun CounterSettingsEntity.toDomain() = CounterSettings(
    defaultView = enumOrNull<CounterViewMode>(defaultView) ?: CounterViewMode.BIG_PLUS,
    sound = sound != 0L,
    haptics = haptics != 0L,
    sort = SortOption(
        field = enumOrNull<SortField>(sortField) ?: SortField.STARTED,
        descending = sortDescending != 0L,
    ),
    theme = enumOrNull<ThemeMode>(themeMode) ?: ThemeMode.SYSTEM,
    keepScreenOn = keepScreenOn != 0L,
    volumeKeys = volumeKeys != 0L,
    showShortcuts = showShortcuts != 0L,
)

internal fun CounterSettingsQueries.save(settings: CounterSettings) {
    upsertSettings(
        defaultView = settings.defaultView.name,
        sound = settings.sound.toLong(),
        haptics = settings.haptics.toLong(),
        sortField = settings.sort.field.name,
        sortDescending = settings.sort.descending.toLong(),
        themeMode = settings.theme.name,
        keepScreenOn = settings.keepScreenOn.toLong(),
        volumeKeys = settings.volumeKeys.toLong(),
        showShortcuts = settings.showShortcuts.toLong(),
    )
}
