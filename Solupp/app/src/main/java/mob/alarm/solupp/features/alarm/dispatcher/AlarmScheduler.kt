package mob.alarm.solupp.features.alarm.dispatcher

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import kotlinx.coroutines.flow.firstOrNull
import mob.alarm.solupp.features.alarm.alarm_active.ActiveAlarmActivity
import mob.alarm.solupp.features.common.data.Alarm
import mob.alarm.solupp.features.common.data.AlarmRepository
import mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.components.alarmTopRow.getSoonestAlarmTimestamp
import java.text.SimpleDateFormat
import java.util.*

class AlarmScheduler(private val context: Context) {

    companion object {
        private const val TAG = "AlarmScheduler"

        // Phase 1 notification actions
        const val ACTION_PHASE_1_SNOOZE = "alarm.solupp.PHASE_1_SNOOZE"
        const val ACTION_PHASE_1_DISMISS = "alarm.solupp.PHASE_1_DISMISS"

        // Overlapping alarm - switch
        const val ACTION_OVERLAP_SWITCH = "alarm.solupp.OVERLAP_SWITCH"  // ✅ ADD THIS

        // Intent actions
        const val ACTION_PHASE_1 = "mob.alarm.solupp.PHASE_1"
        const val ACTION_PHASE_2 = "mob.alarm.solupp.PHASE_2"
        const val ACTION_PHASE_2_CALENDAR = "mob.alarm.solupp.PHASE_2_CALENDAR"
        const val ACTION_SECONDARY = "mob.alarm.solupp.SECONDARY"
        const val ACTION_WAKE_UP_CHECK = "mob.alarm.solupp.WAKE_UP_CHECK"
        const val ACTION_DISMISS_WAKE_UP = "mob.alarm.solupp.DISMISS_WAKE_UP"

        // Intent extras
        const val EXTRA_ALARM_ID = "alarm_id"
        const val EXTRA_VOLUME_PO = "volume_po"
        const val EXTRA_SNOOZE_COUNTER = "snooze_counter"

        // Phase 1 timing
        const val PHASE_1_LEAD_MS = 18 * 60 * 1000L

        @Volatile
        private var instance: AlarmScheduler? = null

        fun with(context: Context): AlarmScheduler {
            return instance ?: AlarmScheduler(context.applicationContext)
        }

        internal fun setInstance(scheduler: AlarmScheduler) {
            instance = scheduler
            Log.d(TAG, "Instance set: $scheduler")
        }
    }

    private val alarmManager: AlarmManager
        get() = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private val prefs by lazy {
        context.getSharedPreferences("alarm_registry", Context.MODE_PRIVATE)
    }

    // ============================================================
    // CLEANUP FUNCTIONS
    // ============================================================

    private fun cancelAllSecondaryAndWakeUpChecks() {
        Log.d(TAG, "cancelAllSecondaryAndWakeUpChecks")
        cancelPendingIntentByAction(ACTION_SECONDARY)
        cancelPendingIntentByAction(ACTION_WAKE_UP_CHECK)
    }

    private fun cancelAllSecondary() {
        cancelPendingIntentByAction(ACTION_SECONDARY)
    }

    // ============================================================
    // PUBLIC SCHEDULING FUNCTIONS
    // ============================================================

