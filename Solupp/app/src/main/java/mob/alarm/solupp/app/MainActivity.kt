package mob.alarm.solupp.app

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mob.alarm.solupp.core.navigation.NavGraph
import mob.alarm.solupp.core.ui.theme.SoluppTheme
import mob.alarm.solupp.core.ui.theme.model.BuiltInThemePresets
import mob.alarm.solupp.features.alarm.dispatcher.AlarmScheduler
import mob.alarm.solupp.features.alarm.dispatcher.services.Phase1ForegroundService
import mob.alarm.solupp.features.settings.appearance.AppearanceViewModel
import org.koin.androidx.compose.koinViewModel



import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.os.IBinder
import android.view.WindowManager
import android.widget.RemoteViews
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationCompat
import androidx.core.view.WindowCompat
import androidx.navigation.compose.rememberNavController
import mob.alarm.solupp.R
import mob.alarm.solupp.core.ui.theme.model.ThemeMode
import mob.alarm.solupp.features.alarm.alarm_active.ActiveAlarmEvent
import mob.alarm.solupp.features.alarm.dispatcher.AlarmReceiver

//class DummyForegroundService : Service() {
//
//    companion object {
//        const val CHANNEL_ID = "phase1_gentle_alarm"
//        const val NOTIFICATION_ID = 1001
//        private const val TAG = "DummyForegroundService"
//    }
//
//    override fun onCreate() {
//        super.onCreate()
//        createNotificationChannel()
//    }
//
//    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
//        // Get alarm ID from intent or use default
//        val alarmId = intent?.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, 123L) ?: 123L
//
//        // Show the custom notification
//        val notification = buildCustomNotification(alarmId)
//        startForeground(NOTIFICATION_ID, notification)
//        return START_STICKY
//    }
//
//    override fun onBind(intent: Intent?): IBinder? = null
//
//    private fun buildCustomNotification(alarmId: Long): Notification {
//        val snoozeIntent = Intent(this, AlarmReceiver::class.java).apply {
//            action = AlarmScheduler.ACTION_DISMISS_WAKE_UP
//            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
//        }
//        val snoozePendingIntent = PendingIntent.getBroadcast(
//            this, 2001, snoozeIntent,
//            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
//        )
//
//        val dismissIntent = Intent(this, AlarmReceiver::class.java).apply {
//            action = AlarmScheduler.ACTION_PHASE_1_DISMISS
//            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
//        }
//        val dismissPendingIntent = PendingIntent.getBroadcast(
//            this, 2002, dismissIntent,
//            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
//        )
//
//        val remoteViews = RemoteViews(packageName, R.layout.notification_compact).apply {
//            setOnClickPendingIntent(R.id.snooze_button, snoozePendingIntent)
//            setOnClickPendingIntent(R.id.dismiss_button, dismissPendingIntent)
//
//            val isDark = isDarkTheme()
//            val brushColor = if (isDark) {
//                android.graphics.Color.argb(20, 255, 255, 255)
//            } else {
//                android.graphics.Color.argb(15, 0, 0, 0)
//            }
//        }
//
//        return NotificationCompat.Builder(this, CHANNEL_ID)
//            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
//            .setContentTitle("Phase One")
//            .setContentText("1/6 complete")
//            .setOngoing(true)
//            .setPriority(NotificationCompat.PRIORITY_MAX)
//            .setCategory(NotificationCompat.CATEGORY_ALARM)
//            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
//            .setCustomContentView(remoteViews)
//            .setCustomBigContentView(remoteViews)
//            .setStyle(null)
//            .setShowWhen(false)
//            .setUsesChronometer(false)
//            .setColor(android.graphics.Color.parseColor("#1A237E"))
//            .build()
//    }
//
//    private fun createNotificationChannel() {
//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
//            val channel = NotificationChannel(
//                CHANNEL_ID,
//                "Sollupp Phase One Alarm",
//                NotificationManager.IMPORTANCE_HIGH
//            ).apply {
//                description = "Phase One gentle alarm"
//                setSound(null, null)
//                enableVibration(false)
//                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
//            }
//            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
//            manager.createNotificationChannel(channel)
//        }
//    }
//
//    private fun isDarkTheme(): Boolean {
//        val nightModeFlags = resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK
//        return nightModeFlags == android.content.res.Configuration.UI_MODE_NIGHT_YES
//    }
//}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // for image to ignore screen resize when keyboard appear
        window.setSoftInputMode(
            WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
        )

        // Start dummy foreground service to keep notification non-removable
