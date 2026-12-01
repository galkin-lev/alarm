package mob.alarm.solupp.features.alarm.dispatcher

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import mob.alarm.solupp.features.alarm.alarm_active.ActiveAlarmActivity
import mob.alarm.solupp.features.alarm.alarm_active.helpers.OVERLAPPING_NOTIFICATION_TAG
import mob.alarm.solupp.features.alarm.dispatcher.services.Phase1ForegroundService
import mob.alarm.solupp.features.alarm.dispatcher.services.WakeUpCheckService

class AlarmReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "AlarmReceiver"
        private const val CHANNEL_ALARM_ALERT = "phase2_alarm_alert"
    }

    override fun onReceive(context: Context, intent: Intent) {
        Log.d(TAG, "📥 onReceive() called")
        Log.d(TAG, "   Intent action: ${intent.action}")
        Log.d(TAG, "   Intent extras: ${intent.extras}")

        var action = intent.action ?: run {
            Log.e(TAG, "❌ No action in intent")
            return
        }

        val scheduler = AlarmScheduler.with(context)

        when (action) {
            // Phase 1 - starts the service
            AlarmScheduler.ACTION_PHASE_1 -> {
                Log.d(TAG, "📌 Handling PHASE_1")
                handlePhase1(context, intent)
            }

            // Phase 2 - regular alarm
            AlarmScheduler.ACTION_PHASE_2 -> {
                Log.d(TAG, "📌 Handling PHASE_2")
                handlePhase2(context, intent, scheduler)
            }

            // Secondary - safeguard / snooze
            AlarmScheduler.ACTION_SECONDARY -> {
                Log.d(TAG, "📌 Handling SECONDARY")
                handleSecondary(context, intent, scheduler)
            }

            // Dismiss Wake Up Check
            AlarmScheduler.ACTION_DISMISS_WAKE_UP -> {
                Log.d(TAG, "📌 Handling DISMISS_WAKE_UP 🎯")
                handleDismissWakeUp(context, intent, scheduler)
            }

            // Wake Up Check
            AlarmScheduler.ACTION_WAKE_UP_CHECK -> {
                Log.d(TAG, "📌 Handling WAKE_UP_CHECK")
                handleWakeUpCheck(context, intent)
            }

            // Phase 1 notification - SNOOZE button clicked
            AlarmScheduler.ACTION_PHASE_1_SNOOZE -> {
                Log.d(TAG, "📌 Handling PHASE_1_SNOOZE")
                handlePhase1Snooze(context, intent)
            }

            // Phase 1 notification - DISMISS button clicked
            AlarmScheduler.ACTION_PHASE_1_DISMISS -> {
                Log.d(TAG, "📌 Handling PHASE_1_DISMISS")
                handlePhase1Dismiss(context, intent)
            }




            // Phase 2 Calendar - calendar alarm
            AlarmScheduler.ACTION_PHASE_2_CALENDAR -> {
                Log.d(TAG, "📌 Handling PHASE_2_CALENDAR")
                handlePhase2Calendar(context, intent, scheduler)
            }

            // Overlapping alarm - SWITCH
            AlarmScheduler.ACTION_OVERLAP_SWITCH -> {
                val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1)
                if (alarmId != -1L) {
                    // ✅ Cancel THIS SPECIFIC notification
                    val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    notificationManager.cancel(OVERLAPPING_NOTIFICATION_TAG, alarmId.toInt())

                    // Then start the activity with switch action
                    val activityIntent = Intent(context, ActiveAlarmActivity::class.java).apply {
                        action = ActiveAlarmActivity.ACTION_SWITCH_ALARM
                        putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                    context.startActivity(activityIntent)
                }
            }


            else -> {
                Log.e(TAG, "❌ Unknown action: $action")
            }
        }
    }

    // ============================================================
    // HELPER: Clear Phase 1 and WakeUpCheck
    // ============================================================

    private fun clearPhase1AndWakeUpCheck(context: Context, scheduler: AlarmScheduler, alarmId: Long) {
        scheduler.cancelWakeUpCheck(alarmId)
        context.stopService(Intent(context, Phase1ForegroundService::class.java))
        context.stopService(Intent(context, WakeUpCheckService::class.java))

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(WakeUpCheckService.NOTIFICATION_ID)
        notificationManager.cancel(1001)

        Log.d(TAG, "✅ Cleared Phase 1 and WakeUpCheck for alarm: $alarmId")
    }

    // ============================================================
    // PHASE 1 - Start the service
    // ============================================================

    private fun handlePhase1(context: Context, intent: Intent) {
        val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1)
        val volumePO = intent.getFloatExtra(AlarmScheduler.EXTRA_VOLUME_PO, 0.5f)

        if (alarmId == -1L) {
            Log.e(TAG, "❌ Invalid alarmId, returning")
            return
        }

        if (ActiveAlarmActivity.isForeground) {
            Log.d(TAG, "⚠️ Activity already running - ignoring Phase 1 for alarm: $alarmId")
            return
        }

        val serviceIntent = Intent(context, Phase1ForegroundService::class.java).apply {
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmScheduler.EXTRA_VOLUME_PO, volumePO)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(serviceIntent)
        } else {
            context.startService(serviceIntent)
        }
        Log.d(TAG, "✅ Phase1 service started for alarm: $alarmId")
    }

    // ============================================================
    // PHASE 2 - Regular alarm
    // ============================================================

    private fun handlePhase2(context: Context, intent: Intent, scheduler: AlarmScheduler) {
        if (ActiveAlarmActivity.isForeground) {
            Log.d(TAG, "handlePhase2 skipped — activity already foreground")
            return
        }

        val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1)
        if (alarmId == -1L) {
            Log.e(TAG, "❌ No alarmId in Phase 2 intent")
            return
        }

        clearPhase1AndWakeUpCheck(context, scheduler, alarmId)
        scheduler.cancelSecondary(alarmId)
        startAlarmActivity(context, AlarmScheduler.ACTION_PHASE_2, alarmId)
    }

    // ============================================================
    // PHASE 2 CALENDAR - Calendar alarm
    // ============================================================

    private fun handlePhase2Calendar(context: Context, intent: Intent, scheduler: AlarmScheduler) {
        if (ActiveAlarmActivity.isForeground) {
            Log.d(TAG, "handlePhase2Calendar skipped — activity already foreground")
            return
        }

        val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1)
        if (alarmId == -1L) {
            Log.e(TAG, "❌ No alarmId in Phase 2 Calendar intent")
            return
        }

        clearPhase1AndWakeUpCheck(context, scheduler, alarmId)
        scheduler.cancelSecondary(alarmId)
        startAlarmActivity(context, AlarmScheduler.ACTION_PHASE_2_CALENDAR, alarmId)
    }

    // ============================================================
    // SECONDARY - Safeguard / Snooze
    // ============================================================

    private fun handleSecondary(context: Context, intent: Intent, scheduler: AlarmScheduler) {
        if (ActiveAlarmActivity.isForeground) {
            Log.d(TAG, "handleSecondary skipped — activity already foreground")
            return
        }

        val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1)
        val snoozeCounter = intent.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_COUNTER, 0)

        if (alarmId == -1L) {
            Log.e(TAG, "❌ Invalid alarmId, returning")
            return
        }

        clearPhase1AndWakeUpCheck(context, scheduler, alarmId)
        scheduler.cancelSecondary(alarmId)
        startAlarmActivity(context, AlarmScheduler.ACTION_SECONDARY, alarmId, snoozeCounter)
    }

    // ============================================================
    // WAKE UP CHECK
    // ============================================================

    private fun handleWakeUpCheck(context: Context, intent: Intent) {
        val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1)
        val snoozeCounter = intent.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_COUNTER, 0)

        if (alarmId == -1L) {
            Log.e(TAG, "❌ Invalid alarmId, returning")
            return
        }

        if (ActiveAlarmActivity.isForeground) {
            Log.d(TAG, "⚠️ Activity already running - ignoring WakeUpCheck for alarm: $alarmId")
            return
        }

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(WakeUpCheckService.NOTIFICATION_ID)

        val serviceIntent = Intent(context, WakeUpCheckService::class.java).apply {
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmScheduler.EXTRA_SNOOZE_COUNTER, snoozeCounter)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(serviceIntent)
        } else {
            context.startService(serviceIntent)
        }
        Log.d(TAG, "✅ WakeUpCheckService started for alarm: $alarmId with snooze count: $snoozeCounter")
    }

    // ============================================================
    // PHASE 1 SNOOZE - Notification button clicked
    // ============================================================

    private fun handlePhase1Snooze(context: Context, intent: Intent) {
        val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1)
        val snoozeCount = intent.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_COUNTER, 0)

        Log.d(TAG, "⏰ Phase 1 SNOOZE for alarm: $alarmId, count: $snoozeCount")

        // Stop Phase 1 service
        context.stopService(Intent(context, Phase1ForegroundService::class.java))

        // Start activity with snooze action
        startAlarmActivity(
            context,
            ActiveAlarmActivity.ACTION_SNOOZE,
            alarmId,
            snoozeCount
        )
    }

    // ============================================================
    // PHASE 1 DISMISS - Notification button clicked
    // ============================================================

    private fun handlePhase1Dismiss(context: Context, intent: Intent) {
        val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1)

        Log.d(TAG, "❌ Phase 1 DISMISS for alarm: $alarmId")

        // Stop Phase 1 service
        context.stopService(Intent(context, Phase1ForegroundService::class.java))

        // Start activity with dismiss action
        startAlarmActivity(
            context,
            ActiveAlarmActivity.ACTION_DISMISS,
            alarmId,
            0
        )
    }

    // ============================================================
    // OVERLAP SWITCH - Overlapping alarm clicked
    // ============================================================

    private fun handleOverlapSwitch(context: Context, intent: Intent) {
        val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1)

        Log.d(TAG, "🔄 Overlap SWITCH to alarm: $alarmId")

        // Just switch to the alarm
        startAlarmActivity(
            context,
            ActiveAlarmActivity.ACTION_SWITCH_ALARM,
            alarmId,
            0
        )
    }

    // ============================================================
    // DISMISS WAKE UP CHECK
    // ============================================================

    private fun handleDismissWakeUp(context: Context, intent: Intent, scheduler: AlarmScheduler) {
        val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1)

        Log.d(TAG, "Dismiss WakeUp Check clicked for alarm: $alarmId")

        clearPhase1AndWakeUpCheck(context, scheduler, alarmId)

        if (context is Activity) {
            context.finishAffinity()
        }

        Log.d(TAG, "✅ Wake-up check dismissed - app will close gracefully")
    }

    // ============================================================
    // DIRECT ACTIVITY LAUNCH
    // ============================================================

    private fun startAlarmActivity(
        context: Context,
        action: String,
        alarmId: Long,
        snoozeCounter: Int = 0
    ) {
        Log.d(TAG, "startAlarmActivity | action=$action | alarmId=$alarmId | snooze=$snoozeCounter")

        val activityIntent = Intent(context, ActiveAlarmActivity::class.java).apply {
            this.action = action
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmScheduler.EXTRA_SNOOZE_COUNTER, snoozeCounter)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }

        try {
            context.startActivity(activityIntent)
            Log.d(TAG, "✅ Activity started successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start activity directly, using full-screen fallback", e)
            showFullScreenFallback(context, activityIntent, alarmId)
        }
    }

    private fun showFullScreenFallback(context: Context, activityIntent: Intent, alarmId: Long) {
        Log.d(TAG, "showFullScreenFallback | alarmId=$alarmId")

        val notificationId = 3000 + (alarmId.toInt() and 0xFFFF)
        createAlarmAlertChannel(context)

        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            activityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ALARM_ALERT)
            .setContentTitle("Alarm")
            .setContentText("Wake up!")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(pendingIntent, true)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(notificationId, notification)
        Log.d(TAG, "✅ Fallback notification shown")
    }

    private fun createAlarmAlertChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL_ALARM_ALERT) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ALARM_ALERT,
                    "Alarm Alert",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Full-screen alarm fallback"
                    setSound(null, null)
                    enableVibration(true)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
                nm.createNotificationChannel(channel)
                Log.d(TAG, "✅ Alarm alert channel created")
            }
        }
    }
}