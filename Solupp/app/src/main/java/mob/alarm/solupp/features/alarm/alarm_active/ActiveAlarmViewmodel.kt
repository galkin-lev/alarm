package mob.alarm.solupp.features.alarm.alarm_active

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.ContextCompat.getSystemService
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import mob.alarm.solupp.features.alarm.dispatcher.AlarmScheduler
import mob.alarm.solupp.features.common.data.Alarm
import mob.alarm.solupp.features.common.data.AlarmRepository
import mob.alarm.solupp.core.audio.AudioPlayer
import mob.alarm.solupp.features.alarm.alarm_active.helpers.OVERLAPPING_NOTIFICATION_TAG
import mob.alarm.solupp.features.alarm.alarm_active.helpers.cancelOverlappingNotification
import mob.alarm.solupp.features.alarm.alarm_active.helpers.showOverlappingNotification
import mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.components.alarmTopRow.getSoonestAlarmTimestamp
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs
import kotlin.random.Random

class ActiveAlarmViewModel(
    application: Application,
    private val repository: AlarmRepository,
    private val alarmScheduler: AlarmScheduler,
    private val audioPlayer: AudioPlayer
) : AndroidViewModel(application) {

    // ===== State =====
    private val _uiState = MutableStateFlow(ActiveAlarmUiState(isLoading = true))
    val uiState: StateFlow<ActiveAlarmUiState> = _uiState.asStateFlow()

    private var isInitialized = false  // ✅ Add this flag


    // ===== One-shot events =====
    private val _events = Channel<ActiveAlarmEvent>(Channel.BUFFERED)
    val events: Flow<ActiveAlarmEvent> = _events.receiveAsFlow()

    // ===== Internal =====
    private var allTodayAlarms: List<Alarm> = emptyList()
    private var _overlappingJob: Job? = null
    private var currentAlarmId: Long? = null
//    private var isInitialized = false

    private var preservedSnoozeCount: Int = 0

    private var isIntentionallyClosing = false
    private var appModificationsEnabled: Boolean = false

    // ✅ SINGLE SAFEGUARD JOB
    private var safeguardJob: Job? = null

    private var isSafeguardEnabled: Boolean = true  // Default true


    // ===== Audio =====
    private val vibrator: Vibrator by lazy {
        getApplication<Application>().getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }

    private val notificationManager: NotificationManager by lazy {
        getApplication<Application>().getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }

    companion object {
        private const val TAG = "ActiveAlarmVM"
    }

    // ============================================================
    // EVENT HANDLER
    // ============================================================

    fun onEvent(event: ActiveAlarmEvent) {
        when (event) {

            is ActiveAlarmEvent.Dismiss -> dismiss(event.isDismissed)

            ActiveAlarmEvent.StartAudio -> startAudio()
            ActiveAlarmEvent.StopAudio -> stopAudio()
            is ActiveAlarmEvent.Initialize -> initialize(event.intent)

            is ActiveAlarmEvent.Snooze -> snooze()

            is ActiveAlarmEvent.HandleNewIntent -> handleNewIntent(event.intent)
            is ActiveAlarmEvent.SwitchToAlarm -> switchToAlarm(event.alarmId)
            ActiveAlarmEvent.FinishActivity -> handleFinishActivity()

        }
    }

    // ============================================================
    // APP MODIFICATIONS FLAG
    // ============================================================

    fun updateAppModificationsEnabled(enabled: Boolean) {
        val previous = appModificationsEnabled
        appModificationsEnabled = enabled
        Log.d(TAG, "AppModificationsEnabled updated from $previous to: $enabled")

        if (enabled && !previous) {
            startSafeguard()
        } else if (!enabled && previous) {
            stopSafeguard()
        }
    }

    // ============================================================
    // 🛡️ SINGLE SAFEGUARD JOB
    // ============================================================

    private fun startSafeguard() {

        if(!isSafeguardEnabled) return

        if (safeguardJob?.isActive == true || !appModificationsEnabled) return

        val alarm = _uiState.value.alarm
        if (alarm == null || alarm.id == null) {
            Log.d(TAG, "🛡️ No active alarm, not starting safeguard")
            return
        }

        Log.d(TAG, "🛡️ Starting safeguard for alarm ${alarm.id}")

        safeguardJob = viewModelScope.launch {
            while (appModificationsEnabled && _uiState.value.alarm != null) {
                val currentAlarm = _uiState.value.alarm ?: break
                val currentSnoozeCount = _uiState.value.snoozeCount
                val triggerTime = System.currentTimeMillis() + (80 * 1000L)

                Log.d(TAG, "🛡️ Scheduling safeguard at ${formatTime(triggerTime)}")
                alarmScheduler.scheduleSafeguard(
                    alarmId = currentAlarm.id!!,
                    snoozeCounter = currentSnoozeCount,
                    triggerTimeMs = triggerTime
                )
                delay(78 * 1000L)
            }
            Log.d(TAG, "🛡️ Safeguard loop ended")
        }
    }

    private fun stopSafeguard() {
        Log.d(TAG, "🛡️ Stopping safeguard")
        safeguardJob?.cancel()
        safeguardJob = null
        _uiState.value.alarm?.id?.let {
            alarmScheduler.cancelSecondary(it)
        }
    }

    private fun restartSafeguard() {
        if (appModificationsEnabled) {
            stopSafeguard()
            startSafeguard()
        }
    }

    // ============================================================
    // INITIALIZATION
    // ============================================================

    fun initialize(intent: Intent) {
//        if (isInitialized) return
//        isInitialized = true

        if (isInitialized && _uiState.value.alarm != null) {
            return
        }


        val action = intent.action
        val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1)
        val snoozeCount = intent.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_COUNTER, 0)

        Log.d(TAG, "initialize | action=$action | alarmId=$alarmId | snoozeCount=$snoozeCount")

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            try {
                val allAlarms = repository.getAlarms(alarmId = alarmId).first()
                allTodayAlarms = allAlarms
                Log.d(TAG, "Loaded ${allAlarms.size} alarms")

                when {
                    // ✅ SECONDARY (safeguard) - load directly
                    action == AlarmScheduler.ACTION_SECONDARY -> {
                        Log.d(TAG, "📌 SECONDARY - loading alarm directly")
                        preservedSnoozeCount = snoozeCount
                        val targetAlarm = allAlarms.find { it.id == alarmId } ?: repository.getAlarmById(alarmId)
                        if (targetAlarm != null) {

                            loadAlarmDirectly(targetAlarm, allAlarms)
                        } else {
                            Log.e(TAG, "Target alarm not found: $alarmId")
                            _uiState.update { it.copy(isLoading = false) }
                            _events.trySend(ActiveAlarmEvent.FinishActivity)
                        }
                    }

                    // ✅ PHASE_1_DISMISS - load directly (just show the alarm)
                    action == AlarmScheduler.ACTION_PHASE_1_DISMISS -> {
                        Log.d(TAG, "📌 PHASE_1_DISMISS - loading alarm directly")
                        val targetAlarm = allAlarms.find { it.id == alarmId }
                        if (targetAlarm != null) {
                            loadAlarmDirectly(targetAlarm, allAlarms)
                            // ✅ DON'T call dismiss() - just show the alarm
                        } else {
                            Log.e(TAG, "Target alarm not found: $alarmId")
                            _uiState.update { it.copy(isLoading = false) }
                            _events.trySend(ActiveAlarmEvent.FinishActivity)
                        }
                    }

                    // ✅ SNOOZE from Phase 1 notification
                    action == ActiveAlarmActivity.ACTION_SNOOZE -> {

                        isSafeguardEnabled = false
                        Log.d(TAG, "⏰ SNOOZE - loading alarm directly")
                        preservedSnoozeCount = snoozeCount
                        val targetAlarm = allAlarms.find { it.id == alarmId }
                        if (targetAlarm != null) {
                            loadAlarmDirectly(targetAlarm, allAlarms)
                            // Execute snooze after loading
                            snooze()
                        } else {
                            Log.e(TAG, "Target alarm not found: $alarmId")
                            _uiState.update { it.copy(isLoading = false) }
                            _events.trySend(ActiveAlarmEvent.FinishActivity)
                        }
                    }

                    // ✅ DISMISS from Phase 1 notification
                    action == ActiveAlarmActivity.ACTION_DISMISS -> {
                        Log.d(TAG, "❌ DISMISS - loading alarm directly")
                        preservedSnoozeCount = snoozeCount
                        val targetAlarm = allAlarms.find { it.id == alarmId }
                        if (targetAlarm != null) {
                            loadAlarmDirectly(targetAlarm, allAlarms)
                            // Execute dismiss after loading
//                            dismiss(true)
                        } else {
                            Log.e(TAG, "Target alarm not found: $alarmId")
                            _uiState.update { it.copy(isLoading = false) }
                            _events.trySend(ActiveAlarmEvent.FinishActivity)
                        }
                    }

                    action == ActiveAlarmActivity.ACTION_SWITCH_ALARM -> {
                        Log.d(TAG, "🔄 SWITCH_ALARM - switching to alarm: $alarmId")

                        val context = getApplication<Application>()

                        // 🎯 Cancel the overlapping notification for this alarm
                        val notificationManager = NotificationManagerCompat.from(context)
                        cancelOverlappingNotification(notificationManager, alarmId)

                        // ✅ Call switchToAlarm with showOldAlarmAsOverlapping = false
                        // Don't show notification for the old alarm when switching via notification
                        switchToAlarm(alarmId, showOldAlarmAsOverlapping = false)
                    }

                    // ✅ WAKE_UP_CHECK - fires secondary alarm with snooze count
                    action == AlarmScheduler.ACTION_WAKE_UP_CHECK -> {
                        Log.d(TAG, "⏰ WAKE_UP_CHECK - firing secondary alarm with snooze count: $snoozeCount")
                        preservedSnoozeCount = snoozeCount
                        val targetAlarm = allAlarms.find { it.id == alarmId }
                        if (targetAlarm != null) {
                            loadAlarmDirectly(targetAlarm, allAlarms)
                            // Wake-up check is essentially a secondary alarm firing
                        } else {
                            Log.e(TAG, "Target alarm not found: $alarmId")
                            _uiState.update { it.copy(isLoading = false) }
                            _events.trySend(ActiveAlarmEvent.FinishActivity)
                        }
                    }

                    // ✅ Normal flow - process by time
                    else -> {
                        Log.d(TAG, "📌 Normal flow - processing alarms by time")
                        processAlarms(allAlarms, false)
                    }
                }


                isInitialized = true

            } catch (e: Exception) {
                Log.e(TAG, "Failed to load alarms", e)
                _uiState.update { it.copy(isLoading = false) }
                _events.trySend(ActiveAlarmEvent.FinishActivity)
            }
        }
    }


    fun handleNewIntent(intent: Intent) {
        Log.d(TAG, "📨 handleNewIntent: action=${intent.action}")

        when (intent.action) {
            "SHOW_OVERLAPPING" -> {
                val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1)
                Log.d(TAG, "📨 SHOW_OVERLAPPING for alarmId=$alarmId")
                if (alarmId != -1L) {
                    val context = getApplication<Application>()
                    val notificationManager = NotificationManagerCompat.from(context)
                    cancelOverlappingNotification(notificationManager, alarmId)
                    switchToAlarm(alarmId)
                }
            }
            ActiveAlarmActivity.ACTION_SWITCH_ALARM -> {
                val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1)
                Log.d(TAG, "🔄 handleNewIntent: ACTION_SWITCH_ALARM for alarmId=$alarmId")
                if (alarmId != -1L) {
                    // ✅ CANCEL THE NOTIFICATION ON BUTTON CLICK
                    val context = getApplication<Application>()
                    val notificationManager = NotificationManagerCompat.from(context)

                    // Cancel THIS notification
                    cancelOverlappingNotification(notificationManager, alarmId)

                    // Also cancel any other overlapping notifications
                    _uiState.value.overlappingAlarms.forEach { alarm ->
                        alarm.id?.let { cancelOverlappingNotification(notificationManager, it) }
                    }

                    Log.d(TAG, "🔔 Notification cancelled on button click")

                    // Switch to the alarm
                    switchToAlarm(alarmId, showOldAlarmAsOverlapping = false)
                }
            }
            else -> {
                Log.d(TAG, "📨 Unknown action: ${intent.action}")
            }
        }
    }

    // ============================================================
    // CORE: LOAD ALARM DIRECTLY
    // ============================================================

    private suspend fun loadAlarmDirectly(targetAlarm: Alarm, allAlarms: List<Alarm>) {
        Log.d(TAG, "loadAlarmDirectly | id=${targetAlarm.id} | preservedSnoozeCount=$preservedSnoozeCount")

//        if (!targetAlarm.enabled) {
//            Log.d(TAG, "⚠️ Alarm ${targetAlarm.id} is disabled - finishing")
//            _uiState.update { it.copy(isLoading = false, alarm = null) }
//            _events.trySend(ActiveAlarmEvent.FinishActivity)
//            return
//        }

        // ✅ 1. Clear skip timestamp
        var updatedAlarm = clearSkipTimestamp(targetAlarm)

        // ✅ 2. Remove calendar date if applicable
        if (updatedAlarm.datesId != null) {
            updatedAlarm = removeCurrentDateFromCalendar(updatedAlarm)
        }

        // ✅ 3. CHECK IF SHOULD DISABLE - AND DISABLE NOW
        val shouldDisable = shouldDisableAfterFiring(updatedAlarm)
        if (shouldDisable) {
            Log.d(TAG, "⏰ DISABLING ONE-TIME ALARM ${updatedAlarm.id} NOW (on ring)")
            val disabledAlarm = updatedAlarm.copy(
                enabled = false,
                datesId = null
            )
            repository.updateAlarm(disabledAlarm)
            updatedAlarm = disabledAlarm  // Update to disabled version
        }

        val sounds = loadSoundsForAlarm(updatedAlarm)
        val now = System.currentTimeMillis()

        // ✅ 4. Get overlapping alarms
        val overlappingAlarms = allAlarms
            .filter { it.id != updatedAlarm.id && it.enabled }
            .mapNotNull { alarm ->
                val ts = getSoonestAlarmTimestamp(
                    alarmTime = alarm.time,
                    alarmDays = alarm.days,
                    selectedDates = getSelectedDatesForAlarm(alarm),
                    currentTime = now
                )
                if (ts != null && ts >= now - 5 * 60_000 && ts <= now + 15 * 60 * 1000) {
                    DueAlarm(alarm, ts)
                } else null
            }
            .map { it.alarm }

        Log.d(TAG, "loadAlarmDirectly | overlapping alarms: ${overlappingAlarms.size}")

        currentAlarmId = updatedAlarm.id

        _uiState.update {
            it.copy(
                alarm = updatedAlarm,
                snoozeCount = preservedSnoozeCount,
                ptSoundsUris = sounds,
                overlappingAlarms = overlappingAlarms,
                isDismissed = false,
                isLoading = false,
                isDismissAction = true,
                shouldDisableAfterDismiss = false  // ✅ Already disabled, no need on dismiss
            )
        }

        preservedSnoozeCount = 0

        // ✅ 5. Process overlapping alarms sequentially
        val overlappingWithTimestamps = overlappingAlarms.mapNotNull { alarm ->
            val ts = getSoonestAlarmTimestamp(
                alarmTime = alarm.time,
                alarmDays = alarm.days,
                selectedDates = getSelectedDatesForAlarm(alarm),
                currentTime = now
            )
            if (ts != null) DueAlarm(alarm, ts) else null
        }
        processOverlappingSequentially(overlappingWithTimestamps)

        // ✅ 6. Reschedule current alarm for next occurrence
        rescheduleAlarm(updatedAlarm)

        // ✅ 7. Start safeguard if enabled
        if (appModificationsEnabled) {
            startSafeguard()
        }

        Log.d(TAG, "loadAlarmDirectly | completed")
    }


