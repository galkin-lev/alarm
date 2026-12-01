// TaskManagementViewModel.kt
package mob.alarm.solupp.features.common.alarm_tasks

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import mob.alarm.solupp.features.card_vault.data.CardRetypeSentence
import mob.alarm.solupp.features.card_vault.data.CardVaultRepository
import mob.alarm.solupp.features.card_vault.data.Tag
import mob.alarm.solupp.features.common.alarm_tasks.cardRetype.CardRetypeResolver
import mob.alarm.solupp.features.common.alarm_tasks.cardRetype.CardSelectionResult
import mob.alarm.solupp.features.common.alarm_tasks.data.CardRetypeConfig
import mob.alarm.solupp.features.common.alarm_tasks.data.LightLockConfig
import mob.alarm.solupp.features.common.alarm_tasks.data.MathConfig
import mob.alarm.solupp.features.common.alarm_tasks.data.OpenAppConfig
import mob.alarm.solupp.features.common.alarm_tasks.data.TaskId
import mob.alarm.solupp.features.common.alarm_tasks.data.TaskRepository
import mob.alarm.solupp.features.common.alarm_tasks.math.MathExecutionManager
import mob.alarm.solupp.features.settings.data.AppDataStore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import mob.alarm.solupp.app.MainActivity
import mob.alarm.solupp.features.alarm.alarm_active.ActiveAlarmActivity
import org.koin.java.KoinJavaComponent.getKoin
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException
import kotlin.random.Random

