package com.shivavashi.prana.data.di

import com.shivavashi.prana.data.repository.BackupRepositoryImpl
import com.shivavashi.prana.data.repository.BreathRepositoryImpl
import com.shivavashi.prana.data.repository.CleanupRepositoryImpl
import com.shivavashi.prana.data.repository.CountsRepositoryImpl
import com.shivavashi.prana.data.repository.GroupsRepositoryImpl
import com.shivavashi.prana.data.repository.LotusRepositoryImpl
import com.shivavashi.prana.data.repository.ReminderRepositoryImpl
import com.shivavashi.prana.data.repository.SettingsRepositoryImpl
import com.shivavashi.prana.data.repository.ShortcutsRepositoryImpl
import com.shivavashi.prana.data.repository.SilenceRepositoryImpl
import com.shivavashi.prana.data.repository.StorageAccess
import com.shivavashi.prana.data.repository.VowsRepositoryImpl
import com.shivavashi.prana.domain.repository.BackupRepository
import com.shivavashi.prana.domain.repository.BreathRepository
import com.shivavashi.prana.domain.repository.CleanupRepository
import com.shivavashi.prana.domain.repository.CountsRepository
import com.shivavashi.prana.domain.repository.GroupsRepository
import com.shivavashi.prana.domain.repository.LotusRepository
import com.shivavashi.prana.domain.repository.ReminderRepository
import com.shivavashi.prana.domain.repository.SettingsRepository
import com.shivavashi.prana.domain.repository.ShortcutsRepository
import com.shivavashi.prana.domain.repository.SilenceRepository
import com.shivavashi.prana.domain.repository.VowsRepository
import org.koin.dsl.module

val dataModule = module {
    single { StorageAccess(get(), get()) }
    single<CountsRepository> { CountsRepositoryImpl(get(), get(), get(), get()) }
    single<SettingsRepository> { SettingsRepositoryImpl(get(), get()) }
    single<GroupsRepository> { GroupsRepositoryImpl(get(), get(), get()) }
    single<BackupRepository> { BackupRepositoryImpl(get(), get(), get(), get(), get(), get()) }
    single<CleanupRepository> { CleanupRepositoryImpl(get(), get(), get(), get(), get()) }
    single<ReminderRepository> { ReminderRepositoryImpl(get(), get()) }
    single<LotusRepository> { LotusRepositoryImpl(get(), get()) }
    single<VowsRepository> { VowsRepositoryImpl(get(), get()) }
    single<SilenceRepository> { SilenceRepositoryImpl(get(), get()) }
    single<BreathRepository> { BreathRepositoryImpl(get(), get()) }
    single<ShortcutsRepository> { ShortcutsRepositoryImpl(get(), get()) }
}