//    private suspend fun loadAlarmDirectly(targetAlarm: Alarm, allAlarms: List<Alarm>) {
//        Log.d(TAG, "loadAlarmDirectly | id=${targetAlarm.id} | preservedSnoozeCount=$preservedSnoozeCount")
//
//
//
//        // ✅ Check if alarm is still enabled
//        if (!targetAlarm.enabled) {
//            Log.d(TAG, "⚠️ Alarm ${targetAlarm.id} is disabled - finishing")
//            _uiState.update { it.copy(isLoading = false, alarm = null) }
//            _events.trySend(ActiveAlarmEvent.FinishActivity)
//            return
//        }
//
//        // ✅ 1. Clear skip timestamp
//        var updatedAlarm = clearSkipTimestamp(targetAlarm)
//
//        // ✅ 2. Remove calendar date if applicable
//        if (updatedAlarm.datesId != null) {
//            updatedAlarm = removeCurrentDateFromCalendar(updatedAlarm)
//        }
//
//        // ✅ 3. Check if alarm should be disabled after dismissal
//        val shouldDisableAfterDismiss = shouldDisableAfterFiring(updatedAlarm)
//
//        val sounds = loadSoundsForAlarm(updatedAlarm)
//        val now = System.currentTimeMillis()
//
//        // ✅ 4. Get overlapping alarms
//        val overlappingAlarms = allAlarms
//            .filter { it.id != updatedAlarm.id && it.enabled }
//            .mapNotNull { alarm ->
//                val ts = getSoonestAlarmTimestamp(
//                    alarmTime = alarm.time,
//                    alarmDays = alarm.days,
//                    selectedDates = getSelectedDatesForAlarm(alarm),
//                    currentTime = now
//                )
//                if (ts != null && ts >= now - 5 * 60_000 && ts <= now + 15 * 60 * 1000) {
//                    DueAlarm(alarm, ts)
//                } else null
//            }
//            .map { it.alarm }
//
//        Log.d(TAG, "loadAlarmDirectly | overlapping alarms: ${overlappingAlarms.size}")
//
//        currentAlarmId = updatedAlarm.id
//
//        _uiState.update {
//            it.copy(
//                alarm = updatedAlarm,
//                snoozeCount = preservedSnoozeCount,
//                ptSoundsUris = sounds,
//                overlappingAlarms = overlappingAlarms,
//                isDismissed = false,
//                isLoading = false,
//                isDismissAction = true,
//                shouldDisableAfterDismiss = shouldDisableAfterDismiss
//            )
//        }
//
//        // Reset preserved count
//        preservedSnoozeCount = 0
//
//        // ✅ 5. Process overlapping alarms sequentially
//        val overlappingWithTimestamps = overlappingAlarms.mapNotNull { alarm ->
//            val ts = getSoonestAlarmTimestamp(
//                alarmTime = alarm.time,
//                alarmDays = alarm.days,
//                selectedDates = getSelectedDatesForAlarm(alarm),
//                currentTime = now
//            )
//            if (ts != null) DueAlarm(alarm, ts) else null
//        }
//        processOverlappingSequentially(overlappingWithTimestamps)
//
//        // ✅ 6. Reschedule current alarm for next occurrence
//        rescheduleAlarm(updatedAlarm)
//
//        // ✅ 7. Start safeguard if enabled
//        if (appModificationsEnabled) {
//            startSafeguard()
//        }
//
//        Log.d(TAG, "loadAlarmDirectly | completed")
//    }

    // ============================================================
    // CORE: PROCESS ALARMS (normal flow)
    // ============================================================

    private suspend fun processAlarms(alarms: List<Alarm>, isSecondary: Boolean, showExpired: Boolean = false) {
        val now = System.currentTimeMillis()
        val lookbackTime = if (showExpired) {
            now - 180_000
        } else {
            now - 10_000
        }

        Log.d(TAG, "processAlarms | now=$now | isSecondary=$isSecondary | alarmCount=${alarms.size}")

        if (_uiState.value.alarm != null && !_uiState.value.isDismissed) {
            Log.d(TAG, "📌 Keeping current active alarm: ")
            return
        }

        val relevantAlarms = alarms.mapNotNull { alarm ->
            val ts = getSoonestAlarmTimestamp(
                alarmTime = alarm.time,
                alarmDays = alarm.days,
                selectedDates = getSelectedDatesForAlarm(alarm),
                currentTime = lookbackTime
            )
            Log.d(TAG, "  alarm id=${alarm.id} | ts=$ts | diff=${ts?.let { it - now }}")

            if (ts != null && ts >= lookbackTime && ts <= now + 15 * 60 * 1000) {
                DueAlarm(alarm, ts)
            } else null
        }

        Log.d(TAG, "  relevantAlarms count=${relevantAlarms.size}")

        if (relevantAlarms.isEmpty()) {
            Log.w(TAG, "  No relevant alarms — finishing activity")
            _uiState.update { it.copy(isLoading = false, alarm = null) }
            _events.trySend(ActiveAlarmEvent.FinishActivity)
            return
        }

        val primary = relevantAlarms.first()

        // ✅ 1. Clear skip timestamp for primary
        var updatedPrimary = clearSkipTimestamp(primary.alarm)

        // ✅ 2. Remove calendar date if applicable
        if (updatedPrimary.datesId != null) {
            updatedPrimary = removeCurrentDateFromCalendar(updatedPrimary)
        }

        // ✅ 3. DISABLE NOW if one-time
        val shouldDisable = shouldDisableAfterFiring(updatedPrimary)
        if (shouldDisable) {
            Log.d(TAG, "⏰ DISABLING ONE-TIME ALARM ${updatedPrimary.id} NOW (on ring)")
            val disabledAlarm = updatedPrimary.copy(
                enabled = false,
                datesId = null
            )
            repository.updateAlarm(disabledAlarm)
            updatedPrimary = disabledAlarm
        }

        val sounds = loadSoundsForAlarm(updatedPrimary)
        val cleanedDates = cleanupExpiredDates(updatedPrimary)

        // ✅ 4. Set as primary alarm
        setPrimaryAlarm(
            alarm = updatedPrimary,
            sounds = sounds,
            isSecondary = isSecondary,
//            shouldDisableAfterDismiss = false  // ✅ Already disabled
        )

        // ✅ 5. Reschedule for next occurrence
        alarmScheduler.scheduleNextOccurrence(
            alarm = updatedPrimary,
            selectedDates = cleanedDates
        )

        // ✅ 6. Process overlapping alarms
        processOverlappingSequentially(relevantAlarms.drop(1))

        if (_uiState.value.alarm != null && !_uiState.value.isDismissed) {
            Log.d(TAG, "📌 Keeping current active alarm")
            if (_uiState.value.isLoading) {
                _uiState.update { it.copy(isLoading = false) }
            }
            return
        }
    }


