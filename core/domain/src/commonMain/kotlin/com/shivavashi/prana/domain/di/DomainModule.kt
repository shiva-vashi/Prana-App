package com.shivavashi.prana.domain.di

import com.shivavashi.prana.domain.usecase.AdjustCountUseCase
import com.shivavashi.prana.domain.usecase.ChangeShortcutsUseCase
import com.shivavashi.prana.domain.usecase.CompleteReachedCountsUseCase
import com.shivavashi.prana.domain.usecase.CountThoughtUseCase
import com.shivavashi.prana.domain.usecase.CreateBackupUseCase
import com.shivavashi.prana.domain.usecase.CreateCountUseCase
import com.shivavashi.prana.domain.usecase.CreateVowUseCase
import com.shivavashi.prana.domain.usecase.CurrentDay
import com.shivavashi.prana.domain.usecase.DeleteCountUseCase
import com.shivavashi.prana.domain.usecase.DeleteGroupUseCase
import com.shivavashi.prana.domain.usecase.DeleteReminderUseCase
import com.shivavashi.prana.domain.usecase.DeleteSilenceUseCase
import com.shivavashi.prana.domain.usecase.DeleteVowUseCase
import com.shivavashi.prana.domain.usecase.EditLotusTotalUseCase
import com.shivavashi.prana.domain.usecase.EndSilenceUseCase
import com.shivavashi.prana.domain.usecase.EndVowUseCase
import com.shivavashi.prana.domain.usecase.GetBreathChoicesUseCase
import com.shivavashi.prana.domain.usecase.MarkLotusSeenUseCase
import com.shivavashi.prana.domain.usecase.ObserveCountDetailUseCase
import com.shivavashi.prana.domain.usecase.ObserveCountInsightsUseCase
import com.shivavashi.prana.domain.usecase.ObserveCountListUseCase
import com.shivavashi.prana.domain.usecase.ObserveCountUseCase
import com.shivavashi.prana.domain.usecase.ObserveCounterSettingsUseCase
import com.shivavashi.prana.domain.usecase.ObserveGroupInsightsUseCase
import com.shivavashi.prana.domain.usecase.ObserveGroupProgressUseCase
import com.shivavashi.prana.domain.usecase.ObserveLastCountUseCase
import com.shivavashi.prana.domain.usecase.ObserveLotusUseCase
import com.shivavashi.prana.domain.usecase.ObserveRemindersUseCase
import com.shivavashi.prana.domain.usecase.ObserveShortcutsUseCase
import com.shivavashi.prana.domain.usecase.ObserveSilenceUseCase
import com.shivavashi.prana.domain.usecase.ObserveTodayUseCase
import com.shivavashi.prana.domain.usecase.ObserveVowsUseCase
import com.shivavashi.prana.domain.usecase.ReadBackupUseCase
import com.shivavashi.prana.domain.usecase.ReadGroupLinkUseCase
import com.shivavashi.prana.domain.usecase.RenameCountUseCase
import com.shivavashi.prana.domain.usecase.ResetCountUseCase
import com.shivavashi.prana.domain.usecase.ResetGroupUseCase
import com.shivavashi.prana.domain.usecase.RestoreBackupUseCase
import com.shivavashi.prana.domain.usecase.RestoreCountUseCase
import com.shivavashi.prana.domain.usecase.RestoreVowUseCase
import com.shivavashi.prana.domain.usecase.SaveBreathChoicesUseCase
import com.shivavashi.prana.domain.usecase.SaveGroupUseCase
import com.shivavashi.prana.domain.usecase.SaveReminderUseCase
import com.shivavashi.prana.domain.usecase.SaveSilenceUseCase
import com.shivavashi.prana.domain.usecase.SetDoneUseCase
import com.shivavashi.prana.domain.usecase.SetGroupsForCountUseCase
import com.shivavashi.prana.domain.usecase.SetVowActionDoneUseCase
import com.shivavashi.prana.domain.usecase.SetVowAmountUseCase
import com.shivavashi.prana.domain.usecase.SettleVowsUseCase
import com.shivavashi.prana.domain.usecase.StartSilenceUseCase
import com.shivavashi.prana.domain.usecase.TimeZoneProvider
import com.shivavashi.prana.domain.usecase.TodayProvider
import com.shivavashi.prana.domain.usecase.UndoResetCountUseCase
import com.shivavashi.prana.domain.usecase.UpdateCountSettingsUseCase
import com.shivavashi.prana.domain.usecase.UpdateCounterSettingsUseCase
import kotlinx.datetime.todayIn
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import kotlin.time.Clock

val domainModule = module {
    factoryOf(::ObserveCountUseCase)
    factoryOf(::ObserveCounterSettingsUseCase)
    factoryOf(::CreateCountUseCase)
    factoryOf(::RenameCountUseCase)
    factoryOf(::AdjustCountUseCase)
    factoryOf(::SetDoneUseCase)
    factoryOf(::ResetCountUseCase)
    factoryOf(::UndoResetCountUseCase)
    factoryOf(::CompleteReachedCountsUseCase)
    factoryOf(::UpdateCountSettingsUseCase)
    factoryOf(::DeleteCountUseCase)
    factoryOf(::RestoreCountUseCase)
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
    factoryOf(::SaveGroupUseCase)
    factoryOf(::SetGroupsForCountUseCase)
    factoryOf(::ResetGroupUseCase)
    factoryOf(::DeleteGroupUseCase)
    factoryOf(::ReadGroupLinkUseCase)
    factoryOf(::ObserveGroupInsightsUseCase)
    factoryOf(::ObserveCountInsightsUseCase)
    factoryOf(::CreateBackupUseCase)
    factoryOf(::ReadBackupUseCase)
    factoryOf(::RestoreBackupUseCase)
    factoryOf(::ObserveRemindersUseCase)
    factoryOf(::SaveReminderUseCase)
    factoryOf(::DeleteReminderUseCase)
    factoryOf(::ObserveVowsUseCase)
    factoryOf(::CreateVowUseCase)
    factoryOf(::SetVowActionDoneUseCase)
    factoryOf(::SetVowAmountUseCase)
    factoryOf(::SettleVowsUseCase)
    factoryOf(::EndVowUseCase)
    factoryOf(::DeleteVowUseCase)
    factoryOf(::RestoreVowUseCase)
    factoryOf(::ObserveLotusUseCase)
    factoryOf(::ObserveTodayUseCase)
    factoryOf(::ObserveShortcutsUseCase)
    factoryOf(::ChangeShortcutsUseCase)
    factoryOf(::ObserveLastCountUseCase)
    factoryOf(::EditLotusTotalUseCase)
    factoryOf(::MarkLotusSeenUseCase)
    factoryOf(::ObserveSilenceUseCase)
    factoryOf(::StartSilenceUseCase)
    factoryOf(::CountThoughtUseCase)
    factoryOf(::EndSilenceUseCase)
    factoryOf(::SaveSilenceUseCase)
    factoryOf(::DeleteSilenceUseCase)
    factoryOf(::GetBreathChoicesUseCase)
    factoryOf(::SaveBreathChoicesUseCase)
}
