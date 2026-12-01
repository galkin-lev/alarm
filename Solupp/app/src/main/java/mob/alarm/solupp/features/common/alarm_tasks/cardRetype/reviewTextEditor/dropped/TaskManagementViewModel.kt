//// TaskManagementViewModel.kt
//package mob.alarm.solupp.features.common.alarm_tasks.cardRetype.reviewTextEditor.dropped
//
//import android.util.Log
//import androidx.lifecycle.ViewModel
//import androidx.lifecycle.viewModelScope
//import kotlinx.coroutines.CoroutineDispatcher
//import kotlinx.coroutines.Dispatchers
//import kotlinx.coroutines.Job
//import kotlinx.coroutines.delay
//import kotlinx.coroutines.flow.MutableStateFlow
//import kotlinx.coroutines.flow.StateFlow
//import kotlinx.coroutines.flow.asStateFlow
//import kotlinx.coroutines.flow.first
//import kotlinx.coroutines.flow.map
//import kotlinx.coroutines.flow.update
//import kotlinx.coroutines.launch
//import kotlinx.coroutines.withContext
//import kotlinx.serialization.encodeToString
//import kotlinx.serialization.json.Json
//import mob.alarm.solupp.features.card_vault.CardVaultEvent
//import mob.alarm.solupp.features.card_vault.data.CardRetypeSentence
//import mob.alarm.solupp.features.card_vault.data.CardVaultRepository
//import mob.alarm.solupp.features.card_vault.data.Tag
//import mob.alarm.solupp.features.common.alarm_tasks.cardRetype.CardRetypeResolver
//import mob.alarm.solupp.features.common.alarm_tasks.data.CardRetypeConfig
//import mob.alarm.solupp.features.common.alarm_tasks.data.LightLockConfig
//import mob.alarm.solupp.features.common.alarm_tasks.data.MathConfig
//import mob.alarm.solupp.features.common.alarm_tasks.data.OpenAppConfig
//import mob.alarm.solupp.features.common.alarm_tasks.data.TaskId
//import mob.alarm.solupp.features.common.alarm_tasks.data.TaskRepository
//import mob.alarm.solupp.features.common.alarm_tasks.math.MathExecutionManager
//import mob.alarm.solupp.features.settings.data.AppDataStore
//import org.koin.compose.koinInject
//import org.koin.java.KoinJavaComponent.getKoin
//import java.text.SimpleDateFormat
//import java.util.Date
//import java.util.Locale
//import kotlin.collections.copy
//import kotlin.collections.get
//import kotlin.collections.plus
//import kotlin.random.Random
//
//class TaskManagementViewModel(
//    private val taskRepository: TaskRepository,
//    private val taskIdsBitmask: Int,
//    private val appDataStore: AppDataStore,
//    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
//
//) : ViewModel() {
//
//    // ============ CORE STATE ============
//
//    private val json = Json {
//        ignoreUnknownKeys = true
//        encodeDefaults = true
//    }
//
//    // ============ CONFIG STATE ============
//
//    private val _configState = MutableStateFlow(TasksConfigUiState())
//    val configState: StateFlow<TasksConfigUiState> = _configState.asStateFlow()
//
//    // ============ EXECUTION STATES ============
//
//    private val _mathExecution = if (TaskId.MATH in TaskId.fromBitmask(taskIdsBitmask))
//        MutableStateFlow(MathExecutionUiState()) else null
//    val mathExecution: StateFlow<MathExecutionUiState>? =
//        _mathExecution?.asStateFlow()
//
//    // Card Retype - LAZY LOADING: Only initialized when task is selected
//    private var _cardRetypeExecution: MutableStateFlow<CardRetypeExecutionUiState>? = null
//    val cardRetypeExecution: StateFlow<CardRetypeExecutionUiState>?
//        get() = _cardRetypeExecution?.asStateFlow()
//
//    // ============ SKIP REROLL =================
//    private val _skipRerollPoints = MutableStateFlow(0.0)
//
//    // ============ COMPLETION TRACKING ============
//
//    private val _uncompletedTasksMask = MutableStateFlow(taskIdsBitmask)
//    val uncompletedTasksMask: StateFlow<Int> = _uncompletedTasksMask.asStateFlow()
//
//    // ============ LAZY DEPENDENCIES ============
//
//    private val cardVaultRepository: CardVaultRepository? by lazy {
//        if (TaskId.CARD_RETYPE in TaskId.fromBitmask(taskIdsBitmask)) {
//            getKoin().get<CardVaultRepository>()
//        } else null
//    }
//
//    // Make mathManager mutable and non-lazy
//    private var mathManager: MathExecutionManager? = null
//
//    // Track decided problems amount
//    private var decidedProblemsForCompletion: Int = 0
//
//    // ============ JOB REFERENCES ============
//
//    private var mathJob: Job? = null
//    private var cardRetypeLoadJob: Job? = null
//
//    // ============ INITIALIZATION ============
//
//    init {
//        loadEnabledConfigs()
//        viewModelScope.launch {
//            _skipRerollPoints.value = appDataStore.initSkipReroll()
//        }
//        if (TaskId.CARD_RETYPE in TaskId.fromBitmask(taskIdsBitmask)) {
//            initializeCardRetype()
//        }
//
//        // Decide problems amount after config loads (but don't create manager)
//        viewModelScope.launch {
//            while (_configState.value.isLoading) {
//                delay(50)
//            }
//            decideProblemsForCompletion()
//        }
//    }
//
//    private fun decideProblemsForCompletion() {
//        val config = _configState.value.mathConfig ?: return
//        decidedProblemsForCompletion = Random.nextInt(config.count.min, config.count.max + 1)
//
//        _mathExecution?.update {
//            it.copy(problemsForCompletion = decidedProblemsForCompletion)
//        }
//
//        Log.d("TaskVM", "Decided $decidedProblemsForCompletion problems for completion")
//    }
//
//    private fun initializeMathManager() {
//        val config = _configState.value.mathConfig ?: return
//        mathManager = MathExecutionManager(config, decidedProblemsForCompletion)
//        Log.d("TaskVM", "Math manager initialized")
//    }
//
//    // ============================================================
//    // EVENT HANDLER
//    // ============================================================
//
//    fun onEvent(event: TaskManagementEvent) {
//        when (event) {
//            // Config
//            is TaskManagementEvent.SaveTaskConfig -> saveTaskConfig(event.taskId, event.configJson)
//
//            // Tag Filters (Config - include/exclude)
//            is TaskManagementEvent.UpdateTagFilters -> updateTagFilters(event.includeTagIds, event.excludeTagIds)
//            is TaskManagementEvent.SaveTagFilters -> saveTagFilters(event.includeTagIds, event.excludeTagIds)
//
//            // Light Lock
//            TaskManagementEvent.StartLightLock -> startLightLock()
//            TaskManagementEvent.CompleteLightLock -> onCompleteLightLock()
//
//            // Math
//            TaskManagementEvent.StartMath -> startMath()
//            is TaskManagementEvent.CheckMathAnswer -> checkMathAnswer(event.userAnswer)
//
//            // Card Retype Lifecycle
//            TaskManagementEvent.StartCardRetype -> startCardRetype()
//            is TaskManagementEvent.OnCardReviewed -> saveReviewAndLoadNext(event.review)
//            TaskManagementEvent.LoadNextCard -> loadNextCard()
//            is TaskManagementEvent.ChangeCardRetypeMode -> changeCardRetypeMode(event.mode)
//            is TaskManagementEvent.LoadCardRetypeSentence -> {
//                loadCardRetypeSentence(event.sentenceId, event.isAddSentence)
//            }
//
//            is TaskManagementEvent.SaveAddSentence -> {
//                val newId = saveAddSentence(event.content, event.tagIds)
//                event.onResult(newId)
//            }
//            is TaskManagementEvent.DeleteSentence -> {
//                deleteSentence(event.sentenceId, event.isAddSentence)
//            }
//            is TaskManagementEvent.ToggleSuspended -> toggleSuspended(event.sentenceId)
//
//
//
//            // Sentence Tags (add/remove tags on current sentence)
//            is TaskManagementEvent.UpdateSentenceTags -> updateSentenceTags(event.tagIds)
//            is TaskManagementEvent.SaveSentenceTags -> saveSentenceTags(event.sentenceId, event.tagIds)
//
//            // Tag CRUD (for both dialogs)
//            is TaskManagementEvent.CreateTag -> createTag(event.name, event.color, event.onSuccess)
//            is TaskManagementEvent.UpdateTag -> updateTag(event.tag)
//            is TaskManagementEvent.DeleteTag -> deleteTag(event.tagId)
//
//            // Open App
//            TaskManagementEvent.StartOpenApp -> startOpenApp()
//            is TaskManagementEvent.CompleteOpenApp -> onOpenAppComplete(event.packageName)
//            is TaskManagementEvent.MakePrimary -> onMakePrimary(event.packageName)
//
//            // Task Execution
//            is TaskManagementEvent.StartTask -> startTask(event.taskId)
//
//            // Skip/Reroll
//            TaskManagementEvent.MathSkip -> onMathSkip()
//            TaskManagementEvent.MathReroll -> onMathReroll()
//            TaskManagementEvent.CardRetypeSkip -> skipCurrentCard()
//            is TaskManagementEvent.CardRetypeReroll ->  rerollCurrentCard(event.useReroll)
//            is TaskManagementEvent.SetSkipReroll -> setSkipReroll(event.value)
//        }
//    }
//
//    ////==================================================================================
//    // ============ CONFIG MANAGEMENT ============
//    ////==================================================================================
//
//    private fun loadEnabledConfigs() {
//        val enabledTasks = TaskId.fromBitmask(taskIdsBitmask)
//
//        if (enabledTasks.isEmpty()) {
//            _configState.update { it.copy(isLoading = false) }
//            return
//        }
//
//        viewModelScope.launch {
//            try {
//                val configs = taskRepository.getConfigs(enabledTasks)
//                parseConfigs(configs)
//            } catch (e: Exception) {
//                Log.e("TaskVM", "Failed to load configs", e)
//            } finally {
//                _configState.update { it.copy(isLoading = false) }
//            }
//        }
//    }
//
//    private fun loadConfig(taskId: TaskId) {
//        viewModelScope.launch {
//            try {
//                val config = taskRepository.getConfig(taskId)
//                parseConfig(taskId to config!!)
//
//                // Re-decide problems if math config changed
//                if (taskId == TaskId.MATH) {
//                    cleanupMathManager() // Dispose old manager if exists
//                    decideProblemsForCompletion()
//                    resetMathState()
//                }
//            } catch (e: Exception) {
//                Log.e("TaskVM", "Failed to load configs", e)
//            }
//        }
//    }
//
//    private fun parseConfigs(configs: Map<TaskId, String>) {
//        _configState.update { state ->
//            var newState = state
//            configs.forEach { (taskId, configJson) ->
//                newState = when (taskId) {
//                    TaskId.LIGHT_LOCK -> newState.copy(
//                        lightLockConfig = parseConfig<LightLockConfig>(configJson)
//                    )
//                    TaskId.MATH -> newState.copy(
//                        mathConfig = parseConfig<MathConfig>(configJson)
//                    )
//                    TaskId.CARD_RETYPE -> newState.copy(
//                        cardRetypeConfig = parseConfig<CardRetypeConfig>(configJson)
//                    )
//                    TaskId.OPEN_APP -> newState.copy(
//                        openAppConfig = parseConfig<OpenAppConfig>(configJson)
//                    )
//                }
//            }
//            newState
//        }
//
//        if (TaskId.CARD_RETYPE in TaskId.fromBitmask(taskIdsBitmask)) {
//            _cardRetypeExecution?.let {
//                val currentTags = it.value.allTags
//                if (currentTags.isNotEmpty()) {
//                    loadNextCard()
//                } else {
//                    loadCardRetypeTags()
//                }
//            }
//        }
//    }
//
//    private fun parseConfig(config: Pair<TaskId, String>) {
//        _configState.update { state ->
//            when (config.first) {
//                TaskId.LIGHT_LOCK -> state.copy(
//                    lightLockConfig = parseConfig<LightLockConfig>(config.second)
//                )
//                TaskId.MATH -> state.copy(
//                    mathConfig = parseConfig<MathConfig>(config.second)
//                )
//                TaskId.CARD_RETYPE -> state.copy(
//                    cardRetypeConfig = parseConfig<CardRetypeConfig>(config.second)
//                )
//                TaskId.OPEN_APP -> state.copy(
//                    openAppConfig = parseConfig<OpenAppConfig>(config.second)
//                )
//            }
//        }
//    }
//
//    private inline fun <reified T> parseConfig(json: String): T? {
//        return try {
//            Json.decodeFromString<T>(json)
//        } catch (e: Exception) {
//            Log.e("TaskVM", "Failed to parse config", e)
//            null
//        }
//    }
//
//    // ============ PUBLIC CONFIG FUNCTIONS ============
//
//    fun saveTaskConfig(taskId: TaskId, configJson: String) {
//        viewModelScope.launch {
//            try {
//                // Validate config before saving
//                when (taskId) {
//                    TaskId.LIGHT_LOCK -> Json.decodeFromString<LightLockConfig>(configJson)
//                    TaskId.MATH -> Json.decodeFromString<MathConfig>(configJson)
//                    TaskId.CARD_RETYPE -> Json.decodeFromString<CardRetypeConfig>(configJson)
//                    TaskId.OPEN_APP -> Json.decodeFromString<OpenAppConfig>(configJson)
//                }
//
//                // Save to database
//                taskRepository.saveConfig(taskId, configJson)
//
//                loadConfig(taskId)
//
//            } catch (e: Exception) {
//                Log.e("TaskVM", "Failed to save config for $taskId", e)
//            }
//        }
//    }
//
//    fun resetTaskConfig(taskId: TaskId) {
//        viewModelScope.launch {
//            try {
//                taskRepository.resetConfig(taskId)
//
//                _configState.update { state ->
//                    when (taskId) {
//                        TaskId.LIGHT_LOCK -> state.copy(
//                            lightLockConfig = LightLockConfig()
//                        )
//                        TaskId.MATH -> state.copy(
//                            mathConfig = MathConfig()
//                        )
//                        TaskId.CARD_RETYPE -> state.copy(
//                            cardRetypeConfig = CardRetypeConfig()
//                        )
//                        TaskId.OPEN_APP -> state.copy(
//                            openAppConfig = OpenAppConfig()
//                        )
//                    }
//                }
//
//                // Re-decide problems if math config reset
//                if (taskId == TaskId.MATH) {
//                    cleanupMathManager()
//                    decideProblemsForCompletion()
//                    resetMathState()
//                }
//
//            } catch (e: Exception) {
//                Log.e("TaskVM", "Failed to reset config", e)
//            }
//        }
//    }
//
//    // SKIP REROLL ////////////////////////////////
//
//    fun useSkip(): Boolean {
//        Log.d("TaskVM-Skip", "useSkip() called - current points: ${_skipRerollPoints.value}")
//        val current = _skipRerollPoints.value
//        if (current < 1.0) {
//            Log.d("TaskVM-Skip", "Not enough points: $current < 1.0")
//            return true
//        }
//        viewModelScope.launch {
//            try {
//                Log.d("TaskVM-Skip", "Saving skip in AppDataStore with value: $current")
//                appDataStore.skip(current)
//                Log.d("TaskVM-Skip", "Skip saved successfully")
//            } catch (e: Exception) {
//                Log.e("TaskVM-Skip", "Failed to save skip", e)
//            }
//        }
//        val newValue = current - 1.0
//        _skipRerollPoints.value = newValue
//        Log.d("TaskVM-Skip", "Points updated from $current to $newValue")
//        return false
//    }
//
//    fun useReroll(): Boolean {
//        Log.d("TaskVM-Reroll", "useReroll() called - current points: ${_skipRerollPoints.value}")
//        val current = _skipRerollPoints.value
//        if (current < 0.5) {
//            Log.d("TaskVM-Reroll", "Not enough points: $current < 0.5")
//            return true
//        }
//        viewModelScope.launch {
//            try {
//                Log.d("TaskVM-Reroll", "Saving reroll in AppDataStore with value: $current")
//                appDataStore.reroll(current)
//                Log.d("TaskVM-Reroll", "Reroll saved successfully")
//            } catch (e: Exception) {
//                Log.e("TaskVM-Reroll", "Failed to save reroll", e)
//            }
//        }
//        val newValue = current - 0.5
//        _skipRerollPoints.value = newValue
//        Log.d("TaskVM-Reroll", "Points updated from $current to $newValue")
//        return false
//    }
//
//    fun setSkipReroll(value: Double) {
//        Log.d("TaskVM-Set", "setSkipReroll() called with value: $value")
//        viewModelScope.launch {
//            try {
//                appDataStore.setSkipReroll(value)
//                Log.d("TaskVM-Set", "SkipReroll value $value saved to AppDataStore")
//            } catch (e: Exception) {
//                Log.e("TaskVM-Set", "Failed to set skip reroll", e)
//            }
//        }
//        _skipRerollPoints.value = value
//        Log.d("TaskVM-Set", "_skipRerollPoints updated to: ${_skipRerollPoints.value}")
//    }
//
//    ////==================================================================================
//    // ============ LIGHT LOCK TASK BLOCK ============
//    ////==================================================================================
//
//    private fun startLightLock() {
//        Log.d("TaskVM", "Light Lock task started")
//    }
//
//    private fun onCompleteLightLock() {
//        Log.d("TaskVM", "Light Lock task completed")
//        onTaskCompleted(TaskId.LIGHT_LOCK)
//    }
//
//    ////==================================================================================
//    // ============ MATH TASK BLOCK ============
//    ////==================================================================================
//
//    private fun startMath() {
//        if (mathManager == null) {
//            initializeMathManager()
//        }
//
//        val manager = mathManager ?: run {
//            Log.e("TaskVM", "Math config is null, cannot start math task")
//            return
//        }
//
//        _mathExecution?.update {
//            it.copy(
//                problemsForCompletion = decidedProblemsForCompletion,
//                problemsCompleted = 0,
//                currentProblem = null,
//                currentProblemAnswer = 0f
//            )
//        }
//
//        generateNextMathProblem()
//    }
//
//    private fun checkMathAnswer(userAnswer: Float) {
//        if (mathManager == null) {
//            initializeMathManager()
//        }
//
//        val manager = mathManager ?: return
//        if (!manager.hasCurrentProblem()) {
//            generateNextMathProblem()
//            return
//        }
//
//        val isCorrect = manager.checkAnswer(userAnswer)
//
//        if (isCorrect) {
//            manager.submitAnswer(userAnswer)
//            val (completed, total) = manager.getProgress()
//
//            _mathExecution?.update {
//                it.copy(
//                    problemsCompleted = completed,
//                    currentProblem = manager.getCurrentProblem()?.text ?: "",
//                    currentProblemAnswer = manager.getCurrentProblem()?.answer ?: 0f
//                )
//            }
//
//            if (manager.isComplete()) {
//                onTaskCompleted(TaskId.MATH)
//                cleanupMathManager()
//            }
//        }
//    }
//
//    private fun onMathSkip() {
//        if (mathManager == null) {
//            initializeMathManager()
//        }
//
//        val manager = mathManager ?: return
//        viewModelScope.launch {
//            if(useSkip()){return@launch}
//            manager.skipProblem()
//
//            val (completed, total) = manager.getProgress()
//            _mathExecution?.update {
//                it.copy(
//                    problemsCompleted = completed,
//                    currentProblem = manager.getCurrentProblem()?.text ?: "",
//                    currentProblemAnswer = manager.getCurrentProblem()?.answer ?: 0f
//                )
//            }
//
//            if (manager.isComplete()) {
//                onTaskCompleted(TaskId.MATH)
//                cleanupMathManager()
//            }
//        }
//    }
//
//    private fun onMathReroll() {
//        if (mathManager == null) {
//            initializeMathManager()
//        }
//
//        val manager = mathManager ?: return
//        viewModelScope.launch {
//            if(useReroll()){
//                return@launch
//            }
//            manager.rerollProblem()
//
//            val problem = manager.getCurrentProblem()
//            _mathExecution?.update {
//                it.copy(
//                    currentProblem = problem?.text ?: "",
//                    currentProblemAnswer = problem?.answer ?: 0f
//                )
//            }
//        }
//    }
//
//    private fun generateNextMathProblem() {
//        val manager = mathManager ?: return
//
//        if (manager.isComplete()) {
//            onTaskCompleted(TaskId.MATH)
//            cleanupMathManager()
//            return
//        }
//
//        val problem = manager.getCurrentProblem()
//        if (problem == null) {
//            manager.generateNext()
//            generateNextMathProblem()
//            return
//        }
//
//        _mathExecution?.update {
//            it.copy(
//                currentProblem = problem.text,
//                currentProblemAnswer = problem.answer
//            )
//        }
//    }
//
//    private fun cleanupMathManager() {
//        mathJob?.cancel()
//        mathJob = null
//        mathManager?.dispose()
//        mathManager = null
//        Log.d("TaskVM", "Math manager disposed")
//    }
//
//    private fun resetMathState() {
//        _mathExecution?.update {
//            MathExecutionUiState(problemsForCompletion = decidedProblemsForCompletion)
//        }
//    }
//
//    ////==================================================================================
//    // ============ CARD RETYPE TASK BLOCK ============
//    ////==================================================================================
//
//    private var cardRetypeResolver: CardRetypeResolver? = null
//
//    private fun initializeCardRetype() {
//        _cardRetypeExecution = MutableStateFlow(CardRetypeExecutionUiState())
//
//        cardRetypeResolver = CardRetypeResolver(
//            repository = cardVaultRepository!!,
//            configProvider = { _configState.value.cardRetypeConfig ?: CardRetypeConfig() }
//        )
//
//        loadCardRetypeTags()
//
//        val config = _configState.value.cardRetypeConfig ?: return
//        val targetCards = Random.nextInt(config.cards.min, config.cards.max + 1)
//        val targetChars = Random.nextInt(config.chars.min, config.chars.max + 1)
//
//        _cardRetypeExecution?.update { state ->
//            state.copy(
//                cardsForCompletion = targetCards,
//                currentCharForCompletion = targetChars
//            )
//        }
//
//        Log.d("TaskVM", "Card Retype initialized - target cards: $targetCards, target chars: $targetChars")
//    }
//
//    private fun loadCardRetypeTags() {
//        cardRetypeLoadJob?.cancel()
//        cardRetypeLoadJob = viewModelScope.launch(Dispatchers.IO) {
//            try {
//                val repository = cardVaultRepository ?: return@launch
//                val tags = repository.loadAllTags()
//
//                withContext(Dispatchers.Main) {
//                    _cardRetypeExecution?.update { state ->
//                        state.copy(allTags = tags)
//                    }
//                    Log.d("TaskVM", "Loaded ${tags.size} tags for Card Retype")
//                }
//            } catch (e: Exception) {
//                Log.e("TaskVM", "Failed to load Card Retype tags", e)
//            }
//        }
//    }
//
//
//
//// In TaskManagementViewModel.kt
//
//// ============ TAG MAPPING HELPERS ============
//
//    /**
//     * Convert tag IDs to full Tag objects using the current state's allTags list
//     * Use this only when passing to UI dialogs that need full Tag objects
//     */
//    fun getTagsFromIds(tagIds: Set<Long>): Set<Tag> {
//        val allTags = _cardRetypeExecution?.value?.allTags ?: return emptySet()
//        val tagMap = allTags.associateBy { it.id }
//
//        return tagIds.mapNotNullTo(mutableSetOf()) { tagMap[it] }
//    }
//
//    fun getCurrentSentenceTags(): Set<Tag> {
//        val state = _cardRetypeExecution?.value ?: return emptySet()
//        return getTagsFromIds(state.currentSentenceWithTagIds.tagIds)
//    }
//    fun getTagMap(): Map<Long, Tag> {
//        return _cardRetypeExecution?.value?.allTags?.associateBy { it.id } ?: emptyMap()
//    }
//
//
//
//    // ============ LOAD CARD RETYPE SENTENCE ============
//
//    fun loadCardRetypeSentence(sentenceId: Long, isAddSentence: Boolean = false) {
//        viewModelScope.launch {
//            try {
//                val repository = cardVaultRepository
//                if (repository == null) {
//                    Log.e("TaskVM", "CardVaultRepository not available")
//                    return@launch
//                }
//
//                val raw = repository.getSentenceWithTagIds(sentenceId)
//                val sentence = raw.sentence
//
//                if (sentence == null) {
//                    Log.e("TaskVM", "Sentence not found: $sentenceId")
//                    return@launch
//                }
//
//
//                _cardRetypeExecution?.update { state ->
//
//                    if(isAddSentence){
//                        state.copy(
//                            currentSentenceWithTagIds = state.currentSentenceWithTagIds.copy(
//                                content = sentence.content,
//                                suspended = sentence.suspended,
//                                reviewCount = sentence.reviewCount,
//                                tagIds = raw.tagIds,
//                                review = sentence.review,
//                                addSentenceId =  sentence.id
//                            ))
//                    }else{
//                        state.copy(
//                            currentSentenceWithTagIds = state.currentSentenceWithTagIds.copy(
//                                content = sentence.content,
//                                suspended = sentence.suspended,
//                                reviewCount = sentence.reviewCount,
//                                tagIds = raw.tagIds,
//                                review = sentence.review,
//                                id =  sentence.id
//                            ))
//                    }
//
//
//
//                }
//
//                Log.d("TaskVM", "Loaded sentence $sentenceId (addMode=$isAddSentence) with ${raw.tagIds.size} tags")
//
//            } catch (e: Exception) {
//                Log.e("TaskVM", "Failed to load sentence $sentenceId", e)
//            }
//        }
//    }
//
//    private fun startCardRetype() {
//        if (cardRetypeResolver == null) {
//            initializeCardRetype()
//        }
//
//        if (_cardRetypeExecution?.value?.currentSentenceWithTagIds?.id == -1L) {
//            loadNextCard()
//        }
//
//        Log.d("TaskVM", "Card Retype started")
//    }
//
//// In TaskManagementViewModel.kt
//
//    private fun loadNextCard() {
//        viewModelScope.launch {
//            val resolver = cardRetypeResolver ?: run {
//                Log.e("TaskVM", "Resolver not initialized")
//                return@launch
//            }
//
//            val currentState = _cardRetypeExecution?.value ?: return@launch
//            val index = currentState.cardsCompleted
//
//            // ✅ Returns CardRetypeSentence (no tags)
//            val card = resolver.selectNextCard(index)
//
//            if (card == null) {
//                handleNoCardsAvailable()
//                return@launch
//            }
//
//            val config = _configState.value.cardRetypeConfig ?: return@launch
//            val targetChars = Random.nextInt(config.chars.min, config.chars.max + 1)
//
//            // ✅ Fetch only tag IDs from repository
//            val tagIds = cardVaultRepository?.getTagIdsForSentence(card.id) ?: emptySet()
//
//            _cardRetypeExecution?.update { state ->
//                state.copy(
//                    currentSentenceWithTagIds = SentenceWithTagIds(
//                        id = card.id,
//                        content = card.content,
//                        suspended = card.suspended,
//                        reviewCount = card.reviewCount,
//                        tagIds = tagIds,
//                        review = card.review,
//                        addSentenceId = -1L
//                    ),
//                    currentCharForCompletion = targetChars
//                )
//            }
//
//            Log.d("TaskVM", "Loaded card: ${card.id} (index $index) with ${tagIds.size} tags")
//        }
//    }
//
//    private fun saveReviewAndLoadNext(reviewText: String) {
//        viewModelScope.launch {
//            val currentState = _cardRetypeExecution?.value ?: return@launch
//            val sentenceId = currentState.currentSentenceWithTagIds.id
//            if (sentenceId == -1L) {
//                Log.e("TaskVM", "No current sentence to save review")
//                return@launch
//            }
//
//            val repository = cardVaultRepository ?: return@launch
//
//            val reviewCount = currentState.currentSentenceWithTagIds.reviewCount
//            val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
//            val formattedReview = "[$timestamp] #${reviewCount + 1}: $reviewText"
//
//            val existingReview = currentState.currentSentenceWithTagIds.review
//            val newReviewText = if (existingReview.isEmpty()) {
//                formattedReview
//            } else {
//                "$existingReview\n$formattedReview"
//            }
//
//            val newReviewCount = reviewCount + 1
//            val now = System.currentTimeMillis()
//
//            repository.recordReview(
//                sentenceId = sentenceId,
//                reviewText = newReviewText,
//                reviewCount = newReviewCount,
//                lastReviewed = now
//            )
//
//            val newCount = currentState.cardsCompleted + 1
//            val target = currentState.cardsForCompletion
//
//            _cardRetypeExecution?.update { state ->
//                state.copy(
//                    cardsCompleted = newCount,
//                    currentSentenceWithTagIds = SentenceWithTagIds()
//                )
//            }
//
//            if (newCount >= target) {
//                onTaskCompleted(TaskId.CARD_RETYPE)
//            } else {
//                loadNextCard()
//            }
//        }
//    }
//
//
//    // Add these methods to TaskManagementViewModel.kt
//
//// ============ ADD SENTENCE ============
//
//    /**
//     * Save a new add sentence to the database
//     * Returns the new sentence ID, or null if save failed
//     */
//    fun saveAddSentence(content: String, tagIds: Set<Long>): Long? {
//        if (content.isBlank()) {
//            Log.e("TaskVM", "Cannot save empty add sentence")
//            return null
//        }
//
//        var savedId: Long? = null
//
//        viewModelScope.launch {
//            try {
//                val repository = cardVaultRepository
//                if (repository == null) {
//                    Log.e("TaskVM", "CardVaultRepository not available")
//                    return@launch
//                }
//
//                // ✅ Create new sentence
//                savedId = repository.createSentence(content)
//
//                // ✅ Add tags if any
//                if (tagIds.isNotEmpty()) {
//                    repository.setTagsForSentence(savedId, tagIds)
//                }
//
//                Log.d("TaskVM", "Saved add sentence: $savedId with ${tagIds.size} tags")
//
//                // ✅ Optional: Update UI state to reflect new sentence
//                _cardRetypeExecution?.update { state ->
//                    state.copy(
//                        currentSentenceWithTagIds = state.currentSentenceWithTagIds.copy(
//                            addSentenceId = savedId
//                        )
//                    )
//                }
//
//            } catch (e: Exception) {
//                Log.e("TaskVM", "Failed to save add sentence", e)
//            }
//        }
//
//        return savedId
//    }
//
//
//
//    fun deleteSentence(sentenceId: Long, isAddSentence: Boolean = false) {
//        if (sentenceId == -1L) {
//            Log.e("TaskVM", "Cannot delete invalid sentence ID: $sentenceId")
//            return
//        }
//
//        viewModelScope.launch {
//            try {
//                val repository = cardVaultRepository
//                if (repository == null) {
//                    Log.e("TaskVM", "CardVaultRepository not available")
//                    return@launch
//                }
//
//                // ✅ Delete the sentence (cascade deletes review)
//                repository.deleteSentence(sentenceId)
//
//                // ✅ Clear the current state
//                _cardRetypeExecution?.update { state ->
//                    if (isAddSentence) {
//                        state.copy(
//                            currentSentenceWithTagIds = state.currentSentenceWithTagIds.copy(
//                                addSentenceId = -1L,
//                                content = "",
//                                review = ""
//                            )
//                        )
//                    } else {
//                        state.copy(
//                            currentSentenceWithTagIds = state.currentSentenceWithTagIds.copy(
//                                id = -1L,
//                                content = "",
//                                review = ""
//                            )
//                        )
//                    }
//                }
//
//                Log.d("TaskVM", "Deleted sentence: $sentenceId")
//
//            } catch (e: Exception) {
//                Log.e("TaskVM", "Failed to delete sentence $sentenceId", e)
//            }
//        }
//    }
//
//    private fun toggleSuspended(sentenceId: Long) {
//        viewModelScope.launch(dispatcher) {
//            try {
//                val entry = _cardRetypeExecution?.value?.currentSentenceWithTagIds ?: return@launch
//
//                val updatedSentence = entry.copy(
//                    suspended = !entry.suspended
//                )
//
//                if(sentenceId != -1L){
//
//                    cardVaultRepository?.updateSentence(
//                        CardRetypeSentence(
//                            id = sentenceId,
//                            content = updatedSentence.content,
//                            suspended = updatedSentence.suspended,
//                            reviewCount = updatedSentence.reviewCount,
//                            review = updatedSentence.review
//                        )
//                    )
//                }
//
//                _cardRetypeExecution?.update { state ->
//
//                    state.copy(
//                        currentSentenceWithTagIds = updatedSentence
//                    )
//
//                }
//
//            } catch (e: Exception) {
//                Log.d("TaskVM", "Failed to toggle suspended for sentence $sentenceId $e"  )
//            }
//        }
//    }
//
//
//
//
//// ============ BULK DELETE SENTENCES ============
//
//    /**
//     * Delete multiple sentences from the database
//     */
//    fun deleteSentences(sentenceIds: List<Long>) {
//        if (sentenceIds.isEmpty()) return
//
//        viewModelScope.launch {
//            try {
//                val repository = cardVaultRepository
//                if (repository == null) {
//                    Log.e("TaskVM", "CardVaultRepository not available")
//                    return@launch
//                }
//
//                repository.deleteSentences(sentenceIds)
//
//                Log.d("TaskVM", "Deleted ${sentenceIds.size} sentences")
//
//            } catch (e: Exception) {
//                Log.e("TaskVM", "Failed to delete sentences", e)
//            }
//        }
//    }
//
//
//
//
//
//
//    private fun handleNoCardsAvailable() {
//        Log.d("TaskVM", "No cards available for review")
//        _cardRetypeExecution?.update { state ->
//            state.copy(
//                currentSentenceWithTagIds = SentenceWithTagIds()
//            )
//        }
//    }
//
//    private fun skipCurrentCard() {
//        viewModelScope.launch {
//            val currentState = _cardRetypeExecution?.value ?: return@launch
//            val sentenceId = currentState.currentSentenceWithTagIds.id
//            if (sentenceId == -1L) {
//                Log.e("TaskVM", "No current sentence to skip")
//                return@launch
//            }
//
//            val repository = cardVaultRepository ?: return@launch
//
//            if (useSkip()) { return@launch }
//
//            val reviewCount = currentState.currentSentenceWithTagIds.reviewCount
//            val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
//            val skipEntry = "[$timestamp] ⏭️ SKIPPED #${reviewCount + 1}"
//
//            val existingReview = currentState.currentSentenceWithTagIds.review
//            val newReviewText = if (existingReview.isEmpty()) {
//                skipEntry
//            } else {
//                "$existingReview\n$skipEntry"
//            }
//
//            val newReviewCount = reviewCount + 1
//            val now = System.currentTimeMillis()
//
//            repository.recordReview(
//                sentenceId = sentenceId,
//                reviewText = newReviewText,
//                reviewCount = newReviewCount,
//                lastReviewed = now
//            )
//
//            val newCount = currentState.cardsCompleted + 1
//            val target = currentState.cardsForCompletion
//
//            _cardRetypeExecution?.update { state ->
//                state.copy(
//                    cardsCompleted = newCount,
//                    currentSentenceWithTagIds = SentenceWithTagIds()
//                )
//            }
//
//            if (newCount >= target) {
//                onTaskCompleted(TaskId.CARD_RETYPE)
//            } else {
//                loadNextCard()
//            }
//        }
//    }
//
//    private fun rerollCurrentCard(useReroll: Boolean = true) {
//        viewModelScope.launch {
//            val currentState = _cardRetypeExecution?.value ?: return@launch
//            val sentenceId = currentState.currentSentenceWithTagIds.id
//            if (sentenceId == -1L) {
//                Log.e("TaskVM", "No current sentence to reroll")
//                return@launch
//            }
//
//            val repository = cardVaultRepository ?: return@launch
//
//            if (useReroll()) { return@launch }
//
//            val reviewCount = currentState.currentSentenceWithTagIds.reviewCount
//            val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
//            val rerollEntry = "[$timestamp] 🔄 REROLLED #${reviewCount + 1}"
//
//            val existingReview = currentState.currentSentenceWithTagIds.review
//            val newReviewText = if (existingReview.isEmpty()) {
//                rerollEntry
//            } else {
//                "$existingReview\n$rerollEntry"
//            }
//
//            val newReviewCount = reviewCount + 1
//            val now = System.currentTimeMillis()
//
//            repository.recordReview(
//                sentenceId = sentenceId,
//                reviewText = newReviewText,
//                reviewCount = newReviewCount,
//                lastReviewed = now
//            )
//
//            _cardRetypeExecution?.update { state ->
//                state.copy(
//                    currentSentenceWithTagIds = SentenceWithTagIds()
//                )
//            }
//
//            loadNextCard()
//        }
//    }
//
//
//
//
//    private fun changeCardRetypeMode(mode: String) {
//        val currentConfig = _configState.value.cardRetypeConfig ?: return
//
//        val updatedConfig = currentConfig.copy(
//            mode = currentConfig.mode.copy(active = mode)
//        )
//
//        _configState.update { state ->
//            state.copy(cardRetypeConfig = updatedConfig)
//        }
//
//        viewModelScope.launch {
//            try {
//                val configJson = json.encodeToString(updatedConfig)
//                taskRepository.saveConfig(TaskId.CARD_RETYPE, configJson)
//                Log.d("TaskVM", "Card Retype mode changed to: $mode")
//            } catch (e: Exception) {
//                Log.e("TaskVM", "Failed to save card retype mode", e)
//            }
//        }
//    }
//
//    ////==================================================================================
//    // ============ TAG FILTERS ============
//    ////==================================================================================
//
//    private fun updateTagFilters(includeTagIds: Set<Long>, excludeTagIds: Set<Long>) {
//        val currentConfig = _configState.value.cardRetypeConfig ?: return
//
//        val updatedConfig = currentConfig.copy(
//            tags = CardRetypeConfig.Tags(
//                include = includeTagIds,
//                exclude = excludeTagIds
//            )
//        )
//
//        _configState.update { state ->
//            state.copy(cardRetypeConfig = updatedConfig)
//        }
//
//        Log.d("TaskVM", "Tag filters updated in UI: include=$includeTagIds, exclude=$excludeTagIds")
//    }
//
//    private fun saveTagFilters(includeTagIds: Set<Long>, excludeTagIds: Set<Long>) {
//        val currentConfig = _configState.value.cardRetypeConfig ?: run {
//            Log.e("TaskVM", "Card Retype config not found")
//            return
//        }
//
//        val updatedConfig = currentConfig.copy(
//            tags = CardRetypeConfig.Tags(
//                include = includeTagIds,
//                exclude = excludeTagIds
//            )
//        )
//
//        _configState.update { state ->
//            state.copy(cardRetypeConfig = updatedConfig)
//        }
//
//        viewModelScope.launch {
//            try {
//                val configJson = json.encodeToString(updatedConfig)
//                taskRepository.saveConfig(TaskId.CARD_RETYPE, configJson)
//                Log.d("TaskVM", "Tag filters saved: include=$includeTagIds, exclude=$excludeTagIds")
//            } catch (e: Exception) {
//                Log.e("TaskVM", "Failed to save tag filters", e)
//            }
//        }
//    }
//
//    ////==================================================================================
//    // ============ SENTENCE TAGS ============
//    ////==================================================================================
//
//    private fun updateSentenceTags(tagIds: Set<Long>) {
//        val currentSentence = _cardRetypeExecution?.value?.currentSentenceWithTagIds ?: return
//
//        _cardRetypeExecution?.update { state ->
//            state.copy(
//                currentSentenceWithTagIds = currentSentence.copy(
//                    tagIds = tagIds
//                )
//            )
//        }
//        Log.d("TaskVM", "Sentence tags updated in UI: $tagIds")
//    }
//
//    private fun saveSentenceTags( sentenceId: Long = -1L, tagIds: Set<Long> ) {
//
//        viewModelScope.launch(dispatcher) {
//            _cardRetypeExecution?.update {
//                it.copy(
//                    currentSentenceWithTagIds = it.currentSentenceWithTagIds.copy(
//                        tagIds = tagIds
//                    )
//                )
//            }
//            if(sentenceId != -1L){
//
//                cardVaultRepository?.setTagsForSentence(sentenceId, tagIds)
//
//            }
//        }
//    }
//
//    ////==================================================================================
//    // ============ TAG CRUD OPERATIONS ============
//    ////==================================================================================
//
//    private fun createTag(name: String, color: Int, onSuccess: (Tag) -> Unit) {
//        viewModelScope.launch {
//            try {
//                val repository = cardVaultRepository ?: return@launch
//                val tagId = repository.createTag(name, color)
//                val newTag = Tag(id = tagId, name = name, color = color)
//
//                _cardRetypeExecution?.update { state ->
//                    state.copy(
//                        allTags = listOf(newTag) + state.allTags
//                    )
//                }
//
//                Log.d("TaskVM", "Created tag: $name (id=$tagId)")
//                onSuccess(newTag)
//
//            } catch (e: Exception) {
//                Log.e("TaskVM", "Failed to create tag", e)
//            }
//        }
//    }
//
//    private fun updateTag(tag: Tag) {
//        viewModelScope.launch {
//            try {
//                val repository = cardVaultRepository ?: return@launch
//                repository.updateTag(tag)
//
//                _cardRetypeExecution?.update { state ->
//                    state.copy(
//                        allTags = state.allTags.map {
//                            if (it.id == tag.id) tag else it
//                        }
//                    )
//                }
//
//                Log.d("TaskVM", "Updated tag: ${tag.name} (id=${tag.id})")
//
//            } catch (e: Exception) {
//                Log.e("TaskVM", "Failed to update tag", e)
//            }
//        }
//    }
//
//    private fun deleteTag(tagId: Long) {
//        viewModelScope.launch {
//            try {
//                val repository = cardVaultRepository ?: return@launch
//                repository.deleteTag(tagId)
//
//                _cardRetypeExecution?.update { state ->
//                    state.copy(
//                        allTags = state.allTags.filter { it.id != tagId }
//                    )
//                }
//
//                Log.d("TaskVM", "Deleted tag (id=$tagId)")
//
//            } catch (e: Exception) {
//                Log.e("TaskVM", "Failed to delete tag", e)
//            }
//        }
//    }
//
//    ////==================================================================================
//    // ============ OPEN APP TASK BLOCK ============
//    ////==================================================================================
//
//    private fun startOpenApp() {
//        Log.d("TaskVM", "Open App task started")
//    }
//
//    private fun onOpenAppComplete(packageName: String) {
//        launchApp(packageName)
//        onTaskCompleted(TaskId.OPEN_APP)
//    }
//
//    private fun onMakePrimary(packageName: String) {
//        val currentConfig = configState.value.openAppConfig ?: OpenAppConfig()
//        val updatedPackages = listOf(packageName) + currentConfig.appPackages.filter { it != packageName }
//        val updatedConfig = currentConfig.copy(appPackages = updatedPackages)
//        saveTaskConfig(TaskId.OPEN_APP, json.encodeToString(updatedConfig))
//        launchApp(packageName)
//    }
//
//    private fun launchApp(packageName: String) {
//        Log.d("TaskVM", "Launching app: $packageName")
//    }
//
//    ////==================================================================================
//    // ============ TASK EXECUTION ENTRY POINT ============
//    ////==================================================================================
//
//    private fun startTask(taskId: TaskId) {
//        when (taskId) {
//            TaskId.LIGHT_LOCK -> startLightLock()
//            TaskId.MATH -> startMath()
//            TaskId.CARD_RETYPE -> startCardRetype()
//            TaskId.OPEN_APP -> startOpenApp()
//        }
//    }
//
//    ////==================================================================================
//    // ============ COMPLETION TRACKING ============
//    ////==================================================================================
//
//    private fun onTaskCompleted(taskId: TaskId) {
//        _uncompletedTasksMask.update {
//            it and taskId.bitmask.inv()
//        }
//
//        if (_uncompletedTasksMask.value == 0) {
//            handleAllTasksCompleted()
//        }
//    }
//
//    private fun handleAllTasksCompleted() {
//        val closeApp = _configState.value.openAppConfig?.closeAppIfAllTasksComplete ?: false
//        Log.d("TaskVM", "All tasks completed! closeApp=$closeApp")
//    }
//
//    fun resetTasks() {
//        _uncompletedTasksMask.update {
//            0b11111111
//        }
//        _mathExecution?.update {
//            MathExecutionUiState()
//        }
//        _cardRetypeExecution?.update {
//            CardRetypeExecutionUiState()
//        }
//
//        cleanupMathManager()
//        decideProblemsForCompletion()
//    }
//
//    ////==================================================================================
//    // ============ CLEANUP ============
//    ////==================================================================================
//
//    override fun onCleared() {
//        super.onCleared()
//        mathJob?.cancel()
//        cardRetypeLoadJob?.cancel()
//        cleanupMathManager()
//    }
//}
//
//// ============================================================
//// UI STATE DATA CLASSES
//// ============================================================
//
//data class TasksConfigUiState(
//    val lightLockConfig: LightLockConfig? = null,
//    val mathConfig: MathConfig? = null,
//    val cardRetypeConfig: CardRetypeConfig? = null,
//    val openAppConfig: OpenAppConfig? = null,
//    val isLoading: Boolean = true
//)
//
//data class MathExecutionUiState(
//    val problemsForCompletion: Int = 0,
//    val problemsCompleted: Int = 0,
//    val currentProblem: String? = null,
//    val currentProblemAnswer: Float = 0f
//)
//
//data class CardRetypeExecutionUiState(
//    val cardsCompleted: Int = 0,
//    val cardsForCompletion: Int = 0,
//    val currentCharForCompletion: Int = 0,
//    val currentSentenceWithTagIds: SentenceWithTagIds = SentenceWithTagIds(),
//    val allTags: List<Tag> = emptyList()
//)
//
//data class SentenceWithTagIds(
//    val id: Long = -1L,
//    val content: String = "",
//    val suspended: Boolean = false,
//    val reviewCount: Int = 0,
//    val tagIds: Set<Long> = emptySet(),
//    val review: String = "",
//    val addSentenceId: Long = -1L
//)
//
//// ============================================================
//// EVENTS
//// ============================================================
//
//sealed class TaskManagementEvent {
//    // Config
//    data class SaveTaskConfig(val taskId: TaskId, val configJson: String) : TaskManagementEvent()
//
//    // Tag CRUD
//    data class CreateTag(val name: String, val color: Int, val onSuccess: (Tag) -> Unit) : TaskManagementEvent()
//    data class UpdateTag(val tag: Tag) : TaskManagementEvent()
//    data class DeleteTag(val tagId: Long) : TaskManagementEvent()
//
//    // Light Lock
//    object StartLightLock : TaskManagementEvent()
//    object CompleteLightLock : TaskManagementEvent()
//
//    // Math
//    object StartMath : TaskManagementEvent()
//    data class CheckMathAnswer(val userAnswer: Float) : TaskManagementEvent()
//
//
//    /////===================================================================================
//    // Card Retype /////////////////////////////////////////////////////////////////////////
//    object StartCardRetype : TaskManagementEvent()
//    data class OnCardReviewed(val review: String) : TaskManagementEvent()
//    object LoadNextCard : TaskManagementEvent()
//    data class ChangeCardRetypeMode(val mode: String) : TaskManagementEvent()
//
//
//    data class LoadCardRetypeSentence(
//        val sentenceId: Long,
//        val isAddSentence: Boolean = false
//    ) : TaskManagementEvent()
//
//
//    data class SaveAddSentence(
//        val content: String,
//        val tagIds: Set<Long>,
//        val onResult: (Long?) -> Unit = {}
//    ) : TaskManagementEvent()
//
//    /**
//     * Delete a sentence from the database
//     */
//    data class DeleteSentence(
//        val sentenceId: Long,
//        val isAddSentence: Boolean = false
//    ) : TaskManagementEvent()
//
//    data class ToggleSuspended(val sentenceId: Long) : TaskManagementEvent()
//
//
//
//
//
//    // Tag Filters (Config - include/exclude)
//    data class UpdateTagFilters(val includeTagIds: Set<Long>, val excludeTagIds: Set<Long>) : TaskManagementEvent()
//    data class SaveTagFilters(val includeTagIds: Set<Long>, val excludeTagIds: Set<Long>) : TaskManagementEvent()
//
//    // Sentence Tags (Current Sentence)
//    data class UpdateSentenceTags(val tagIds: Set<Long>) : TaskManagementEvent()
//    data class SaveSentenceTags(val sentenceId: Long, val tagIds: Set<Long>) : TaskManagementEvent()
//
//    // Card Retype /////////////////////////////////////////////////////////////////////////
//    /////===================================================================================
//
//
//
//    // Open App
//    object StartOpenApp : TaskManagementEvent()
//    data class CompleteOpenApp(val packageName: String) : TaskManagementEvent()
//    data class MakePrimary(val packageName: String) : TaskManagementEvent()
//
//    // Task Execution
//    data class StartTask(val taskId: TaskId) : TaskManagementEvent()
//
//    // Skip/Reroll
//    object MathSkip : TaskManagementEvent()
//    object MathReroll : TaskManagementEvent()
//    object CardRetypeSkip : TaskManagementEvent()
//    data class CardRetypeReroll(val useReroll: Boolean = true) : TaskManagementEvent()
//    data class SetSkipReroll(val value: Double) : TaskManagementEvent()
//}
//
//
