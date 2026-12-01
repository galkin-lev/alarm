package mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab

import mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.components.tasks.TaskSelectionCard
import mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.components.alarmTopRow.AdaptiveAlarmRow
import android.util.Log
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.unit.dp
import mob.alarm.solupp.core.ui.theme.LocalGradient
import mob.alarm.solupp.core.ui.theme.LocalIsDark
import mob.alarm.solupp.core.ui.theme.LocalSurfaceOpacity

import mob.alarm.solupp.features.common.data.Alarm
import mob.alarm.solupp.features.common.data.TaskConfig
import mob.alarm.solupp.features.common.edit_alarm.EditAlarmEvent
import mob.alarm.solupp.features.common.edit_alarm.presentation.PendingNavigation
import mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.components.timeRoller.AlarmTimeRoller
import mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.components.daySection.DaysSelectionSection
import mob.alarm.solupp.features.common.edit_alarm.presentation.SoundTab.sound_list_item.drawPreMadeGradient
import mob.alarm.solupp.features.common.edit_alarm.presentation.SoundTab.sound_list_item.getDarkGradient
import mob.alarm.solupp.features.common.edit_alarm.presentation.SoundTab.sound_list_item.getLightGradient
import mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.components.FoldableFadeInEditor
import mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.components.NoteLabel
import mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.components.SnoozeWakeUpCard
import mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.components.VibroSettingRow
import mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.components.VolumeSlider

@Composable
fun EditAlarmGeneralTab(
    onNavigateAway: (PendingNavigation) -> Unit,
    alarm: Alarm,
    isDefault: Boolean,
    selectedDates: List<Long> = emptyList(),
    onEvent: (EditAlarmEvent) -> Unit
) {

    var selectedHour by remember { mutableStateOf(7) }
    var selectedMinute by remember { mutableStateOf(30) }

    val surfaceOpacity = LocalSurfaceOpacity.current

    val colorScheme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography

    Log.d("Edit Alarm", "Recompose")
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





    // Replaced LazyColumn with scrollable Column
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.3.dp),
    ) {
        // Removed item() wrappers and keys - all content renders upfront
        AdaptiveAlarmRow(
            onPreviewAlarm = { onNavigateAway(PendingNavigation.PREVIEW_ALARM) },
            onSkipOnce = {
                onEvent(EditAlarmEvent.ToggleSkipOnce)
            },
            isSkipActive = alarm.skipUntilTimestamp != null && alarm.skipUntilTimestamp!! > System.currentTimeMillis(),
            modifier = Modifier.fillMaxWidth(),
            alarmDays = alarm.days,
            alarmTime = alarm.time,
            selectedDates = selectedDates,
            skipUntilTimestamp = alarm.skipUntilTimestamp,
            isEnabled = alarm.enabled,
            onToggleEnabled = { onEvent(EditAlarmEvent.UpdateEnabled(it))}
        )

        AlarmTimeRoller(
            initialHour = { alarm.time / 60 },
            initialMinute = { alarm.time % 60 },
            onTimeChanged = { newHour, newMinute ->
                onEvent(EditAlarmEvent.UpdateTime((newHour * 60) + newMinute))
            }
        )

        DaysSelectionSection(
            days = { alarm.days },
            selectedDates = selectedDates,
            onDaysChange = { onEvent(EditAlarmEvent.UpdateDays(it)) },
            onCalendarDatesSelected = {
                onEvent(EditAlarmEvent.UpdateDates(it))
            },
            gradientModifier = gradientModifier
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
    }








}