class TaskManagementViewModel(
    private val taskRepository: TaskRepository,
    private val appDataStore: AppDataStore,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    @SuppressLint("StaticFieldLeak")
    private val context: Context,  // Application context
    // Parameters last
    private var taskIdsBitmask: Int,
    private val isFromActiveAlarm: Boolean
) : ViewModel() {

    // ============ CORE STATE ============

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    // ============ CONFIG STATE ============

    private val _configState = MutableStateFlow(TasksConfigUiState())
    val configState: StateFlow<TasksConfigUiState> = _configState.asStateFlow()

    // ============ EXECUTION STATES ============

    private val _mathExecution = if (TaskId.MATH in TaskId.fromBitmask(taskIdsBitmask))
        MutableStateFlow(MathExecutionUiState()) else null
    val mathExecution: StateFlow<MathExecutionUiState>? =
        _mathExecution?.asStateFlow()

    // Card Retype - LAZY LOADING: Only initialized when task is selected
    private var _cardRetypeExecution: MutableStateFlow<CardRetypeExecutionUiState>? = null
    val cardRetypeExecution: StateFlow<CardRetypeExecutionUiState>?
        get() = _cardRetypeExecution?.asStateFlow()

    // ============ SKIP REROLL =================

    private val _skipRerollPoints = MutableStateFlow(0.0)
    val skipRerollPoints: StateFlow<Double> = _skipRerollPoints.asStateFlow()

    // Sync with DataStore
    private fun syncSkipRerollPoints() {
        viewModelScope.launch {
            appDataStore.getSkipRerollPoints().collect { points ->
                _skipRerollPoints.value = points
                Log.d("TaskVM-Points", "Points synced from DataStore: $points")
            }
        }
    }

    // ============ COMPLETION TRACKING ============

    private val _uncompletedTasksMask = MutableStateFlow(taskIdsBitmask)
    val uncompletedTasksMask: StateFlow<Int> = _uncompletedTasksMask.asStateFlow()

    // ============ LAZY DEPENDENCIES ============

    private val cardVaultRepository: CardVaultRepository? by lazy {
        if (TaskId.CARD_RETYPE in TaskId.fromBitmask(taskIdsBitmask)) {
            getKoin().get<CardVaultRepository>()
        } else null
    }

    // Make mathManager mutable and non-lazy
    private var mathManager: MathExecutionManager? = null

    // Track decided problems amount
    private var decidedProblemsForCompletion: Int = 0

    // ============ JOB REFERENCES ============

    private var mathJob: Job? = null
    private var cardRetypeLoadJob: Job? = null

    // ============ INACTIVITY TIMER ============

    private val _inactivityTimerState = MutableStateFlow(InactivityTimerUiState())
    val inactivityTimerState: StateFlow<InactivityTimerUiState> = _inactivityTimerState.asStateFlow()

    private var inactivityTimerJob: Job? = null

    private fun startInactivityTimerDelay() {
        val currentState = _inactivityTimerState.value

        // If paused or no time remaining, don't start
        if (currentState.isPaused || currentState.ttl <= 0) {
            Log.d("TaskVM-Inactivity", "Timer not started - paused: ${currentState.isPaused}, ttl: ${currentState.ttl}")
            return
        }

        // Cancel existing job
        inactivityTimerJob?.cancel()
        inactivityTimerJob = null

        // Start new job
        inactivityTimerJob = viewModelScope.launch {
            try {
                delay(currentState.ttl)

                // Timer expired
                onInactivityTimerFire()
            } catch (e: CancellationException) {
                // Timer was cancelled normally
                Log.d("TaskVM-Inactivity", "Timer cancelled")
            }
        }

        // Update start time
        _inactivityTimerState.update {
            it.copy(ttlDelayStartTime = System.currentTimeMillis())
        }

        Log.d("TaskVM-Inactivity", "Timer started with ${currentState.ttl}ms")
    }

    fun initInactivityTimer() {
        // Cancel any existing timer
        inactivityTimerJob?.cancel()
        inactivityTimerJob = null


        // Reset state
        _inactivityTimerState.update {
            InactivityTimerUiState(
                ttl = 80_000L,
                ttlDelayStartTime = System.currentTimeMillis(),
                isPaused = false
            )
        }

        // Start the timer
        startInactivityTimerDelay()
    }

    fun onInactivityTimerFire() {
        bringAppToForeground()

        // Cancel the job
        inactivityTimerJob?.cancel()
        inactivityTimerJob = null

        // Reset state - ttl becomes 0
        _inactivityTimerState.update {
            InactivityTimerUiState(
                ttl = 0L,
                ttlDelayStartTime = 0L,
                isPaused = false
            )
        }

        Log.d("TaskVM-Inactivity", "⚠️ INACTIVITY TIMER EXPIRED & CANCELLED!")
    }

    private fun bringAppToForeground() {
        try {
            val targetActivity = if (isFromActiveAlarm) {
                ActiveAlarmActivity::class.java
            } else {
                MainActivity::class.java
            }

            val intent = Intent(context, targetActivity).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP

                // Critical: Show over lock screen
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            context.startActivity(intent)
            Log.d("TaskVM", "App brought to foreground")
        } catch (e: Exception) {
            Log.e("TaskVM", "Failed to bring app to foreground", e)
        }
    }

    fun addInactivityTime(addedTimeMs: Long) {
        val currentState = _inactivityTimerState.value

        // If timer is already expired (ttl == 0), ignore
        if (currentState.ttl <= 0) {
            Log.d("TaskVM-Inactivity", "Timer already expired, ignoring addTime")
            return
        }

        // Calculate elapsed time since timer start
        val elapsedTime = if (currentState.ttlDelayStartTime > 0) {
            System.currentTimeMillis() - currentState.ttlDelayStartTime
        } else {
            0L
        }

        // Calculate remaining time
        val remainingTime = (currentState.ttl - elapsedTime).coerceAtLeast(0)

        // Add the new time
        val newTtl = remainingTime + addedTimeMs

        _inactivityTimerState.update {
            it.copy(
                ttl = newTtl,
                ttlDelayStartTime = System.currentTimeMillis(),
                isPaused = false // Ensure not paused when adding time
            )
        }

        // Cancel existing job and restart with new TTL
        inactivityTimerJob?.cancel()
        inactivityTimerJob = null
        startInactivityTimerDelay()

        Log.d("TaskVM-Inactivity", "Added $addedTimeMs ms, new TTL: $newTtl ms")
    }

    fun pauseInactivityTimer() {
        val currentState = _inactivityTimerState.value

        // If already paused or expired, ignore
        if (currentState.isPaused || currentState.ttl <= 0) {
            Log.d("TaskVM-Inactivity", "Timer already paused or expired, ignoring pause")
            return
        }

        // Cancel the current job
        inactivityTimerJob?.cancel()
        inactivityTimerJob = null

        // Calculate elapsed time since timer start
        val elapsedTime = if (currentState.ttlDelayStartTime > 0) {
            System.currentTimeMillis() - currentState.ttlDelayStartTime
        } else {
            0L
        }

        // Calculate remaining time
        val remainingTime = (currentState.ttl - elapsedTime).coerceAtLeast(0)

        // Update state: paused, keep remaining time, clear start time
        _inactivityTimerState.update {
            it.copy(
                ttl = remainingTime,
                ttlDelayStartTime = 0L,
                isPaused = true
            )
        }

        Log.d("TaskVM-Inactivity", "Timer paused, $remainingTime ms remaining")
    }

    fun resumeInactivityTimer() {
        val currentState = _inactivityTimerState.value

        if (!currentState.isPaused) {
            Log.d("TaskVM-Inactivity", "Timer not paused, ignoring resume")
            return
        }

        if (currentState.ttl <= 0) {
            Log.d("TaskVM-Inactivity", "Timer already expired, cannot resume")
            return
        }

        // Resume the timer
        _inactivityTimerState.update {
            it.copy(
                isPaused = false,
                ttlDelayStartTime = System.currentTimeMillis()
            )
        }

        // Start the timer again
        startInactivityTimerDelay()

        Log.d("TaskVM-Inactivity", "Timer resumed with ${currentState.ttl}ms remaining")
    }

    fun resetInactivityTimer() {
        inactivityTimerJob?.cancel()
        inactivityTimerJob = null

        _inactivityTimerState.update {
            InactivityTimerUiState(
                ttl = 80_000L,
                ttlDelayStartTime = System.currentTimeMillis(),
                isPaused = false
            )
        }

        startInactivityTimerDelay()

        Log.d("TaskVM-Inactivity", "Timer reset to default")
    }

    // ============ STEP AWAY TIMER STATE ============

    private val _stepAwayState = MutableStateFlow(StepAwayOverlayUiState())
    val stepAwayState: StateFlow<StepAwayOverlayUiState> = _stepAwayState.asStateFlow()
    private var stepAwayJob: Job? = null

    // ============ FALLBACK STATE ============

    private var fallbackDecision: CompletableDeferred<Boolean>? = null

    // ============ INITIALIZATION ============

    init {
        val tasksForCompletion = TaskId.fromBitmask(taskIdsBitmask)
        Log.d("task management init: ", "params=${tasksForCompletion} , isActivity=${isFromActiveAlarm}")

        loadEnabledConfigs()

        // Sync points from DataStore
        syncSkipRerollPoints()

        viewModelScope.launch {
            _skipRerollPoints.value = appDataStore.initSkipReroll()

            // Suspend until config is loaded (reactive, no polling)
            _configState
                .filter { !it.isLoading }
                .first()

            if (TaskId.CARD_RETYPE in tasksForCompletion) {
                initializeCardRetype()
            }

            if (TaskId.MATH in tasksForCompletion) {
                decideProblemsForCompletion()
            }
        }
    }

    private fun decideProblemsForCompletion() {
        val config = _configState.value.mathConfig ?: return
        decidedProblemsForCompletion = Random.nextInt(config.count.min, config.count.max + 1)

        _mathExecution?.update {
            it.copy(problemsForCompletion = decidedProblemsForCompletion)
        }

        Log.d("TaskVM", "Decided $decidedProblemsForCompletion problems for completion")
    }

    private fun initializeMathManager() {
        val config = _configState.value.mathConfig ?: return
        mathManager = MathExecutionManager(config, decidedProblemsForCompletion)
        Log.d("TaskVM", "Math manager initialized")
    }

    // ============================================================
    // EVENT HANDLER
    // ============================================================

    fun onEvent(event: TaskManagementEvent) {
        when (event) {
            // Config
            is TaskManagementEvent.SaveTaskConfig -> saveTaskConfig(event.taskId, event.configJson)

            // Tag Filters (Config - include/exclude)
            is TaskManagementEvent.SaveTagFilters -> saveTagFilters(
                event.includeTagIds,
                event.excludeTagIds
            )

            // check auto completion
            TaskManagementEvent.CardRetypeCheckAutoComplete -> cardRetypeCheckAutoComplete()
            TaskManagementEvent.MathCheckAutoComplete -> mathCheckAutoComplete()

            // Light Lock
            TaskManagementEvent.StartLightLock -> startLightLock()
            TaskManagementEvent.CompleteLightLock -> onCompleteLightLock()

            // Math
            TaskManagementEvent.StartMath -> startMath()
            is TaskManagementEvent.CheckMathAnswer -> checkMathAnswer(event.userAnswer)

            // Card Retype Lifecycle
            TaskManagementEvent.StartCardRetype -> startCardRetype()
            is TaskManagementEvent.OnCardReviewed -> reviewCurrentCard(event.review)
            TaskManagementEvent.LoadNextCard -> loadNextCard()
            is TaskManagementEvent.ChangeCardRetypeMode -> changeCardRetypeMode(event.mode)
            is TaskManagementEvent.LoadCardRetypeSentence -> loadCardRetypeSentence(event.sentenceId)

            is TaskManagementEvent.SaveAddSentence -> saveAddSentence(event.content, event.tagIds)

            is TaskManagementEvent.UpdateCurrentCard -> updateCurrentCard(
                event.updatedCard
            )

            is TaskManagementEvent.DeleteSentence -> deleteSentence(event.sentenceId)
            is TaskManagementEvent.ToggleSuspended -> toggleSuspended(event.sentenceId)

            // Sentence Tags (add/remove tags on current sentence)
            is TaskManagementEvent.UpdateSentenceTags -> updateSentenceTags(event.tagIds)
            is TaskManagementEvent.SaveSentenceTags -> saveSentenceTags(
                event.sentenceId,
                event.tagIds
            )

            // Tag CRUD (for both dialogs)
            is TaskManagementEvent.CreateTag -> createTag(event.name, event.color, event.onSuccess)
            is TaskManagementEvent.UpdateTag -> updateTag(event.tag)
            is TaskManagementEvent.DeleteTag -> deleteTag(event.tagId)

            // Fallback Decision
            TaskManagementEvent.ProceedWithFallback -> decideFallback(true)
            TaskManagementEvent.AdjustTags -> decideFallback(false)
            TaskManagementEvent.ClearAllTagFilters -> clearAllFilters()

            // Open App
            is TaskManagementEvent.CompleteOpenApp -> {
                viewModelScope.launch {
                    val success = onOpenAppComplete(event.packageName, event.context)
                    if(success) onTaskCompleted(TaskId.OPEN_APP)

                    val shouldLeave = _configState.value.openAppConfig?.closeAppIfAllTasksComplete == true && TaskId.isOnlyOpenAppSelected(_uncompletedTasksMask.value)

                    event.onResult(success, shouldLeave)
                }
            }

            is TaskManagementEvent.MakePrimary -> {
                viewModelScope.launch {
                    val success = onMakePrimary(
                        event.packageName,
                        event.context
                    )
                    event.onResult(success)
                }
            }

            // Step Away
            TaskManagementEvent.StartStepAway -> startStepAwayTimer()
            TaskManagementEvent.StopStepAway -> stopStepAwayTimer()

            // Inactivity Timer
            TaskManagementEvent.InitInactivityTimer -> initInactivityTimer()
            is TaskManagementEvent.AddInactivityTime -> addInactivityTime(event.addedTimeMs)
            TaskManagementEvent.PauseInactivityTimer -> pauseInactivityTimer()
            TaskManagementEvent.ResumeInactivityTimer -> resumeInactivityTimer()
            TaskManagementEvent.InactivityTimerFire -> onInactivityTimerFire()
            TaskManagementEvent.ResetInactivityTimer -> resetInactivityTimer()

            // Task Execution
            is TaskManagementEvent.StartTask -> startTask(event.taskId)

            // Skip/Reroll
            TaskManagementEvent.SkipRerollRandomIncrement -> skipRerollRandomIncrementOnClick()

            TaskManagementEvent.MathSkip -> onMathSkip()
            TaskManagementEvent.MathReroll -> onMathReroll()
            TaskManagementEvent.CardRetypeSkip -> skipCurrentCard()
            is TaskManagementEvent.CardRetypeReroll -> rerollCurrentCard(event.useReroll)
            is TaskManagementEvent.SetSkipReroll -> setSkipReroll(event.value)
        }
    }

    ////==================================================================================
    // ============ CONFIG MANAGEMENT ============
    ////==================================================================================

    private fun loadEnabledConfigs() {
        val enabledTasks = TaskId.fromBitmask(taskIdsBitmask)

        if (enabledTasks.isEmpty()) {
            _configState.update { it.copy(isLoading = false) }
            return
        }

        viewModelScope.launch {
            try {
                val configs = taskRepository.getConfigs(enabledTasks)
                parseConfigs(configs)

            } catch (e: Exception) {
                Log.e("TaskVM", "Failed to load configs", e)
            } finally {
                _configState.update { it.copy(isLoading = false) }
            }
        }
    }

    private fun loadConfig(taskId: TaskId) {
        viewModelScope.launch {
            try {
                val config = taskRepository.getConfig(taskId)
                parseConfig(taskId to config!!)

                // Re-decide problems if math config changed
                if (taskId == TaskId.MATH) {
                    cleanupMathManager()
                    decideProblemsForCompletion()
                    resetMathState()
                }
            } catch (e: Exception) {
                Log.e("TaskVM", "Failed to load configs", e)
            }
        }
    }

    private fun parseConfigs(configs: Map<TaskId, String>) {
        _configState.update { state ->
            var newState = state
            configs.forEach { (taskId, configJson) ->
                newState = when (taskId) {
                    TaskId.LIGHT_LOCK -> newState.copy(
                        lightLockConfig = parseConfig<LightLockConfig>(configJson)
                    )

                    TaskId.MATH -> newState.copy(
                        mathConfig = parseConfig<MathConfig>(configJson)
                    )

                    TaskId.CARD_RETYPE -> newState.copy(
                        cardRetypeConfig = parseConfig<CardRetypeConfig>(configJson)
                    )

                    TaskId.OPEN_APP -> newState.copy(
                        openAppConfig = parseConfig<OpenAppConfig>(configJson)
                    )
                }
            }
            newState
        }

        if (TaskId.CARD_RETYPE in TaskId.fromBitmask(taskIdsBitmask)) {
            _cardRetypeExecution?.let {
                val currentTags = it.value.allTags
                if (currentTags.isNotEmpty()) {
                    loadNextCard()
                } else {
                    loadCardRetypeTags()
                }
            }
        }
    }

    private fun parseConfig(config: Pair<TaskId, String>) {
        _configState.update { state ->
            when (config.first) {
                TaskId.LIGHT_LOCK -> state.copy(
                    lightLockConfig = parseConfig<LightLockConfig>(config.second)
                )

                TaskId.MATH -> state.copy(
                    mathConfig = parseConfig<MathConfig>(config.second)
                )

                TaskId.CARD_RETYPE -> state.copy(
                    cardRetypeConfig = parseConfig<CardRetypeConfig>(config.second)
                )

                TaskId.OPEN_APP -> state.copy(
                    openAppConfig = parseConfig<OpenAppConfig>(config.second)
                )
            }
        }
    }

    private inline fun <reified T> parseConfig(json: String): T? {
        return try {
            Json.decodeFromString<T>(json)
        } catch (e: Exception) {
            Log.e("TaskVM", "Failed to parse config", e)
            null
        }
    }

    // ============ PUBLIC CONFIG FUNCTIONS ============

    fun saveTaskConfig(taskId: TaskId, configJson: String) {
        viewModelScope.launch {
            try {
                when (taskId) {
                    TaskId.LIGHT_LOCK -> Json.decodeFromString<LightLockConfig>(configJson)
                    TaskId.MATH -> Json.decodeFromString<MathConfig>(configJson)
                    TaskId.CARD_RETYPE -> Json.decodeFromString<CardRetypeConfig>(configJson)
                    TaskId.OPEN_APP -> Json.decodeFromString<OpenAppConfig>(configJson)
                }

                taskRepository.saveConfig(taskId, configJson)
                loadConfig(taskId)

            } catch (e: Exception) {
                Log.e("TaskVM", "Failed to save config for $taskId", e)
            }
        }
    }

    fun resetTaskConfig(taskId: TaskId) {
        viewModelScope.launch {
            try {
                taskRepository.resetConfig(taskId)

                _configState.update { state ->
                    when (taskId) {
                        TaskId.LIGHT_LOCK -> state.copy(
                            lightLockConfig = LightLockConfig()
                        )

                        TaskId.MATH -> state.copy(
                            mathConfig = MathConfig()
                        )

                        TaskId.CARD_RETYPE -> state.copy(
                            cardRetypeConfig = CardRetypeConfig()
                        )

                        TaskId.OPEN_APP -> state.copy(
                            openAppConfig = OpenAppConfig()
                        )
                    }
                }

                if (taskId == TaskId.MATH) {
                    cleanupMathManager()
                    decideProblemsForCompletion()
                    resetMathState()
                }

            } catch (e: Exception) {
                Log.e("TaskVM", "Failed to reset config", e)
            }
        }
    }

    // SKIP REROLL ////////////////////////////////

    private val _isSkipRerollRandomIncrementUsed = MutableStateFlow(false)
    val isSkipRerollRandomIncrementUsed: StateFlow<Boolean> = _isSkipRerollRandomIncrementUsed.asStateFlow()

    fun skipRerollRandomIncrementOnClick() {
        Log.d("current skip reroll viewmodel", "aks")
        if (_isSkipRerollRandomIncrementUsed.value) return

        viewModelScope.launch {
            try {
                appDataStore.skipRerollRandomIncrement()
                _isSkipRerollRandomIncrementUsed.value = true
                // Optionally reset after some time or on next weekly reset
            } catch (e: Exception) {
                // Handle error - optionally reset flag to allow retry
                // _isSkipRerollRandomIncrementUsed.value = false
            }
        }
    }

    fun useSkip(): Boolean {
        Log.d("TaskVM-Skip", "useSkip() called - current points: ${_skipRerollPoints.value}")
        val current = _skipRerollPoints.value
        if (current < 1.0) {
            Log.d("TaskVM-Skip", "Not enough points: $current < 1.0")
            return true
        }
        viewModelScope.launch {
            try {
                Log.d("TaskVM-Skip", "Saving skip in AppDataStore with value: $current")
                appDataStore.skip(current)
                Log.d("TaskVM-Skip", "Skip saved successfully")
            } catch (e: Exception) {
                Log.e("TaskVM-Skip", "Failed to save skip", e)
            }
        }
        val newValue = current - 1.0
        _skipRerollPoints.value = newValue
        Log.d("TaskVM-Skip", "Points updated from $current to $newValue")
        return false
    }

    fun useReroll(): Boolean {
        Log.d("TaskVM-Reroll", "useReroll() called - current points: ${_skipRerollPoints.value}")
        val current = _skipRerollPoints.value
        if (current < 0.5) {
            Log.d("TaskVM-Reroll", "Not enough points: $current < 0.5")
            return true
        }
        viewModelScope.launch {
            try {
                Log.d("TaskVM-Reroll", "Saving reroll in AppDataStore with value: $current")
                appDataStore.reroll(current)
                Log.d("TaskVM-Reroll", "Reroll saved successfully")
            } catch (e: Exception) {
                Log.e("TaskVM-Reroll", "Failed to save reroll", e)
            }
        }
        val newValue = current - 0.5
        _skipRerollPoints.value = newValue
        Log.d("TaskVM-Reroll", "Points updated from $current to $newValue")
        return false
    }

    fun setSkipReroll(value: Double) {
        Log.d("TaskVM-Set", "setSkipReroll() called with value: $value")
        viewModelScope.launch {
            try {
                appDataStore.setSkipReroll(value)
                _skipRerollPoints.update { value }
                Log.d("TaskVM-Set", "SkipReroll value $value saved to AppDataStore")
            } catch (e: Exception) {
                Log.e("TaskVM-Set", "Failed to set skip reroll", e)
            }
        }
    }

    ////==================================================================================
    // ============ LIGHT LOCK TASK BLOCK ============
    ////==================================================================================

    private fun startLightLock() {
        Log.d("TaskVM", "Light Lock task started")
    }

    private fun onCompleteLightLock() {
        Log.d("TaskVM", "Light Lock task completed")
        onTaskCompleted(TaskId.LIGHT_LOCK)
    }

    ////==================================================================================
    // ============ MATH TASK BLOCK ============
    ////==================================================================================

    private fun startMath() {
        if (mathManager == null) {
            initializeMathManager()
        }

//        val manager = mathManager ?: run {
//            Log.e("TaskVM", "Math config is null, cannot start math task")
//            return
//        }

        _mathExecution?.update {
            it.copy(
                problemsForCompletion = decidedProblemsForCompletion,
                problemsCompleted = 0,
                currentProblem = null,
                currentProblemAnswer = 0f
            )
        }

        generateNextMathProblem()
    }

    private fun checkMathAnswer(userAnswer: Float) {
        if (mathManager == null) {
            initializeMathManager()
        }

        val manager = mathManager ?: return
        if (!manager.hasCurrentProblem()) {
            generateNextMathProblem()
            return
        }

        val isCorrect = manager.checkAnswer(userAnswer)

        if (isCorrect) {
            manager.submitAnswer(userAnswer)
            val (completed, total) = manager.getProgress()

            _mathExecution?.update {
                it.copy(
                    problemsCompleted = completed,
                    currentProblem = manager.getCurrentProblem()?.text ?: "",
                    currentProblemAnswer = manager.getCurrentProblem()?.answer ?: 0f
                )
            }

            if (manager.isComplete()) {
                onTaskCompleted(TaskId.MATH)
                cleanupMathManager()
            }else{
                addInactivityTime(90_000L)
            }


        }
    }

    private fun onMathSkip() {
        if (mathManager == null) {
            initializeMathManager()
        }

        val manager = mathManager ?: return
        viewModelScope.launch {
            if (useSkip()) {
                return@launch
            }
            manager.skipProblem()

            val (completed, total) = manager.getProgress()
            _mathExecution?.update {
                it.copy(
                    problemsCompleted = completed,
                    currentProblem = manager.getCurrentProblem()?.text ?: "",
                    currentProblemAnswer = manager.getCurrentProblem()?.answer ?: 0f
                )
            }

            if (manager.isComplete()) {
                onTaskCompleted(TaskId.MATH)
                cleanupMathManager()
            }
        }
    }

    private fun onMathReroll() {
        if (mathManager == null) {
            initializeMathManager()
        }

        val manager = mathManager ?: return
        viewModelScope.launch {
            if (useReroll()) {
                return@launch
            }
            manager.rerollProblem()

            val problem = manager.getCurrentProblem()
            _mathExecution?.update {
                it.copy(
                    currentProblem = problem?.text ?: "",
                    currentProblemAnswer = problem?.answer ?: 0f
                )
            }
        }
    }

    private fun generateNextMathProblem() {

        val manager = mathManager ?: return

        if (manager.isComplete()) {
            onTaskCompleted(TaskId.MATH)
            cleanupMathManager()
            return
        }

        val problem = manager.getCurrentProblem()
        if (problem == null) {
            manager.generateNext()
            generateNextMathProblem()
            return
        }

        _mathExecution?.update {
            it.copy(
                currentProblem = problem.text,
                currentProblemAnswer = problem.answer
            )
        }

    }

    private fun cleanupMathManager() {
        mathJob?.cancel()
        mathJob = null
        mathManager?.dispose()
        mathManager = null
        Log.d("TaskVM", "Math manager disposed")
    }

    private fun resetMathState() {
        _mathExecution?.update {
            MathExecutionUiState(problemsForCompletion = decidedProblemsForCompletion)
        }
    }

    ////==================================================================================
    // ============ CARD RETYPE TASK BLOCK ============
    ////==================================================================================

    private fun cleanupCardRetype() {
        cardRetypeLoadJob?.cancel()
        cardRetypeLoadJob = null
        cardRetypeResolver = null
        fallbackDecision?.cancel()
        fallbackDecision = null
        Log.d("TaskVM", "Card Retype resolver disposed")
    }

    private var cardRetypeResolver: CardRetypeResolver? = null

    private fun initializeCardRetype() {
        _cardRetypeExecution = MutableStateFlow(CardRetypeExecutionUiState())

        cardRetypeResolver = CardRetypeResolver(
            repository = cardVaultRepository!!,
            configProvider = { _configState.value.cardRetypeConfig ?: CardRetypeConfig() }
        )

        loadCardRetypeTags()

        val config = _configState.value.cardRetypeConfig ?: return
        val targetCards = Random.nextInt(config.cards.min, config.cards.max + 1)

        _cardRetypeExecution?.update { state ->
            state.copy(
                cardsForCompletion = targetCards,
            )
        }
    }

    private fun loadCardRetypeTags() {
        val repository = cardVaultRepository ?: return
        cardRetypeLoadJob?.cancel()
        cardRetypeLoadJob = viewModelScope.launch {
            repository.loadAllTagsFlow()
                .catch { e -> Log.e("TaskVM", "Tag flow error", e) }
                .collect { tags ->
                    _cardRetypeExecution?.update { state ->
                        state.copy(allTags = tags)
                    }
                    Log.d("TaskVM", "Tags flow emitted ${tags.size} tags")
                }
        }
    }

    // ============ TAG MAPPING HELPERS ============

    fun getTagsFromIds(tagIds: Set<Long>): Set<Tag> {
        val allTags = _cardRetypeExecution?.value?.allTags ?: return emptySet()
        val tagMap = allTags.associateBy { it.id }
        return tagIds.mapNotNullTo(mutableSetOf()) { tagMap[it] }
    }

    fun getCurrentSentenceTags(): Set<Tag> {
        val state = _cardRetypeExecution?.value ?: return emptySet()
        return getTagsFromIds(state.currentSentenceTags)
    }

    fun getTagMap(): Map<Long, Tag> {
        return _cardRetypeExecution?.value?.allTags?.associateBy { it.id } ?: emptyMap()
    }

    fun loadCardRetypeSentence(sentenceId: Long) {
        viewModelScope.launch {
            try {
                val repository = cardVaultRepository
                if (repository == null) {
                    Log.e("TaskVM", "CardVaultRepository not available")
                    return@launch
                }

                val raw = repository.getSentenceWithTagIds(sentenceId)
                val sentence = raw.sentence

                if (sentence == null) {
                    Log.e("TaskVM", "Sentence not found: $sentenceId")
                    return@launch
                }

                _cardRetypeExecution?.update { state ->
                    state.copy(
                        currentSentence = sentence,
                        currentSentenceTags = raw.tagIds
                    )
                }

                Log.d("TaskVM", "Loaded sentence $sentenceId with ${raw.tagIds.size} tags")

            } catch (e: Exception) {
                Log.e("TaskVM", "Failed to load sentence $sentenceId", e)
            }
        }
    }

    private fun startCardRetype() {
        if (cardRetypeResolver == null) {
            initializeCardRetype()
        }

        if (_cardRetypeExecution?.value?.currentSentence == null) {
            loadNextCard()
        }

        Log.d("TaskVM", "Card Retype started")
    }

    // ============ LOAD NEXT CARD ============

    private fun loadNextCard() {
        viewModelScope.launch {

            val config = _configState.value.cardRetypeConfig ?: return@launch
            val targetChars = Random.nextInt(config.chars.min, config.chars.max + 1)

            val resolver = cardRetypeResolver ?: run {
                Log.e("TaskVM", "Resolver not initialized")
                return@launch
            }

            val currentState = _cardRetypeExecution?.value ?: return@launch
            val index = currentState.cardsCompleted

            val result = resolver.selectNextCard(index)

            when (result) {
                is CardSelectionResult.Success -> {
                    _cardRetypeExecution?.update { state ->
                        state.copy(
                            currentSentence = result.card,
                            currentCharForCompletion = targetChars,
                            currentSentenceTags = cardVaultRepository?.getTagIdsForSentence(result.card.id) ?: emptySet()
                        )
                    }
                    Log.d("TaskVM", "Loaded card with filters: ${result.card.id}")
                }

                is CardSelectionResult.FallbackSuccess -> {
                    _cardRetypeExecution?.update { state ->
                        state.copy(
                            currentSentence = NO_MATCHING_CARDS,
                            currentCharForCompletion = targetChars,
                            currentSentenceTags = emptySet()
                        )
                    }

                    Log.d("TaskVM", "Fallback card available: ${result.card.id}")

                    fallbackDecision = CompletableDeferred()

                    try {
                        Log.d("TaskVM", "fallback start await for ${result.card.id}")

                        val useFallback = fallbackDecision!!.await()
                        Log.d("TaskVM", "fallback end await, result: useFallback=${useFallback}")

                        if (useFallback) {
                            _cardRetypeExecution?.update { state ->
                                state.copy(
                                    currentSentence = result.card,
                                    currentCharForCompletion = targetChars,
                                    currentSentenceTags = cardVaultRepository?.getTagIdsForSentence(result.card.id) ?: emptySet()
                                )
                            }
                            Log.d("TaskVM", "User chose fallback card: ${result.card.id}")
                        } else {
                            Log.d("TaskVM", "User chose to adjust tags - reloading")
                            loadNextCard()
                        }
                    } catch (e: CancellationException) {
                        Log.d("TaskVM", "Fallback decision cancelled")
                    } finally {
                        fallbackDecision = null
                    }
                }

                CardSelectionResult.NoCardsAvailable -> {
                    onTaskCompleted(TaskId.CARD_RETYPE)
                    _cardRetypeExecution?.update { state ->
                        state.copy(
                            currentSentence = null,
                            currentCharForCompletion = targetChars,
                            currentSentenceTags = emptySet()
                        )
                    }
                    Log.d("TaskVM", "No cards available - auto-completing task")
                }
            }
        }
    }

    // ============ FALLBACK DECISION ============

    fun decideFallback(useFallback: Boolean) {
        val decision = fallbackDecision
        if (decision != null && !decision.isCompleted) {
            decision.complete(useFallback)
            Log.d("TaskVM", "Fallback decision: ${if (useFallback) "proceed" else "adjust tags"}")
        } else {
            Log.w("TaskVM", "No pending fallback decision or already completed")
        }
    }

    fun clearAllFilters() {
        Log.d("TaskVM", "Clearing all tag filters")
        saveTagFilters(emptySet(), emptySet())

        if (_cardRetypeExecution?.value?.currentSentence == null) {
            fallbackDecision?.cancel()
            fallbackDecision = null
            loadNextCard()
        }
    }

    // ============ REVIEW FUNCTIONS ============

    private fun performReview(reviewText: String, incrementCount: Boolean = true) {
        viewModelScope.launch(dispatcher) {
            val currentState = _cardRetypeExecution?.value ?: return@launch
            val sentence = currentState.currentSentence ?: run {
                Log.e("TaskVM", "No current sentence to review")
                return@launch
            }

            val repository = cardVaultRepository ?: return@launch

            val target = currentState.cardsForCompletion
            val newCount = if (incrementCount) {
                currentState.cardsCompleted + 1
            } else {
                currentState.cardsCompleted
            }
            if (newCount == target && !TaskId.isTaskCompleted(_uncompletedTasksMask.value, TaskId.CARD_RETYPE)) {
                onTaskCompleted(TaskId.CARD_RETYPE)
                delay(700)
            }else{
                addInactivityTime(180_000L)
            }

            val sentenceId = sentence.id

            val newReviewCount = sentence.reviewCount + 1
            val existingReview = sentence.review

            loadNextCard()

            val reviewEntry = if (reviewText.contains("</b>:  <b")) {
                reviewText
            } else {
                val timestamp = SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.getDefault()).format(Date())
                "<b>[ $timestamp ]  #${newReviewCount}</b>:\n$reviewText\n"
            }

            val newReviewText = if (existingReview.isEmpty()) {
                reviewEntry
            } else {
                "$existingReview\n$reviewEntry"
            }

            val now = System.currentTimeMillis()

            repository.recordReview(
                sentenceId = sentenceId,
                reviewText = newReviewText,
                reviewCount = newReviewCount,
                lastReviewed = now
            )

            _cardRetypeExecution?.update { state ->
                state.copy(
                    cardsCompleted = newCount,
                )
            }

            Log.d("TaskVM", "Review completed for sentence $sentenceId: $reviewText")
        }
    }

    fun reviewCurrentCard(reviewText: String) {
        performReview(reviewText, incrementCount = true)
    }

    private fun skipCurrentCard() {
        viewModelScope.launch {
            if (useSkip()) {
                Log.d("TaskVM-Skip", "Skip blocked - not enough points")
                return@launch
            }

            val currentState = _cardRetypeExecution?.value ?: return@launch
            val sentence = currentState.currentSentence ?: return@launch
            val timestamp = SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.getDefault()).format(Date())
            val skipEntry = "<b>[ $timestamp ]  #${sentence.reviewCount + 1}</b>:  <b><u>skip ‣</u></b>\n"

            performReview(skipEntry, incrementCount = true)
        }
    }

    private fun rerollCurrentCard(useReroll: Boolean = true) {
        viewModelScope.launch {
            if (useReroll && useReroll()) {
                Log.d("TaskVM-Reroll", "Reroll blocked - not enough points")
                return@launch
            }

            val currentState = _cardRetypeExecution?.value ?: return@launch
            val sentence = currentState.currentSentence ?: return@launch
            val timestamp = SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.getDefault()).format(Date())
            val rerollEntry = "<b>[ $timestamp ]  #${sentence.reviewCount + 1}</b>:  <b><u>reroll ⟳</u></b>\n"

            performReview(rerollEntry, incrementCount = false)
        }
    }

    // ============ CHANGE MODE ============

    private fun changeCardRetypeMode(mode: String) {
        val currentConfig = _configState.value.cardRetypeConfig ?: return

        val updatedConfig = currentConfig.copy(
            mode = currentConfig.mode.copy(active = mode)
        )

        _configState.update { state ->
            state.copy(cardRetypeConfig = updatedConfig)
        }

        viewModelScope.launch {
            try {
                val configJson = json.encodeToString(updatedConfig)
                taskRepository.saveConfig(TaskId.CARD_RETYPE, configJson)
                Log.d("TaskVM", "Card Retype mode changed to: $mode")
            } catch (e: Exception) {
                Log.e("TaskVM", "Failed to save card retype mode", e)
            }
        }
    }

    // ============ ADD SENTENCE ============

    fun saveAddSentence(content: String, tagIds: Set<Long>) {
        viewModelScope.launch {
            try {
                val repository = cardVaultRepository
                if (repository == null) {
                    Log.e("TaskVM", "CardVaultRepository not available")
                    return@launch
                }

                val savedId = repository.createSentence(content)

                if (tagIds.isNotEmpty()) {
                    repository.setTagsForSentence(savedId, tagIds)
                }

                Log.d("TaskVM", "Saved add sentence: $savedId with ${tagIds.size} tags")

            } catch (e: Exception) {
                Log.e("TaskVM", "Failed to save add sentence", e)
            }
        }
    }

    fun updateCurrentCard(card: CardRetypeSentence) {
        viewModelScope.launch {
            try {
                if (card.id == -1L) {
                    return@launch
                }

                val repository = cardVaultRepository
                if (repository == null) {
                    Log.e("TaskVM", "CardVaultRepository not available")
                    return@launch
                }

                repository.updateSentence(card)

                _cardRetypeExecution?.update { state ->
                    state.copy(
                        currentSentence = card
                    )
                }
            } catch (e: Exception) {
                Log.e("TaskVM", "Failed to update sentence content", e)
            }
        }
    }

    // ============ DELETE SENTENCE ============

    fun deleteSentence(sentenceId: Long) {
        if (sentenceId == -1L) {
            Log.e("TaskVM", "Cannot delete invalid sentence ID: $sentenceId")
            return
        }

        viewModelScope.launch {
            try {
                val repository = cardVaultRepository
                if (repository == null) {
                    Log.e("TaskVM", "CardVaultRepository not available")
                    return@launch
                }

                repository.deleteSentence(sentenceId)

                _cardRetypeExecution?.update { state ->
                    state.copy(
                        currentSentence = null,
                        currentSentenceTags = emptySet()
                    )
                }

                Log.d("TaskVM", "Deleted sentence: $sentenceId")
                loadNextCard()

            } catch (e: Exception) {
                Log.e("TaskVM", "Failed to delete sentence $sentenceId", e)
            }
        }
    }

    // ============ BULK DELETE SENTENCES ============

    fun deleteSentences(sentenceIds: List<Long>) {
        if (sentenceIds.isEmpty()) return

        viewModelScope.launch {
            try {
                val repository = cardVaultRepository
                if (repository == null) {
                    Log.e("TaskVM", "CardVaultRepository not available")
                    return@launch
                }

                repository.deleteSentences(sentenceIds)

                Log.d("TaskVM", "Deleted ${sentenceIds.size} sentences")

                val currentId = _cardRetypeExecution?.value?.currentSentence?.id
                if (currentId != null && sentenceIds.contains(currentId)) {
                    _cardRetypeExecution?.update { state ->
                        state.copy(
                            currentSentence = null,
                            currentSentenceTags = emptySet()
                        )
                    }
                    loadNextCard()
                }

            } catch (e: Exception) {
                Log.e("TaskVM", "Failed to delete sentences", e)
            }
        }
    }

    // ============ TOGGLE SUSPENDED ============

    private fun toggleSuspended(sentenceId: Long) {
        viewModelScope.launch(dispatcher) {
            try {
                val currentSentence = _cardRetypeExecution?.value?.currentSentence ?: return@launch

                val updatedSentence = currentSentence.copy(
                    suspended = !currentSentence.suspended
                )

                if (sentenceId != -1L) {
                    cardVaultRepository?.updateSentence(updatedSentence)
                }

                _cardRetypeExecution?.update { state ->
                    state.copy(
                        currentSentence = updatedSentence
                    )
                }

            } catch (e: Exception) {
                Log.d("TaskVM", "Failed to toggle suspended for sentence $sentenceId: $e")
            }
        }
    }

    ////==================================================================================
    // ============ TAG FILTERS ============
    ////==================================================================================

    private fun saveTagFilters(includeTagIds: Set<Long>, excludeTagIds: Set<Long>) {
        val currentConfig = _configState.value.cardRetypeConfig ?: run {
            Log.e("TaskVM", "Card Retype config not found")
            return
        }

        val updatedConfig = currentConfig.copy(
            tags = CardRetypeConfig.Tags(
                include = includeTagIds,
                exclude = excludeTagIds
            )
        )

        _configState.update { state ->
            state.copy(cardRetypeConfig = updatedConfig)
        }

        viewModelScope.launch {
            try {
                val configJson = json.encodeToString(updatedConfig)
                taskRepository.saveConfig(TaskId.CARD_RETYPE, configJson)
                Log.d("TaskVM", "Tag filters saved: include=$includeTagIds, exclude=$excludeTagIds")

                if (_cardRetypeExecution?.value?.currentSentence?.id == -1L) {
                    fallbackDecision?.cancel()
                    fallbackDecision = null
                    loadNextCard()
                }
            } catch (e: Exception) {
                Log.e("TaskVM", "Failed to save tag filters", e)
            }
        }
    }

    ////==================================================================================
    // ============ SENTENCE TAGS ============
    ////==================================================================================

    private fun updateSentenceTags(tagIds: Set<Long>) {
        _cardRetypeExecution?.update { state ->
            state.copy(
                currentSentenceTags = tagIds
            )
        }
        Log.d("TaskVM", "Sentence tags updated in UI: $tagIds")
    }

    private fun saveSentenceTags(sentenceId: Long = -1L, tagIds: Set<Long>) {
        viewModelScope.launch(dispatcher) {
            _cardRetypeExecution?.update {
                it.copy(
                    currentSentenceTags = tagIds
                )
            }
            if (sentenceId != -1L) {
                cardVaultRepository?.setTagsForSentence(sentenceId, tagIds)
            }
        }
    }

    ////==================================================================================
    // ============ TAG CRUD OPERATIONS ============
    ////==================================================================================

    private fun createTag(name: String, color: Int, onSuccess: (Tag) -> Unit) {
        viewModelScope.launch {
            try {
                val repository = cardVaultRepository ?: return@launch
                val tagId = repository.createTag(name, color)
                val newTag = Tag(id = tagId, name = name, color = color)

                // using flow
//                _cardRetypeExecution?.update { state ->
//                    state.copy(
//                        allTags = listOf(newTag) + state.allTags
//                    )
//                }

                Log.d("TaskVM", "Created tag: $name (id=$tagId)")
                onSuccess(newTag)

            } catch (e: Exception) {
                Log.e("TaskVM", "Failed to create tag", e)
            }
        }
    }

    private fun updateTag(tag: Tag) {
        viewModelScope.launch {
            try {
                val repository = cardVaultRepository ?: return@launch
                repository.updateTag(tag)

//                _cardRetypeExecution?.update { state ->
//                    state.copy(
//                        allTags = state.allTags.map {
//                            if (it.id == tag.id) tag else it
//                        }
//                    )
//                }

                Log.d("TaskVM", "Updated tag: ${tag.name} (id=${tag.id})")

            } catch (e: Exception) {
                Log.e("TaskVM", "Failed to update tag", e)
            }
        }
    }

    private fun deleteTag(tagId: Long) {
        viewModelScope.launch {
            try {
                val repository = cardVaultRepository ?: return@launch
                repository.deleteTag(tagId)

//                _cardRetypeExecution?.update { state ->
//                    state.copy(
//                        allTags = state.allTags.filter { it.id != tagId }
//                    )
//                }

                Log.d("TaskVM", "Deleted tag (id=$tagId)")

            } catch (e: Exception) {
                Log.e("TaskVM", "Failed to delete tag", e)
            }
        }
    }

    ////==================================================================================
    // ============ OPEN APP TASK BLOCK ============
    ////==================================================================================

    private fun hasValidApps(context: Context): Boolean {
        val appPackages = configState.value.openAppConfig?.appPackages ?: return false
        return appPackages.any { pkg ->
            try {
                context.packageManager.getApplicationInfo(pkg, 0)
                true
            } catch (e: PackageManager.NameNotFoundException) {
                false
            }
        }
    }

    private suspend fun onOpenAppComplete(packageName: String, context: Context): Boolean {
        Log.d("TaskVM", "OPEN APP STARTED")

        return try {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)

            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                Log.d("TaskVM", "App launched successfully: $packageName")
                true
            } else {
                if (!hasValidApps(context)) {
                    onTaskCompleted(TaskId.OPEN_APP)
                    Toast.makeText(context, "No apps found, try updating apps list", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "App not found", Toast.LENGTH_SHORT).show()
                }
                Log.e("TaskVM", "App not found: $packageName")
                false
            }
        } catch (e: Exception) {
            if (!hasValidApps(context)) {
                onTaskCompleted(TaskId.OPEN_APP)
                Toast.makeText(context, "No apps found, try updating apps list", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "App not found: $packageName", Toast.LENGTH_SHORT).show()
            }
            Log.e("TaskVM", "Failed to launch app: $packageName", e)
            false
        }
    }

    private fun isAppValid(packageName: String, context: Context): Boolean {
        return try {
            context.packageManager.getApplicationInfo(packageName, 0)
            true
        } catch (e: PackageManager.NameNotFoundException) {
            false
        }
    }

    private fun onMakePrimary(packageName: String, context: Context): Boolean {
        Log.d("TaskVM", "OPEN APP STARTED")

        if (!isAppValid(packageName, context)) {
            Toast.makeText(context, "App not found: $packageName", Toast.LENGTH_SHORT).show()
            return false
        }

        val currentConfig = configState.value.openAppConfig ?: OpenAppConfig()
        val updatedPackages = listOf(packageName) + currentConfig.appPackages.filter { it != packageName }
        val updatedConfig = currentConfig.copy(appPackages = updatedPackages)
        saveTaskConfig(TaskId.OPEN_APP, json.encodeToString(updatedConfig))

        return true
    }

    // ============ STEP AWAY TIMER METHODS ============

    private fun startStepAwayTimer() {
        val currentState = _stepAwayState.value
        if (currentState.isActive) return
        if (currentState.remainingTimeMs <= 20_000) return

        // Pause inactivity timer when step away starts
        pauseInactivityTimer()

        val startTime = System.currentTimeMillis()
        Log.d("TaskVM-StepAway", "Start s away timer ${currentState.remainingTimeMs}")

        _stepAwayState.update {
            it.copy(
                isActive = true,
                startTime = startTime
            )
        }

        stepAwayJob = viewModelScope.launch {
            delay(currentState.remainingTimeMs)

            // Timer expired naturally
            _stepAwayState.update {
                it.copy(
                    isActive = false,
                    remainingTimeMs = 0,
                    startTime = 0
                )
            }
            stepAwayJob = null
            Log.d("TaskVM-StepAway", "Step away timer expired")

            // Resume inactivity timer when step away expires
            resumeInactivityTimer()
        }
    }

    private fun stopStepAwayTimer() {
        stepAwayJob?.cancel()
        stepAwayJob = null

        val currentState = _stepAwayState.value
        // Always calculate if there was a start time
        if (currentState.startTime > 0) {
            val elapsedTimeMs = (System.currentTimeMillis() - currentState.startTime)
            val newRemaining = (currentState.remainingTimeMs - elapsedTimeMs).coerceAtLeast(0)

            _stepAwayState.update {
                it.copy(
                    isActive = false,
                    remainingTimeMs = newRemaining,
                    startTime = 0
                )
            }
            Log.d("TaskVM-StepAway", "Step away stopped, ${newRemaining}s remaining")
        } else {
            // Already expired or not started
            _stepAwayState.update {
                it.copy(isActive = false)
            }
        }

        // Resume inactivity timer when step away stops
        resumeInactivityTimer()
    }

    private fun resetStepAwayTimer() {
        stepAwayJob?.cancel()
        stepAwayJob = null
        _stepAwayState.update { StepAwayOverlayUiState() }
        Log.d("TaskVM-StepAway", "Step away timer reset")

        // Resume inactivity timer on reset
        resumeInactivityTimer()
    }

    ////==================================================================================
    // ============ TASK EXECUTION ENTRY POINT ============
    ////==================================================================================

    private fun startTask(taskId: TaskId) {
        when (taskId) {
            TaskId.LIGHT_LOCK -> startLightLock()
            TaskId.MATH -> startMath()
            TaskId.CARD_RETYPE -> startCardRetype()
            TaskId.OPEN_APP -> {}
        }
    }

    ////==================================================================================
    // ============ COMPLETION TRACKING ============
    ////==================================================================================

    private fun cardRetypeCheckAutoComplete(){
        _cardRetypeExecution?.value?.cardsForCompletion?.let {
            if(!TaskId.isTaskCompleted(_uncompletedTasksMask.value, TaskId.CARD_RETYPE)
                && it==0) onTaskCompleted(TaskId.CARD_RETYPE)
        }
    }

    private fun mathCheckAutoComplete(){
        _mathExecution?.value?.problemsForCompletion?.let {
            if(!TaskId.isTaskCompleted(_uncompletedTasksMask.value, TaskId.MATH)
                && it==0) onTaskCompleted(TaskId.MATH)
        }
    }

    private fun onTaskCompleted(taskId: TaskId) {
        // Add inactivity time based on task type
        when (taskId) {
            TaskId.LIGHT_LOCK -> {



                viewModelScope.launch {
                    val tasks = _uncompletedTasksMask.value

                    _mathExecution?.value?.problemsForCompletion?.let {
                        if( it == 0 &&  !TaskId.isTaskCompleted(tasks , TaskId.MATH)) {
                            addInactivityTime(240_000L) // +4 minutes
                            onTaskCompleted(TaskId.MATH)
                        }
                    }

                    _cardRetypeExecution?.value?.cardsForCompletion?.let {
                        if( it == 0 &&  !TaskId.isTaskCompleted(tasks , TaskId.CARD_RETYPE)) {
                            onTaskCompleted(TaskId.CARD_RETYPE)
                        }
                    }
                }
            }

            TaskId.MATH -> {
                val completed = _mathExecution?.value?.problemsCompleted ?: 0

                if(completed > 0 ) addInactivityTime(140_000L * completed)

            }

            TaskId.CARD_RETYPE -> {
                val completed = _cardRetypeExecution?.value?.cardsCompleted ?: 0
                val total = _cardRetypeExecution?.value?.cardsForCompletion ?: 0

                if(completed <= total) addInactivityTime(140_000L * completed)

            }

            TaskId.OPEN_APP -> addInactivityTime(240_000L) // +4 minutes
        }

        _uncompletedTasksMask.update {
            it and taskId.bitmask.inv()
        }

        if (_uncompletedTasksMask.value == 0) {
            handleAllTasksCompleted()
        }
    }

    private fun handleAllTasksCompleted() {
        // Cancel inactivity timer when all tasks are complete
        inactivityTimerJob?.cancel()
        inactivityTimerJob = null

        _inactivityTimerState.update {
            InactivityTimerUiState(
                ttl = -1L,
                ttlDelayStartTime = 0L,
                isPaused = false
            )
        }

        val closeApp = _configState.value.openAppConfig?.closeAppIfAllTasksComplete ?: false
        Log.d("TaskVM", "All tasks completed! closeApp=$closeApp")
    }

    fun resetTasks() {
        _uncompletedTasksMask.update {
            0b11111111
        }
        _mathExecution?.update {
            MathExecutionUiState()
        }

        val config = _configState.value.cardRetypeConfig ?: return
        val targetCards = Random.nextInt(config.cards.min, config.cards.max + 1)
        val targetChars = Random.nextInt(config.chars.min, config.chars.max + 1)

        _cardRetypeExecution?.update { state ->
            state.copy(
                cardsCompleted = 0,
                cardsForCompletion = targetCards,
                currentCharForCompletion = targetChars
            )
        }

        cleanupMathManager()
        decideProblemsForCompletion()

        // Reset inactivity timer
        resetInactivityTimer()
    }

    ////==================================================================================
    // ============ CLEANUP ============
    ////==================================================================================

    override fun onCleared() {
        super.onCleared()

        Log.d("ViewModel", "Cleared")

        stepAwayJob?.cancel()
        mathJob?.cancel()
        cardRetypeLoadJob?.cancel()
        fallbackDecision?.cancel()
        inactivityTimerJob?.cancel()

        cleanupMathManager()
        cleanupCardRetype()
    }
}