    fun scheduleSnooze(
        alarmId: Long,
        snoozeCounter: Int,
        triggerTimeMs: Long
    ) {
        cancelAllSecondaryAndWakeUpChecks()

        Log.d(TAG, "scheduleSnooze | id=$alarmId | counter=$snoozeCounter | time=${formatTime(triggerTimeMs)}")

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_SECONDARY
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_SNOOZE_COUNTER, snoozeCounter)
        }

        val requestCode = requestCode(ACTION_SECONDARY, alarmId)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        Log.d(TAG, "  → PendingIntent requestCode=$requestCode")
        setExactAlarm(triggerTimeMs, pendingIntent)
        addScheduledAlarmId(ACTION_SECONDARY, alarmId)
    }

    fun scheduleSafeguard(
        alarmId: Long,
        snoozeCounter: Int,
        triggerTimeMs: Long
    ) {
        Log.d(TAG, "scheduleSafeguard | id=$alarmId | counter=$snoozeCounter | time=${formatTime(triggerTimeMs)}")

        cancelAllSecondary()

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_SECONDARY
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_SNOOZE_COUNTER, snoozeCounter)
        }

        val requestCode = requestCode(ACTION_SECONDARY, alarmId)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        Log.d(TAG, "  → Safeguard PendingIntent requestCode=$requestCode")
        setExactAlarm(triggerTimeMs, pendingIntent)
        addScheduledAlarmId(ACTION_SECONDARY, alarmId)
    }

    fun scheduleWakeUpCheck(
        alarmId: Long,
        snoozeCounter: Int,
        triggerTimeMs: Long
    ) {
        cancelAllSecondaryAndWakeUpChecks()

        Log.d(TAG, "scheduleWakeUpCheck | id=$alarmId | counter=$snoozeCounter | time=${formatTime(triggerTimeMs)}")

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_WAKE_UP_CHECK
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_SNOOZE_COUNTER, snoozeCounter)
        }

        val requestCode = requestCode(ACTION_WAKE_UP_CHECK, alarmId)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        Log.d(TAG, "  → PendingIntent requestCode=$requestCode")
        setExactAlarm(triggerTimeMs, pendingIntent)
        addScheduledAlarmId(ACTION_WAKE_UP_CHECK, alarmId)
    }

    // ============================================================
    // CANCEL FUNCTIONS
    // ============================================================

    fun cancelAllForAlarm(alarmId: Long) {
        Log.d(TAG, "cancelAllForAlarm | id=$alarmId")
        cancelPhase1(alarmId)
        cancelPhase2(alarmId)
        cancelPhase2Calendar(alarmId)
        cancelSecondary(alarmId)
        cancelWakeUpCheck(alarmId)
    }

    fun cancelPhase1(alarmId: Long) {
        Log.d(TAG, "cancelPhase1 | id=$alarmId")
        cancelByActionAndId(ACTION_PHASE_1, alarmId)
    }

    fun cancelPhase2(alarmId: Long) {
        Log.d(TAG, "cancelPhase2 | id=$alarmId")
        cancelByActionAndId(ACTION_PHASE_2, alarmId)
    }

    fun cancelPhase2Calendar(alarmId: Long) {
        Log.d(TAG, "cancelPhase2Calendar | id=$alarmId")
        cancelByActionAndId(ACTION_PHASE_2_CALENDAR, alarmId)
    }

    fun cancelSecondary(alarmId: Long) {
        Log.d(TAG, "cancelSecondary | id=$alarmId")
        cancelByActionAndId(ACTION_SECONDARY, alarmId)
    }

    fun cancelWakeUpCheck(alarmId: Long) {
        Log.d(TAG, "cancelWakeUpCheck | id=$alarmId")
        cancelByActionAndId(ACTION_WAKE_UP_CHECK, alarmId)
    }

    // ============================================================
    // PRIVATE SCHEDULING
    // ============================================================

    fun scheduleNextOccurrence(
        alarm: Alarm,
        selectedDates: List<Long> = emptyList()
    ) {
        val alarmId = alarm.id ?: run {
            Log.e(TAG, "❌ Cannot schedule alarm with null ID")
            return
        }

        Log.d(TAG, "📅 scheduleNextOccurrence | id=$alarmId | enabled=${alarm.enabled}")
        Log.d(TAG, "   days=${alarm.days} | datesId=${alarm.datesId}")
        Log.d(TAG, "   skipUntilTimestamp=${alarm.skipUntilTimestamp}")
        Log.d(TAG, "   selectedDates.size=${selectedDates.size}")

        if (!alarm.enabled) {
            Log.d(TAG, "  ⏸️ Alarm disabled — cancelling all for id=$alarmId")
            cancelAllForAlarm(alarmId)
            return
        }

        val now = System.currentTimeMillis()

        if (alarm.skipUntilTimestamp != null && alarm.skipUntilTimestamp!! > now) {
            Log.d(TAG, "  ⏰ Skip until timestamp set: ${formatTime(alarm.skipUntilTimestamp!!)}")
            val isCalendarAlarm = selectedDates.isNotEmpty()
            scheduleAlarm(
                alarmId = alarmId,
                triggerTimeMs = alarm.skipUntilTimestamp!!,
                volumePO = alarm.volumePO,
                isCalendarAlarm = isCalendarAlarm
            )
            Log.d(TAG, "  ✅ Alarm scheduled at skip time")
            return
        }

        val nextTime = getSoonestAlarmTimestamp(
            alarmTime = alarm.time,
            alarmDays = alarm.days,
            selectedDates = selectedDates,
            currentTime = now
        )

        Log.d(TAG, "  🔍 Calculated nextTime: ${if (nextTime != null) formatTime(nextTime) else "null"}")

        if (nextTime != null) {
            val isCalendarAlarm = selectedDates.isNotEmpty()
            Log.d(TAG, "  📅 isCalendarAlarm: $isCalendarAlarm")
            Log.d(TAG, "  📆 Next scheduled time: ${formatTime(nextTime)}")

            scheduleAlarm(
                alarmId = alarmId,
                triggerTimeMs = nextTime,
                volumePO = alarm.volumePO,
                isCalendarAlarm = isCalendarAlarm
            )
        } else {
            Log.d(TAG, "  ⚠️ No upcoming occurrence found - alarm won't schedule")
        }
    }

    // ============================================================
    // SCHEDULE ALARM
    // ============================================================

    fun scheduleAlarm(
        alarmId: Long,
        triggerTimeMs: Long,
        volumePO: Float,
        isCalendarAlarm: Boolean = false
    ) {
        Log.d(TAG, "scheduleAlarm | id=$alarmId | time=${formatTime(triggerTimeMs)} | volumePO=$volumePO | calendar=$isCalendarAlarm")

        cancelAllForAlarm(alarmId)

        val phase1Time = triggerTimeMs - PHASE_1_LEAD_MS
        if (phase1Time > System.currentTimeMillis() && volumePO > 0.01f) {
            Log.d(TAG, "  → Scheduling Phase 1 at ${formatTime(phase1Time)}")
            schedulePhase1(alarmId, phase1Time, volumePO)
        } else {
            Log.d(TAG, "  → Skipping Phase 1 (too soon or volume=0)")
        }

        if (isCalendarAlarm) {
            Log.d(TAG, "  → Scheduling Phase 2 CALENDAR at ${formatTime(triggerTimeMs)}")
            schedulePhase2Calendar(alarmId, triggerTimeMs)
        } else {
            Log.d(TAG, "  → Scheduling Phase 2 at ${formatTime(triggerTimeMs)}")
            schedulePhase2(alarmId, triggerTimeMs)
        }
    }

    // ============================================================
    // PHASE 2 - REGULAR ALARM
    // ============================================================

    private fun schedulePhase2(alarmId: Long, triggerTimeMs: Long) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_PHASE_2
            putExtra(EXTRA_ALARM_ID, alarmId)
        }

        val requestCode = requestCode(ACTION_PHASE_2, alarmId)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        Log.d(TAG, "  Phase2 | requestCode=$requestCode | time=${formatTime(triggerTimeMs)} | alarmId=$alarmId")
        setExactAlarm(triggerTimeMs, pendingIntent)
        addScheduledAlarmId(ACTION_PHASE_2, alarmId)
    }

    // ============================================================
    // PHASE 2 - CALENDAR ALARM
    // ============================================================

    private fun schedulePhase2Calendar(alarmId: Long, triggerTimeMs: Long) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_PHASE_2_CALENDAR
            putExtra(EXTRA_ALARM_ID, alarmId)
        }

        val requestCode = requestCode(ACTION_PHASE_2_CALENDAR, alarmId)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        Log.d(TAG, "  Phase2Calendar | requestCode=$requestCode | time=${formatTime(triggerTimeMs)} | alarmId=$alarmId")
        setExactAlarm(triggerTimeMs, pendingIntent)
        addScheduledAlarmId(ACTION_PHASE_2_CALENDAR, alarmId)
    }

    // ============================================================
    // PHASE 1
    // ============================================================

    private fun schedulePhase1(alarmId: Long, triggerTimeMs: Long, volumePO: Float) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_PHASE_1
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_VOLUME_PO, volumePO)
        }

        val requestCode = requestCode(ACTION_PHASE_1, alarmId)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        Log.d(TAG, "  Phase1 | requestCode=$requestCode | time=${formatTime(triggerTimeMs)}")
        setExactAlarm(triggerTimeMs, pendingIntent)
        addScheduledAlarmId(ACTION_PHASE_1, alarmId)
    }

    // ============================================================
    // PRIVATE HELPERS
    // ============================================================

    private fun setExactAlarm(triggerTimeMs: Long, pendingIntent: PendingIntent) {
        val canSchedule = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        if (canSchedule) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerTimeMs, null),
                    pendingIntent
                )
            } else {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTimeMs,
                    pendingIntent
                )
            }
            Log.d(TAG, "  → Alarm set successfully with highest priority")
        } else {
            Log.w(TAG, "  → Exact alarms not allowed, using setExactAndAllowWhileIdle anyway")
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerTimeMs,
                pendingIntent
            )
        }
    }

    private fun requestCode(action: String, alarmId: Long): Int {
        return (action + alarmId).hashCode()
    }

    private fun cancelByActionAndId(action: String, alarmId: Long) {
        Log.d(TAG, "  Cancel | action=${action.takeLast(20)} | id=$alarmId")

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            this.action = action
        }
        val requestCode = requestCode(action, alarmId)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )

        if (pendingIntent != null) {
            pendingIntent.cancel()
            alarmManager.cancel(pendingIntent)
            Log.d(TAG, "  → Cancelled (requestCode=$requestCode)")
        } else {
            Log.d(TAG, "  → No PendingIntent found — nothing to cancel")
        }
        removeScheduledAlarmId(action, alarmId)
    }

    private fun cancelPendingIntentByAction(action: String) {
        val ids = getScheduledAlarmIds(action)
        Log.d(TAG, "  CancelByAction | action=${action.takeLast(20)} | trackedIds=$ids")

        for (id in ids) {
            cancelByActionAndId(action, id)
        }
        clearScheduledAlarmIds(action)
    }



    fun scheduleAllWithoutCancel(
        alarm: Alarm,
        selectedDates: List<Long> = emptyList()
    ) {
        val alarmId = alarm.id ?: run {
            Log.e(TAG, "❌ Cannot schedule alarm with null ID")
            return
        }

        Log.d(TAG, "📅 scheduleAllWithoutCancel | id=$alarmId | enabled=${alarm.enabled}")

        if (!alarm.enabled) {
            Log.d(TAG, "  ⏸️ Alarm disabled — skipping")
            return
        }

        val now = System.currentTimeMillis()

        if (alarm.skipUntilTimestamp != null && alarm.skipUntilTimestamp!! > now) {
            Log.d(TAG, "  ⏰ Skip until timestamp set: ${formatTime(alarm.skipUntilTimestamp!!)}")
            val isCalendarAlarm = selectedDates.isNotEmpty()
            scheduleAlarmWithoutCancel(
                alarmId = alarmId,
                triggerTimeMs = alarm.skipUntilTimestamp!!,
                volumePO = alarm.volumePO,
                isCalendarAlarm = isCalendarAlarm
            )
            Log.d(TAG, "  ✅ Alarm scheduled at skip time")
            return
        }

        val nextTime = getSoonestAlarmTimestamp(
            alarmTime = alarm.time,
            alarmDays = alarm.days,
            selectedDates = selectedDates,
            currentTime = now
        )

        Log.d(TAG, "  🔍 Calculated nextTime: ${if (nextTime != null) formatTime(nextTime) else "null"}")

        if (nextTime != null) {
            val isCalendarAlarm = selectedDates.isNotEmpty()
            Log.d(TAG, "  📅 isCalendarAlarm: $isCalendarAlarm")
            Log.d(TAG, "  📆 Next scheduled time: ${formatTime(nextTime)}")

            scheduleAlarmWithoutCancel(
                alarmId = alarmId,
                triggerTimeMs = nextTime,
                volumePO = alarm.volumePO,
                isCalendarAlarm = isCalendarAlarm
            )
        } else {
            Log.d(TAG, "  ⚠️ No upcoming occurrence found - alarm won't schedule")
        }
    }

    /**
     * Schedules alarm WITHOUT cancelling first.
     * Used by BootReceiver only.
     */
    private fun scheduleAlarmWithoutCancel(
        alarmId: Long,
        triggerTimeMs: Long,
        volumePO: Float,
        isCalendarAlarm: Boolean = false
    ) {
        Log.d(TAG, "scheduleAlarmWithoutCancel | id=$alarmId | time=${formatTime(triggerTimeMs)} | volumePO=$volumePO | calendar=$isCalendarAlarm")

        // NOTE: NO cancelAllForAlarm() call here!

        val phase1Time = triggerTimeMs - PHASE_1_LEAD_MS
        if (phase1Time > System.currentTimeMillis() && volumePO > 0.01f) {
            Log.d(TAG, "  → Scheduling Phase 1 at ${formatTime(phase1Time)}")
            schedulePhase1(alarmId, phase1Time, volumePO)
        } else {
            Log.d(TAG, "  → Skipping Phase 1 (too soon or volume=0)")
        }

        if (isCalendarAlarm) {
            Log.d(TAG, "  → Scheduling Phase 2 CALENDAR at ${formatTime(triggerTimeMs)}")
            schedulePhase2Calendar(alarmId, triggerTimeMs)
        } else {
            Log.d(TAG, "  → Scheduling Phase 2 at ${formatTime(triggerTimeMs)}")
            schedulePhase2(alarmId, triggerTimeMs)
        }
    }




    // ============================================================
