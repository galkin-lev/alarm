//// EditAlarmViewModel.kt
//package mob.alarm.solupp.features.copy
//
//import android.net.Uri
//import android.util.Log
//import kotlinx.coroutines.launch
//import androidx.lifecycle.ViewModel
//import androidx.lifecycle.viewModelScope
//import kotlinx.coroutines.async
//import kotlinx.coroutines.flow.*
//import kotlinx.coroutines.coroutineScope
//import mob.alarm.solupp.core.utils.AudioFileManager
//import mob.alarm.solupp.features.common.data.*
//import kotlinx.coroutines.delay
//import kotlinx.coroutines.runBlocking
//import mob.alarm.solupp.core.audio.AudioPlayer
//import mob.alarm.solupp.features.alarm.helpers.TaskType
//import org.json.JSONObject
//import kotlin.time.Duration.Companion.milliseconds
//
//class EditAlarmViewModel(
//    private val repository: AlarmRepository,
//    private val audioFileManager: AudioFileManager,
//    private val audioPlayer: AudioPlayer
//) : ViewModel() {
//
//    // ===== State =====
//    private val _uiState = MutableStateFlow(EditAlarmUiState(isLoading = true))
//    val uiState: StateFlow<EditAlarmUiState> = _uiState.asStateFlow()
//
//    // ===== Disk Rotation State =====
//    private val _rotationState = MutableStateFlow(RotationState())
//    val rotationState: StateFlow<RotationState> = _rotationState.asStateFlow()
//
//    private var rotationJob: kotlinx.coroutines.Job? = null
//    private var positionUpdateJob: kotlinx.coroutines.Job? = null
//
//
//    var isDataLoaded = false
//
//
//    // ============================================================
//    // EVENT HANDLER
//    // ============================================================
//
//    fun onEvent(event: EditAlarmEvent) {
//        when (event) {
//            // ===== Load Events =====
//            is EditAlarmEvent.LoadAlarm -> loadAlarm(event.alarmId)
//            EditAlarmEvent.LoadDefaultAlarm -> loadDefaultAlarm(isNew = false)
//            EditAlarmEvent.LoadDefaultForNewAlarm -> loadDefaultAlarm(isNew = true)
//
//            // ===== Alarm Settings =====
//            is EditAlarmEvent.UpdateTime -> updateTime(event.time)
//            is EditAlarmEvent.UpdateDays -> updateDays(event.days)
//            is EditAlarmEvent.UpdateTasks -> updateTasks(event.tasks)  // ✅ Renamed from UpdateErrands
//            is EditAlarmEvent.UpdateHabit -> updateHabit(event.habit)
//            is EditAlarmEvent.UpdateVolumePT -> updateVolumePT(event.volume)
//            is EditAlarmEvent.UpdateVolumePO -> updateVolumePO(event.volume)
//            is EditAlarmEvent.UpdateVibro -> updateVibro(event.vibro)
//            is EditAlarmEvent.UpdateFadeIn -> updateFadeIn(event.fadeIn)
//            is EditAlarmEvent.UpdateSnoozeDuration -> updateSnoozeDuration(event.duration)
//            is EditAlarmEvent.UpdateSnoozeCount -> updateSnoozeCount(event.count)
//            is EditAlarmEvent.UpdateWakeUpCheck -> updateWakeUpCheck(event.duration)
//            is EditAlarmEvent.UpdateLabel -> updateLabel(event.label)
//            is EditAlarmEvent.UpdateEnabled -> updateEnabled(event.enabled)
//
//            // ===== Task Config Events =====
//            is EditAlarmEvent.UpdateTaskConfig -> updateTaskConfig(event.taskId, event.configJson)
//            is EditAlarmEvent.UpdateLightLockThreshold -> updateLightLockThreshold(event.threshold)
//            is EditAlarmEvent.UpdateMathDifficulty -> updateMathDifficulty(
//                event.difficulty,
//                event.count
//            )
//
//            is EditAlarmEvent.UpdateOpenAppPackage -> updateOpenAppPackage(event.packageName)
//            is EditAlarmEvent.UpdateLightLockDuration -> updateLightLockDuration(event.durationSeconds)  // new
//
//            // ===== Card Retype Sentence Events =====
//            is EditAlarmEvent.AddCardRetypeSentence -> addCardRetypeSentence(event.content)
//            is EditAlarmEvent.AddMultipleCardRetypeSentences -> addMultipleCardRetypeSentences(event.contents)
//            is EditAlarmEvent.RemoveCardRetypeSentence -> removeCardRetypeSentence(event.id)
//            is EditAlarmEvent.UpdateCardRetypeSentence -> updateCardRetypeSentence(event.sentence)
//            is EditAlarmEvent.ToggleSuspendCardRetypeSentence -> toggleSuspendCardRetypeSentence(
//                event.id
//            )
//
//            EditAlarmEvent.LoadCardRetypeSentences -> loadCardRetypeSentences()
//
//            // ===== Date Events =====
//            is EditAlarmEvent.UpdateDates -> updateDates(event.timestamps)
//            EditAlarmEvent.ClearDates -> clearDates()
//
//            // ===== Sound Management =====
//            is EditAlarmEvent.AddMultipleSounds -> addMultipleSounds(event.uris)
//            is EditAlarmEvent.RemoveSound -> removeSound(event.uri)
//            is EditAlarmEvent.UpdateSoundDaysPT -> updateSoundDaysPT(event.uri, event.days)
//            is EditAlarmEvent.UpdateSoundDaysPO -> updateSoundDaysPO(event.uri, event.days)
//            EditAlarmEvent.ClearAllSounds -> clearAllSounds()
//            EditAlarmEvent.RefreshSounds -> refreshSounds()
//
//            // ===== Disk Rotation + Audio =====
//            is EditAlarmEvent.TogglePlaySound -> togglePlaySound(event.uri)
//            EditAlarmEvent.StopAllSounds -> stopAllSounds()
//            is EditAlarmEvent.SeekAudio -> seekAudio(event.position)
//
//            // ===== Save / Delete =====
//            EditAlarmEvent.SaveAlarm -> saveAlarm()
//            EditAlarmEvent.DeleteAlarm -> deleteAlarm()
//
//            // skip once
//            EditAlarmEvent.ToggleSkipOnce -> toggleSkipOnce()
//        }
//    }
//
//    // ============================================================
//    // LOAD FUNCTIONS
//    // ============================================================
//
//    private var loadedAlarmId: Long? = null
//
//    // ============================================================
//    // LOAD FUNCTIONS
//    // ============================================================
//
//    private fun loadDefaultAlarm(isNew: Boolean = false) {
//        viewModelScope.launch {
//            Log.d("loadDefault", "isNew=${isNew}, loadedAlarmId=${loadedAlarmId}")
//
//            _uiState.update { it.copy(isLoading = true) }
//            try {
//                var default = repository.getDefaultAlarm()
//                if (default == null) {
//                    repository.resetDefaultAlarm()
//                    default = repository.getDefaultAlarm()
//                }
//
//                if (default != null) {
//                    _uiState.update {
//                        it.copy(
//                            alarm = default,
//                            isDefault = !isNew,
//                            isNewAlarm = isNew,
//                            isLoading = false
//                        )
//                    }
//
//                    // ✅ Only skip if this is the same alarm already loaded
//                    if (loadedAlarmId != default.id) {
//                        loadAllData()
//                        loadedAlarmId = default.id
//                    }
//                } else {
//                    _uiState.update { it.copy(isLoading = false) }
//                }
//            } catch (e: Exception) {
//                e.printStackTrace()
//                _uiState.update { it.copy(isLoading = false) }
//            }
//        }
//    }
//
//    private fun loadAlarm(alarmId: Long) {
//        viewModelScope.launch {
//            Log.d("loadalarm", "Loading alarm ID: $alarmId (loaded: $loadedAlarmId)")
//
//            _uiState.update { it.copy(isLoading = true) }
//            try {
//                val alarm = repository.getAlarmById(alarmId)
//                if (alarm != null) {
//                    _uiState.update {
//                        it.copy(
//                            alarm = alarm,
//                            isDefault = alarmId == 0L,
//                            isNewAlarm = false,
//                            isLoading = false
//                        )
//                    }
//
//                    // ✅ Always load if this is a different alarm
//                    if (loadedAlarmId != alarmId) {
//                        loadAllData()
//                        loadedAlarmId = alarmId
//                    }
//                } else {
//                    loadDefaultAlarm(isNew = false)
//                }
//            } catch (e: Exception) {
//                e.printStackTrace()
//                _uiState.update { it.copy(isLoading = false) }
//            }
//        }
//    }
//
//    // ✅ Force reload (when saving, etc.)
//    fun forceReload(alarmId: Long?) {
//        loadedAlarmId = null  // Reset to force reload
//        if (alarmId != null) {
//            loadAlarm(alarmId)
//        } else {
//            loadDefaultAlarm(isNew = true)
//        }
//    }
//    private suspend fun loadAllData() = coroutineScope {
//        val alarm = _uiState.value.alarm ?: return@coroutineScope
//
//        Log.d("loadAllData - alarmId", "${_uiState.value.alarm?.id}")
//
//        // Load task configs
//        val taskConfigsDeferred = async {
//            val enabledTaskIds = TaskType.getEnabledTaskIds(alarm.tasks)
//            if (enabledTaskIds.isNotEmpty()) {
//                repository.getAllTaskConfigs().associateBy { it.taskId }
//            } else {
//                emptyMap()
//            }
//        }
//
//        // Load card retype sentences
//        val sentencesDeferred = async {
//            if (TaskType.isEnabled(alarm.tasks, TaskType.CARD_RETYPE)) {
//                repository.getAllSentencesSuspend()
//            } else {
//                emptyList()
//            }
//        }
//
//        // Load sounds
//        val soundsDeferred = async {
//            val rawSounds = repository.getAlarmSoundEntries(alarm.id).firstOrNull() ?: emptyList()
//            audioFileManager.extractMetadataForSounds(rawSounds)
//        }
//
//        // Load dates
//        val datesDeferred = async {
//            if (alarm.datesId != null) {
//                repository.getDateItems(alarm.datesId!!.toInt())
//            } else {
//                emptyList()
//            }
//        }
//
//
//        Log.d("viewModelDates", "${alarm.datesId}")
//
//        _uiState.update {
//            it.copy(
//                taskConfigs = taskConfigsDeferred.await(),
//                cardRetypeSentences = sentencesDeferred.await(),
//                alarmSoundsWithMetadata = soundsDeferred.await(),
//                selectedDates = datesDeferred.await().map { it.timestamp }
//            )
//        }
//    }
//
//    // ============================================================
//    // TASK CONFIG FUNCTIONS
//    // ============================================================
//
//    private fun updateTasks(tasks: Int) {
//        _uiState.update {
//            it.copy(alarm = it.alarm?.copy(tasks = tasks))
//        }
//    }
//
//    private fun updateTaskConfig(taskId: Int, configJson: String) {
//        viewModelScope.launch {
//            repository.saveTaskConfig(taskId, configJson)
//            // Refresh task configs in UI state
//            val updatedConfigs = repository.getAllTaskConfigs().associateBy { it.taskId }
//            _uiState.update {
//                it.copy(taskConfigs = updatedConfigs)
//            }
//        }
//    }
//
//    // ===== Light Lock =====
//
//    private fun updateLightLockThreshold(threshold: Int) {
//        val taskId = TaskType.TASK_ID_LIGHT_LOCK
//        // Get existing duration or use default
//        val existingConfig = _uiState.value.taskConfigs[taskId]
//        val durationSeconds = if (existingConfig != null) {
//            try {
//                JSONObject(existingConfig.configJson).optInt("durationSeconds", 10)
//            } catch (e: Exception) {
//                10
//            }
//        } else {
//            10 // Default duration
//        }
//
//        val configJson = """{"threshold": $threshold, "durationSeconds": $durationSeconds}"""
//        updateTaskConfig(taskId, configJson)
//    }
//
//    private fun updateLightLockDuration(durationSeconds: Int) {
//        val taskId = TaskType.TASK_ID_LIGHT_LOCK
//        // Get existing threshold or use default
//        val existingConfig = _uiState.value.taskConfigs[taskId]
//        val threshold = if (existingConfig != null) {
//            try {
//                JSONObject(existingConfig.configJson).optInt("threshold", 100)
//            } catch (e: Exception) {
//                100
//            }
//        } else {
//            100 // Default threshold
//        }
//
//        val configJson = """{"threshold": $threshold, "durationSeconds": $durationSeconds}"""
//        updateTaskConfig(taskId, configJson)
//    }
//
//    private fun updateMathDifficulty(difficulty: String, count: Int) {
//        val taskId = TaskType.TASK_ID_MATH
//        val configJson = """{"difficulty": "$difficulty", "count": $count}"""
//        updateTaskConfig(taskId, configJson)
//    }
//
//    private fun updateOpenAppPackage(packageName: String) {
//        val taskId = TaskType.TASK_ID_OPEN_APP
//        val configJson = """{"packageName": "$packageName"}"""
//        updateTaskConfig(taskId, configJson)
//    }
//
//    // ============================================================
//    // CARD RETYPE SENTENCE FUNCTIONS
//    // ============================================================
//
//    private fun addCardRetypeSentence(content: String) {
//        viewModelScope.launch {
//            if (content.isNotBlank()) {
//                repository.addSentence(content.trim())
//                loadCardRetypeSentences()
//            }
//        }
//    }
//
//    private fun addMultipleCardRetypeSentences(contents: List<String>) {
//        viewModelScope.launch {
//            val validContents = contents.filter { it.isNotBlank() }.map { it.trim() }
//            if (validContents.isNotEmpty()) {
//                repository.addSentences(validContents)
//                loadCardRetypeSentences()
//            }
//        }
//    }
//
//    private fun removeCardRetypeSentence(id: Long) {
//        viewModelScope.launch {
//            repository.deleteSentence(id)
//            loadCardRetypeSentences()
//        }
//    }
//
//    private fun updateCardRetypeSentence(sentence: CardRetypeSentence) {
//        viewModelScope.launch {
//            repository.updateSentence(sentence)
//            loadCardRetypeSentences()
//        }
//    }
//
//    private fun toggleSuspendCardRetypeSentence(id: Long) {
//        viewModelScope.launch {
//            val sentence = _uiState.value.cardRetypeSentences.find { it.id == id }
//            sentence?.let {
//                if (it.suspended) {
//                    repository.unsuspendSentence(id)
//                } else {
//                    repository.suspendSentence(id)
//                }
//                loadCardRetypeSentences()
//            }
//        }
//    }
//
//    private fun loadCardRetypeSentences() {
//        viewModelScope.launch {
//            val sentences = repository.getAllSentencesSuspend()
//            _uiState.update {
//                it.copy(cardRetypeSentences = sentences)
//            }
//        }
//    }
//
//    // ============================================================
//    // DATE FUNCTIONS
//    // ============================================================
//
//
//    /**
//     * Update selected dates in UI state only.
//     * Converts date components from timestamps and combines with alarm time.
//     */
//    private fun updateDates(selectedDates: List<Long>) {
//
//
//        if (selectedDates.isEmpty()) {
//            Log.d("updateDates", "empty")
//            clearDates()
//            return
//        }
//
//
//        val alarm = _uiState.value.alarm ?: return
//        val minutesFromMidnight = alarm.time // minutes from midnight
//
//        val formattedDates = selectedDates.map { rawTimestamp ->
//            combineDateWithTime(rawTimestamp, minutesFromMidnight)
//        }
//        Log.d("updateDates", "formatted dates: ${formattedDates.toString()}")
//
//        _uiState.update {
//
//            it.copy(selectedDates = formattedDates)
//
//        }
//
//    }
//
//    /**
//     * Clear selected dates in UI state only.
//     */
//    private fun clearDates() {
//        _uiState.update {
//            it.copy(selectedDates = emptyList())
//        }
//    }
//
//
//    /**
//     * Update alarm dates with timestamps in database.
//     * Should only be called internally (e.g., on save).
//     */
//
//
//    /**
//     * Clear all dates from alarm in database.
//     * Should only be called internally (e.g., on save).
//     */
//
//
//    /**
//     * Get selected dates as timestamps
//     */
//    fun getSelectedDates(): List<Long> {
//        return _uiState.value.selectedDates
//    }
//
//    /**
//     * Check if alarm has dates
//     */
//    fun hasDates(): Boolean {
//        return _uiState.value.alarm?.datesId != null
//    }
//
//    //
//
//    // ============================================================
//    // DISK ROTATION + AUDIO PLAYBACK
//    // ============================================================
//
//    private fun togglePlaySound(uri: String) {
//        val currentState = _rotationState.value
//        val alarm = _uiState.value.alarm
//
//        if (currentState.playingSoundUri == uri) {
//            stopAllSounds()
//        } else {
//            stopAllSounds()
//
//            alarm?.let {
//                audioPlayer.playWithSettings(
//                    uri = uri,
//                    volume = it.volumePT,
//                    fadeIn = it.fadeIn,
//                    useAlarmStream = true
//                ) {
//                    stopAllSounds()
//                }
//            }
//
//            _rotationState.update {
//                it.copy(
//                    playingSoundUri = uri,
//                    currentAngle = 0f,
//                )
//            }
//
//            startPositionTracking()
//            startRotation()
//        }
//    }
//
//    private fun seekAudio(position: Int) {
//        audioPlayer.seekTo(position)
//        _rotationState.update {
//            it.copy(currentTime = position)
//        }
//    }
//
//    private fun stopAllSounds() {
//        rotationJob?.cancel()
//        rotationJob = null
//        positionUpdateJob?.cancel()
//        positionUpdateJob = null
//        audioPlayer.stop()
//        _rotationState.update {
//            it.copy(
//                currentAngle = 0f,
//                playingSoundUri = null,
//                currentTime = 0
//            )
//        }
//    }
//
//    private fun startRotation() {
//        rotationJob?.cancel()
//        rotationJob = null
//
//        var angle = 0f
//
//        rotationJob = viewModelScope.launch {
//            while (true) {
//                delay(16.milliseconds)
//                angle += 0.36f
//                if (angle > 360f) angle -= 360f
//                _rotationState.update {
//                    it.copy(
//                        currentAngle = angle,
//                    )
//                }
//            }
//        }
//    }
//
//    private fun startPositionTracking() {
//        positionUpdateJob?.cancel()
//        positionUpdateJob = viewModelScope.launch {
//            while (true) {
//                delay(100)
//
//                val currentTime = audioPlayer.getCurrentTime()
//                val duration = audioPlayer.getDuration()
//                _rotationState.update {
//                    it.copy(
//                        currentTime = currentTime,
//                        duration = duration
//                    )
//                }
//            }
//        }
//    }
//
//    // ============================================================
//    // ALARM UPDATE FUNCTIONS - UI STATE ONLY
//    // ============================================================
//
//    // also updates dates if they were selected
//    private fun updateTime(time: Int) {
//        _uiState.update { state ->
//            val updatedState = state.copy(alarm = state.alarm?.copy(time = time))
//
//            // If there are selected dates, recalculate them with the new time
//            if (state.selectedDates.isNotEmpty()) {
//                val recalculatedDates = state.selectedDates.map { dateTimestamp ->
//                    // Extract just the date part from the existing timestamp and combine with new time
//                    combineDateWithTime(dateTimestamp, time)
//                }
//                updatedState.copy(selectedDates = recalculatedDates)
//            } else {
//                updatedState
//            }
//        }
//    }
//
//    private fun updateDays(days: Int) {
//        _uiState.update {
//            it.copy(alarm = it.alarm?.copy(days = days))
//        }
//    }
//
//    private fun updateHabit(habit: Int) {
//        _uiState.update {
//            it.copy(alarm = it.alarm?.copy(habit = habit))
//        }
//    }
//
//    private fun updateVolumePT(volume: Float) {
//        _uiState.update {
//            it.copy(alarm = it.alarm?.copy(volumePT = volume))
//        }
//    }
//
//    private fun updateVolumePO(volume: Float) {
//        _uiState.update {
//            it.copy(alarm = it.alarm?.copy(volumePO = volume))
//        }
//    }
//
//    private fun updateVibro(vibro: Int) {
//        _uiState.update {
//            it.copy(alarm = it.alarm?.copy(vibro = vibro))
//        }
//    }
//
//    private fun updateFadeIn(fadeIn: Float) {
//        _uiState.update {
//            it.copy(alarm = it.alarm?.copy(fadeIn = fadeIn))
//        }
//    }
//
//    private fun updateSnoozeDuration(duration: Int) {
//        _uiState.update {
//            it.copy(alarm = it.alarm?.copy(snoozeDuration = duration))
//        }
//    }
//
//    private fun updateSnoozeCount(count: Int) {
//        _uiState.update {
//            it.copy(alarm = it.alarm?.copy(snoozeCount = count))
//        }
//    }
//
//    private fun updateWakeUpCheck(duration: Int) {
//        _uiState.update {
//            it.copy(alarm = it.alarm?.copy(wakeUpCheck = duration))
//        }
//    }
//
//    private fun updateLabel(label: String) {
//        _uiState.update {
//            it.copy(alarm = it.alarm?.copy(label = label))
//        }
//    }
//
//    private fun updateEnabled(enabled: Boolean) {
//        _uiState.update {
//            it.copy(alarm = it.alarm?.copy(enabled = enabled))
//        }
//    }
//
//    // ============================================================
//    // SOUND MANAGEMENT - UI STATE + DATABASE (immediate)
//    // ============================================================
//
//    private fun addMultipleSounds(uris: List<String>) {
//        Log.d("viewmodel - add multiple sounds , uris:", "${uris}")
//        viewModelScope.launch {
//            val alarm = _uiState.value.alarm ?: return@launch
//            if (uris.isEmpty()) {
//                Log.d("viewmodel - add multiple sounds is empty true??? :", "${uris}")
//                return@launch
//            }
//
//            val copiedUris = mutableListOf<String>()
//            uris.forEach { uriString ->
//                try {
//                    val uri = Uri.parse(uriString)
//                    val fileName = audioFileManager.copyToInternalStorage(uri)
//                    if (fileName != null) {
//                        copiedUris.add(fileName)
//                        Log.d("ADD_SOUNDS", "Copied: $uriString -> $fileName")
//                    } else {
//                        Log.e("ADD_SOUNDS", "Failed to copy: $uriString")
//                    }
//                } catch (e: Exception) {
//                    Log.e("ADD_SOUNDS", "Error copying URI: $uriString", e)
//                }
//            }
//
//            if (copiedUris.isEmpty()) {
//                Log.w("ADD_SOUNDS", "No files were copied successfully")
//                return@launch
//            }
//
//            repository.addSoundsToAlarm(alarm.id, copiedUris)
//            refreshSounds()
//        }
//    }
//
//    private fun removeSound(uri: String) {
//        viewModelScope.launch {
//            val alarm = _uiState.value.alarm ?: return@launch
//            repository.removeSoundFromAlarm(alarm.id, uri)
//
//            val remainingUses = repository.countByUri(uri)
//            if (remainingUses == 0) {
//                audioFileManager.deleteSoundFile(uri)
//            }
//
//            refreshSounds()
//        }
//    }
//
//    private fun updateSoundDaysPT(uri: String, days: Int) {
//        viewModelScope.launch {
//            val alarm = _uiState.value.alarm ?: return@launch
//            repository.updateSoundDaysPT(alarm.id, uri, days)
//
//            _uiState.update { state ->
//                val updatedSounds = state.alarmSoundsWithMetadata.map { soundWithMetadata ->
//                    if (soundWithMetadata.alarmSound.uri == uri) {
//                        val updatedAlarmSound = soundWithMetadata.alarmSound.copy(daysPT = days)
//                        soundWithMetadata.copy(alarmSound = updatedAlarmSound)
//                    } else {
//                        soundWithMetadata
//                    }
//                }
//                state.copy(alarmSoundsWithMetadata = updatedSounds)
//            }
//        }
//    }
//
//    private fun updateSoundDaysPO(uri: String, days: Int) {
//        viewModelScope.launch {
//            val alarm = _uiState.value.alarm ?: return@launch
//            repository.updateSoundDaysPO(alarm.id, uri, days)
//
//            _uiState.update { state ->
//                val updatedSounds = state.alarmSoundsWithMetadata.map { soundWithMetadata ->
//                    if (soundWithMetadata.alarmSound.uri == uri) {
//                        val updatedAlarmSound = soundWithMetadata.alarmSound.copy(daysPO = days)
//                        soundWithMetadata.copy(alarmSound = updatedAlarmSound)
//                    } else {
//                        soundWithMetadata
//                    }
//                }
//                state.copy(alarmSoundsWithMetadata = updatedSounds)
//            }
//        }
//    }
//
//    private fun clearAllSounds() {
//        viewModelScope.launch {
//            val alarm = _uiState.value.alarm ?: return@launch
//
//            val rawSounds = repository.getAlarmSoundEntries(alarm.id).firstOrNull() ?: emptyList()
//            repository.clearSoundsForAlarm(alarm.id)
//
//            rawSounds.forEach { sound ->
//                val remainingUses = repository.countByUri(sound.uri)
//                if (remainingUses == 0) {
//                    audioFileManager.deleteSoundFile(sound.uri)
//                }
//            }
//
//            refreshSounds()
//        }
//    }
//
//    private fun refreshSounds() {
//        viewModelScope.launch {
//            val alarm = _uiState.value.alarm ?: return@launch
//            val rawSounds = repository.getAlarmSoundEntries(alarm.id).firstOrNull() ?: emptyList()
//            val soundsWithMetadata = audioFileManager.extractMetadataForSounds(rawSounds)
//            _uiState.update { it.copy(alarmSoundsWithMetadata = soundsWithMetadata) }
//        }
//    }
//
//    //
//    // ============================================================
//    // SAVE / DELETE / DISCARD
//    // ============================================================
//
//
//    private suspend fun saveAsNewAlarm(alarmToSave: Alarm) {
//        // For new alarm, datesId should already be set via updateDates()
//        val newAlarm = alarmToSave.copy(
//            id = 0L,
//            label = alarmToSave.label ?: "Alarm ${System.currentTimeMillis()}"
//        )
//
//        val newId = repository.insertAlarm(newAlarm)
//
//        val defaultSounds = repository.getAlarmSoundEntriesSync(0L)
//        defaultSounds.forEach { sound ->
//            repository.addSoundToAlarm(newId, sound.uri, sound.daysPT, sound.daysPO)
//        }
//
//        loadAlarm(newId)
////        _uiState.update { it.copy(alarmToSave = it.alarm) }
//    }
//
//    private fun deleteAlarm() {
//        viewModelScope.launch {
//            val alarmToDelete = _uiState.value.alarm ?: return@launch
//
//            if (_uiState.value.isDefault) {
//                repository.resetDefaultAlarm()
//                val default = repository.getDefaultAlarm()
//                _uiState.update {
//                    it.copy(
//                        alarm = default,
//                        isDefault = true
//                    )
//                }
//            } else {
//                // ✅ Delete DateSet if exists
//                if (alarmToDelete.datesId != null) {
//                    repository.deleteDateSet(alarmToDelete.datesId!!.toInt())
//                }
//
//                val sounds = repository.getAlarmSoundEntriesSync(alarmToDelete.id)
//                repository.deleteAlarmById(alarmToDelete.id)
//
//                sounds.forEach { sound ->
//                    val remainingUses = repository.countByUri(sound.uri)
//                    if (remainingUses == 0) {
//                        audioFileManager.deleteSoundFile(sound.uri)
//                    }
//                }
//
//                _uiState.update {
//                    it.copy(
//                        alarm = null,
//                    )
//                }
//            }
//        }
//    }
//
////    private fun discardChanges() {
//////        _uiState.update {
//////            it.copy(alarm = it.originalAlarm)
//////        }
////    }
//
//
//    private fun saveAlarm() {
//        viewModelScope.launch {
//            val alarmToSave = _uiState.value.alarm ?: return@launch
//            val selectedDates = _uiState.value.selectedDates
//
//            // Save dates to database first and WAIT for completion
//            if (selectedDates.isNotEmpty()) {
//                updateDatesToDatabase(selectedDates) // This should be a suspend function now
//            } else if (alarmToSave.datesId != null) {
//                clearDatesToDatabase() // This should also be a suspend function
//            }
//
//            // Now get the updated alarm (datesId has been updated synchronously)
//            val updatedAlarm = _uiState.value.alarm ?: return@launch
//
//            when {
//                _uiState.value.isNewAlarm -> {
//                    saveAsNewAlarm(updatedAlarm)
//                }
//
//                else -> {
//                    repository.updateAlarm(updatedAlarm)
////                    _uiState.update {
////                        it.copy(originalAlarm = it.alarm)
////                    }
//                }
//            }
//        }
//    }
//
//
//    fun hasUnsavedChanges(): Boolean {
//        val currentAlarm = _uiState.value.alarm ?: return false
//
//        // Fetch the saved alarm from database
//        val savedAlarm = runBlocking { repository.getAlarmById(currentAlarm.id) }
//
//        // New alarm — nothing saved yet, always treat as having changes
//        if (savedAlarm == null) return true
//
//        // Compare alarm properties
//        if (currentAlarm != savedAlarm) return true
//
//        // Compare selected dates
//        val savedDates = runBlocking {
//            if (savedAlarm.datesId != null) {
//                repository.getDateItems(savedAlarm.datesId!!.toInt()).map { it.timestamp }
//            } else {
//                emptyList()
//            }
//        }
//        if (_uiState.value.selectedDates.sorted() != savedDates.sorted()) return true
//
//        // Compare task configs
//        val savedTaskConfigs = runBlocking {
//            val enabledTaskIds = TaskType.getEnabledTaskIds(savedAlarm.tasks)
//            if (enabledTaskIds.isNotEmpty()) {
//                repository.getAllTaskConfigs().associateBy { it.taskId }
//            } else {
//                emptyMap()
//            }
//        }
//        if (_uiState.value.taskConfigs != savedTaskConfigs) return true
//
//        return false
//    }
//
//
//
//
//
//
//
//
//
//
//
//
//    // Make these suspend functions instead of launching new coroutines
//    private suspend fun updateDatesToDatabase(timestamps: List<Long>) {
//        val currentAlarm = _uiState.value.alarm ?: return
//
//        val currentDatesId = currentAlarm.datesId
//        Log.d("currentId", "datesId: $currentDatesId")
//
//        if (currentDatesId != null) {
//            // Update existing DateSet
//            repository.updateDateSet(currentDatesId.toInt(), timestamps)
//            Log.d("updateDates", "Updated existing DateSet: $currentDatesId")
//        } else {
//            // Create new DateSet AND update alarm with new datesId
//            val newDateSetId = repository.createDateSet(timestamps)
//            Log.d("newId", "datesId: $newDateSetId")
//
//            // Update UI state synchronously (we're in a suspend function)
//            _uiState.update {
//                it.copy(alarm = currentAlarm.copy(datesId = newDateSetId))
//            }
//        }
//    }
//
//    private suspend fun clearDatesToDatabase() {
//        val currentAlarm = _uiState.value.alarm ?: return
//
//        currentAlarm.datesId?.let { datesId ->
//            repository.deleteDateSet(datesId.toInt())
//
//            // Update UI state synchronously
//            _uiState.update {
//                it.copy(alarm = currentAlarm.copy(datesId = null))
//            }
//        }
//    }
//
//    // ============================================================
//    // HELPER FUNCTIONS
//    // ============================================================
//
//    fun getPTSoundsForDay(dayMask: Int): List<AlarmSoundWithMetadata> {
//        return _uiState.value.alarmSoundsWithMetadata.filter {
//            (it.alarmSound.daysPT and dayMask) != 0
//        }
//    }
//
//    fun getPOSoundsForDay(dayMask: Int): List<AlarmSoundWithMetadata> {
//        return _uiState.value.alarmSoundsWithMetadata.filter {
//            (it.alarmSound.daysPO and dayMask) != 0
//        }
//    }
//
//    fun isSoundAdded(uri: String): Boolean {
//        return _uiState.value.alarmSoundsWithMetadata.any { it.alarmSound.uri == uri }
//    }
//
//    fun isSoundPlaying(uri: String): Boolean {
//        return _rotationState.value.playingSoundUri == uri
//    }
//
//    fun getRotationState(): RotationState = _rotationState.value
//
//    fun hasChanges(): Boolean {
//        // Since we removed originalAlarm, we compare with database state
//        // For simplicity, assume there are changes if not saved
//        return true
//    }
//
//    fun cleanupSoundPlayer() {
//        rotationJob?.cancel()
//        rotationJob = null
//        positionUpdateJob?.cancel()
//        positionUpdateJob = null
//        audioPlayer.release()
//        _rotationState.value = RotationState()
//    }
//
//    override fun onCleared() {
//        super.onCleared()
//        audioPlayer.release()
//        cleanupSoundPlayer()
//    }
//
//    // ============================================================
//    // SKIP ONCE TOGGLE
//    // ============================================================
//
//    private fun toggleSkipOnce() {
//        viewModelScope.launch {
//            val currentAlarm = _uiState.value.alarm ?: return@launch
//
//            val now = System.currentTimeMillis()
//            val isCurrentlySkipped = currentAlarm.skipUntilTimestamp != null &&
//                    currentAlarm.skipUntilTimestamp!! > now
//
//            val updatedAlarm = if (isCurrentlySkipped) {
//                currentAlarm.copy(skipUntilTimestamp = null)
//            } else {
//                val nextOccurrence = repository.calculateNextOccurrenceTimestamp(currentAlarm)
//                currentAlarm.copy(skipUntilTimestamp = nextOccurrence + 1000)
//            }
//
//            _uiState.update {
//                Log.d("onSkip", "${it.alarm?.skipUntilTimestamp}")
//                it.copy(alarm = updatedAlarm)
//            }
//        }
//    }
//
//    fun isAlarmSkipped(): Boolean {
//        val alarm = _uiState.value.alarm ?: return false
//        val now = System.currentTimeMillis()
//        return alarm.skipUntilTimestamp != null && alarm.skipUntilTimestamp!! > now
//    }
//
//    // ============================================================
//    // HELPER FUNCTIONS
//    // ============================================================
//
//    private fun combineDateWithTime(dateTimestamp: Long, minutesFromMidnight: Int): Long {
//        val calendar = java.util.Calendar.getInstance()
//
//        calendar.timeInMillis = dateTimestamp
//        val year = calendar.get(java.util.Calendar.YEAR)
//        val month = calendar.get(java.util.Calendar.MONTH)
//        val day = calendar.get(java.util.Calendar.DAY_OF_MONTH)
//
//        calendar.set(year, month, day, 0, 0, 0)
//        calendar.set(java.util.Calendar.MILLISECOND, 0)
//
//        calendar.add(java.util.Calendar.MINUTE, minutesFromMidnight)
//
//        return calendar.timeInMillis
//    }
//
//    fun hasDateMode(): Boolean {
//        return _uiState.value.alarm?.datesId != null
//    }
//
//    fun getSelectedDatesCount(): Int {
//        return _uiState.value.selectedDates.size
//    }
//
//    fun isDateSelected(timestamp: Long): Boolean {
//        return _uiState.value.selectedDates.contains(timestamp)
//    }
//}
//
//// ============================================================
//// UI STATE
//// ============================================================
//
//data class EditAlarmUiState(
//    val alarm: Alarm? = null,
//    val alarmSoundsWithMetadata: List<AlarmSoundWithMetadata> = emptyList(),
//    val taskConfigs: Map<Int, TaskConfig> = emptyMap(), // taskId -> config
//    val cardRetypeSentences: List<CardRetypeSentence> = emptyList(),
//    val selectedDates: List<Long> = emptyList(),
//    val isLoading: Boolean = true,
//    val isDefault: Boolean = false,
//    val isNewAlarm: Boolean = false
//)
//
////data class EditAlarmUiState(
////    val alarm: Alarm? = null,
////    val originalAlarm: Alarm? = null,
////    val alarmSoundsWithMetadata: List<AlarmSoundWithMetadata> = emptyList(),
////    val errands: List<Errand> = emptyList(),
////    val selectedDates: List<Long> = emptyList(), // ✅ Selected dates as timestamps
////    val isLoading: Boolean = true,
////    val isDefault: Boolean = false,
////    val isNewAlarm: Boolean = false
////)
//
//
//// ============================================================
//// ROTATION STATE
//// ============================================================
//
//data class RotationState(
//    val currentAngle: Float = 0f,
//    val playingSoundUri: String? = null,
//    val currentTime: Int = 0,
//    val duration: Int = 0
//)