// ============================================================
// UI STATE DATA CLASSES
// ============================================================

data class TasksConfigUiState(
    val lightLockConfig: LightLockConfig? = null,
    val mathConfig: MathConfig? = null,
    val cardRetypeConfig: CardRetypeConfig? = null,
    val openAppConfig: OpenAppConfig? = null,
    val isLoading: Boolean = true
)

data class MathExecutionUiState(
    val problemsForCompletion: Int = 0,
    val problemsCompleted: Int = 0,
    val currentProblem: String? = null,
    val currentProblemAnswer: Float = 0f
)

data class CardRetypeExecutionUiState(
    val cardsCompleted: Int = 0,
    val cardsForCompletion: Int = 0,
    val currentCharForCompletion: Int = -1,
    val currentSentence: CardRetypeSentence? = null,
    val currentSentenceTags: Set<Long> = emptySet(),
    val allTags: List<Tag> = emptyList()
)

// Special sentinel values for currentSentence
val NO_MATCHING_CARDS = CardRetypeSentence(
    id = -1L,
    content = "",
    suspended = false,
    reviewCount = 0,
    createdAt = 0L,
    lastReviewed = 0L,
    review = ""
)

val NO_CARDS_AVAILABLE = CardRetypeSentence(
    id = -3L,
    content = "",
    suspended = false,
    reviewCount = 0,
    createdAt = 0L,
    lastReviewed = 0L,
    review = ""
)

