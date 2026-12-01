// OverlappingNotificationManager.kt
package mob.alarm.solupp.features.alarm.alarm_active.helpers

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import mob.alarm.solupp.features.alarm.alarm_active.ActiveAlarmActivity
import mob.alarm.solupp.features.alarm.dispatcher.AlarmScheduler
import mob.alarm.solupp.features.common.data.Alarm

/**
 * Unique base ID for overlapping notifications.
 * Each alarm gets: TAG = OVERLAPPING_NOTIFICATION_TAG, ID = alarmId.toInt()
 */
const val OVERLAPPING_NOTIFICATION_TAG = "overlapping_alarm"
private const val OVERLAPPING_CHANNEL_ID = "overlapping_alarms"

// OverlappingNotificationManager.kt

// OverlappingNotificationManager.kt

fun showOverlappingNotification(
    context: Context,
    notificationManager: NotificationManager,
    alarm: Alarm
) {
    // Create channel if needed
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val channel = NotificationChannel(
            OVERLAPPING_CHANNEL_ID,
            "Overlapping Alarms",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Overlapping alarm notifications"
            setSound(null, null)
            enableVibration(false)
        }
        notificationManager.createNotificationChannel(channel)
    }

    alarm.id?.let { alarmId ->
        // ✅ BUTTON INTENT - Switch to this alarm when button clicked
        val switchIntent = Intent(context, ActiveAlarmActivity::class.java).apply {
            action = ActiveAlarmActivity.ACTION_SWITCH_ALARM
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val switchPendingIntent = PendingIntent.getActivity(
            context,
            alarmId.toInt() + 1000,
            switchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // ✅ CONTENT INTENT - Just opens the app, does NOT switch
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            alarmId.toInt(),
            Intent(context, ActiveAlarmActivity::class.java).apply {
                action = Intent.ACTION_MAIN
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, OVERLAPPING_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Overlapping Alarm")
            .setContentText("${alarm.label ?: "Alarm"} is ringing")
            .setContentIntent(contentPendingIntent)  // Opens app, no switch
            .addAction(
                NotificationCompat.Action.Builder(
                    android.R.drawable.ic_menu_rotate,
                    "Switch Now",
                    switchPendingIntent
                ).build()
            )
            .setAutoCancel(false)  // ✅ DON'T auto-cancel on body tap
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .build()

        notificationManager.notify(OVERLAPPING_NOTIFICATION_TAG, alarmId.toInt(), notification)
    }
}

// ✅ Overload for NotificationManager
fun cancelOverlappingNotification(
    notificationManager: NotificationManager,
    alarmId: Long
) {
    notificationManager.cancel(OVERLAPPING_NOTIFICATION_TAG, alarmId.toInt())
}

// ✅ Overload for NotificationManagerCompat
fun cancelOverlappingNotification(
    notificationManager: NotificationManagerCompat,
    alarmId: Long
) {
    notificationManager.cancel(OVERLAPPING_NOTIFICATION_TAG, alarmId.toInt())
}

// ✅ Overload for NotificationManager
fun cancelAllOverlappingNotifications(
    notificationManager: NotificationManager,
    alarmIds: Collection<Long>
) {
    for (alarmId in alarmIds) {
        cancelOverlappingNotification(notificationManager, alarmId)
    }
}

// ✅ Overload for NotificationManagerCompat
fun cancelAllOverlappingNotifications(
    notificationManager: NotificationManagerCompat,
    alarmIds: Collection<Long>
) {
    for (alarmId in alarmIds) {
        cancelOverlappingNotification(notificationManager, alarmId)
    }
}