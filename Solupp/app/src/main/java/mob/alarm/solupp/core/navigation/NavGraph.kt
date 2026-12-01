package mob.alarm.solupp.core.navigation

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import mob.alarm.solupp.core.audio.AudioPlayer
import mob.alarm.solupp.features.alarm.alarm_main.MainScreen
import mob.alarm.solupp.features.settings.appearance.AppearanceScreen
import mob.alarm.solupp.features.settings.presentation.screen.*
import mob.alarm.solupp.features.alarm.alarm_active.screen.ActiveAlarmScreenContent
import mob.alarm.solupp.features.card_vault.presentation.CardVaultScreen
import mob.alarm.solupp.features.common.alarm_tasks.TaskManagementEvent
import mob.alarm.solupp.features.common.alarm_tasks.TaskManagementViewModel
import mob.alarm.solupp.features.common.edit_alarm.presentation.EditAlarmScreen
import mob.alarm.solupp.features.settings.AboutScreen
import mob.alarm.solupp.features.settings.alarm_defaults.EditAlarmDefaultsScreen
import mob.alarm.solupp.features.settings.permissions.PermissionsSettingsScreen
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import org.koin.java.KoinJavaComponent.getKoin
import kotlin.random.Random

// ============================================================
//  ✅ SIMPLIFIED NAVIGATION EXTENSIONS
// ============================================================

private val navigationLock = mutableMapOf<String, Long>()
private const val NAVIGATION_DEBOUNCE_MS = 300L

fun NavController.safeNavigate(route: String) {
    try {
        // Check if we're already on this screen
        val currentRoute = currentBackStackEntry?.destination?.route
        if (currentRoute == route) {
            Log.d("Navigation", "Already on: $route")
            return
        }

        // Simple debounce
        val now = System.currentTimeMillis()
        val key = route.split("?").first() // Remove arguments for key
        val lastNav = navigationLock[key] ?: 0L

        if (now - lastNav < NAVIGATION_DEBOUNCE_MS) {
            Log.d("Navigation", "Debounced: $key")
            return
        }

        navigationLock[key] = now
        navigate(route) {
            launchSingleTop = true
            restoreState = true
        }
    } catch (e: Exception) {
        Log.e("Navigation", "Failed to navigate to: $route", e)
    }
}

fun NavController.safePopBackStack() {
    try {
        if (currentBackStackEntry?.destination?.route != Screen.Main.route) {
            popBackStack()
        }
    } catch (e: Exception) {
        Log.e("Navigation", "Failed to pop back stack", e)
    }
}

// ============================================================
//  ✅ NAVIGATION GRAPH
// ============================================================