data class StepAwayOverlayUiState(
    val isActive: Boolean = false,
    val remainingTimeMs: Long = 420_000, // 7 minutes
    val startTime: Long = 0L
)

data class InactivityTimerUiState(
    val ttl: Long = 0L,
    val ttlDelayStartTime: Long = 0L,
    val isPaused: Boolean = false
)

// ============================================================
// EVENTS
// ============================================================

sealed class TaskManagementEvent {
    // Config
    data class SaveTaskConfig(val taskId: TaskId, val configJson: String) : TaskManagementEvent()

    // Tag CRUD
    data class CreateTag(val name: String, val color: Int, val onSuccess: (Tag) -> Unit) :
        TaskManagementEvent()

    data class UpdateTag(val tag: Tag) : TaskManagementEvent()
    data class DeleteTag(val tagId: Long) : TaskManagementEvent()

    // check task completion
    object CardRetypeCheckAutoComplete: TaskManagementEvent()
    object MathCheckAutoComplete: TaskManagementEvent()

    // Light Lock
    object StartLightLock : TaskManagementEvent()
    object CompleteLightLock : TaskManagementEvent()

    // Math
    object StartMath : TaskManagementEvent()
    data class CheckMathAnswer(val userAnswer: Float) : TaskManagementEvent()

    // Card Retype
    object StartCardRetype : TaskManagementEvent()
    data class OnCardReviewed(val review: String) : TaskManagementEvent()
    object LoadNextCard : TaskManagementEvent()
    data class ChangeCardRetypeMode(val mode: String) : TaskManagementEvent()
    data class LoadCardRetypeSentence(val sentenceId: Long) : TaskManagementEvent()
    data class SaveAddSentence(
        val content: String,
        val tagIds: Set<Long>,
    ) : TaskManagementEvent()