//    private suspend fun processAlarms(alarms: List<Alarm>, isSecondary: Boolean, showExpired: Boolean = false) {
//        val now = System.currentTimeMillis()
//        val lookbackTime = if (showExpired) {
//            now - 180_000  // Look back 1 hour
//        } else {
//            now - 10_000  // Normal lookback: 10 sec
//        }
//
//        Log.d(TAG, "processAlarms | now=$now | isSecondary=$isSecondary | alarmCount=${alarms.size}")
//
//
//        if (_uiState.value.alarm != null && !_uiState.value.isDismissed) {
//            Log.d(TAG, "📌 Keeping current active alarm: ")
//            // Just restart audio and continue
//            return
//        }
//
//        val relevantAlarms = alarms.mapNotNull { alarm ->
//            val ts = getSoonestAlarmTimestamp(
//                alarmTime = alarm.time,
//                alarmDays = alarm.days,
//                selectedDates = getSelectedDatesForAlarm(alarm),
//                currentTime = lookbackTime  // ✅ Use lookbackTime here
//            )
//            Log.d(TAG, "  alarm id=${alarm.id} | ts=$ts | diff=${ts?.let { it - now }}")
//
//            if (ts != null && ts >= lookbackTime && ts <= now + 15 * 60 * 1000) {  // ✅ Use lookbackTime
//                DueAlarm(alarm, ts)
//            } else null
//        }
//
//        Log.d(TAG, "  relevantAlarms count=${relevantAlarms.size}")
//
//        if (relevantAlarms.isEmpty()) {
//            Log.w(TAG, "  No relevant alarms — finishing activity")
//            _uiState.update { it.copy(isLoading = false, alarm = null) }
//            _events.trySend(ActiveAlarmEvent.FinishActivity)
//            return
//        }
//
//        val primary = relevantAlarms.first()
//
//        // ✅ 1. Clear skip timestamp for primary
//        var updatedPrimary = clearSkipTimestamp(primary.alarm)
//
//        // ✅ 2. Remove calendar date if applicable
//        if (updatedPrimary.datesId != null) {
//            updatedPrimary = removeCurrentDateFromCalendar(updatedPrimary)
//        }
//
//        // ✅ 3. Check if it should be disabled after dismissal
//        val shouldDisableAfterDismiss = shouldDisableAfterFiring(updatedPrimary)
//
//        val sounds = loadSoundsForAlarm(updatedPrimary)
//        val cleanedDates = cleanupExpiredDates(updatedPrimary)
//
//        // ✅ 4. Set as primary alarm
//        setPrimaryAlarm(
//            alarm = updatedPrimary,
//            sounds = sounds,
//            isSecondary = isSecondary,
//            shouldDisableAfterDismiss = shouldDisableAfterDismiss
//        )
//
//        // ✅ 5. Reschedule for next occurrence
//        alarmScheduler.scheduleNextOccurrence(
//            alarm = updatedPrimary,
//            selectedDates = cleanedDates
//        )
//
//        // ✅ 6. Process overlapping alarms
//        processOverlappingSequentially(relevantAlarms.drop(1))
//
//        if (_uiState.value.alarm != null && !_uiState.value.isDismissed) {
//            Log.d(TAG, "📌 Keeping current active alarm")
//            // ✅ Ensure loading is false
//            if (_uiState.value.isLoading) {
//                _uiState.update { it.copy(isLoading = false) }
//            }
//            return
//        }
//
//    }

    // ============================================================
    // SET PRIMARY ALARM
    // ============================================================

    private fun setPrimaryAlarm(
        alarm: Alarm,
        sounds: List<String>,
        isSecondary: Boolean,
        startSafeGuard: Boolean = true
    ) {
        currentAlarmId = alarm.id
        _uiState.update {
            it.copy(
                alarm = alarm,
                snoozeCount = if (isSecondary) preservedSnoozeCount else 0,
                ptSoundsUris = sounds,
                isDismissed = false,
                isLoading = false,
                shouldDisableAfterDismiss = false  // ✅ Always false now
            )
        }

        preservedSnoozeCount = 0

        if (appModificationsEnabled && startSafeGuard) {
            startSafeguard()
        }
    }

    // ============================================================
    // ✅ HELPER: CHECK IF ALARM SHOULD BE DISABLED AFTER DISMISSAL
    // ============================================================

    private suspend fun shouldDisableAfterFiring(alarm: Alarm): Boolean {
        // ✅ If days == 0 (no weekly days selected)
        if (alarm.days == 0) {
            // Check if it has calendar dates
            if (alarm.datesId == null) {
                // No days, no dates → ONE-TIME ALARM → DISABLE
                Log.d(TAG, "⏰ One-time alarm ${alarm.id} - will disable after dismissal")
                return true
            } else {
                // Has calendar dates → Check if any remain
                val remainingDates = repository.getDateItems(alarm.datesId!!).map { it.timestamp }
                val now = System.currentTimeMillis()
                val futureDates = remainingDates.filter { it > now }

                if (futureDates.isEmpty()) {
                    Log.d(TAG, "📅 Calendar alarm ${alarm.id} - no future dates left, will disable")
                    return true
                } else {
                    Log.d(TAG, "📅 Calendar alarm ${alarm.id} - has ${futureDates.size} future dates, keeping enabled")
                    return false
                }
            }
        }

        // ✅ Has days selected → KEEP ENABLED
        return false
    }

    // ============================================================
    // ✅ HELPER: DISABLE ALARM (one-time or expired)
    // ============================================================

