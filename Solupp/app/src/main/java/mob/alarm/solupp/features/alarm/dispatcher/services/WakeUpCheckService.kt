package mob.alarm.solupp.features.alarm.dispatcher.services

import android.annotation.SuppressLint
import android.app.*
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.util.Log
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import mob.alarm.solupp.R
import mob.alarm.solupp.features.alarm.alarm_active.ActiveAlarmActivity
import mob.alarm.solupp.features.alarm.dispatcher.AlarmReceiver
import mob.alarm.solupp.features.alarm.dispatcher.AlarmScheduler

class WakeUpCheckService : Service() {

    private var alarmId: Long = -1
    private var snoozeCounter: Int = 0
    private var autoFirePendingIntent: PendingIntent? = null

    companion object {
        const val TAG = "WakeUpCheckService"
        const val CHANNEL_ID = "wake_up_check"
        const val NOTIFICATION_ID = 1002
        private const val AUTO_FIRE_DELAY_MS = 240_000L
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    @SuppressLint("ForegroundServiceType")
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        alarmId = intent?.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1) ?: -1
        snoozeCounter = intent?.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_COUNTER, 0) ?: 0

        if (alarmId == -1L) {
            Log.e(TAG, "❌ No alarm ID provided")
            stopSelf()
            return START_NOT_STICKY
        }

        Log.d(TAG, "🚀 Starting WakeUpCheck | alarmId=$alarmId | snoozeCounter=$snoozeCounter")

        startForeground(NOTIFICATION_ID, buildNotification())
        scheduleAutoFire()

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "🛑 Destroying WakeUpCheckService")
        autoFirePendingIntent?.cancel()
        autoFirePendingIntent = null
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancel(NOTIFICATION_ID)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    // ============================================================
    // SCHEDULE AUTO-FIRE (SECONDARY ALARM)
    // ============================================================

    private fun scheduleAutoFire() {
        val triggerTime = System.currentTimeMillis() + AUTO_FIRE_DELAY_MS
        val requestCode = (AlarmScheduler.ACTION_SECONDARY + alarmId).hashCode()

        Log.d(TAG, "⏰ Scheduling auto-fire at ${formatTime(triggerTime)} with snoozeCounter=$snoozeCounter")

        val intent = Intent(this, AlarmReceiver::class.java).apply {
            action = AlarmScheduler.ACTION_SECONDARY
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmScheduler.EXTRA_SNOOZE_COUNTER, snoozeCounter)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        autoFirePendingIntent = pendingIntent

        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerTime,
                pendingIntent
            )
        } else {
            alarmManager.setExact(
                AlarmManager.RTC_WAKEUP,
                triggerTime,
                pendingIntent
            )
        }
        Log.d(TAG, "✅ Auto-fire scheduled")
    }

    // ============================================================
    // BUILD NOTIFICATION
    // ============================================================

    @SuppressLint("RemoteViewLayout")
    private fun buildNotification(): Notification {
        // ✅ Dismiss intent - goes to AlarmReceiver
        val dismissIntent = Intent(this, AlarmReceiver::class.java).apply {
            action = AlarmScheduler.ACTION_DISMISS_WAKE_UP
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
        }

        val dismissPendingIntent = PendingIntent.getBroadcast(
            this,
            3001,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // ✅ Content intent - opens activity
        val contentIntent = Intent(this, ActiveAlarmActivity::class.java).apply {
            action = AlarmScheduler.ACTION_SECONDARY
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmScheduler.EXTRA_SNOOZE_COUNTER, snoozeCounter)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            3000,
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val remoteViews = RemoteViews(packageName, R.layout.notification_wakeup_check).apply {
            setOnClickPendingIntent(R.id.dismiss_button, dismissPendingIntent)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Wake Up Check")
            .setContentText("Are you awake? Tap to open alarm.")
            .setContentIntent(contentPendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCustomContentView(remoteViews)
            .setCustomBigContentView(remoteViews)
            .setShowWhen(false)
            .setColor(android.graphics.Color.parseColor("#1A237E"))
            .build()
    }

    // ============================================================
    // NOTIFICATION CHANNEL
    // ============================================================

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Wake Up Check",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Post-task wake up verification"
                setSound(null, null)
                enableVibration(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
            Log.d(TAG, "✅ Notification channel created")
        }
    }

    // ============================================================
    // HELPER
    // ============================================================

    private fun formatTime(timestampMs: Long): String {
        val sdf = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
        return sdf.format(java.util.Date(timestampMs))
    }
}