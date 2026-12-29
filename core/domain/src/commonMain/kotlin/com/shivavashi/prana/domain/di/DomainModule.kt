package com.shivavashi.prana.domain.di

import com.shivavashi.prana.domain.usecase.BackupUseCases
import com.shivavashi.prana.domain.usecase.ChangeShortcutsUseCase
import com.shivavashi.prana.domain.usecase.CleanupUseCases
import com.shivavashi.prana.domain.usecase.CountsUseCases
import com.shivavashi.prana.domain.usecase.CurrentDay
import com.shivavashi.prana.domain.usecase.DeleteReminderUseCase
import com.shivavashi.prana.domain.usecase.EditLotusTotalUseCase
import com.shivavashi.prana.domain.usecase.GetBreathChoicesUseCase
import com.shivavashi.prana.domain.usecase.GroupUseCases
import com.shivavashi.prana.domain.usecase.MarkLotusSeenUseCase
import com.shivavashi.prana.domain.usecase.ObserveCountDetailUseCase
import com.shivavashi.prana.domain.usecase.ObserveCountInsightsUseCase
import com.shivavashi.prana.domain.usecase.ObserveCountListUseCase
import com.shivavashi.prana.domain.usecase.ObserveCounterSettingsUseCase
import com.shivavashi.prana.domain.usecase.ObserveGroupInsightsUseCase
import com.shivavashi.prana.domain.usecase.ObserveGroupProgressUseCase
import com.shivavashi.prana.domain.usecase.ObserveLotusUseCase
import com.shivavashi.prana.domain.usecase.ObserveRemindersUseCase
import com.shivavashi.prana.domain.usecase.ObserveShortcutsUseCase
import com.shivavashi.prana.domain.usecase.ObserveTodayUseCase
import com.shivavashi.prana.domain.usecase.SaveBreathChoicesUseCase
import com.shivavashi.prana.domain.usecase.SaveReminderUseCase
import com.shivavashi.prana.domain.usecase.SilenceUseCases
import com.shivavashi.prana.domain.usecase.TimeZoneProvider
import com.shivavashi.prana.domain.usecase.TodayProvider
import com.shivavashi.prana.domain.usecase.UpdateCounterSettingsUseCase
import com.shivavashi.prana.domain.usecase.VowUseCases
import kotlinx.datetime.todayIn
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import kotlin.time.Clock

val domainModule = module {
    factoryOf(::CountsUseCases)
    factoryOf(::ObserveCounterSettingsUseCase)
    factoryOf(::UpdateCounterSettingsUseCase)
    single<Clock> { Clock.System }
    single { TimeZoneProvider.System }
    single {
        val clock = get<Clock>()
        val timeZone = get<TimeZoneProvider>()
        TodayProvider { clock.todayIn(timeZone.current()) }
    }
    singleOf(::CurrentDay)
    factoryOf(::ObserveCountListUseCase)
    factoryOf(::ObserveGroupProgressUseCase)
    factoryOf(::ObserveCountDetailUseCase)
    factoryOf(::GroupUseCases)
    factoryOf(::ObserveGroupInsightsUseCase)
    factoryOf(::ObserveCountInsightsUseCase)
    factoryOf(::BackupUseCases)
    factoryOf(::CleanupUseCases)
    factoryOf(::ObserveRemindersUseCase)
    factoryOf(::SaveReminderUseCase)
    factoryOf(::DeleteReminderUseCase)
    factoryOf(::VowUseCases)
    factoryOf(::ObserveLotusUseCase)
    factoryOf(::ObserveTodayUseCase)
    factoryOf(::ObserveShortcutsUseCase)
    factoryOf(::ChangeShortcutsUseCase)
    factoryOf(::EditLotusTotalUseCase)
    factoryOf(::MarkLotusSeenUseCase)
    factoryOf(::SilenceUseCases)
    factoryOf(::GetBreathChoicesUseCase)
    factoryOf(::SaveBreathChoicesUseCase)
}
