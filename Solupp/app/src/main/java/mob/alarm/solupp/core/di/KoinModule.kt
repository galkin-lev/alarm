// appModule.kt
package mob.alarm.solupp.core.di

import android.app.NotificationManager
import android.content.Context
import mob.alarm.solupp.core.audio.AudioPlayer
import mob.alarm.solupp.core.utils.AudioFileManager
import mob.alarm.solupp.features.add_card_widget.AddCardViewModel
import mob.alarm.solupp.features.alarm.alarm_active.ActiveAlarmViewModel
import mob.alarm.solupp.features.alarm.alarm_main.MainViewModel
import mob.alarm.solupp.features.alarm.dispatcher.AlarmReceiver
import mob.alarm.solupp.features.alarm.dispatcher.AlarmScheduler
import mob.alarm.solupp.features.alarm.dispatcher.services.Phase1ForegroundService
import mob.alarm.solupp.features.alarm.dispatcher.services.WakeUpCheckService
import mob.alarm.solupp.features.card_vault.CardVaultViewModel
import mob.alarm.solupp.features.card_vault.data.CardVaultRepository
import mob.alarm.solupp.features.common.alarm_tasks.TaskManagementViewModel
import mob.alarm.solupp.features.common.alarm_tasks.data.TaskRepository
import mob.alarm.solupp.features.common.data.DefaultDataInitializer
import mob.alarm.solupp.features.common.data.AlarmRepository
import mob.alarm.solupp.features.common.data.AppDatabase
import mob.alarm.solupp.features.common.edit_alarm.EditAlarmViewModel
import mob.alarm.solupp.features.settings.data.AppDataStore
import mob.alarm.solupp.features.settings.data.AppearanceRepository
import mob.alarm.solupp.features.settings.appearance.AppearanceViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val appModule = module {

    // ===== Core =====
    // FIX: Add AlarmScheduler as dependency
    single {
        DefaultDataInitializer(
            get(), // alarmRepository
            get(), // cardVaultRepository
            get(), // taskRepository
            get(),  // alarmScheduler
//            get()
        )
    }
    single { AudioFileManager(get()) }
    single { AudioPlayer(get()) }

    // ===== System Services =====
    single { androidContext().getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager }

    // ===== Settings =====
    single { AppDataStore(get()) }
    single { AppearanceRepository(get()) }

    // ===== Database =====
    single { AppDatabase.getInstance(androidContext()) }

    // ===== DAOs =====
    single { get<AppDatabase>().alarmDao() }
    single { get<AppDatabase>().alarmSoundDao() }
    single { get<AppDatabase>().taskConfigDao() }
    single { get<AppDatabase>().cardRetypeSentenceDao() }
    single { get<AppDatabase>().dateSetDao() }
    single { get<AppDatabase>().dateItemDao() }
    single { get<AppDatabase>().tagDao() }
    single { get<AppDatabase>().sentenceTagDao() }

    // ===== Repository =====
    single { AlarmRepository(get(), get(), get(), get()) }
    single { TaskRepository(get()) }
    single { CardVaultRepository(get(), get(), get()) }

    // ===== Alarm System =====
    single { AlarmScheduler(androidContext()) }

    // ===== Receivers (factory — created fresh each broadcast) =====
    factory { AlarmReceiver() }

    // ===== Services =====
    factory { Phase1ForegroundService() }
    factory { WakeUpCheckService() }

    // ===== ViewModels =====
    viewModel { AppearanceViewModel(repository = get()) }
    viewModel { MainViewModel(get(), get()) }
    viewModel { EditAlarmViewModel(get(), get(), get(), get()) }
    viewModel {
        ActiveAlarmViewModel(
            get(), get(), get(), get(),
        )
    }
    factory { params ->
        TaskManagementViewModel(
            taskRepository = get(),
            appDataStore = get(),
            context = get(),
            taskIdsBitmask = params.get(0),
            isFromActiveAlarm = params.get(1),
        )
    }

    viewModel { CardVaultViewModel(get()) }

    // ✅ AddCardViewModel for the home-screen widget
    viewModel { AddCardViewModel(get()) }
}