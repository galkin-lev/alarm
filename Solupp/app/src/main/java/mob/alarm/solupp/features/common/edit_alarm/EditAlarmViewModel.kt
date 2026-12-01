// EditAlarmViewModel.kt
package mob.alarm.solupp.features.common.edit_alarm

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import mob.alarm.solupp.core.audio.AudioPlayer
import mob.alarm.solupp.core.utils.AudioFileManager
import mob.alarm.solupp.features.alarm.dispatcher.AlarmScheduler
import mob.alarm.solupp.features.common.data.*
import mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.components.alarmTopRow.getSecondSoonestAlarmTimestamp
import java.util.Calendar
import kotlin.time.Duration.Companion.milliseconds

class EditAlarmViewModel(
    private val repository: AlarmRepository,
    private val audioFileManager: AudioFileManager,
    private val audioPlayer: AudioPlayer,
    private val alarmScheduler: AlarmScheduler,
) : ViewModel() {



    // ===== State =====
    private val _uiState = MutableStateFlow(EditAlarmUiState(isLoading = true))
    val uiState: StateFlow<EditAlarmUiState> = _uiState.asStateFlow()

    // ===== Disk Rotation State =====
    private val _rotationState = MutableStateFlow(RotationState())
    val rotationState: StateFlow<RotationState> = _rotationState.asStateFlow()

    private var rotationJob: Job? = null
    private var positionUpdateJob: Job? = null

    var isDataLoaded = false

    // ============================================================
    // EVENT HANDLER
    // ============================================================

    fun onEvent(event: EditAlarmEvent) {
        when (event) {
            is EditAlarmEvent.LoadAlarm -> loadAlarm(event.alarmId)
            EditAlarmEvent.LoadDefaultAlarm -> loadDefaultAlarm(isNew = false)
            EditAlarmEvent.LoadDefaultForNewAlarm -> loadDefaultAlarm(isNew = true)

            is EditAlarmEvent.UpdateTime -> updateTime(event.time)
            is EditAlarmEvent.UpdateDays -> updateDays(event.days)
            is EditAlarmEvent.UpdateTasks -> updateTasks(event.tasks)
            is EditAlarmEvent.UpdateHabit -> updateHabit(event.habit)
            is EditAlarmEvent.UpdateVolumePT -> updateVolumePT(event.volume)
            is EditAlarmEvent.UpdateVolumePO -> updateVolumePO(event.volume)
            is EditAlarmEvent.UpdateVibro -> updateVibro(event.vibro)
            is EditAlarmEvent.UpdateFadeIn -> updateFadeIn(event.fadeIn)
            is EditAlarmEvent.UpdateSnoozeDuration -> updateSnoozeDuration(event.duration)
            is EditAlarmEvent.UpdateSnoozeCount -> updateSnoozeCount(event.count)
            is EditAlarmEvent.UpdateWakeUpCheck -> updateWakeUpCheck(event.duration)
            is EditAlarmEvent.UpdateLabel -> updateLabel(event.label)
            is EditAlarmEvent.UpdateEnabled -> updateEnabled(event.enabled)

            EditAlarmEvent.OpenTaskManagementDialog -> openTaskManagementDialog()
            EditAlarmEvent.DismissTaskManagementDialog -> dismissTaskManagementDialog()

            is EditAlarmEvent.UpdateDates -> updateDates(event.timestamps)
            EditAlarmEvent.ClearDates -> clearDates()

            is EditAlarmEvent.AddMultipleSounds -> addMultipleSounds(event.uris)
            is EditAlarmEvent.AddMultipleSoundsAndSaveMultipleSoundsToDefaultAlarm -> {
                if (_uiState.value.isDefault) {
                    addMultipleSounds(event.uris)
                } else {
                    addMultipleSoundsAndSaveMultipleSoundsToDefaultAlarm(event.uris)
                }
            }

            is EditAlarmEvent.RemoveSound -> removeSound(event.uri)
            is EditAlarmEvent.UpdateSoundDaysPT -> updateSoundDaysPT(event.uri, event.days)
            is EditAlarmEvent.UpdateSoundDaysPO -> updateSoundDaysPO(event.uri, event.days)
            EditAlarmEvent.ClearAllSounds -> clearAllSounds()
            EditAlarmEvent.RefreshSounds -> refreshSounds()

            is EditAlarmEvent.TogglePlaySound -> togglePlaySound(event.uri)
            EditAlarmEvent.StopAllSounds -> stopAllSounds()
            is EditAlarmEvent.SeekAudio -> seekAudio(event.position)

            EditAlarmEvent.SaveAlarm -> saveAlarm()
            EditAlarmEvent.DeleteAlarm -> deleteAlarm()

            EditAlarmEvent.ToggleSkipOnce -> toggleSkipOnce()
        }
    }

    // ============================================================
    // LOAD FUNCTIONS
    // ============================================================

    private var loadedAlarmId: Long? = null

    private fun loadDefaultAlarm(isNew: Boolean = false) {
        viewModelScope.launch {
            Log.d("loadDefault", "isNew=${isNew}, loadedAlarmId=${loadedAlarmId}")

            _uiState.update { it.copy(isLoading = true) }
            try {
                var default = withContext(Dispatchers.IO) {
                    repository.getDefaultAlarm()
                }

                if (default == null) {
                    withContext(Dispatchers.IO) {
                        repository.resetDefaultAlarm()
                    }
                    default = withContext(Dispatchers.IO) {
                        repository.getDefaultAlarm()
                    }
                }

                if (default != null) {
                    // 👇 ADD THIS: Calculate current time + default alarm time
                    val defaultWithCurrentTime = if (isNew) {
                        val now = Calendar.getInstance()
                        val currentMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
                        val newTime = (currentMinutes + default.time) % (24 * 60)
                        default.copy(time = newTime)
                    } else {
                        default
                    }

                    _uiState.update {
                        it.copy(
                            alarm = defaultWithCurrentTime,  // 👈 Use the modified alarm
                            isDefault = !isNew,
                            isNewAlarm = isNew,
                            isLoading = true
                        )
                    }

                    if (loadedAlarmId != default.id) {
                        loadAllData()
                        loadedAlarmId = default.id
                    }
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }
    private fun loadAlarm(alarmId: Long) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                // ✅ Move database query to IO thread!
                val alarm = withContext(Dispatchers.IO) {
                    repository.getAlarmById(alarmId)
                }

                if (alarm != null) {
                    _uiState.update {
                        it.copy(
                            alarm = alarm,
                            isDefault = alarmId == 0L,
                            isNewAlarm = false,
                            isLoading = true
                        )
                    }

                    if (loadedAlarmId != alarmId) {
                        loadAllData()  // ← This already uses IO thread ✅
                        loadedAlarmId = alarmId
                    }
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    // ============================================================
    // ⭐ FIXED: loadAllData - Now runs on IO threads!
    // ============================================================

    private suspend fun loadAllData() = withContext(Dispatchers.IO) {  // ← Run whole function on IO!
        val alarm = _uiState.value.alarm ?: return@withContext
        val alarmId = alarm.id ?: return@withContext

        Log.d("loadAllData - alarmId", "$alarmId")

        // Load everything in parallel on IO
        val soundsDeferred = async {
            val rawSounds = repository.getAlarmSoundEntries(alarmId).firstOrNull() ?: emptyList()
            audioFileManager.extractMetadataForSounds(rawSounds)
        }

        val datesDeferred = async {
            if (alarm.datesId != null) {
                repository.getDateItems(alarm.datesId!!)
            } else {
                emptyList()
            }
        }

        Log.d("viewModelDates", "${alarm.datesId}")

        // ✅ All await() calls happen on IO thread, not blocking main!
        val sounds = soundsDeferred.await()
        val dates = datesDeferred.await()

        // ✅ Only update UI on Main thread
        withContext(Dispatchers.Main) {
            _uiState.update {
                it.copy(
                    alarmSoundsWithMetadata = sounds,
                    selectedDates = dates.map { it.timestamp },
                    pendingAddedSounds = if (_uiState.value.isNewAlarm) {
                        sounds.map { it.alarmSound.uri }
                    } else {
                        it.pendingAddedSounds
                    },
                    isLoading = false
                )
            }
        }
    }

    // ============================================================
    // TASK CONFIG FUNCTIONS
    // ============================================================

    private fun updateTasks(tasks: Int) {
        _uiState.update {
            it.copy(alarm = it.alarm?.copy(tasks = tasks))
        }
    }

    private fun openTaskManagementDialog() {
        _uiState.update {
            it.copy(isTaskManagementDialogOpened = true)
        }
    }

    private fun dismissTaskManagementDialog() {
        _uiState.update {
            it.copy(isTaskManagementDialogOpened = false)
        }
    }

    // ============================================================
    // DATE FUNCTIONS
    // ============================================================

    private fun updateDates(selectedDates: List<Long>) {
        if (selectedDates.isEmpty()) {
            Log.d("updateDates", "empty")
            clearDates()
            return
        }

        val alarm = _uiState.value.alarm ?: return
        val minutesFromMidnight = alarm.time

        val formattedDates = selectedDates.map { rawTimestamp ->
            combineDateWithTime(rawTimestamp, minutesFromMidnight)
        }
        Log.d("updateDates", "formatted dates: ${formattedDates.toString()}")

        _uiState.update {
            it.copy(selectedDates = formattedDates)
        }
    }

    private fun clearDates() {
        _uiState.update {
            it.copy(selectedDates = emptyList())
        }
    }

    fun getSelectedDates(): List<Long> {
        return _uiState.value.selectedDates
    }

    fun hasDates(): Boolean {
        return _uiState.value.alarm?.datesId != null
    }

    // ============================================================
    // DISK ROTATION + AUDIO PLAYBACK
    // ============================================================

    private fun togglePlaySound(uri: String) {
        val currentState = _rotationState.value
        val alarm = _uiState.value.alarm

        if (currentState.playingSoundUri == uri) {
            stopAllSounds()
        } else {
            stopAllSounds()

            alarm?.let {
                audioPlayer.playWithSettings(
                    uri = uri,
                    volume = it.volumePT,
                    fadeInSeconds = it.fadeIn,
                    useAlarmStream = false
                ) {
                    stopAllSounds()
                }
            }

            _rotationState.update {
                it.copy(
                    playingSoundUri = uri,
                    currentAngle = 0f,
                )
            }

            startPositionTracking()
            startRotation()
        }
    }

    private fun seekAudio(position: Int) {
        audioPlayer.seekTo(position)
        _rotationState.update {
            it.copy(currentTime = position)
        }
    }

    private fun stopAllSounds() {
        rotationJob?.cancel()
        rotationJob = null
        positionUpdateJob?.cancel()
        positionUpdateJob = null
        audioPlayer.stop()
        _rotationState.update {
            it.copy(
                currentAngle = 0f,
                playingSoundUri = null,
                currentTime = 0
            )
        }
    }

    private fun startRotation() {
        rotationJob?.cancel()
        rotationJob = null

        var angle = 0f

        rotationJob = viewModelScope.launch {
            while (true) {
                delay(16.milliseconds)
                angle += 0.36f
                if (angle > 360f) angle -= 360f
                _rotationState.update {
                    it.copy(
                        currentAngle = angle,
                    )
                }
            }
        }
    }

    private fun startPositionTracking() {
        positionUpdateJob?.cancel()
        positionUpdateJob = viewModelScope.launch {
            while (true) {
                delay(100)

                val currentTime = audioPlayer.getCurrentTime()
                val duration = audioPlayer.getDuration()
                _rotationState.update {
                    it.copy(
                        currentTime = currentTime,
                        duration = duration
                    )
                }
            }
        }
    }

    // ============================================================
    // ALARM UPDATE FUNCTIONS - UI STATE ONLY
    // ============================================================

    private fun updateTime(time: Int) {
        _uiState.update { state ->
            val updatedState = state.copy(alarm = state.alarm?.copy(time = time))

            if (state.selectedDates.isNotEmpty()) {
                val recalculatedDates = state.selectedDates.map { dateTimestamp ->
                    combineDateWithTime(dateTimestamp, time)
                }
                updatedState.copy(selectedDates = recalculatedDates)
            } else {
                updatedState
            }
        }
    }

    private fun updateDays(days: Int) {
        _uiState.update {
            it.copy(alarm = it.alarm?.copy(days = days))
        }
    }

    private fun updateHabit(habit: Int) {
        _uiState.update {
            it.copy(alarm = it.alarm?.copy(habit = habit))
        }
    }

    private fun updateVolumePT(volume: Float) {
        _uiState.update {
            it.copy(alarm = it.alarm?.copy(volumePT = volume))
        }
    }

    private fun updateVolumePO(volume: Float) {
        _uiState.update {
            it.copy(alarm = it.alarm?.copy(volumePO = volume))
        }
    }

    private fun updateVibro(vibro: Int) {
        _uiState.update {
            it.copy(alarm = it.alarm?.copy(vibro = vibro))
        }
    }

    private fun updateFadeIn(fadeIn: Float) {
        _uiState.update {
            it.copy(alarm = it.alarm?.copy(fadeIn = fadeIn))
        }
    }

    private fun updateSnoozeDuration(duration: Int) {
        _uiState.update {
            it.copy(alarm = it.alarm?.copy(snoozeDuration = duration))
        }
    }

    private fun updateSnoozeCount(count: Int) {
        _uiState.update {
            it.copy(alarm = it.alarm?.copy(snoozeCount = count))
        }
    }

    private fun updateWakeUpCheck(duration: Int) {
        _uiState.update {
            it.copy(alarm = it.alarm?.copy(wakeUpCheck = duration))
        }
    }

    private fun updateLabel(label: String) {
        _uiState.update {
            it.copy(alarm = it.alarm?.copy(label = label))
        }
    }

    private fun updateEnabled(enabled: Boolean) {
        _uiState.update {
            it.copy(alarm = it.alarm?.copy(enabled = enabled))
        }
    }

    // ============================================================
    // SOUND MANAGEMENT - UI STATE ONLY (saved on SaveAlarm)
    // ============================================================

    private fun addMultipleSounds(uris: List<String>) {
        Log.d("viewmodel - add multiple sounds , uris:", "${uris}")
        viewModelScope.launch {
            if (uris.isEmpty()) {
                Log.d("viewmodel - add multiple sounds is empty true??? :", "${uris}")
                return@launch
            }

            val existingUris = _uiState.value.alarmSoundsWithMetadata.map { it.alarmSound.uri }.toSet()

            val copiedUris = mutableListOf<String>()
            uris.forEach { uriString ->
                try {
                    val uri = Uri.parse(uriString)
                    val fileName = audioFileManager.copyToInternalStorage(uri)
                    if (fileName != null) {
                        if (fileName !in existingUris && fileName !in copiedUris) {
                            copiedUris.add(fileName)
                            Log.d("ADD_SOUNDS", "Copied: $uriString -> $fileName")
                        } else {
                            Log.d("ADD_SOUNDS", "Skipped duplicate: $fileName")
                        }
                    } else {
                        Log.e("ADD_SOUNDS", "Failed to copy: $uriString")
                    }
                } catch (e: Exception) {
                    Log.e("ADD_SOUNDS", "Error copying URI: $uriString", e)
                }
            }

            if (copiedUris.isEmpty()) {
                Log.w("ADD_SOUNDS", "No files were copied successfully")
                return@launch
            }

            val soundsWithMetadata = audioFileManager.extractMetadataForSounds(
                copiedUris.map { uri ->
                    AlarmSound(
                        alarmId = 0L,
                        uri = uri,
                        daysPT = 0b0000000,
                        daysPO = 0b0000000
                    )
                }
            )

            _uiState.update { state ->
                state.copy(
                    alarmSoundsWithMetadata = state.alarmSoundsWithMetadata + soundsWithMetadata,
                    pendingAddedSounds = state.pendingAddedSounds + copiedUris
                )
            }
        }
    }

    private fun addMultipleSoundsAndSaveMultipleSoundsToDefaultAlarm(uris: List<String>) {
        Log.d("viewmodel - add multiple sounds + save to default , uris:", "${uris}")
        viewModelScope.launch {
            if (uris.isEmpty()) {
                Log.d("viewmodel - add multiple sounds is empty true??? :", "${uris}")
                return@launch
            }

            val existingUris = _uiState.value.alarmSoundsWithMetadata.map { it.alarmSound.uri }.toSet()
            val existingDefaultsUris = repository.getAlarmSoundEntriesSync(0L).map { it.uri }.toSet()

            val copiedUris = mutableListOf<String>()
            val copiedDefaultsUris = mutableListOf<String>()
            uris.forEach { uriString ->
                try {
                    val uri = Uri.parse(uriString)
                    val fileName = audioFileManager.copyToInternalStorage(uri)
                    if (fileName != null) {
                        if (fileName !in existingDefaultsUris && fileName !in copiedDefaultsUris) {
                            copiedDefaultsUris.add(fileName)
                        }
                        if (fileName !in existingUris && fileName !in copiedUris) {
                            copiedUris.add(fileName)
                            Log.d("ADD_SOUNDS", "Copied: $uriString -> $fileName")
                        } else {
                            Log.d("ADD_SOUNDS", "Skipped duplicate: $fileName")
                        }
                    } else {
                        Log.e("ADD_SOUNDS", "Failed to copy: $uriString")
                    }
                } catch (e: Exception) {
                    Log.e("ADD_SOUNDS", "Error copying URI: $uriString", e)
                }
            }

            if (copiedDefaultsUris.isNotEmpty()) {
                repository.addSoundsToAlarm(0L, copiedDefaultsUris)
            }

            if (copiedUris.isEmpty()) {
                Log.w("ADD_SOUNDS", "No files were copied successfully")
                return@launch
            }

            val soundsWithMetadata = audioFileManager.extractMetadataForSounds(
                copiedUris.map { uri ->
                    AlarmSound(
                        alarmId = 0L,
                        uri = uri,
                        daysPT = 0b0000000,
                        daysPO = 0b0000000
                    )
                }
            )

            _uiState.update { state ->
                state.copy(
                    alarmSoundsWithMetadata = state.alarmSoundsWithMetadata + soundsWithMetadata,
                    pendingAddedSounds = state.pendingAddedSounds + copiedUris
                )
            }
        }
    }

    private fun removeSound(uri: String) {
        _uiState.update { state ->
            state.copy(
                alarmSoundsWithMetadata = state.alarmSoundsWithMetadata.filter {
                    it.alarmSound.uri != uri
                },
                pendingRemovedSounds = state.pendingRemovedSounds + uri,
                pendingAddedSounds = state.pendingAddedSounds - uri
            )
        }
    }

    private fun updateSoundDaysPT(uri: String, days: Int) {
        _uiState.update { state ->
            val updatedSounds = state.alarmSoundsWithMetadata.map { soundWithMetadata ->
                if (soundWithMetadata.alarmSound.uri == uri) {
                    soundWithMetadata.copy(
                        alarmSound = soundWithMetadata.alarmSound.copy(daysPT = days)
                    )
                } else {
                    soundWithMetadata
                }
            }
            state.copy(alarmSoundsWithMetadata = updatedSounds)
        }
    }

    private fun updateSoundDaysPO(uri: String, days: Int) {
        _uiState.update { state ->
            val updatedSounds = state.alarmSoundsWithMetadata.map { soundWithMetadata ->
                if (soundWithMetadata.alarmSound.uri == uri) {
                    soundWithMetadata.copy(
                        alarmSound = soundWithMetadata.alarmSound.copy(daysPO = days)
                    )
                } else {
                    soundWithMetadata
                }
            }
            state.copy(alarmSoundsWithMetadata = updatedSounds)
        }
    }

    private fun clearAllSounds() {
        _uiState.update { state ->
            state.copy(
                alarmSoundsWithMetadata = emptyList(),
                pendingClearedSounds = true,
                pendingAddedSounds = emptyList(),
                pendingRemovedSounds = emptyList()
            )
        }
    }

    private fun refreshSounds() {
        viewModelScope.launch {
            val alarm = _uiState.value.alarm ?: return@launch
            val alarmId = alarm.id
            if (alarmId != null) {
                val rawSounds = repository.getAlarmSoundEntries(alarmId).firstOrNull() ?: emptyList()
                val soundsWithMetadata = audioFileManager.extractMetadataForSounds(rawSounds)
                _uiState.update { it.copy(alarmSoundsWithMetadata = soundsWithMetadata) }
            }
        }
    }

    // ============================================================
    // SAVE / DELETE
    // ============================================================

    private fun saveAlarm() {
        viewModelScope.launch {
            val alarmToSave = _uiState.value.alarm ?: return@launch
            val selectedDates = _uiState.value.selectedDates

            when {
                _uiState.value.isNewAlarm -> {
                    val newId = repository.insertAlarm(alarmToSave.copy(id = null))

                    Log.d("new alarm", "new id is${newId}")

                    if (selectedDates.isNotEmpty()) {
                        val datesId = repository.createDateSet(selectedDates)
                        repository.updateAlarmDatesId(newId, datesId)
                    }

                    saveSoundsToAlarm(newId)
                    loadAlarm(newId)

                    alarmScheduler.scheduleNextOccurrence(
                        alarm = alarmToSave.copy(id = newId),
                        selectedDates = _uiState.value.selectedDates
                    )
                }

                else -> {
                    val alarmId = alarmToSave.id ?: return@launch

                    if (selectedDates.isNotEmpty()) {
                        updateDatesToDatabase(selectedDates)
                    } else if (alarmToSave.datesId != null) {
                        clearDatesToDatabase()
                    }

                    val updatedAlarm = _uiState.value.alarm ?: return@launch
                    repository.updateAlarm(updatedAlarm)

                    saveSoundsToAlarm(alarmId)

                    alarmScheduler.scheduleNextOccurrence(
                        alarm = updatedAlarm,
                        selectedDates = _uiState.value.selectedDates
                    )
                }
            }
        }
    }










    private suspend fun saveSoundsToAlarm(alarmId: Long) {
        val pendingAdded = _uiState.value.pendingAddedSounds
        val pendingRemoved = _uiState.value.pendingRemovedSounds
        val pendingCleared = _uiState.value.pendingClearedSounds

        Log.d("SaveSounds", "alarmId=$alarmId | added=${pendingAdded.size} | removed=${pendingRemoved.size} | cleared=$pendingCleared")
        Log.d("SaveSounds", "  pendingAdded: $pendingAdded")
        Log.d("SaveSounds", "  pendingRemoved: $pendingRemoved")

        if (pendingCleared) {
            Log.d("SaveSounds", "  Clearing all sounds for alarm $alarmId")
            repository.clearSoundsForAlarm(alarmId)

            if (pendingAdded.isNotEmpty()) {
                Log.d("SaveSounds", "  Adding ${pendingAdded.size} sounds to alarm $alarmId")
                repository.addSoundsToAlarm(alarmId, pendingAdded)
            }
        } else {
            pendingRemoved.forEach { uri ->
                Log.d("SaveSounds", "  Removing sound: $uri")
                repository.removeSoundFromAlarm(alarmId, uri)
                val remainingUses = repository.countByUri(uri)
                Log.d("SaveSounds", "    remainingUses for '$uri': $remainingUses")
                if (remainingUses == 0) {
                    audioFileManager.deleteSoundFile(uri)
                    Log.d("SaveSounds", "    Deleted file: $uri")
                }
            }

            if (pendingAdded.isNotEmpty()) {
                Log.d("SaveSounds", "  Adding ${pendingAdded.size} sounds to alarm $alarmId")
                repository.addSoundsToAlarm(alarmId, pendingAdded)
            }
        }

        _uiState.value.alarmSoundsWithMetadata.forEach { soundWithMeta ->
            Log.d("SaveSounds", "  Updating days | uri=${soundWithMeta.alarmSound.uri} | PT=${soundWithMeta.alarmSound.daysPT} | PO=${soundWithMeta.alarmSound.daysPO}")
            repository.updateSoundDaysPT(alarmId, soundWithMeta.alarmSound.uri, soundWithMeta.alarmSound.daysPT)
            repository.updateSoundDaysPO(alarmId, soundWithMeta.alarmSound.uri, soundWithMeta.alarmSound.daysPO)
        }

        val rawSounds = repository.getAlarmSoundEntries(alarmId).firstOrNull() ?: emptyList()
        Log.d("SaveSounds", "  Refreshed from DB: ${rawSounds.size} sounds")
        rawSounds.forEach { sound ->
            Log.d("SaveSounds", "    uri=${sound.uri} | PT=${sound.daysPT} | PO=${sound.daysPO}")
        }
        val soundsWithMetadata = audioFileManager.extractMetadataForSounds(rawSounds)
        _uiState.update { it.copy(alarmSoundsWithMetadata = soundsWithMetadata) }
    }

    private fun deleteAlarm() {
        viewModelScope.launch {
            val alarmToDelete = _uiState.value.alarm ?: return@launch
            val alarmId = alarmToDelete.id

            if (_uiState.value.isDefault) {
                repository.resetDefaultAlarm()
                val default = repository.getDefaultAlarm()
                _uiState.update {
                    it.copy(
                        alarm = default,
                        isDefault = true
                    )
                }
            } else if (alarmId != null) {
                if (alarmToDelete.datesId != null) {
                    repository.deleteDateSet(alarmToDelete.datesId!!)
                }

                val sounds = repository.getAlarmSoundEntriesSync(alarmId)
                repository.deleteAlarmById(alarmId)

                sounds.forEach { sound ->
                    val remainingUses = repository.countByUri(sound.uri)
                    if (remainingUses == 0) {
                        audioFileManager.deleteSoundFile(sound.uri)
                    }
                }

                _uiState.update { it.copy(alarm = null) }
            }
        }
    }

    fun hasUnsavedChanges(): Boolean {
        val currentAlarm = _uiState.value.alarm ?: return false

        if (_uiState.value.isNewAlarm) return true


        val savedAlarm = runBlocking { repository.getAlarmById(currentAlarm.id!!) }
        if (savedAlarm == null) return true

        if (currentAlarm != savedAlarm) return true

        val savedDates = runBlocking {
            if (savedAlarm.datesId != null) {
                repository.getDateItems(savedAlarm.datesId!!).map { it.timestamp }
            } else {
                emptyList()
            }
        }
        if (_uiState.value.selectedDates.sorted() != savedDates.sorted()) return true

        if (_uiState.value.pendingAddedSounds.isNotEmpty()) return true
        if (_uiState.value.pendingRemovedSounds.isNotEmpty()) return true
        if (_uiState.value.pendingClearedSounds) return true


        val savedSounds = runBlocking {
            repository.getAlarmSoundEntriesSync(currentAlarm.id!!)
        }
        val currentSounds = _uiState.value.alarmSoundsWithMetadata.map { it.alarmSound }

        if (currentSounds.size != savedSounds.size) return true

        currentSounds.forEach { currentSound ->
            val savedSound = savedSounds.find { it.uri == currentSound.uri }
            if (savedSound == null) return true
            if (currentSound.daysPT != savedSound.daysPT) return true
            if (currentSound.daysPO != savedSound.daysPO) return true
        }

        return false
    }

    private suspend fun updateDatesToDatabase(timestamps: List<Long>) {
        val currentAlarm = _uiState.value.alarm ?: return

        val currentDatesId = currentAlarm.datesId
        Log.d("currentId", "datesId: $currentDatesId")

        if (currentDatesId != null) {
            repository.updateDateSet(currentDatesId, timestamps)
            Log.d("updateDates", "Updated existing DateSet: $currentDatesId")
        } else {
            val newDateSetId = repository.createDateSet(timestamps)
            Log.d("newId", "datesId: $newDateSetId")

            _uiState.update {
                it.copy(alarm = currentAlarm.copy(datesId = newDateSetId))
            }
        }
    }

    private suspend fun clearDatesToDatabase() {
        val currentAlarm = _uiState.value.alarm ?: return

        currentAlarm.datesId?.let { datesId ->
            repository.deleteDateSet(datesId)

            _uiState.update {
                it.copy(alarm = currentAlarm.copy(datesId = null))
            }
        }
    }

    // ============================================================
    // HELPER FUNCTIONS
    // ============================================================

    fun getPTSoundsForDay(dayMask: Int): List<AlarmSoundWithMetadata> {
        return _uiState.value.alarmSoundsWithMetadata.filter {
            (it.alarmSound.daysPT and dayMask) != 0
        }
    }

    fun getPOSoundsForDay(dayMask: Int): List<AlarmSoundWithMetadata> {
        return _uiState.value.alarmSoundsWithMetadata.filter {
            (it.alarmSound.daysPO and dayMask) != 0
        }
    }

    fun isSoundAdded(uri: String): Boolean {
        return _uiState.value.alarmSoundsWithMetadata.any { it.alarmSound.uri == uri }
    }

    fun isSoundPlaying(uri: String): Boolean {
        return _rotationState.value.playingSoundUri == uri
    }

    fun getRotationState(): RotationState = _rotationState.value

    fun hasChanges(): Boolean {
        return true
    }

    fun cleanupSoundPlayer() {
        rotationJob?.cancel()
        rotationJob = null
        positionUpdateJob?.cancel()
        positionUpdateJob = null
        audioPlayer.release()
        _rotationState.value = RotationState()
    }

    fun discardChanges() {
        viewModelScope.launch {
            val pendingAdded = _uiState.value.pendingAddedSounds

            pendingAdded.forEach { uri ->
                val remainingUses = repository.countByUri(uri)
                if (remainingUses == 0) {
                    audioFileManager.deleteSoundFile(uri)
                }
            }

            _uiState.update {
                it.copy(
                    pendingAddedSounds = emptyList(),
                    pendingRemovedSounds = emptyList(),
                    pendingClearedSounds = false
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        discardChanges()
        audioPlayer.release()
        cleanupSoundPlayer()
    }

    // ============================================================
    // SKIP ONCE TOGGLE
    // ============================================================

    private fun toggleSkipOnce() {
        viewModelScope.launch {
            val currentAlarm = _uiState.value.alarm ?: return@launch
            val selectedDates = _uiState.value.selectedDates

            val now = System.currentTimeMillis()
            val isCurrentlySkipped = currentAlarm.skipUntilTimestamp != null &&
                    currentAlarm.skipUntilTimestamp!! > now

            val updatedAlarm = if (isCurrentlySkipped) {
                // ✅ UNSKIP
                currentAlarm.copy(skipUntilTimestamp = null)
            } else {
                // ✅ SKIP - get second soonest or fallback to next day
                val nextOccurrence = getSecondSoonestAlarmTimestamp(
                    alarmTime = currentAlarm.time,
                    alarmDays = currentAlarm.days,
                    selectedDates = selectedDates,
                    currentTime = now
                )

                // ✅ If no second occurrence (single date), skip to tomorrow
                val skipTimestamp = if (nextOccurrence == null || nextOccurrence == 0L) {
                    // Single date alarm - skip to next day
                    val singleDate = selectedDates.firstOrNull()
                    if (singleDate != null && singleDate > now) {
                        // If the date is in the future, add 1 day
                        singleDate + 86400_000L
                    } else {
                        // Fallback: tomorrow at alarm time
                        val calendar = Calendar.getInstance().apply { timeInMillis = now }
                        calendar.set(Calendar.HOUR_OF_DAY, currentAlarm.time / 60)
                        calendar.set(Calendar.MINUTE, currentAlarm.time % 60)
                        calendar.set(Calendar.SECOND, 0)
                        calendar.set(Calendar.MILLISECOND, 0)
                        if (calendar.timeInMillis <= now) {
                            calendar.add(Calendar.DAY_OF_YEAR, 1)
                        }
                        calendar.timeInMillis
                    }
                } else {
                    nextOccurrence
                }

                currentAlarm.copy(skipUntilTimestamp = skipTimestamp)
            }

            _uiState.update {
                Log.d("onSkip", "skipUntilTimestamp = ${it.alarm?.skipUntilTimestamp}")
                it.copy(alarm = updatedAlarm)
            }
        }
    }

    fun isAlarmSkipped(): Boolean {
        val alarm = _uiState.value.alarm ?: return false
        val now = System.currentTimeMillis()
        return alarm.skipUntilTimestamp != null && alarm.skipUntilTimestamp!! > now
    }

    // ============================================================
    // HELPER FUNCTIONS
    // ============================================================

    fun getAlarmDisplayTime(): String {
        val alarm = _uiState.value.alarm ?: return ""

        // Get current time in minutes from midnight
        val now = Calendar.getInstance()
        val currentMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)

        // Add alarm time (minutes from midnight)
        val totalMinutes = (currentMinutes + alarm.time) % (24 * 60)

        // Format as HH:MM
        return String.format("%02d:%02d", totalMinutes / 60, totalMinutes % 60)
    }

    private fun combineDateWithTime(dateTimestamp: Long, minutesFromMidnight: Int): Long {
        val calendar = Calendar.getInstance()

        calendar.timeInMillis = dateTimestamp
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        calendar.set(year, month, day, 0, 0, 0)
        calendar.set(Calendar.MILLISECOND, 0)

        calendar.add(Calendar.MINUTE, minutesFromMidnight)

        return calendar.timeInMillis
    }

    fun hasDateMode(): Boolean {
        return _uiState.value.alarm?.datesId != null
    }

    fun getSelectedDatesCount(): Int {
        return _uiState.value.selectedDates.size
    }

    fun isDateSelected(timestamp: Long): Boolean {
        return _uiState.value.selectedDates.contains(timestamp)
    }
}

// ============================================================
// UI STATE
// ============================================================

data class EditAlarmUiState(
    val alarm: Alarm? = null,
    val alarmSoundsWithMetadata: List<AlarmSoundWithMetadata> = emptyList(),
    val selectedDates: List<Long> = emptyList(),
    val isLoading: Boolean = true,
    val isDefault: Boolean = false,
    val isNewAlarm: Boolean = false,
    val pendingAddedSounds: List<String> = emptyList(),
    val pendingRemovedSounds: List<String> = emptyList(),
    val pendingClearedSounds: Boolean = false,
    val isTaskManagementDialogOpened: Boolean = false
)

// ============================================================
// ROTATION STATE
// ============================================================

data class RotationState(
    val currentAngle: Float = 0f,
    val playingSoundUri: String? = null,
    val currentTime: Int = 0,
    val duration: Int = 0
)