// CLEAR ALL REGISTRY
// ============================================================

    /**
     * Clears ALL alarm registry preferences.
     * Removes all tracking for all action types.
     * Registry will be rebuilt when alarms are scheduled.
     */
    fun clearAllRegistry() {
        Log.d(TAG, "🗑️ Clearing all alarm registry preferences")

        val allActions = listOf(
            ACTION_PHASE_1,
            ACTION_PHASE_2,
            ACTION_PHASE_2_CALENDAR,
            ACTION_SECONDARY,
            ACTION_WAKE_UP_CHECK
        )

        for (action in allActions) {
            prefs.edit().remove(action).apply()
            Log.d(TAG, "  Registry | cleared $action")
        }

        Log.d(TAG, "✅ All registry cleared")
    }

    fun cancelAllForAlarms(alarmIds: List<Long>) {
        if (alarmIds.isEmpty()) {
            Log.d(TAG, "cancelAllForAlarms | empty list - nothing to cancel")
            return
        }

        Log.d(TAG, "cancelAllForAlarms | ${alarmIds.size} alarms")

        // Group all actions and batch cancel
        val allActions = listOf(
            ACTION_SECONDARY,
            ACTION_WAKE_UP_CHECK
        )

        // For each action, cancel all IDs at once
        for (action in allActions) {
            cancelByActionAndIds(action, alarmIds)
        }

        Log.d(TAG, "  ✅ Batch cancelled ${alarmIds.size} alarms")
    }

    /**
     * Cancels pending intents for multiple alarm IDs with the same action.
     * More efficient than calling cancelByActionAndId() individually.
     */
    private fun cancelByActionAndIds(action: String, alarmIds: List<Long>) {
        if (alarmIds.isEmpty()) return

        Log.d(TAG, "  Cancel | action=${action.takeLast(20)} | ${alarmIds.size} ids")

        var cancelledCount = 0
        for (alarmId in alarmIds) {
            val intent = Intent(context, AlarmReceiver::class.java).apply {
                this.action = action
            }
            val requestCode = requestCode(action, alarmId)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )

            if (pendingIntent != null) {
                pendingIntent.cancel()
                alarmManager.cancel(pendingIntent)
                cancelledCount++
            }

            // Remove from registry
            removeScheduledAlarmId(action, alarmId)
        }

        Log.d(TAG, "    → Cancelled $cancelledCount/${alarmIds.size} pending intents")
    }



    private fun getScheduledAlarmIds(action: String): Set<Long> {
        val ids = prefs.getStringSet(action, emptySet())
            ?.mapNotNull { it.toLongOrNull() }
            ?.toSet()
            ?: emptySet()
        return ids
    }

    private fun removeScheduledAlarmId(action: String, alarmId: Long) {
        val existing = getScheduledAlarmIds(action).toMutableSet()
        existing.remove(alarmId)
        prefs.edit().putStringSet(action, existing.map { it.toString() }.toSet()).apply()
        Log.d(TAG, "  Registry | removed id=$alarmId from ${action.takeLast(20)} | remaining=$existing")
    }

    private fun clearScheduledAlarmIds(action: String) {
        prefs.edit().remove(action).apply()
        Log.d(TAG, "  Registry | cleared ${action.takeLast(20)}")
    }

    private fun addScheduledAlarmId(action: String, alarmId: Long) {
        val existing = getScheduledAlarmIds(action).toMutableSet()
        existing.add(alarmId)
        prefs.edit().putStringSet(action, existing.map { it.toString() }.toSet()).apply()
        Log.d(TAG, "  Registry | added id=$alarmId to ${action.takeLast(20)} | all=$existing")
    }

    private fun formatTime(timestampMs: Long): String {
        val sdf = SimpleDateFormat("MM-dd HH:mm:ss", Locale.getDefault())
        return sdf.format(Date(timestampMs))
    }







    // Add to AlarmScheduler.kt