//    private suspend fun disableAlarmIfNeeded(alarm: Alarm) {
//        // ✅ Only disable if days == 0 AND no dates left
//        if (alarm.days == 0) {
//            if (alarm.datesId == null) {
//                // No days, no dates → ONE-TIME ALARM → DISABLE
//                Log.d(TAG, "⏰ Disabling one-time alarm ${alarm.id}")
//                val disabledAlarm = alarm.copy(
//                    enabled = false,
//                    datesId = null
//                )
//                repository.updateAlarm(disabledAlarm)
//            } else {
//                // Has calendar dates → Check if any remain
//                val remainingDates = repository.getDateItems(alarm.datesId!!).map { it.timestamp }
//                if (remainingDates.isEmpty()) {
//                    Log.d(TAG, "📅 Disabling calendar alarm ${alarm.id} - no dates left")
//                    val disabledAlarm = alarm.copy(
//                        enabled = false,
//                        datesId = null
//                    )
//                    repository.updateAlarm(disabledAlarm)
//                    repository.deleteDateSet(alarm.datesId!!)
//                } else {
//                    Log.d(TAG, "📅 Calendar alarm ${alarm.id} - ${remainingDates.size} dates remain, KEEP ENABLED")
//                    // ✅ DO NOTHING - keep enabled
//                }
//            }
//        }
//        // ✅ If days != 0 → DO NOTHING (weekly alarm, keep enabled)
//    }

    // ============================================================
    // ✅ HELPER: CLEAR SKIP TIMESTAMP
    // ============================================================

    private suspend fun clearSkipTimestamp(alarm: Alarm): Alarm {
        if (alarm.skipUntilTimestamp != null) {
            Log.d(TAG, "🔄 Clearing skipUntilTimestamp for alarm ${alarm.id}")
            val updated = alarm.copy(skipUntilTimestamp = null)
            repository.updateAlarm(updated)
            return updated
        }
        return alarm
    }

    // ============================================================
    // ✅ HELPER: REMOVE CURRENT DATE FROM CALENDAR
    // ============================================================

    private suspend fun removeCurrentDateFromCalendar(alarm: Alarm): Alarm {
        val datesId = alarm.datesId ?: return alarm

        Log.d(TAG, "📅 Removing current date from calendar for alarm ${alarm.id}")

        val allDates = repository.getDateItems(datesId).map { it.timestamp }
        if (allDates.isEmpty()) return alarm

        val now = System.currentTimeMillis()
        val currentDate = allDates.minByOrNull { abs(it - now) } ?: return alarm

        val remainingDates = allDates.filter { it != currentDate }
        Log.d(TAG, "   Removed date: ${formatTime(currentDate)}")
        Log.d(TAG, "   Remaining dates: ${remainingDates.size}")

        return if (remainingDates.isEmpty()) {
            Log.d(TAG, "   No dates remaining - clearing calendar mode")
            repository.deleteDateSet(datesId)
            val updated = alarm.copy(datesId = null)
            repository.updateAlarm(updated)
            updated
        } else {
            Log.d(TAG, "   Updating date set with ${remainingDates.size} dates")
            repository.updateDateSet(datesId, remainingDates)
            // ✅ FIX: Return the SAME alarm (datesId hasn't changed)
            // BUT if the alarm object might be stale, fetch fresh copy
            alarm  // This is fine since datesId hasn't changed
        }
    }

    // ============================================================
    // ✅ HELPER: RESCHEDULE ALARM
    // ============================================================

    private suspend fun rescheduleAlarm(alarm: Alarm) {
        val selectedDates = if (alarm.datesId != null) {
            repository.getDateItems(alarm.datesId!!).map { it.timestamp }
        } else {
            emptyList()
        }

        Log.d(TAG, "🔄 Rescheduling alarm ${alarm.id} for next occurrence")
        alarmScheduler.scheduleNextOccurrence(
            alarm = alarm,
            selectedDates = selectedDates
        )
    }

    // ============================================================
    // ✅ OVERLAPPING ALARM PROCESSING
    // ============================================================

    private fun processOverlappingSequentially(overlapping: List<DueAlarm>) {
        _overlappingJob?.cancel()
        if (overlapping.isEmpty()) return

        _overlappingJob = viewModelScope.launch {
            val context = getApplication<Application>()

            for (dueAlarm in overlapping) {
                if (dueAlarm.alarm.id == currentAlarmId) continue

                val delayMs = dueAlarm.timestamp - System.currentTimeMillis()
                if (delayMs > 0) delay(delayMs)

                if (dueAlarm.alarm.id == currentAlarmId) continue

                // ✅ Process overlapping alarm
                processOverlappingAlarm(dueAlarm.alarm)
            }
        }
    }

    private suspend fun processOverlappingAlarm(alarm: Alarm) {
        Log.d(TAG, "📢 Processing overlapping alarm: ${alarm.id}")

        // ✅ 1. Clear skip timestamp
        var updatedAlarm = clearSkipTimestamp(alarm)

        // ✅ 2. Remove calendar date if applicable
        if (updatedAlarm.datesId != null) {
            updatedAlarm = removeCurrentDateFromCalendar(updatedAlarm)
        }

        // ✅ 3. Reschedule for next occurrence
        rescheduleAlarm(updatedAlarm)

        // ✅ 4. Show notification
        val context = getApplication<Application>()
        showOverlappingNotification(context, notificationManager, alarm)

        // ✅ 5. Update UI state
        updateState(updatedAlarm)
    }

    private suspend fun updateState(alarm: Alarm) {
        _uiState.update { state ->
            val updated = state.overlappingAlarms.toMutableList()
            if (updated.none { it.id == alarm.id }) {
                updated.add(alarm)
            }
            state.copy(overlappingAlarms = updated)
        }
    }

    // ============================================================
    // CLEANUP EXPIRED DATES
    // ============================================================

    private suspend fun cleanupExpiredDates(alarm: Alarm): List<Long> {
        val datesId = alarm.datesId ?: return emptyList()
        if (datesId == 0L) return emptyList()

        val now = System.currentTimeMillis()
        val allDates = repository.getAllSelectedDates(datesId)

        Log.d(TAG, "cleanupExpiredDates | alarmId=${alarm.id} | totalDates=${allDates.size}")

        val validDates = allDates.filter { it >= now }
        val expiredCount = allDates.size - validDates.size

        if (expiredCount > 0) {
            Log.d(TAG, "  Removing $expiredCount expired dates")
            if (validDates.isEmpty()) {
                Log.d(TAG, "  All dates expired — deleting date set $datesId")
                repository.deleteDateSet(datesId)
                val updatedAlarm = alarm.copy(datesId = null)
                repository.updateAlarm(updatedAlarm)
            } else {
                Log.d(TAG, "  Updating date set with ${validDates.size} remaining dates")
                repository.updateDateSet(datesId, validDates)
            }
        }

        return validDates
    }

    // ============================================================
    // USER ACTIONS (UI-triggered)
    // ============================================================

    private fun snooze() {
        Log.d(TAG, "🔔 Snooze called")
        val alarm = _uiState.value.alarm ?: return
        val alarmId = alarm.id ?: return

        val currentSnoozeCount = _uiState.value.snoozeCount
        val snoozeDurationMs = alarm.snoozeDuration * 60 * 1000L
        val snoozeLimit = alarm.snoozeCount

        if (!canSnooze(currentSnoozeCount, snoozeLimit)) {
            Log.w(TAG, "⚠️ Snooze limit reached - cannot snooze")
            return
        }

        val delayMs = calculateSnoozeDelayMs(snoozeDurationMs, currentSnoozeCount, snoozeLimit)
        val triggerTime = System.currentTimeMillis() + delayMs

        Log.d(TAG, "🔔 Snooze scheduled: count=$currentSnoozeCount, limit=$snoozeLimit, delay=${delayMs / 60000}min")

        // ✅ 1. Cancel the OLD secondary alarm (safeguard)
        stopSafeguard()  // This cancels the safeguard job AND the secondary alarm
        releaseAudio()
        cancelAllOverlapping()

        val newSnoozeCount = currentSnoozeCount + 1
        _uiState.update { it.copy(snoozeCount = newSnoozeCount, isDismissed = true) }

        // ✅ 2. Schedule the NEW secondary alarm (snooze)
        alarmScheduler.scheduleSnooze(
            alarmId = alarmId,
            snoozeCounter = newSnoozeCount,
            triggerTimeMs = triggerTime
        )

        // ✅ 3. Finish activity - DO NOT call stopSafeguard() again
        _events.trySend(ActiveAlarmEvent.FinishActivity)
    }

    private fun dismiss(isDismissed: Boolean) {
        Log.d(TAG, "🔔 Dismiss called: isDismissed=$isDismissed")

        // ✅ REMOVED: Alarm already disabled when it rang
        // No need to check shouldDisableAfterDismiss anymore

        if (!isDismissed) {
            _uiState.update { it.copy(isDismissed = true) }
            releaseAudio()
        }
        handleFinishActivity()
    }

    private fun switchToAlarm(
        alarmId: Long,
        showOldAlarmAsOverlapping: Boolean = true
    ) {
        Log.d(TAG, "🔄 Switch to alarm: $alarmId")
        Log.d(TAG, "📊 Current loading state: ${_uiState.value.isLoading}")

        viewModelScope.launch {
            try {
                _uiState.update { it.copy(isLoading = true) }

                val newAlarm = repository.getAlarmById(alarmId)

                if (newAlarm == null) {
                    Log.e(TAG, "❌ Alarm not found with ID: $alarmId")
                    _uiState.update { it.copy(isLoading = false) }
                    _events.trySend(ActiveAlarmEvent.FinishActivity)
                    return@launch
                }

                Log.d(TAG, "✅ Found alarm: ${newAlarm.label ?: "Unnamed"} (ID: ${newAlarm.id})")

                val oldAlarm = _uiState.value.alarm
                Log.d(TAG, "📊 Current alarm: ${oldAlarm?.label ?: "None"} (ID: ${oldAlarm?.id})")

                // ✅ If same alarm, just refresh
                if (oldAlarm?.id == alarmId) {
                    Log.d(TAG, "⚠️ Already showing alarm $alarmId - refreshing")
                    _uiState.update { it.copy(isLoading = false) }
                    if (!_uiState.value.isDismissed) {
                        startAudio()
                    }
                    return@launch
                }

                // ✅ Stop current alarm
                Log.d(TAG, "🛑 Stopping safeguard and releasing audio...")
                stopSafeguard()
                releaseAudio()

                val context = getApplication<Application>()
                val nm = NotificationManagerCompat.from(context)

                // ✅ ✅ ✅ CANCEL ALL NOTIFICATIONS FIRST
                // Cancel the old alarm's notification
                oldAlarm?.id?.let { cancelOverlappingNotification(nm, it) }

                // Cancel all overlapping notifications
                _uiState.value.overlappingAlarms.forEach { alarm ->
                    alarm.id?.let { cancelOverlappingNotification(nm, it) }
                }

                Log.d(TAG, "🔔 Cancelled all overlapping notifications")

                // ✅ Process new alarm
                Log.d(TAG, "📝 Processing new alarm: ${newAlarm.label}")
                var updatedNewAlarm = clearSkipTimestamp(newAlarm)
                if (updatedNewAlarm.datesId != null) {
                    Log.d(TAG, "📅 Removing current date from calendar for alarm ${updatedNewAlarm.id}")
                    updatedNewAlarm = removeCurrentDateFromCalendar(updatedNewAlarm)
                }

                Log.d(TAG, "🎵 Loading sounds for alarm ${updatedNewAlarm.id}")
                val sounds = loadSoundsForAlarm(updatedNewAlarm)

                currentAlarmId = updatedNewAlarm.id

                // ✅ ✅ ✅ BUILD OVERLAPPING LIST BASED ON FLAG
                val overlappingList = if (showOldAlarmAsOverlapping && oldAlarm != null && oldAlarm.id != alarmId) {
                    Log.d(TAG, "📋 Showing old alarm ${oldAlarm.id} as overlapping")
                    listOf(oldAlarm)
                } else {
                    Log.d(TAG, "📋 Not showing old alarm as overlapping (flag=false or no old alarm)")
                    emptyList()
                }

                // ✅ Update UI state
                _uiState.update {
                    it.copy(
                        alarm = updatedNewAlarm,
                        snoozeCount = 0,
                        overlappingAlarms = overlappingList,  // ✅ Use the flag
                        ptSoundsUris = sounds,
                        isDismissed = false,
                        isLoading = false,
                        shouldDisableAfterDismiss = shouldDisableAfterFiring(updatedNewAlarm)
                    )
                }

                // ✅ ✅ ✅ SHOW OVERLAPPING NOTIFICATION ONLY IF FLAG IS TRUE
                if (showOldAlarmAsOverlapping && oldAlarm != null && oldAlarm.id != alarmId) {
                    Log.d(TAG, "🔔 Showing overlapping notification for old alarm ${oldAlarm.id}")
                    showOverlappingNotification(context, notificationManager, oldAlarm)
                }

                // ✅ Reschedule the new alarm
                Log.d(TAG, "📅 Rescheduling alarm ${updatedNewAlarm.id}")
                rescheduleAlarm(updatedNewAlarm)

                // ✅ Start audio for new alarm
                startAudio()

                // ✅ Restart safeguard
                if (appModificationsEnabled) {
                    Log.d(TAG, "🛡️ Starting safeguard")
                    startSafeguard()
                }

                Log.d(TAG, "✅ Switch to alarm $alarmId completed successfully")

            } catch (e: Exception) {
                Log.e(TAG, "❌ Error during switch to alarm $alarmId", e)
                _uiState.update { it.copy(isLoading = false) }
                _events.trySend(ActiveAlarmEvent.FinishActivity)
            }
        }
    }


    // ============================================================
    // AUDIO CONTROL
    // ============================================================

    fun startAudio() {
        Log.d(TAG, "🔊 startAudio called from UI")
        val currentState = _uiState.value
        val alarm = currentState.alarm
        val sounds = currentState.ptSoundsUris

        if (alarm == null) {
            Log.e(TAG, "❌ Cannot start audio - no alarm in UI state")
            return
        }

        audioPlayer.stop()
        stopVibration()
        startVibration(alarm.vibro)

        try {
            Log.d(TAG, "🎵 Starting audio for alarm ${alarm.id}")
            Log.d(TAG, "   volumePT: ${alarm.volumePT} | fadeIn: ${alarm.fadeIn}s")

            if (sounds.isEmpty()) {
                Log.w(TAG, "⚠️ No sounds available - playing fallback")
                audioPlayer.playFallbackResource(
                    volume = alarm.volumePT,
                    fadeInSeconds = alarm.fadeIn,
                    useAlarmStream = true,
                    loop = true,
                    onCompletion = { Log.d(TAG, "🎵 Fallback audio completed (looping)") }
                )
            } else {
                val uri = sounds.first()
                Log.d(TAG, "🎵 Playing: $uri")
                audioPlayer.playWithSettings(
                    uri = uri,
                    volume = alarm.volumePT,
                    fadeInSeconds = alarm.fadeIn,
                    useAlarmStream = true,
                    loop = true
                )
            }
            Log.d(TAG, "✅ Audio started successfully")
        } catch (e: Exception) {
            Log.e(TAG, "❌ Failed to start audio", e)
        }
    }

    fun stopAudio() {
        Log.d(TAG, "🔇 stopAudio called from UI")
        audioPlayer.stop()
        stopVibration()
        Log.d(TAG, "✅ Audio stopped")
    }

    fun releaseAudio() {
        Log.d(TAG, "🔇 releaseAudio called")
        audioPlayer.release()
        stopVibration()
        Log.d(TAG, "✅ Audio released")
    }

    // ============================================================
    // VIBRATION CONTROL
    // ============================================================

    fun startVibration(intensity: Int) {
        Log.d("AlarmRinging", "📳 startVibration() called with intensity: $intensity")

        if (vibrator == null) {
            Log.e("AlarmRinging", "❌ Vibrator service is null, cannot vibrate!")
            return
        }

        if (!vibrator.hasVibrator()) {
            Log.e("AlarmRinging", "❌ Device does NOT have vibrator hardware!")
            return
        }

        if (intensity <= 0) {
            Log.d("AlarmRinging", "⚠️ Vibration intensity is $intensity (<= 0), skipping vibration")
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    getApplication(),
                    Manifest.permission.VIBRATE
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                Log.e("AlarmRinging", "❌ VIBRATE permission NOT GRANTED!")
                return
            }
        }

        stopVibration()

        Log.d("AlarmRinging", "📳 Starting vibration with intensity: $intensity")

        val amplitude = intensity.coerceIn(1, 255)

        try {
            Log.d("AlarmRinging", "   Amplitude: $amplitude")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val patterns = listOf(
                    longArrayOf(0, 1300, 1375, 400, 440, 560, 570, 420, 740),
                    longArrayOf(0, 900, 145, 500, 80, 240, 1400),
                    longArrayOf(0, 1300, 1445, 550, 300, 600, 600, 750, 880),
                    longArrayOf(0, 2000, 2000, 2000, 2000, 2000, 2000),
                )

                val randomIndex = Random.nextInt(patterns.size)
                val pattern = patterns[randomIndex]

                Log.d("AlarmRinging", "   Selected pattern ${randomIndex + 1}: ${pattern.joinToString()}")

                val amplitudes = IntArray(pattern.size) { index ->
                    if (index % 2 == 0) 0 else amplitude
                }

                val effect = VibrationEffect.createWaveform(
                    pattern,
                    amplitudes,
                    0
                )

                vibrator.vibrate(effect)
                Log.d("AlarmRinging", "✅ Vibration started successfully with pattern ${randomIndex + 1}")
            } else {
                val patterns = listOf(
                    longArrayOf(0, 1300, 1375, 400, 440, 560, 570, 420, 740),
                    longArrayOf(0, 900, 145, 500, 80, 240, 1400),
                    longArrayOf(0, 1300, 1445, 550, 300, 600, 600, 750, 880),
                    longArrayOf(0, 2000, 2000, 2000, 2000, 2000, 2000),
                )

                val randomIndex = Random.nextInt(patterns.size)
                val pattern = patterns[randomIndex]

                @Suppress("DEPRECATION")
                vibrator.vibrate(pattern, 0)
                Log.d("AlarmRinging", "✅ Vibration started with deprecated method, pattern ${randomIndex + 1}")
            }
        } catch (e: Exception) {
            Log.e("AlarmRinging", "❌ Failed to start vibration", e)
            try {
                Log.d("AlarmRinging", "🔄 Trying fallback vibration...")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(2000, amplitude))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(2000)
                }
                Log.d("AlarmRinging", "✅ Fallback vibration started")
            } catch (e2: Exception) {
                Log.e("AlarmRinging", "❌ Fallback vibration also failed", e2)
            }
        }
    }

    fun stopVibration() {
        Log.d("AlarmRinging", "📳 stopVibration() called")
        try {
            vibrator?.cancel()
            Log.d("AlarmRinging", "📳 Vibration stopped")
        } catch (e: Exception) {
            Log.e("AlarmRinging", "❌ Error stopping vibration", e)
        }
    }

    // ============================================================
    // HELPERS
    // ============================================================

    private suspend fun loadSoundsForAlarm(alarm: Alarm): List<String> {
        val alarmId = alarm.id ?: return emptyList()
        return try {
            repository.getPTSoundsUriForAlarmToday(alarmId).first()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load sounds for alarm $alarmId", e)
            emptyList()
        }
    }

    private suspend fun getSelectedDatesForAlarm(alarm: Alarm): List<Long> {
        val datesId = alarm.datesId ?: return emptyList()
        return repository.getDateItems(datesId).map { it.timestamp }
    }

    fun canSnooze(currentCount: Int, limit: Int): Boolean {
        return when (limit) {
            0 -> false
            -1 -> true
            -2 -> true
            else -> currentCount < limit
        }
    }

    private fun calculateSnoozeDelayMs(baseDurationMs: Long, currentCount: Int, limit: Int): Long {
        return when (limit) {
            -1 -> {
                val halvedDuration = baseDurationMs / (currentCount + 1)
                halvedDuration.coerceAtLeast(60_000L)
            }
            else -> baseDurationMs
        }
    }

    private fun formatTime(timestampMs: Long): String {
        val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        return sdf.format(Date(timestampMs))
    }

    // ============================================================
    // FINISH / CLEANUP
    // ============================================================

