package mob.alarm.solupp.app.app_modifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import mob.alarm.solupp.R
import mob.alarm.solupp.app.MainActivity

class OverlayService : Service() {
    private lateinit var windowManager: WindowManager
    private var blockingOverlayView: View? = null
    private var isBlockingActive = false
    private val handler = Handler(Looper.getMainLooper())
    private var isAppInForeground = true

    companion object {
        private const val NOTIFICATION_ID = 1002
        private const val CHANNEL_ID = "overlay_channel"
        private var instance: OverlayService? = null

        fun startBlockingOverlay(context: Context) {
            if (!Settings.canDrawOverlays(context)) {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}")
                )
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return
            }

            val intent = Intent(context, OverlayService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopBlockingOverlay(context: Context) {
            val intent = Intent(context, OverlayService::class.java)
            context.stopService(intent)
        }

        fun isBlockingActive(): Boolean {
            return instance?.isBlockingActive == true
        }

        fun notifyAppForeground() {
            instance?.isAppInForeground = true
            instance?.removeBlockingOverlay()
            Log.d("OverlayService", "✅ App in foreground - overlay removed")
        }

        fun notifyAppBackground() {
            instance?.isAppInForeground = false
            Log.d("OverlayService", "⚠️ App in background - showing overlay")
            instance?.showBlockingOverlay()
        }
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, createNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null
        removeBlockingOverlay()
        isBlockingActive = false
        handler.removeCallbacksAndMessages(null)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun showBlockingOverlay() {
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }

        if (isBlockingActive) return

        removeBlockingOverlay()

        // ============================================================
        // PURE TRANSPARENT OVERLAY - NO UI ELEMENTS
        // ============================================================
        blockingOverlayView = View(this).apply {
            setBackgroundColor(0x00000000) // COMPLETELY TRANSPARENT
            // No text, no icons, no indicators - NOTHING
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            width = WindowManager.LayoutParams.MATCH_PARENT
            height = WindowManager.LayoutParams.MATCH_PARENT
            x = 0
            y = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            }
        }

        // Block ONLY edge touches (system gestures)
        blockingOverlayView?.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    val x = event.rawX
                    val y = event.rawY
                    val displayMetrics = resources.displayMetrics
                    val screenWidth = displayMetrics.widthPixels.toFloat()
                    val screenHeight = displayMetrics.heightPixels.toFloat()

                    // Block ONLY edge touches (50px from edges)
                    x < 50 || x > screenWidth - 50 || y < 50 || y > screenHeight - 50
                }
                MotionEvent.ACTION_MOVE -> {
                    val x = event.rawX
                    val displayMetrics = resources.displayMetrics
                    val screenWidth = displayMetrics.widthPixels.toFloat()
                    x < 100 || x > screenWidth - 100
                }
                else -> false
            }
        }

        try {
            windowManager.addView(blockingOverlayView, params)
            isBlockingActive = true
            Log.d("OverlayService", "✅ PURE TRANSPARENT overlay shown (NO UI)")
        } catch (e: Exception) {
            e.printStackTrace()
            Log.e("OverlayService", "Failed to show overlay: ${e.message}")
        }
    }

    private fun removeBlockingOverlay() {
        blockingOverlayView?.let {
            try {
                windowManager.removeView(it)
                blockingOverlayView = null
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        isBlockingActive = false
        Log.d("OverlayService", "❌ Overlay removed")
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "App Lock",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps app on top"
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        val reopenIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        }

        val pendingIntent = PendingIntent.getActivity(
            this, 0, reopenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Solupp")
            .setContentText("Alarm is active")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setAutoCancel(false)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pendingIntent)
            .build()
    }
}