// ============================================================
// RECONCILIATION - ALIGN SCHEDULED ALARMS WITH DATABASE
// ============================================================

    /**
     * Reconciles scheduled alarms with database state.
     * Runs on app start to ensure scheduled alarms match DB.
     *
     * @param repository AlarmRepository to fetch current alarm states
     */
    suspend fun reconcileAlarms(repository: AlarmRepository) {
        try {
            Log.d(TAG, "🔄 Force rescheduling ALL alarms...")

            // 1. Clear registry (remove all tracked IDs)
            clearAllRegistry()
            Log.d(TAG, "  🗑️ Registry cleared")

            // 2. Get all alarms from database
            val allAlarms = repository.getAllAlarms().firstOrNull() ?: emptyList()
            val enabledAlarms = allAlarms.filter { it.enabled }

            Log.d(TAG, "  📊 Found ${allAlarms.size} total, ${enabledAlarms.size} enabled")

            if (enabledAlarms.isEmpty()) {
                Log.d(TAG, "  ℹ️ No enabled alarms to schedule")
                return
            }

            // 3. Schedule each enabled alarm (scheduleNextOccurrence handles cancel internally)
            var successCount = 0
            for (alarm in enabledAlarms) {
                try {
                    val alarmId = alarm.id ?: continue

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

                    // ✅ scheduleNextOccurrence calls scheduleAlarm which calls cancelAllForAlarm
                    scheduleNextOccurrence(alarm, dates)
                    successCount++
                    Log.d(TAG, "  ✅ Scheduled alarm $alarmId")

                } catch (e: Exception) {
                    Log.e(TAG, "❌ Failed to schedule alarm ${alarm.id}", e)
                }
            }

            Log.d(TAG, "✅ Force reschedule complete - Scheduled $successCount/${enabledAlarms.size} enabled alarms")

        } catch (e: Exception) {
            Log.e(TAG, "❌ Error during force reschedule", e)
        }
    }
    /**
     * Gets all alarm IDs that are currently scheduled across all actions
     */
    private fun getAllScheduledAlarmIds(): Set<Long> {
        val allActions = listOf(
            ACTION_PHASE_1,
            ACTION_PHASE_2,
            ACTION_PHASE_2_CALENDAR,
            ACTION_SECONDARY,
            ACTION_WAKE_UP_CHECK
        )

        val allIds = mutableSetOf<Long>()
        for (action in allActions) {
            allIds.addAll(getScheduledAlarmIds(action))
        }
        return allIds
    }

    /**
     * Helper to get next occurrence timestamp (copy from MainViewModel or make it accessible)
     */
    private fun getSoonestAlarmTimestamp(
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

    /**
     * Get next recurring timestamp
     */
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

    /**
     * Get day character
     */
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


}