//    private fun cleanupAndFinish() {
//        Log.d(TAG, "🧹 Cleanup and finish")
//        releaseAudio()
//        stopSafeguard()
//        cancelAllOverlapping()
//        _events.trySend(ActiveAlarmEvent.FinishActivity)
//    }

    private fun cancelAllOverlapping() {
        Log.d(TAG, "🔄 Cancel all overlapping")
        val context = getApplication<Application>()
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        _uiState.value.overlappingAlarms.forEach { alarm ->
            alarm.id?.let { nm.cancel(OVERLAPPING_NOTIFICATION_TAG, it.toInt()) }
        }

        _overlappingJob?.cancel()
        _overlappingJob = null
    }

    fun handleFinishActivity() {
        Log.d(TAG, "🧹 handleFinishActivity - intentionally closing app")
        isIntentionallyClosing = true
        stopSafeguard()
        releaseAudio()
        cancelAllOverlapping()

        val alarm = _uiState.value.alarm
        if (alarm != null && alarm.id != null && alarm.wakeUpCheck > 0) {
            Log.d(TAG, "⏰ Scheduling wake-up check in ${alarm.wakeUpCheck} minutes")
            val delayMs = alarm.wakeUpCheck * 60 * 1000L
            alarmScheduler.scheduleWakeUpCheck(
                alarmId = alarm.id!!,
                snoozeCounter = _uiState.value.snoozeCount,
                triggerTimeMs = System.currentTimeMillis() + delayMs
            )
        }

        _events.trySend(ActiveAlarmEvent.FinishActivity)
    }

    // ============================================================
    // LIFECYCLE
    // ============================================================

    override fun onCleared() {
        super.onCleared()
        Log.d(TAG, "🧹 ViewModel onCleared - isIntentionallyClosing=$isIntentionallyClosing")
        releaseAudio()
//        stopSafeguard()
        cancelAllOverlapping()
    }
}

// ============================================================
// DATA CLASSES
// ============================================================

private data class DueAlarm(
    val alarm: Alarm,
    val timestamp: Long
)

data class ActiveAlarmUiState(
    val alarm: Alarm? = null,
    val snoozeCount: Int = 0,
    val overlappingAlarms: List<Alarm> = emptyList(),
    val ptSoundsUris: List<String> = emptyList(),
    val isDismissed: Boolean = false,
    val isLoading: Boolean = true,
    val isDismissAction: Boolean = false,
    val shouldDisableAfterDismiss: Boolean = false
)

sealed class ActiveAlarmEvent {
    data class Initialize(val intent: Intent) : ActiveAlarmEvent()
    data class HandleNewIntent(val intent: Intent) : ActiveAlarmEvent()
    object Snooze : ActiveAlarmEvent()
    data class Dismiss(val isDismissed: Boolean) : ActiveAlarmEvent()
    data class SwitchToAlarm(val alarmId: Long) : ActiveAlarmEvent()

    object StartAudio : ActiveAlarmEvent()
    object StopAudio : ActiveAlarmEvent()
    object FinishActivity : ActiveAlarmEvent()
}