    data class UpdateCurrentCard(val updatedCard: CardRetypeSentence) : TaskManagementEvent()
    data class DeleteSentence(val sentenceId: Long) : TaskManagementEvent()
    data class ToggleSuspended(val sentenceId: Long) : TaskManagementEvent()

    // Tag Filters (Config - include/exclude)
    data class SaveTagFilters(val includeTagIds: Set<Long>, val excludeTagIds: Set<Long>) :
        TaskManagementEvent()

    // Sentence Tags (Current Sentence)
    data class UpdateSentenceTags(val tagIds: Set<Long>) : TaskManagementEvent()
    data class SaveSentenceTags(val sentenceId: Long, val tagIds: Set<Long>) : TaskManagementEvent()

    // Fallback Decisions
    object ProceedWithFallback : TaskManagementEvent()
    object AdjustTags : TaskManagementEvent()
    object ClearAllTagFilters : TaskManagementEvent()

    // Open App
    data class CompleteOpenApp(
        val packageName: String,
        val context: Context,
        val onResult: (Boolean, Boolean) -> Unit
    ) : TaskManagementEvent()

    data class MakePrimary(
        val packageName: String,
        val context: Context,
        val onResult: (Boolean) -> Unit = {}
    ) : TaskManagementEvent()

    // Step Away
    object StartStepAway : TaskManagementEvent()
    object StopStepAway : TaskManagementEvent()

    // Inactivity Timer
    object InitInactivityTimer : TaskManagementEvent()
    data class AddInactivityTime(val addedTimeMs: Long) : TaskManagementEvent()
    object PauseInactivityTimer : TaskManagementEvent()
    object ResumeInactivityTimer : TaskManagementEvent()
    object InactivityTimerFire : TaskManagementEvent()
    object ResetInactivityTimer : TaskManagementEvent()

    // Task Execution
    data class StartTask(val taskId: TaskId) : TaskManagementEvent()

    // Skip/Reroll
    object SkipRerollRandomIncrement : TaskManagementEvent()
    object MathSkip : TaskManagementEvent()
    object MathReroll : TaskManagementEvent()
    object CardRetypeSkip : TaskManagementEvent()
    data class CardRetypeReroll(val useReroll: Boolean = true) : TaskManagementEvent()
    data class SetSkipReroll(val value: Double) : TaskManagementEvent()
}