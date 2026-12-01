package mob.alarm.solupp.features.alarm.alarm_main

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import mob.alarm.solupp.features.alarm.dispatcher.AlarmScheduler
import mob.alarm.solupp.features.common.data.Alarm
import mob.alarm.solupp.features.common.data.AlarmRepository
import mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.components.alarmTopRow.getAlarmRingText
import java.text.SimpleDateFormat
import java.util.*
import kotlin.collections.set

/**
 * Main ViewModel for the alarm list screen.
 * Optimized with smart caching and minimal DB queries.
 */
class MainViewModel(
    private val repository: AlarmRepository,
    private val alarmScheduler: AlarmScheduler
) : ViewModel() {

    companion object {
        private const val TAG = "MainViewModel"
        private const val ONE_MINUTE_MS = 60_000L
        private const val ONE_HOUR_MS = 3600_000L
        private const val ONE_DAY_MS = 86400_000L
        private const val MIN_DELAY_MS = 1_000L
        private const val CACHE_STALE_MS = 60_000L
        private const val CACHE_ITEM_STALE_MS = 5_000L

    }

    // ============================================================
    // STATE
    // ============================================================

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    // Cache for dates - keyed by alarm ID, value is list of timestamps
    private val datesCache = mutableMapOf<Long, DateCacheEntry>()
    private val cacheMutex = Mutex()

    // Cache for display items - O(1) lookups
    private val alarmDisplayCache = mutableMapOf<Long, CachedDisplayItem>()

    // Track which alarms have changed and need date refresh
    private val pendingDateRefresh = mutableSetOf<Long>()

    // Current time flow for real-time updates
    private val currentTimeFlow = MutableStateFlow(System.currentTimeMillis())

    // Refresh trigger for UI updates without recreating flows
    private val refreshTrigger = MutableSharedFlow<Unit>(
        replay = 1,
        extraBufferCapacity = 1
    )

    // Jobs
    private var timeUpdateJob: Job? = null
    private var alarmCollectionJob: Job? = null

    // Date formatter - class-level to avoid recreation
    private val dateFormat = SimpleDateFormat("MMM d", Locale.getDefault())

    init {
        // Send initial refresh trigger
        viewModelScope.launch {
            refreshTrigger.emit(Unit)

            initializeViewModel()

            uiState.first { !it.isLoading }
            clearAndRescheduleAllAlarms()

            Log.d(" all alarms rescheduled ", " success ")
        }

    }

    // ============================================================
    // INITIALIZATION
    // ============================================================

    private fun initializeViewModel() {
        viewModelScope.launch {
            try {
                startAlarmDataCollection()
                startTimeUpdateLoop()
            } catch (e: Exception) {
                Log.e(TAG, "Error initializing ViewModel", e)
                _uiState.update { it.copy(error = "Failed to load alarms", isLoading = false) }
            }
        }
    }

    ////////////////////
    // ============================================================
// ✅ CLEAR REGISTRY AND RESCHEDULE ALL ALARMS
// ============================================================

    /**
     * Clears the alarm registry and reschedules all enabled alarms.
     * Uses the already-loaded data from UI state.
     * - Disabled alarms: Cancel all (clean up registry)
     * - Enabled alarms: Cancel then reschedule
     * Runs after ViewModel initialization when data is loaded.
     */
    private suspend fun clearAndRescheduleAllAlarms() {
        try {
            Log.d(TAG, "🔄 Starting clear and reschedule all alarms...")

            val currentState = _uiState.value

            Log.d(TAG, "  📊 Found ${currentState.enabledAlarms.size} enabled, ${currentState.disabledAlarms.size} disabled alarms")

            // ✅ 1. Clear ALL preferences registry FIRST
            Log.d(TAG, "  🗑️ Cleared alarm registry preferences")

            // ✅ 2. CANCEL ALL disabled alarms in BATCH (much faster!)
            val disabledIds = currentState.disabledAlarms.mapNotNull { it.alarm.id }
            if (disabledIds.isNotEmpty()) {
                alarmScheduler.cancelAllForAlarms(disabledIds)
                Log.d(TAG, "  🗑️ Batch cancelled ${disabledIds.size} disabled alarms")
            }

            // ✅ 3. CANCEL + RESCHEDULE all enabled alarms
            for (alarmItem in currentState.enabledAlarms) {
                try {
                    val alarm = alarmItem.alarm
                    val alarmId = alarm.id ?: continue

                    // Cancel first (clean slate) - individual cancel for each enabled alarm
                    alarmScheduler.cancelAllForAlarm(alarmId)

                    // Load dates if needed
                    val dates = if (alarm.datesId != null) {
                        try {
                            repository.getDateItems(alarm.datesId!!).map { it.timestamp }
                        } catch (e: Exception) {
                            Log.e(TAG, "Error fetching dates for alarm $alarmId", e)
                            emptyList()
                        }
                    } else {
                        emptyList()
                    }

                    // Schedule
                    alarmScheduler.scheduleNextOccurrence(alarm, dates)
                    Log.d(TAG, "  ✅ Rescheduled enabled alarm $alarmId")

                } catch (e: Exception) {
                    Log.e(TAG, "❌ Failed to reschedule alarm ${alarmItem.alarm.id}", e)
                }
            }

            alarmScheduler.clearAllRegistry()


            Log.d(TAG, "✅ Clear and reschedule complete - Rescheduled ${currentState.enabledAlarms.size} enabled alarms, Cancelled ${disabledIds.size} disabled alarms")

        } catch (e: Exception) {
            Log.e(TAG, "❌ Error during clear and reschedule", e)
        }
    }
    // ============================================================
    // ALARM DATA COLLECTION - OPTIMIZED
    // ============================================================

    private suspend fun startAlarmDataCollection() {
        alarmCollectionJob?.cancel()
        alarmCollectionJob = viewModelScope.launch {
            combine(
                repository.getAllAlarms(),
                currentTimeFlow,
                refreshTrigger
            ) { alarms, currentTime, _ ->
                alarms to currentTime
            }.catch { error ->
                Log.e(TAG, "Error in alarm data collection", error)
                _uiState.update { it.copy(error = "Failed to load alarms", isLoading = false) }
            }.collect { (alarms, currentTime) ->
                try {
                    val displayItems = processAlarmsWithSmartCache(alarms, currentTime)
                    updateUiStateWithDiff(displayItems)
                } catch (e: Exception) {
                    Log.e(TAG, "Error processing alarms", e)
                    _uiState.update { it.copy(error = "Failed to process alarms", isLoading = false) }
                }
            }
        }
    }

    // ============================================================
    // SMART DATE FETCHING - ONLY WHEN CHANGED
    // ============================================================

    private suspend fun getAlarmDates(
        alarmId: Long,
        alarm: Alarm,
        currentTime: Long
    ): List<Long> {
        val needsRefresh = shouldRefreshDates(alarmId, alarm, currentTime)

        if (needsRefresh) {
            val dates = fetchAndCacheDates(alarmId, alarm)
            cacheMutex.withLock {
                pendingDateRefresh.remove(alarmId)
            }
            return dates
        }

        return cacheMutex.withLock {
            datesCache[alarmId]?.timestamps ?: emptyList()
        }
    }

    private suspend fun shouldRefreshDates(alarmId: Long, alarm: Alarm, currentTime: Long): Boolean {
        return cacheMutex.withLock {
            val cached = datesCache[alarmId]

            if (cached == null) {
                if (alarm.datesId == null) {
                    datesCache[alarmId] = DateCacheEntry(
                        datesId = null,
                        timestamps = emptyList(),
                        lastFetched = currentTime)
                    return@withLock false
                }
                return@withLock true
            }

            if (cached.datesId != alarm.datesId) {
                return@withLock true
            }

            if (pendingDateRefresh.contains(alarmId)) {
                return@withLock true
            }

            val isStale = System.currentTimeMillis() - cached.lastFetched > CACHE_STALE_MS
            if (isStale && alarm.datesId != null) {
                return@withLock true
            }

            return@withLock false
        }
    }

    private suspend fun fetchAndCacheDates(alarmId: Long, alarm: Alarm): List<Long> {
        return if (alarm.datesId != null) {
            try {
                val items = repository.getDateItems(alarm.datesId!!)
                val timestamps = items.map { it.timestamp }

                cacheMutex.withLock {
                    datesCache[alarmId] = DateCacheEntry(
                        datesId = alarm.datesId,
                        timestamps = timestamps,
                        lastFetched = System.currentTimeMillis()
                    )
                }
                timestamps
            } catch (e: Exception) {
                Log.e(TAG, "Error fetching dates for alarm $alarmId", e)
                emptyList()
            }
        } else {
            cacheMutex.withLock {
                datesCache[alarmId] = DateCacheEntry(
                    datesId = null,
                    timestamps = emptyList(),
                    lastFetched = System.currentTimeMillis()
                )
            }
            emptyList()
        }
    }

    // ============================================================
    // PROCESS ALARMS WITH SMART CACHING
    // ============================================================

    private suspend fun processAlarmsWithSmartCache(
        alarms: List<Alarm>,
        currentTime: Long
    ): List<AlarmDisplayItem> {
        if (alarms.isEmpty()) {
            return emptyList()
        }

        val result = mutableListOf<AlarmDisplayItem>()

        for (alarm in alarms) {
            val alarmId = alarm.id ?: continue

            val dates = getAlarmDates(alarmId, alarm, currentTime)

            // ✅ Calculate next ring timestamp once
            val nextRingTimestamp = calculateNextRingTimestamp(
                alarmTime = alarm.time,
                alarmDays = alarm.days,
                selectedDates = dates,
                skipUntil = alarm.skipUntilTimestamp,
                currentTime = currentTime
            )

            val cachedItem = alarmDisplayCache[alarmId]
            val shouldReuseCache = cachedItem != null &&
                    cachedItem.alarm == alarm &&
                    cachedItem.alarm.datesId == alarm.datesId &&
                    cachedItem.alarm.skipUntilTimestamp == alarm.skipUntilTimestamp &&
                    currentTime - cachedItem.lastUpdateTime < CACHE_ITEM_STALE_MS

            if (shouldReuseCache) {
                // ✅ Use the calculated timestamp for text formatting
                val timeUntilRing = getAlarmRingText(
                    alarmTime = alarm.time,
                    alarmDays = alarm.days,
                    selectedDates = dates,
                    currentTime = currentTime,
                    nextRingTimestamp = nextRingTimestamp
                )

                val updatedItem = AlarmDisplayItem(
                    alarm = alarm,
                    nextRingTimestamp = nextRingTimestamp,
                    timeUntilRing = timeUntilRing,
                    displayDays = formatDisplayDays(alarm, dates, nextRingTimestamp)
                )
                alarmDisplayCache[alarmId] = CachedDisplayItem(
                    alarm = alarm,
                    nextRingTimestamp = nextRingTimestamp,
                    lastUpdateTime = currentTime
                )
                result.add(updatedItem)
                continue
            }

            val displayItem = createDisplayItem(alarm, dates, currentTime)
            alarmDisplayCache[alarmId] = CachedDisplayItem(
                alarm = alarm,
                nextRingTimestamp = displayItem.nextRingTimestamp,
                lastUpdateTime = currentTime
            )
            result.add(displayItem)
        }

        return result
    }

    // ============================================================
    // CREATE DISPLAY ITEM
    // ============================================================

    private fun createDisplayItem(
        alarm: Alarm,
        selectedDates: List<Long>,
        currentTime: Long
    ): AlarmDisplayItem {
        // ✅ Calculate next ring timestamp once
        val nextRingTimestamp = calculateNextRingTimestamp(
            alarmTime = alarm.time,
            alarmDays = alarm.days,
            selectedDates = selectedDates,
            skipUntil = alarm.skipUntilTimestamp,
            currentTime = currentTime
        )

        // ✅ Pass the calculated timestamp to getAlarmRingText
        val timeUntilRing = getAlarmRingText(
            alarmTime = alarm.time,
            alarmDays = alarm.days,
            selectedDates = selectedDates,
            currentTime = currentTime,
            nextRingTimestamp = nextRingTimestamp
        )

        val displayDays = formatDisplayDays(alarm, selectedDates, nextRingTimestamp)

        return AlarmDisplayItem(
            alarm = alarm,
            nextRingTimestamp = nextRingTimestamp,
            timeUntilRing = timeUntilRing,
            displayDays = displayDays
        )
    }

    // ============================================================
    // UI STATE UPDATE WITH DIFFING
    // ============================================================

    private fun updateUiStateWithDiff(newItems: List<AlarmDisplayItem>) {
        val currentState = _uiState.value
        val currentEnabled = currentState.enabledAlarms
        val currentDisabled = currentState.disabledAlarms

        val newEnabled = newItems.filter { it.isEnabled }
            .sortedBy { it.nextRingTimestamp ?: Long.MAX_VALUE }
        val newDisabled = newItems.filter { !it.isEnabled }
            .sortedBy { it.nextRingTimestamp ?: Long.MAX_VALUE }

        if (newEnabled == currentEnabled && newDisabled == currentDisabled && !currentState.isLoading) {
            return
        }

        _uiState.update { state ->
            state.copy(
                enabledAlarms = newEnabled,
                disabledAlarms = newDisabled,
                nextAlarm = newEnabled.firstOrNull(),
                isLoading = false,
                error = null,
                lastUpdateTimestamp = System.currentTimeMillis()
            )
        }
    }

    // ============================================================
    // TIME UPDATE LOOP - FIXED
    // ============================================================
// ============================================================
// TIME UPDATE LOOP - SIMPLE
// ============================================================

    private suspend fun startTimeUpdateLoop() {
        timeUpdateJob?.cancel()
        timeUpdateJob = viewModelScope.launch {
            while (isActive) {
                try {
                    val currentTime = System.currentTimeMillis()
                    currentTimeFlow.value = currentTime

                    // ✅ Update every minute at the minute boundary
                    val msInMinute = currentTime % ONE_MINUTE_MS
                    val delayMs = ONE_MINUTE_MS - msInMinute

                    Log.d(TAG, "⏰ Next update in ${delayMs / 1000}s")
                    delay(delayMs.coerceAtLeast(MIN_DELAY_MS))

                } catch (e: Exception) {
                    Log.e(TAG, "Error in time update loop", e)
                    delay(ONE_MINUTE_MS)
                }
            }
        }
    }

    private fun getUpdateInterval(): Long {
        val currentState = _uiState.value
        val now = System.currentTimeMillis()

        // If no enabled alarms, update every hour
        if (currentState.enabledAlarms.isEmpty()) {
            return ONE_HOUR_MS
        }

        // Find the nearest enabled alarm
        var minTimeUntilRing = Long.MAX_VALUE
        for (alarm in currentState.enabledAlarms) {
            // Use the effective ring time (skipUntil if skipped, otherwise nextRingTimestamp)
            val effectiveRing = if (alarm.isSkipped) {
                alarm.alarm.skipUntilTimestamp
            } else {
                alarm.nextRingTimestamp
            } ?: continue

            val timeUntil = effectiveRing - now
            if (timeUntil > 0 && timeUntil < minTimeUntilRing) {
                minTimeUntilRing = timeUntil
            }
        }

        // If no future alarms found, update every hour
        if (minTimeUntilRing == Long.MAX_VALUE) {
            return ONE_HOUR_MS
        }

        // ✅ Update every minute for alarms within 24 hours, otherwise every hour
        return if (minTimeUntilRing < ONE_DAY_MS) {
            ONE_MINUTE_MS
        } else {
            ONE_HOUR_MS
        }
    }

    // ============================================================
    // CALCULATE NEXT RING TIMESTAMP
    // ============================================================

    private fun calculateNextRingTimestamp(
        alarmTime: Int,
        alarmDays: Int,
        selectedDates: List<Long>,
        skipUntil: Long?,
        currentTime: Long
    ): Long? {
        // If skipped, use skipUntil as the next ring time
        if (skipUntil != null && skipUntil > currentTime) {
            return skipUntil
        }

        // Otherwise calculate natural next occurrence
        return getNextOccurrenceTimestamp(
            alarmTime = alarmTime,
            alarmDays = alarmDays,
            selectedDates = selectedDates,
            currentTime = currentTime
        )
    }

    private fun getNextOccurrenceTimestamp(
        alarmTime: Int,
        alarmDays: Int,
        selectedDates: List<Long>,
        currentTime: Long
    ): Long? {
        val hasDates = selectedDates.isNotEmpty()
        val hasDays = AlarmDays.isAnyDaySelected(alarmDays)

        return when {
            hasDates && hasDays -> {
                val nextDate = selectedDates
                    .filter { it > currentTime }
                    .minOrNull()
                val nextRecurring = getNextRecurringTimestamp(
                    alarmTime, alarmDays, currentTime
                )
                listOfNotNull(nextDate, nextRecurring).minOrNull()
            }

            hasDates -> {
                selectedDates
                    .filter { it > currentTime }
                    .minOrNull()
            }

            hasDays -> {
                getNextRecurringTimestamp(alarmTime, alarmDays, currentTime)
            }

            else -> {
                val calendar = Calendar.getInstance().apply { timeInMillis = currentTime }
                calendar.set(Calendar.HOUR_OF_DAY, alarmTime / 60)
                calendar.set(Calendar.MINUTE, alarmTime % 60)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
                if (calendar.timeInMillis <= currentTime) {
                    calendar.add(Calendar.DAY_OF_YEAR, 1)
                }
                calendar.timeInMillis
            }
        }
    }

    private fun getNextRecurringTimestamp(
        alarmTime: Int,
        alarmDays: Int,
        currentTime: Long
    ): Long? {
        val calendar = Calendar.getInstance().apply { timeInMillis = currentTime }
        val currentMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
        val currentDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)

        if (alarmTime > currentMinutes && AlarmDays.hasDay(alarmDays, getDayChar(currentDayOfWeek))) {
            calendar.set(Calendar.HOUR_OF_DAY, alarmTime / 60)
            calendar.set(Calendar.MINUTE, alarmTime % 60)
            calendar.set(Calendar.SECOND, 0)
            calendar.set(Calendar.MILLISECOND, 0)
            return calendar.timeInMillis
        }

        for (i in 1..7) {
            val checkDay = (currentDayOfWeek + i - 1) % 7 + 1
            if (AlarmDays.hasDay(alarmDays, getDayChar(checkDay))) {
                calendar.add(Calendar.DAY_OF_YEAR, i)
                calendar.set(Calendar.HOUR_OF_DAY, alarmTime / 60)
                calendar.set(Calendar.MINUTE, alarmTime % 60)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
                return calendar.timeInMillis
            }
        }

        return null
    }

    private fun getDayChar(dayOfWeek: Int): Char = when (dayOfWeek) {
        Calendar.MONDAY -> 'M'
        Calendar.TUESDAY -> 'T'
        Calendar.WEDNESDAY -> 'W'
        Calendar.THURSDAY -> 'R'
        Calendar.FRIDAY -> 'F'
        Calendar.SATURDAY -> 'S'
        Calendar.SUNDAY -> 'U'
        else -> 'M'
    }

    // ============================================================
    // FORMAT DISPLAY
    // ============================================================

    private fun formatDisplayDays(
        alarm: Alarm,
        selectedDates: List<Long>,
        nextTimestamp: Long?
    ): String {
        return when {
            selectedDates.isNotEmpty() -> {
                val date = if (nextTimestamp != null) {
                    Date(nextTimestamp)
                } else {
                    Date(selectedDates.first())
                }
                dateFormat.format(date)
            }
            alarm.days != 0 -> {
                AlarmDays.getSelectedDays(alarm.days)
                    .joinToString(", ") { AlarmDays.getDayAbbreviation(it) }
            }
            else -> "Once"
        }
    }

    // ============================================================
    // EVENT HANDLER
    // ============================================================

    fun onEvent(event: MainEvent) {
        when (event) {
            is MainEvent.ToggleAlarm -> toggleAlarm(event.alarmId)
            is MainEvent.DeleteAlarm -> deleteAlarm(event.alarmId)
            is MainEvent.DeleteSelectedAlarms -> deleteSelectedAlarms()
            is MainEvent.SkipAlarm -> skipAlarm(event.alarmId)
            is MainEvent.SkipSelectedAlarms -> skipSelectedAlarms()
            is MainEvent.EnableSelectedAlarms -> enableSelectedAlarms(event.enabled)
            is MainEvent.ToggleSelectionMode -> toggleSelectionMode(event.enabled)
            is MainEvent.SelectAlarm -> selectAlarm(event.alarmId)
            is MainEvent.SelectAll -> selectAll()
            is MainEvent.SelectEnabled -> selectEnabled()      // ✅ ADD THIS
            is MainEvent.DeselectAll -> deselectAll()          // ✅ ADD THIS
            is MainEvent.DeselectEnabled -> deselectEnabled()  // ✅ ADD THIS
            is MainEvent.ClearSelection -> clearSelection()
            is MainEvent.NavigateToEditAlarm -> navigateToEditAlarm(event.alarmId)
            is MainEvent.OnLeave -> handleLeave()
            MainEvent.RefreshAlarms -> refreshAlarms()

        }
    }

    // ============================================================
    // ALARM ACTIONS
    // ============================================================

    private fun toggleAlarm(alarmId: Long) {
        viewModelScope.launch {
            try {
                val alarm = repository.getAlarmById(alarmId) ?: return@launch
                val newEnabled = !alarm.enabled

                if (newEnabled) {
                    val updatedAlarm = alarm.copy(
                        enabled = true,
//                        skipUntilTimestamp = null
                    )
                    repository.updateAlarm(updatedAlarm)
                    val dates = getAlarmDatesSync(alarmId, updatedAlarm)
                    alarmScheduler.scheduleNextOccurrence(updatedAlarm, dates)
                } else {
                    repository.updateAlarmEnabled(alarmId, false)
                    alarmScheduler.cancelAllForAlarm(alarmId)
                }

                Log.d(TAG, "Toggled alarm $alarmId to $newEnabled")
            } catch (e: Exception) {
                Log.e(TAG, "Error toggling alarm", e)
                _uiState.update { it.copy(error = "Failed to toggle alarm") }
            }
        }
    }

    private suspend fun getAlarmDatesSync(alarmId: Long, alarm: Alarm): List<Long> {
        return if (alarm.datesId != null) {
            repository.getDateItems(alarm.datesId!!).map { it.timestamp }
        } else {
            emptyList()
        }
    }

    private fun deleteAlarm(alarmId: Long) {
        viewModelScope.launch {
            try {
                alarmScheduler.cancelAllForAlarm(alarmId)
                repository.deleteAlarmById(alarmId)
                cacheMutex.withLock {
                    datesCache.remove(alarmId)
                    pendingDateRefresh.remove(alarmId)
                }
                alarmDisplayCache.remove(alarmId)
                Log.d(TAG, "Deleted alarm $alarmId")
            } catch (e: Exception) {
                Log.e(TAG, "Error deleting alarm", e)
                _uiState.update { it.copy(error = "Failed to delete alarm") }
            }
        }
    }

    private fun deleteSelectedAlarms() {
        val ids = _uiState.value.selectedAlarmIds
        if (ids.isEmpty()) return

        viewModelScope.launch {
            try {
                ids.forEach { alarmId ->
                    alarmScheduler.cancelAllForAlarm(alarmId)
                    repository.deleteAlarmById(alarmId)
                    cacheMutex.withLock {
                        datesCache.remove(alarmId)
                        pendingDateRefresh.remove(alarmId)
                    }
                    alarmDisplayCache.remove(alarmId)
                }
                _uiState.update {
                    it.copy(
                        selectedAlarmIds = emptySet(),
                        isSelectionMode = false
                    )
                }
                Log.d(TAG, "Deleted ${ids.size} alarms")
            } catch (e: Exception) {
                Log.e(TAG, "Error deleting selected alarms", e)
                _uiState.update { it.copy(error = "Failed to delete selected alarms") }
            }
        }
    }

    private fun skipAlarm(alarmId: Long) {
        viewModelScope.launch {
            try {
                val alarm = repository.getAlarmById(alarmId) ?: return@launch
                val now = System.currentTimeMillis()

                val isCurrentlySkipped = alarm.skipUntilTimestamp != null &&
                        alarm.skipUntilTimestamp > now

                if (isCurrentlySkipped) {
                    Log.d(TAG, "🔄 Unskipping alarm $alarmId")
                    val updatedAlarm = alarm.copy(skipUntilTimestamp = null)
                    repository.updateAlarm(updatedAlarm)
                    val dates = getAlarmDatesSync(alarmId, updatedAlarm)
                    alarmScheduler.scheduleNextOccurrence(updatedAlarm, dates)
                    Log.d(TAG, "✅ Unskipped alarm $alarmId")
                } else {
                    Log.d(TAG, "⏭️ Skipping alarm $alarmId")
                    val dates = getAlarmDatesSync(alarmId, alarm)

                    val secondSoonest = getSecondSoonestAlarmTimestamp(
                        alarmTime = alarm.time,
                        alarmDays = alarm.days,
                        selectedDates = dates,
                        currentTime = now
                    )

                    // ✅ Now secondSoonest will always be a valid timestamp (or null)
                    if (secondSoonest != null && secondSoonest > 0L) {
                        val updatedAlarm = alarm.copy(skipUntilTimestamp = secondSoonest)
                        repository.updateAlarm(updatedAlarm)
                        alarmScheduler.scheduleNextOccurrence(updatedAlarm, dates)
                        Log.d(TAG, "✅ Skipped alarm $alarmId until ${Date(secondSoonest)}")
                    } else {
                        // ✅ Fallback: skip to tomorrow
                        Log.d(TAG, "⚠️ No second occurrence - skipping to tomorrow")
                        val fallbackTime = now + ONE_DAY_MS
                        val updatedAlarm = alarm.copy(skipUntilTimestamp = fallbackTime)
                        repository.updateAlarm(updatedAlarm)
                        alarmScheduler.scheduleNextOccurrence(updatedAlarm, dates)
                        Log.d(TAG, "✅ Skipped alarm $alarmId to fallback $fallbackTime")
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error skipping alarm", e)
                _uiState.update { it.copy(error = "Failed to skip alarm") }
            }
        }
    }

    private fun skipSelectedAlarms() {
        val ids = _uiState.value.selectedAlarmIds
        if (ids.isEmpty()) return

        viewModelScope.launch {
            ids.forEach { alarmId ->
                try {
                    val alarm = repository.getAlarmById(alarmId) ?: return@forEach
                    val now = System.currentTimeMillis()

                    val isCurrentlySkipped = alarm.skipUntilTimestamp != null &&
                            alarm.skipUntilTimestamp > now

                    if (isCurrentlySkipped) {
                        // ✅ UNSKIP - remove skip
                        val dates = getAlarmDatesSync(alarmId, alarm)
                        val updatedAlarm = alarm.copy(
                            skipUntilTimestamp = null,
//                            enabled = true  // Re-enable when unskipping
                        )
                        repository.updateAlarm(updatedAlarm)
                        alarmScheduler.scheduleNextOccurrence(updatedAlarm, dates)
                        Log.d(TAG, "Unskipped alarm $alarmId")
                    } else {
                        // ✅ SKIP - set skip timestamp
                        val dates = getAlarmDatesSync(alarmId, alarm)
                        val secondSoonest = getSecondSoonestAlarmTimestamp(
                            alarmTime = alarm.time,
                            alarmDays = alarm.days,
                            selectedDates = dates,
                            currentTime = now
                        )

                        if (secondSoonest != null && secondSoonest > 0L) {
                            val updatedAlarm = alarm.copy(skipUntilTimestamp = secondSoonest)
                            repository.updateAlarm(updatedAlarm)
                            alarmScheduler.scheduleNextOccurrence(updatedAlarm, dates)
                            Log.d(TAG, "Skipped alarm $alarmId until $secondSoonest")
                        } else {
                            // Fallback: skip to tomorrow
                            val fallbackTime = now + ONE_DAY_MS
                            val updatedAlarm = alarm.copy(skipUntilTimestamp = fallbackTime)
                            repository.updateAlarm(updatedAlarm)
                            alarmScheduler.scheduleNextOccurrence(updatedAlarm, dates)
                            Log.d(TAG, "Skipped alarm $alarmId to fallback $fallbackTime")
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error skipping alarm $alarmId", e)
                }
            }

            _uiState.update {
                it.copy(
                    selectedAlarmIds = emptySet(),
                    isSelectionMode = false
                )
            }
        }
    }
    private fun enableSelectedAlarms(enabled: Boolean) {
        val ids = _uiState.value.selectedAlarmIds
        if (ids.isEmpty()) return

        viewModelScope.launch {
            ids.forEach { alarmId ->
                try {
                    val alarm = repository.getAlarmById(alarmId) ?: return@forEach

                    if (enabled) {
                        val dates = getAlarmDatesSync(alarmId, alarm)
                        val updatedAlarm = alarm.copy(
                            enabled = true,
//                            skipUntilTimestamp = null
                        )
                        repository.updateAlarm(updatedAlarm)
                        alarmScheduler.scheduleNextOccurrence(updatedAlarm, dates)
                    } else {
                        repository.updateAlarmEnabled(alarmId, false)
                        alarmScheduler.cancelAllForAlarm(alarmId)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error enabling/disabling alarm $alarmId", e)
                }
            }

            _uiState.update {
                it.copy(
                    selectedAlarmIds = emptySet(),
                    isSelectionMode = false
                )
            }
        }
    }

// ============================================================
// SELECTION ACTIONS
// ============================================================

    private fun toggleSelectionMode(enabled: Boolean) {
        _uiState.update {
            it.copy(
                isSelectionMode = enabled,
                selectedAlarmIds = if (!enabled) emptySet() else it.selectedAlarmIds
            )
        }
    }

    private fun selectAlarm(alarmId: Long) {
        _uiState.update { state ->
            val newSelection = if (state.selectedAlarmIds.contains(alarmId)) {
                state.selectedAlarmIds - alarmId
            } else {
                state.selectedAlarmIds + alarmId
            }
            state.copy(
                selectedAlarmIds = newSelection,
                isSelectionMode = newSelection.isNotEmpty()
            )
        }
    }

    private fun selectAll() {
        _uiState.update { state ->
            val allAlarms = state.enabledAlarms + state.disabledAlarms
            val allIds = allAlarms.mapNotNull { it.alarm.id }.toSet()
            state.copy(
                selectedAlarmIds = allIds,
                isSelectionMode = allIds.isNotEmpty()
            )
        }
    }

    private fun selectEnabled() {
        _uiState.update { state ->
            val enabledIds = state.enabledAlarms.mapNotNull { it.alarm.id }.toSet()
            state.copy(
                selectedAlarmIds = enabledIds,
                isSelectionMode = enabledIds.isNotEmpty()
            )
        }
    }

    private fun deselectAll() {
        _uiState.update { state ->
            state.copy(
                selectedAlarmIds = emptySet(),
                isSelectionMode = false
            )
        }
    }

    private fun deselectEnabled() {
        _uiState.update { state ->
            val enabledIds = state.enabledAlarms.mapNotNull { it.alarm.id }.toSet()
            val newSelection = state.selectedAlarmIds - enabledIds
            state.copy(
                selectedAlarmIds = newSelection,
                isSelectionMode = newSelection.isNotEmpty()
            )
        }
    }

    private fun clearSelection() {
        _uiState.update {
            it.copy(
                selectedAlarmIds = emptySet(),
                isSelectionMode = false
            )
        }
    }




    private fun navigateToEditAlarm(alarmId: Long) {
        _uiState.update {
            it.copy(
                pendingNavigation = if (alarmId == -1L) {
                    NavigationIntent.AddAlarm
                } else {
                    NavigationIntent.EditAlarm(alarmId)
                }
            )
        }
    }

    private fun refreshAlarms() {
        viewModelScope.launch {
            refreshTrigger.emit(Unit)
        }
    }


    ////////////////////// POPUP ACTIONS
    // ============================================================
// POPUP BUTTON STATE HELPERS - USING ONLY SELECTEDALARMIDS
// ============================================================

    /**
     * Returns true if ALL alarms are selected
     */
    private fun isAllSelected(state: MainUiState): Boolean {
        val totalCount = state.enabledAlarms.size + state.disabledAlarms.size
        return state.selectedAlarmIds.isNotEmpty() && state.selectedAlarmIds.size == totalCount
    }

    /**
     * Returns true if ALL enabled alarms are selected
     */
    private fun isAllEnabledSelected(state: MainUiState): Boolean {
        val enabledAlarms = state.enabledAlarms
        if (enabledAlarms.isEmpty()) return false
        val enabledIds = enabledAlarms.mapNotNull { it.alarm.id }.toSet()
        return enabledIds.isNotEmpty() && state.selectedAlarmIds.containsAll(enabledIds)
    }

    /**
     * Returns true if ALL selected alarms are enabled
     */
    private fun areAllSelectedEnabled(state: MainUiState): Boolean {
        val selectedIds = state.selectedAlarmIds
        if (selectedIds.isEmpty()) return false
        val allAlarms = state.enabledAlarms + state.disabledAlarms
        val selectedAlarms = allAlarms.filter { selectedIds.contains(it.alarm.id) }
        return selectedAlarms.isNotEmpty() && selectedAlarms.all { it.isEnabled }
    }

    /**
     * Returns true if ALL selected alarms are skipped
     */
    private fun areAllSelectedSkipped(state: MainUiState): Boolean {
        val selectedIds = state.selectedAlarmIds
        if (selectedIds.isEmpty()) return false
        val allAlarms = state.enabledAlarms + state.disabledAlarms
        val selectedAlarms = allAlarms.filter { selectedIds.contains(it.alarm.id) }
        return selectedAlarms.isNotEmpty() && selectedAlarms.all { it.isSkipped }
    }

    /**
     * Get the enable button text and action
     * Returns: Pair(text, shouldEnable)
     *   - shouldEnable = true means action is "enable"
     *   - shouldEnable = false means action is "disable"
     */
    private fun getEnableButtonState(state: MainUiState): Pair<String, Boolean> {
        val selectedIds = state.selectedAlarmIds
        if (selectedIds.isEmpty()) {
            return Pair("enable", true)
        }
        val allEnabled = areAllSelectedEnabled(state)
        return if (allEnabled) {
            Pair("disable", false)
        } else {
            Pair("enable", true)
        }
    }

    /**
     * Get the skip button text and action
     * Returns: Pair(text, shouldSkip)
     *   - shouldSkip = true means action is "skip"
     *   - shouldSkip = false means action is "unskip"
     */
    private fun getSkipButtonState(state: MainUiState): Pair<String, Boolean> {
        val selectedIds = state.selectedAlarmIds
        if (selectedIds.isEmpty()) {
            return Pair("skip", true)
        }
        val allSkipped = areAllSelectedSkipped(state)
        return if (allSkipped) {
            Pair("unskip", false)
        } else {
            Pair("skip", true)
        }
    }

    /**
     * Data class for popup button states
     */
    data class PopupButtonStates(
        val selectAllText: String,
        val selectAllAction: () -> Unit,
        val selectEnabledText: String,
        val selectEnabledAction: () -> Unit,
        val enableText: String,
        val enableAction: () -> Unit,
        val skipText: String,
        val skipAction: () -> Unit,
        val deleteText: String,
        val deleteAction: () -> Unit,
        val hasSelection: Boolean
    )

    /**
     * Compute all popup button states from current UI state
     */
    fun getPopupButtonStates(
        state: MainUiState,
        onSelectAll: () -> Unit,
        onDeselectAll: () -> Unit,
        onSelectEnabled: () -> Unit,
        onDeselectEnabled: () -> Unit,
        onEnableSelected: (Boolean) -> Unit,
        onSkipSelected: () -> Unit,
        onDeleteSelected: () -> Unit
    ): PopupButtonStates {
        val hasSelection = state.selectedAlarmIds.isNotEmpty()

        // Select All / Deselect All
        val allSelected = isAllSelected(state)
        val selectAllText = if (allSelected) "deselect all" else "select all"
        val selectAllAction = if (allSelected) onDeselectAll else onSelectAll

        // Select Enabled / Deselect Enabled
        val allEnabledSelected = isAllEnabledSelected(state)
        val selectEnabledText = if (allEnabledSelected) "deselect enabled" else "select enabled"
        val selectEnabledAction = if (allEnabledSelected) onDeselectEnabled else onSelectEnabled

        // Enable / Disable
        val (enableText, shouldEnable) = getEnableButtonState(state)
        val enableAction = { onEnableSelected(shouldEnable) }

        // Skip / Unskip
        val (skipText, shouldSkip) = getSkipButtonState(state)
        val skipAction = { onSkipSelected() }

        return PopupButtonStates(
            selectAllText = selectAllText,
            selectAllAction = selectAllAction,
            selectEnabledText = selectEnabledText,
            selectEnabledAction = selectEnabledAction,
            enableText = enableText,
            enableAction = enableAction,
            skipText = skipText,
            skipAction = skipAction,
            deleteText = "delete",
            deleteAction = onDeleteSelected,
            hasSelection = hasSelection
        )
    }










    // ============================================================
    // HELPERS
    // ============================================================


    private suspend fun markAlarmForRefresh(alarmId: Long) {
        cacheMutex.withLock {
            pendingDateRefresh.add(alarmId)
        }
        refreshTrigger.emit(Unit)
    }

    private fun getSecondSoonestAlarmTimestamp(
        alarmTime: Int,
        alarmDays: Int,
        selectedDates: List<Long>,
        currentTime: Long
    ): Long? {
        val hasDates = selectedDates.isNotEmpty()
        val hasDays = AlarmDays.isAnyDaySelected(alarmDays)

        if ((!hasDays && !hasDates) || alarmDays == AlarmDays.ALL_DAYS) {
            val alarmHour = alarmTime / 60
            val alarmMinute = alarmTime % 60

            val cal = Calendar.getInstance().apply { timeInMillis = currentTime }

            cal.set(Calendar.HOUR_OF_DAY, alarmHour)
            cal.set(Calendar.MINUTE, alarmMinute)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)

            val todayAlarm = cal.timeInMillis

            return if (currentTime >= todayAlarm) {
                todayAlarm + 2 * ONE_DAY_MS
            } else {
                todayAlarm + ONE_DAY_MS
            }
        }

        // ✅ FIX: Single date → return next day
        if (!hasDays && hasDates && selectedDates.size == 1) {
            val singleDate = selectedDates.first()
            // If the date is in the future, add 1 day
            if (singleDate > currentTime) {
                return singleDate + ONE_DAY_MS
            } else {
                // If the date is in the past, add 2 days to ensure it's in the future
                return singleDate + 2 * ONE_DAY_MS
            }
        }

        if (!hasDays && hasDates && selectedDates.size > 1) {
            val futureDates = selectedDates.filter { it > currentTime }.sorted()
            return if (futureDates.size >= 2) futureDates[1] else null
        }

        if (hasDays && !hasDates && AlarmDays.getSelectedDays(alarmDays).size == 1) {
            val selectedDayChar = AlarmDays.getSelectedDays(alarmDays).first()

            val dayToCalendarMap = mapOf(
                'M' to Calendar.MONDAY, 'T' to Calendar.TUESDAY,
                'W' to Calendar.WEDNESDAY, 'R' to Calendar.THURSDAY,
                'F' to Calendar.FRIDAY, 'S' to Calendar.SATURDAY,
                'U' to Calendar.SUNDAY
            )

            val targetDay = dayToCalendarMap[selectedDayChar] ?: return null
            val cal = Calendar.getInstance().apply { timeInMillis = currentTime }

            cal.set(Calendar.DAY_OF_WEEK, targetDay)
            cal.set(Calendar.HOUR_OF_DAY, alarmTime / 60)
            cal.set(Calendar.MINUTE, alarmTime % 60)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)

            if (cal.timeInMillis <= currentTime - ONE_DAY_MS) {
                cal.add(Calendar.DAY_OF_YEAR, 7)
            }

            val thisWeekAlarm = cal.timeInMillis

            return if (currentTime > thisWeekAlarm) {
                thisWeekAlarm + 14 * ONE_DAY_MS
            } else {
                thisWeekAlarm + 7 * ONE_DAY_MS
            }
        }

        val dateTimestamps = selectedDates.filter { it > currentTime }.sorted()

        val recurringTimestamps = mutableListOf<Long>()
        var base = currentTime
        repeat(2) {
            val next = getNextRecurringTimestamp(alarmTime, alarmDays, base) ?: return@repeat
            recurringTimestamps.add(next)
            base = next + 1000
        }

        val allTimestamps = (dateTimestamps + recurringTimestamps).sorted()
        return if (allTimestamps.size >= 2) allTimestamps[1] else null
    }

    fun clearNavigation() {
        _uiState.update { it.copy(pendingNavigation = null) }
    }

    fun handleLeave() {

        // 1. Cancel all background jobs
        timeUpdateJob?.cancel()
        alarmCollectionJob?.cancel()
        timeUpdateJob = null
        alarmCollectionJob = null

        // 2. Cancel any pending coroutine work
        viewModelScope.coroutineContext.cancelChildren()


    }



    override fun onCleared() {
        super.onCleared()

        // Cancel all jobs
        timeUpdateJob?.cancel()
        alarmCollectionJob?.cancel()
        timeUpdateJob = null
        alarmCollectionJob = null

        // Cancel all coroutines
        viewModelScope.coroutineContext.cancelChildren()


        alarmDisplayCache.clear()
    }


//    override fun onCleared() {
//        super.onCleared()
//        timeUpdateJob?.cancel()
//        alarmCollectionJob?.cancel()
//        viewModelScope.launch {
//            cacheMutex.withLock {
//                datesCache.clear()
//                pendingDateRefresh.clear()
//            }
//        }
//        alarmDisplayCache.clear()
//        Log.d(TAG, "ViewModel cleared")
//    }
}

// ============================================================
// DATA CLASSES
// ============================================================

data class DateCacheEntry(
    val datesId: Long?,
    val timestamps: List<Long>,
    val lastFetched: Long
)

data class CachedDisplayItem(
    val alarm: Alarm,
    val nextRingTimestamp: Long?,
    val lastUpdateTime: Long
)

data class MainUiState(
    val enabledAlarms: List<AlarmDisplayItem> = emptyList(),
    val disabledAlarms: List<AlarmDisplayItem> = emptyList(),
    val nextAlarm: AlarmDisplayItem? = null,
    val selectedAlarmIds: Set<Long> = emptySet(),
    val isSelectionMode: Boolean = false,
    val isLoading: Boolean = true,
    val error: String? = null,
    val pendingNavigation: NavigationIntent? = null,
    val lastUpdateTimestamp: Long = System.currentTimeMillis()
)

data class AlarmDisplayItem(
    val alarm: Alarm,
    val nextRingTimestamp: Long?,
    val timeUntilRing: String,
    val displayDays: String
) {
    val isSkipped: Boolean
        get() = alarm.skipUntilTimestamp != null && alarm.skipUntilTimestamp!! > System.currentTimeMillis()

    val isEnabled: Boolean
        get() = alarm.enabled
}

sealed class NavigationIntent {
    object AddAlarm : NavigationIntent()

    data class EditAlarm(val alarmId: Long) : NavigationIntent()
}

sealed class MainEvent {
    data class ToggleAlarm(val alarmId: Long) : MainEvent()
    data class DeleteAlarm(val alarmId: Long) : MainEvent()
    object DeleteSelectedAlarms : MainEvent()
    data class SkipAlarm(val alarmId: Long) : MainEvent()
    object SkipSelectedAlarms : MainEvent()
    data class EnableSelectedAlarms(val enabled: Boolean) : MainEvent()
    data class ToggleSelectionMode(val enabled: Boolean) : MainEvent()
    data class SelectAlarm(val alarmId: Long) : MainEvent()
    object SelectAll : MainEvent()
    object SelectEnabled : MainEvent()  // ✅ ADD THIS
    object DeselectAll : MainEvent()    // ✅ ADD THIS
    object DeselectEnabled : MainEvent() // ✅ ADD THIS
    object ClearSelection : MainEvent()
    data class NavigateToEditAlarm(val alarmId: Long) : MainEvent()
    object RefreshAlarms : MainEvent()

    object OnLeave: MainEvent()
}