@Composable
fun NavGraph(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    startDestination: String = Screen.Main.route,
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        // ============================================================
        //  MAIN SCREEN
        // ============================================================
        composable(Screen.Main.route) { backStackEntry ->
            CompositionLocalProvider(
                LocalBackStackEntry provides backStackEntry
            ) {
                MainScreen(
                    onNavigateToSettings = {
                        navController.safeNavigate(Screen.SettingsHub.route)
                    },
                    onNavigateToEditAlarm = { alarmId ->
                        navController.safeNavigate(
                            Screen.EditAlarm.passAlarmId(alarmId)
                        )
                    },
                    onNavigateToAddAlarm = {
                        navController.safeNavigate(
                            Screen.EditAlarm.passAlarmId(-1L)
                        )
                    }
                )
            }
        }

        // ============================================================
        //  SETTINGS HUB
        // ============================================================
        composable(Screen.SettingsHub.route) { backStackEntry ->
            CompositionLocalProvider(
                LocalBackStackEntry provides backStackEntry
            ) {
                SettingsHubScreen(
                    onBack = {
                        navController.safePopBackStack()
                    },
                    onNavigateToAppearance = {
                        navController.safeNavigate(Screen.AppearanceSettings.route)
                    },
                    onNavigateToAlarmDefaults = {
                        navController.safeNavigate(Screen.EditAlarmDefaults.route)
                    },
                    onNavigateToPermissions = {
                        navController.safeNavigate(Screen.PermissionsSettings.route)
                    },
                    onNavigateToAbout = {
                        navController.safeNavigate(Screen.AboutSettings.route)
                    },
                    onNavigateToCardVault = {
                        navController.safeNavigate(Screen.CardVault.route)
                    }
                )
            }
        }

        // ============================================================
        //  APPEARANCE SETTINGS
        // ============================================================
        composable(Screen.AppearanceSettings.route) { backStackEntry ->
            CompositionLocalProvider(
                LocalBackStackEntry provides backStackEntry
            ) {
                AppearanceScreen(
                    onBack = { navController.safePopBackStack() }
                )
            }
        }

        // ============================================================
        //  EDIT ALARM DEFAULTS
        // ============================================================
        composable(Screen.EditAlarmDefaults.route) { backStackEntry ->
            CompositionLocalProvider(
                LocalBackStackEntry provides backStackEntry
            ) {
                EditAlarmDefaultsScreen(
                    onBack = { navController.safePopBackStack() },
                    onNavigateToCardVault = {
                        navController.safeNavigate(Screen.CardVault.route)
                    },
                    onPreviewAlarm = { alarm, sound ->
                        navController.safeNavigate(
                            Screen.AlarmRinging.passAlarm(alarm, sound)
                        )
                    }
                )
            }
        }

        // ============================================================
        //  PERMISSIONS SETTINGS
        // ============================================================
        composable(Screen.PermissionsSettings.route) { backStackEntry ->
            CompositionLocalProvider(
                LocalBackStackEntry provides backStackEntry
            ) {
                PermissionsSettingsScreen(
                    onBack = { navController.safePopBackStack() }
                )
            }
        }

        // ============================================================
        //  ABOUT SETTINGS
        // ============================================================
        composable(Screen.AboutSettings.route) { backStackEntry ->
            CompositionLocalProvider(
                LocalBackStackEntry provides backStackEntry
            ) {
                AboutScreen(
                    onBack = { navController.safePopBackStack() }
                )
            }
        }

        // ============================================================
        //  CARD VAULT
        // ============================================================
        composable(Screen.CardVault.route) { backStackEntry ->
            CompositionLocalProvider(
                LocalBackStackEntry provides backStackEntry
            ) {
                CardVaultScreen(
                    onNavigateToSettingsHub = {
                        navController.safePopBackStack()
                    }
                )
            }
        }

        // ============================================================
        //  EDIT ALARM
        // ============================================================
        composable(
            route = Screen.EditAlarm.route,
            arguments = listOf(
                navArgument("alarmId") {
                    type = NavType.LongType
                    defaultValue = -1L
                }
            )
        ) { backStackEntry ->
            val alarmId = backStackEntry.arguments?.getLong("alarmId") ?: -1L
            CompositionLocalProvider(
                LocalBackStackEntry provides backStackEntry
            ) {
                EditAlarmScreen(
                    alarmId = if (alarmId == -1L) null else alarmId,
                    onBack = { navController.safePopBackStack() },
                    onPreviewAlarm = { alarm, sound ->
                        navController.safeNavigate(
                            Screen.AlarmRinging.passAlarm(alarm, sound)
                        )
                    },
                    onNavigateToCardVault = {
                        navController.safeNavigate(Screen.CardVault.route)
                    }
                )
            }
        }

        // ============================================================
        //  ALARM RINGING (FULL SCREEN DIALOG)
        // ============================================================
        composable(
            route = Screen.AlarmRinging.route,
            arguments = listOf(
                navArgument("alarmId") { type = NavType.LongType },
                navArgument("fadeIn") { type = NavType.FloatType },
                navArgument("volumePT") { type = NavType.FloatType },
                navArgument("vibro") { type = NavType.IntType },
                navArgument("snoozeCount") { type = NavType.BoolType },
                navArgument("sound") { type = NavType.StringType },
                navArgument("tasks") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val alarmId = backStackEntry.arguments?.getLong("alarmId") ?: 0L
            val fadeIn = backStackEntry.arguments?.getFloat("fadeIn") ?: 110f
            val volumePT = backStackEntry.arguments?.getFloat("volumePT") ?: 1f
            val vibro = backStackEntry.arguments?.getInt("vibro") ?: 0
            val snoozeCount = backStackEntry.arguments?.getBoolean("snoozeCount") ?: true
            val sound = backStackEntry.arguments?.getString("sound") ?: ""
            val tasksMask = backStackEntry.arguments?.getInt("tasks") ?: 0

            // Get ViewModel with Koin scoping
            val taskViewModel: TaskManagementViewModel = koinViewModel(
                parameters = { parametersOf(tasksMask, false) }
            )

            val context = LocalContext.current
            val coroutineScope = rememberCoroutineScope()
            val audioPlayer: AudioPlayer = getKoin().get()

            // Audio/vibration jobs
            var audioJob by remember { mutableStateOf<Job?>(null) }
            var vibrationJob by remember { mutableStateOf<Job?>(null) }

            // Vibrator
            val vibrator = remember {
                try {
                    context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                } catch (e: Exception) {
                    null
                }
            }

            // Dialog with proper cleanup
            Dialog(
                onDismissRequest = {
                    audioJob?.cancel()
                    audioJob = null
                    vibrationJob?.cancel()
                    vibrationJob = null
                    audioPlayer.release()
                    navController.safePopBackStack()
                },
                properties = DialogProperties(
                    usePlatformDefaultWidth = false,
                    decorFitsSystemWindows = false,
                    dismissOnBackPress = true,
                    dismissOnClickOutside = false
                )
            ) {
                // State management
                val configState by taskViewModel.configState.collectAsState()
                val cardRetypeState by taskViewModel.cardRetypeExecution?.collectAsState()
                    ?: remember { mutableStateOf(null) }
                val mathState by taskViewModel.mathExecution?.collectAsState()
                    ?: remember { mutableStateOf(null) }
                val stepAwayState by taskViewModel.stepAwayState.collectAsState()
                val inactivityTimerState by taskViewModel.inactivityTimerState.collectAsState()

                var showDismissScreen by remember(inactivityTimerState.ttl) {
                    mutableStateOf(inactivityTimerState.ttl == 0L)
                }

                // Audio control functions
                fun stopVibration() {
                    vibrationJob?.cancel()
                    vibrationJob = null
                    vibrator?.cancel()
                }

                fun startVibration(intensity: Int) {
                    if (vibrator == null || !vibrator.hasVibrator() || intensity <= 0) return

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        if (ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.VIBRATE
                            ) != PackageManager.PERMISSION_GRANTED
                        ) {
                            return
                        }
                    }

                    stopVibration()

                    vibrationJob = coroutineScope.launch {
                        try {
                            val amplitude = intensity.coerceIn(1, 255)
                            val patterns = listOf(
                                longArrayOf(0, 1300, 1375, 400, 440, 560, 570, 420, 740),
                                longArrayOf(0, 900, 145, 500, 80, 240, 1400, 0, 0),
                                longArrayOf(0, 1300, 1445, 550, 300, 600, 600, 750, 880)
                            )
                            val pattern = patterns[Random.nextInt(patterns.size)]

                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                val amplitudes = IntArray(pattern.size) { index ->
                                    if (index % 2 == 0) 0 else amplitude
                                }
                                vibrator.vibrate(
                                    VibrationEffect.createWaveform(pattern, amplitudes, 0)
                                )
                            } else {
                                @Suppress("DEPRECATION")
                                vibrator.vibrate(pattern, 0)
                            }
                        } catch (e: Exception) {
                            Log.e("AlarmRinging", "Vibration failed", e)
                        }
                    }
                }

                fun stopAudio() {
                    audioJob?.cancel()
                    audioJob = null
                    audioPlayer.release()
                    stopVibration()
                }

                fun startAudio() {
                    stopAudio()
                    startVibration(vibro)

                    audioJob = coroutineScope.launch {
                        try {
                            if (sound.isEmpty()) {
                                audioPlayer.playFallbackResource(
                                    volume = volumePT,
                                    fadeInSeconds = fadeIn,
                                    useAlarmStream = true,
                                    loop = true
                                )
                            } else {
                                audioPlayer.playWithSettings(
                                    uri = sound,
                                    volume = volumePT,
                                    fadeInSeconds = fadeIn,
                                    useAlarmStream = true,
                                    loop = true
                                )
                            }
                        } catch (e: Exception) {
                            Log.e("AlarmRinging", "Audio playback failed", e)
                        }
                    }
                }

                // Auto-start audio
                LaunchedEffect(Unit) {
                    startAudio()
                }

                // Cleanup
                DisposableEffect(Unit) {
                    onDispose {
                        stopAudio()
                    }
                }

                val colorScheme = MaterialTheme.colorScheme


                val density = LocalDensity.current
                val imeBottom = WindowInsets.ime.getBottom(density)
                Column(modifier = Modifier.fillMaxSize() .systemBarsPadding()) {
                    Box(Modifier.fillMaxWidth().weight(1f)) {
                        ActiveAlarmScreenContent(
                            taskMask = tasksMask,
                            uncompletedTasksMask = taskViewModel.uncompletedTasksMask.collectAsState().value,
                            configState = configState,
                            cardRetypeExecutionUiState = cardRetypeState,
                            mathExecutionUiState = mathState,
                            stepAwayOverlayUiState = stepAwayState,
                            onEvent = taskViewModel::onEvent,
                            onSnooze = {
                                stopAudio()
                                navController.safePopBackStack()
                            },
                            onDismiss = {
                                taskViewModel.onEvent(TaskManagementEvent.InitInactivityTimer)
                                stopAudio()
                            },
                            onStartAudio = { startAudio() },
                            showDismissScreen = showDismissScreen,
                            alarmNote = "alarm label/note preview",
                            onLeave = {
                                stopAudio()
                                navController.safePopBackStack()
                            },
                            isSnoozeAvailable = snoozeCount,
                            isWakeUpCheckActive = false
                        )
                    }

                    // Exit button
                    Button(
                        onClick = {
                            stopAudio()
                            navController.safePopBackStack()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colorScheme.surfaceContainerLow,
                            contentColor = colorScheme.onSurface
                        ),
                        shape = RoundedCornerShape(13.dp)
                    ) {
                        Text(
                            text = "exit preview",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface.copy(0.8f),
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}