//        startDummyForegroundService()

        // Show the actual alarm notification
//        showPhaseOneNotification()

        setContent {




            SoluppThemeWrapper()


//            val appearanceViewModel: AppearanceViewModel = koinViewModel()
//            val state by appearanceViewModel.uiState.collectAsStateWithLifecycle()
//
//            SoluppTheme(
//                themeMode = state.themeMode,
//                colorPreset = BuiltInThemePresets.getById(state.selectedPresetId),
//                surfaceOpacity = state.surfaceOpacity,
//                gradient = state.gradient,
//                alarmBgImg = state.alarmImg,
//                addNewToDefaults = state.addNewToDefault,
//                appModificationsMode = state.appModificationsMode,
//                skipReroll = state.skipReroll
//            ) {
//
//                val colorScheme = MaterialTheme.colorScheme
//
//
//                window.statusBarColor = remember(state.themeMode, state.selectedPresetId) {
//                    colorScheme.background.toArgb()
//                }
//
//                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
//                    val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)
//                    windowInsetsController.isAppearanceLightStatusBars = remember(state.themeMode) {
//                        state.themeMode == ThemeMode.LIGHT
//                    }
//                }
//
//                val navController = rememberNavController()
//                Scaffold(
//                    modifier = Modifier.fillMaxSize()
//                ) { innerPadding ->
//                    NavGraph(
//                        modifier = Modifier.padding(innerPadding),
//                        navController = navController
//                    )
//                }
//            }


        }


    }


//
//    private fun startDummyForegroundService() {
//        val dummyIntent = Intent(this, DummyForegroundService::class.java)
//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
//            startForegroundService(dummyIntent)
//        } else {
//            startService(dummyIntent)
//        }
//    }

//    private fun showPhaseOneNotification() {
//        // Create intent to start the foreground service
//        val serviceIntent = Intent(this, Phase1ForegroundService::class.java).apply {
//            putExtra(AlarmScheduler.EXTRA_ALARM_ID, 123L)
//            putExtra(AlarmScheduler.EXTRA_VOLUME_PO, 0.4f)
//        }
//
//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
//            startForegroundService(serviceIntent)
//        } else {
//            startService(serviceIntent)
//        }
//    }

    override fun onDestroy() {
        super.onDestroy()
    }



}




@Composable
fun SoluppThemeWrapper() {

    // ✅ SAFE: koinViewModel() at root - uses Activity's ViewModelStore
    val appearanceViewModel: AppearanceViewModel = koinViewModel()
    val state by appearanceViewModel.uiState.collectAsStateWithLifecycle()

    // ✅ Handle loading state
    if (state.isLoading) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
        }
        return
    }

    // ✅ Get window for status bar updates
    val context = LocalContext.current
    val window = (context as? Activity)?.window





    SoluppTheme(
        themeMode = state.themeMode,
        colorPreset = BuiltInThemePresets.getById(state.selectedPresetId),
        surfaceOpacity = state.surfaceOpacity,
        gradient = state.gradient,
        alarmBgImg = state.alarmImg,
        addNewToDefaults = state.addNewToDefault,
        appModificationsMode = state.appModificationsMode,
        skipReroll = state.skipReroll
    ) {
        // ✅ Update status bar color
        val colorScheme = MaterialTheme.colorScheme

        window?.let {
            val backgroundColor = remember(state.themeMode, state.selectedPresetId) {
                colorScheme.background.toArgb()
            }

            // Set status bar color
            it.statusBarColor = backgroundColor

            // Set navigation bar color (bottom buttons area)
            it.navigationBarColor = backgroundColor

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val windowInsetsController = WindowCompat.getInsetsController(it, it.decorView)
                windowInsetsController.isAppearanceLightStatusBars =
                    state.themeMode == ThemeMode.LIGHT

                // Also set navigation bar icons to light/dark
                windowInsetsController.isAppearanceLightNavigationBars =
                    state.themeMode == ThemeMode.LIGHT
            }
        }

        // ✅ Navigation
        val navController = rememberNavController()
        Scaffold(
            modifier = Modifier.fillMaxSize()
        ) { innerPadding ->
            NavGraph(
                modifier = Modifier.padding(innerPadding),
                navController = navController
            )
        }
    }
}


