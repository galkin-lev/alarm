package mob.alarm.solupp.features.settings.alarm_defaults.components

import mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.components.tasks.TaskSelectionCard
import android.util.Log
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import mob.alarm.solupp.core.ui.theme.LocalAddNewToDefault
import mob.alarm.solupp.core.ui.theme.LocalGradient
import mob.alarm.solupp.core.ui.theme.LocalIsDark
import mob.alarm.solupp.features.common.components.ClearOrphanedFiles

import mob.alarm.solupp.features.common.data.Alarm
import mob.alarm.solupp.features.common.edit_alarm.EditAlarmEvent
import mob.alarm.solupp.features.common.edit_alarm.presentation.PendingNavigation
import mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.components.timeRoller.AlarmTimeRoller
import mob.alarm.solupp.features.common.edit_alarm.presentation.SoundTab.sound_list_item.drawPreMadeGradient
import mob.alarm.solupp.features.common.edit_alarm.presentation.SoundTab.sound_list_item.getDarkGradient
import mob.alarm.solupp.features.common.edit_alarm.presentation.SoundTab.sound_list_item.getLightGradient
import mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.components.FoldableFadeInEditor
import mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.components.NoteLabel
import mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.components.SnoozeWakeUpCard
import mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.components.VibroSettingRow
import mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.components.VolumeSlider
import mob.alarm.solupp.features.settings.data.AppDataStore
import org.koin.compose.koinInject

// File: OrphanageCleaner.kt (top-level function)

@Composable
fun EditAlarmDefaultsGeneralTab(
    onNavigateAway: (PendingNavigation) -> Unit,
    onBack: () -> Unit,
    alarm: Alarm,
    onEvent: (EditAlarmEvent) -> Unit,
    uiUnsavedSounds: List<String> = emptyList()
) {


    // --- KOIN INJECTION ---
    val appDataStore: AppDataStore = koinInject()
    val coroutineScope = rememberCoroutineScope()


    val addNewToDefault = LocalAddNewToDefault.current

    fun setAddNewToDefault(value: Boolean) {
        coroutineScope.launch {
            appDataStore.setAddNewToDefault(value)
        }
    }



    val colorScheme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography

    val gradient = LocalGradient.current
    val isDark = LocalIsDark.current

    val gradientIndex = remember { (0..29).random() }

    val gradientModifier = remember {
        if (gradient) {
            Modifier
                .drawBehind {
                    drawPreMadeGradient(
                        size = size,
                        colorScheme = colorScheme,
                        gradient = if (isDark) {
                            getDarkGradient(gradientIndex)
                        } else {
                            getLightGradient(gradientIndex)
                        }
                    )
                }
        } else {
            Modifier
        }
    }



    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.3.dp),
    ) {

        AdaptiveAlarmDefaultsRow(
            onPreviewAlarm = { onNavigateAway(PendingNavigation.PREVIEW_ALARM) },
            modifier = Modifier.fillMaxWidth(),
        )
        Log.d("Adaptive in Edit, ", "Recomp")

        AlarmTimeRoller(
            initialHour = { alarm.time / 60 },
            initialMinute = { alarm.time % 60 },
            onTimeChanged = { newHour, newMinute ->
                onEvent(EditAlarmEvent.UpdateTime((newHour * 60) + newMinute))
            }
        )

        DefaultsDaysSelectionSection(
            days = { alarm.days },
            onDaysChange = { onEvent(EditAlarmEvent.UpdateDays(it)) },
            gradientModifier = gradientModifier
        )

        SaveNewSoundsToDefaultCard(
            isEnabled = addNewToDefault,
            onToggle = { setAddNewToDefault(!addNewToDefault) },
            modifier = Modifier
        )

        VolumeSlider(
            viewmodelPTVolume = alarm.volumePT,
            viewmodelPOVolume = alarm.volumePO,
            onPTVolumeSave = { onEvent(EditAlarmEvent.UpdateVolumePT(it)) },
            onPOVolumeSave = { onEvent(EditAlarmEvent.UpdateVolumePO(it)) },
        )

        VibroSettingRow(
            viewmodelVibro = alarm.vibro,
            onVibroChange = { onEvent(EditAlarmEvent.UpdateVibro(it)) }
        )

        FoldableFadeInEditor(
            fadeCurve = alarm.fadeIn,
            onFadeCurveChange = { onEvent(EditAlarmEvent.UpdateFadeIn(it)) },
            gradientModifier = gradientModifier
        )

        TaskSelectionCard(  onClick = { onEvent(EditAlarmEvent.OpenTaskManagementDialog ) } , selectedTasksBitmap = alarm.tasks)

        SnoozeWakeUpCard(
            snoozeDuration = alarm.snoozeDuration,
            snoozeCount = alarm.snoozeCount,
            wakeUpTime = alarm.wakeUpCheck,
            onSnoozeDurationChange = { onEvent(EditAlarmEvent.UpdateSnoozeDuration(it)) },
            onSnoozeCountChange = { onEvent(EditAlarmEvent.UpdateSnoozeCount(it)) },
            onWakeUpTimeChange = { onEvent(EditAlarmEvent.UpdateWakeUpCheck(it)) },
        )

        NoteLabel(
            note = alarm.label ?: "",
            onSave = { onEvent(EditAlarmEvent.UpdateLabel(it)) },
        )

        ClearOrphanedFiles(
            uiStateUnsavedSounds = uiUnsavedSounds,
            onResult = { Log.d("sounds cleared", "${it}")}
        )

    }
}


