package mob.alarm.solupp.features.alarm.alarm_active

import android.app.ComponentCaller
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import android.view.View
import android.view.WindowManager
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mob.alarm.solupp.core.ui.theme.SoluppTheme
import mob.alarm.solupp.core.ui.theme.isDarkTheme
import mob.alarm.solupp.core.ui.theme.model.BuiltInThemePresets
import mob.alarm.solupp.features.alarm.alarm_active.screen.ActiveAlarmScreen
import mob.alarm.solupp.features.settings.appearance.AppearanceViewModel
import org.koin.androidx.viewmodel.ext.android.viewModel

class ActiveAlarmActivity : ComponentActivity() {

    private val viewModel: ActiveAlarmViewModel by viewModel()
    private val appearanceViewModel: AppearanceViewModel by viewModel()


//    private var wakeLock: PowerManager.WakeLock? = null

    companion object {
        var isForeground = false // used for phase 1 service
            private set


        const val ACTION_SWITCH_ALARM = "switch_alarm"
        const val ACTION_SNOOZE = "snooze"
        const val ACTION_DISMISS = "dismiss"

//        fun notifyOverlappingAlarm(context: Context, alarmId: Long, isCalendarAlarm: Boolean) {
//            val intent = Intent("mob.alarm.solupp.alarm.OVERLAPPING_ALARM").apply {
//                putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
//                putExtra("is_calendar", isCalendarAlarm)
//            }
//            context.sendBroadcast(intent)
//        }
    }



    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Make full screen with transparent status bar
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
            window.statusBarColor = Color.TRANSPARENT
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            window.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
            window.statusBarColor = Color.TRANSPARENT
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            }
        } else {
            window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        }

        intent?.let {
            when (it.action) {
                ActiveAlarmActivity.ACTION_SWITCH_ALARM -> {
                    Log.d("active alarm acivity ", "onCreate: ACTION_SWITCH_ALARM - using handleNewIntent")
                    viewModel.handleNewIntent(it)
                }
                else -> {
                    Log.d("active alarm acivity", "onCreate: initialize with action: ${it.action}")
                    viewModel.initialize(it)
                }
            }
        } ?: run {
            // If no intent, still initialize (shouldn't happen normally)
            viewModel.initialize(intent)
        }


        setupWindowFlags()
//        acquireWakeLock()

        setContent {
            val appDatastorePreferences by appearanceViewModel.uiState.collectAsStateWithLifecycle()

            // ✅ Create ViewModel HERE with the parameter
            val appModificationsEnabled = appDatastorePreferences.appModificationsMode ?: false

            viewModel.updateAppModificationsEnabled(appModificationsEnabled)


            // ✅ Collect events
            LaunchedEffect(Unit) {
                viewModel.events.collect { event ->
                    when (event) {
                        is ActiveAlarmEvent.FinishActivity -> {
                            //kill/exit/terminate app
                            finishAndRemoveTask()
//                            android.os.Process.killProcess(android.os.Process.myPid())
                        }
                        else -> { /* handle other events */ }
                    }
                }
            }

            val isDark = isDarkTheme()

            SideEffect {
                if (isDark) {
                    window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                } else {
                    window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                }
            }

            SoluppTheme(
                themeMode = appDatastorePreferences.themeMode,
                colorPreset = BuiltInThemePresets.getById(appDatastorePreferences.selectedPresetId),
                surfaceOpacity = appDatastorePreferences.surfaceOpacity,
                gradient = appDatastorePreferences.gradient,
                alarmBgImg = appDatastorePreferences.alarmImg,
                addNewToDefaults = appDatastorePreferences.addNewToDefault,
                appModificationsMode = appDatastorePreferences.appModificationsMode,
                skipReroll = appDatastorePreferences.skipReroll,
            ) {
                ActiveAlarmScreen(
                    activeAlarmViewmodel = viewModel
                )
            }
        }
    }


    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        Log.d("ActiveAlarmActivity", "🔄 onNewIntent() called with action: ${intent.action}")

        // Set the new intent
        setIntent(intent)

        // ✅ Handle the intent properly
        when (intent.action) {
            ActiveAlarmActivity.ACTION_SWITCH_ALARM -> {
                // For switch actions, use handleNewIntent
                viewModel.handleNewIntent(intent)
            }
            else -> {
                // For other actions, use initialize
                viewModel.initialize(intent)
            }
        }
    }
    private fun setupWindowFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        hideNavigationBar()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            // RE-HIDE when window gets focus
            hideNavigationBar()
        }
    }

    private fun hideNavigationBar() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // ANDROID 11+
            window.insetsController?.let { controller ->
                controller.hide(android.view.WindowInsets.Type.navigationBars())
                controller.systemBarsBehavior =
                    android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            // ANDROID 4.4 - 10
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    )
        }
    }
//
//    override fun onDestroy() {
//        super.onDestroy()
//        releaseWakeLock()
//    }







    override fun onResume() {
        super.onResume()
        isForeground = true
    }

    override fun onPause() {
        super.onPause()
        isForeground = false
    }


//    private fun acquireWakeLock() {
//        val powerManager = getSystemService(POWER_SERVICE) as PowerManager
//        wakeLock = powerManager.newWakeLock(
//            PowerManager.SCREEN_BRIGHT_WAKE_LOCK or
//                    PowerManager.ACQUIRE_CAUSES_WAKEUP or
//                    PowerManager.ON_AFTER_RELEASE,
//            "AlarmApp:ActiveAlarmWakeLock"
//        )
//        wakeLock?.acquire(10 * 60 * 1000L)
//    }

//    private fun releaseWakeLock() {
//        wakeLock?.let {
//            if (it.isHeld) it.release()
//        }
//        wakeLock = null
//    }
}