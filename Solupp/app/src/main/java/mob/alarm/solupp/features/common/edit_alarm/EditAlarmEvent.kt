// EditAlarmEvent.kt
package mob.alarm.solupp.features.common.edit_alarm

//import mob.alarm.solupp.features.common.data.CardRetypeSentence

sealed class EditAlarmEvent {
    // ===== Load Events =====
    data class LoadAlarm(val alarmId: Long) : EditAlarmEvent()
    object LoadDefaultAlarm : EditAlarmEvent()
    object LoadDefaultForNewAlarm : EditAlarmEvent()

    // ===== Alarm Settings =====
    data class UpdateTime(val time: Int) : EditAlarmEvent()
    data class UpdateDays(val days: Int) : EditAlarmEvent()
    data class UpdateTasks(val tasks: Int) : EditAlarmEvent()
    data class UpdateHabit(val habit: Int) : EditAlarmEvent()
    data class UpdateVolumePO(val volume: Float) : EditAlarmEvent()
    data class UpdateVolumePT(val volume: Float) : EditAlarmEvent()
    data class UpdateSnoozeCount(val count: Int) : EditAlarmEvent()
    data class UpdateVibro(val vibro: Int) : EditAlarmEvent()
    data class UpdateFadeIn(val fadeIn: Float) : EditAlarmEvent()
    data class UpdateSnoozeDuration(val duration: Int) : EditAlarmEvent()
    data class UpdateWakeUpCheck(val duration: Int) : EditAlarmEvent()
    data class UpdateLabel(val label: String) : EditAlarmEvent()
    data class UpdateEnabled(val enabled: Boolean) : EditAlarmEvent()

    // ===== Task Config Events =====

    object OpenTaskManagementDialog : EditAlarmEvent()
    object DismissTaskManagementDialog : EditAlarmEvent()


//    data class UpdateTaskConfig(val taskId: Int, val configJson: String) : EditAlarmEvent()
//    data class UpdateLightLockThreshold(val threshold: Int) : EditAlarmEvent()
//    data class UpdateLightLockDuration(val durationSeconds: Int) : EditAlarmEvent()  // ✅ NEW
//    data class UpdateMathDifficulty(val difficulty: String, val count: Int) : EditAlarmEvent()
//    data class UpdateOpenAppPackage(val packageName: String) : EditAlarmEvent()

    // ===== Card Retype Sentence Events =====
//    data class AddCardRetypeSentence(val content: String) : EditAlarmEvent()
//    data class AddMultipleCardRetypeSentences(val contents: List<String>) : EditAlarmEvent()
//    data class RemoveCardRetypeSentence(val id: Long) : EditAlarmEvent()
////    data class UpdateCardRetypeSentence(val sentence: CardRetypeSentence) : EditAlarmEvent()
//    data class ToggleSuspendCardRetypeSentence(val id: Long) : EditAlarmEvent()
//    object LoadCardRetypeSentences : EditAlarmEvent()

    // ===== Date Events =====
    data class UpdateDates(val timestamps: List<Long>) : EditAlarmEvent()
    object ClearDates : EditAlarmEvent()

    // ===== Save / Delete =====
    object SaveAlarm : EditAlarmEvent()
    object DeleteAlarm : EditAlarmEvent()

    // ===== Sound Management =====

    data class AddMultipleSounds(val uris: List<String>) : EditAlarmEvent()
    data class AddMultipleSoundsAndSaveMultipleSoundsToDefaultAlarm(val uris: List<String>) : EditAlarmEvent()
    data class RemoveSound(val uri: String) : EditAlarmEvent()
    data class UpdateSoundDaysPT(val uri: String, val days: Int) : EditAlarmEvent()
    data class UpdateSoundDaysPO(val uri: String, val days: Int) : EditAlarmEvent()
    object ClearAllSounds : EditAlarmEvent()
    object RefreshSounds : EditAlarmEvent()

    // ===== Disk Rotation + Audio =====
    data class TogglePlaySound(val uri: String) : EditAlarmEvent()
    data class SeekAudio(val position: Int) : EditAlarmEvent()
    object StopAllSounds : EditAlarmEvent()

    // ===== Skip Once =====
    object ToggleSkipOnce : EditAlarmEvent()
}