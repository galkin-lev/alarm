package mob.alarm.solupp.features.alarm.alarm_active.screen

import android.annotation.SuppressLint
import android.net.Uri
import android.util.Log
import android.view.ViewTreeObserver
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.with
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay
import mob.alarm.solupp.core.ui.theme.LocalAlarmBackgroundImage
import mob.alarm.solupp.core.ui.theme.isDarkTheme
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import androidx.compose.ui.platform.LocalLocale
import mob.alarm.solupp.core.ui.theme.LocalIsDark
import mob.alarm.solupp.core.ui.theme.LocalSurfaceOpacity
import mob.alarm.solupp.features.alarm.alarm_active.ActiveAlarmViewModel
import mob.alarm.solupp.features.common.alarm_tasks.TaskManagementEvent
import mob.alarm.solupp.features.common.alarm_tasks.stepAway.StepAwayOverlay
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mob.alarm.solupp.core.navigation.koinScopedViewModel
import mob.alarm.solupp.features.alarm.alarm_active.ActiveAlarmEvent
import mob.alarm.solupp.features.alarm.alarm_active.screen.components.AlarmNoteCard
import mob.alarm.solupp.features.alarm.alarm_active.screen.components.TaskCompletionOverlay
import mob.alarm.solupp.features.alarm.alarm_active.screen.components.TaskScreen
import mob.alarm.solupp.features.common.alarm_tasks.CardRetypeExecutionUiState
import mob.alarm.solupp.features.common.alarm_tasks.MathExecutionUiState
import mob.alarm.solupp.features.common.alarm_tasks.StepAwayOverlayUiState
import mob.alarm.solupp.features.common.alarm_tasks.TaskManagementViewModel
import mob.alarm.solupp.features.common.alarm_tasks.TasksConfigUiState
import mob.alarm.solupp.features.common.alarm_tasks.data.TaskId
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf


@OptIn(ExperimentalAnimationApi::class)
@Composable
fun ActiveAlarmScreen(
    activeAlarmViewmodel: ActiveAlarmViewModel
) {
    val activeAlarmUiState = activeAlarmViewmodel.uiState.collectAsStateWithLifecycle()
    val uiState = activeAlarmUiState.value

    // ✅ Simple if-else for loading states
    if (uiState.isLoading || uiState.alarm == null) {
        // Loading State
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {

//                CircularProgressIndicator()

        }
    } else {

        key(uiState.alarm?.id) {
            // ✅ Content State - alarm is loaded
            val alarm = uiState.alarm!!
            val taskMask = alarm.tasks

            Log.d("tasks mask", "${TaskId.fromBitmaskToList(taskMask)}")

            val taskViewModel: TaskManagementViewModel = koinViewModel(
//                key = "task_vm_${alarm.id}",
                parameters = { parametersOf(taskMask, true) }
            )
            val taskManagementUiState =
                taskViewModel.uncompletedTasksMask.collectAsStateWithLifecycle()

            val configState by taskViewModel.configState.collectAsState()
            val cardRetypeStateFlow = taskViewModel.cardRetypeExecution
            val cardRetypeState by cardRetypeStateFlow?.collectAsState() ?: remember {
                mutableStateOf(null)
            }
            val mathStateFlow = taskViewModel.mathExecution
            val mathState by mathStateFlow?.collectAsState() ?: remember {
                mutableStateOf(null)
            }

            val stepAwayState by taskViewModel.stepAwayState.collectAsState()
            val inactivityTimerState by taskViewModel.inactivityTimerState.collectAsState()

            Log.d("taskmask", "${taskMask}")
            var showDismissScreen by remember(inactivityTimerState.ttl) {
                mutableStateOf(
                    inactivityTimerState.ttl == 0L
                )
            }

            val isSnoozeAvailable by remember {
                derivedStateOf {
                    activeAlarmViewmodel.canSnooze(
                        uiState.snoozeCount,
                        alarm.snoozeCount
                    )
                }
            }

            // ✅ Start audio after alarm is loaded
            LaunchedEffect(alarm.id, uiState.isDismissed) {
                if (!uiState.isDismissed) {
                    activeAlarmViewmodel.onEvent(ActiveAlarmEvent.StartAudio)
                }
            }

            ActiveAlarmScreenContent(
                taskMask = taskMask,
                uncompletedTasksMask = taskManagementUiState.value,
                configState = configState,
                cardRetypeExecutionUiState = cardRetypeState,
                mathExecutionUiState = mathState,
                stepAwayOverlayUiState = stepAwayState,
                alarmNote = alarm.label ?: "",
                isSnoozeAvailable = isSnoozeAvailable,
                onEvent = taskViewModel::onEvent,
                onSnooze = { activeAlarmViewmodel.onEvent(ActiveAlarmEvent.Snooze) },
                onDismiss = {
                    taskViewModel.onEvent(TaskManagementEvent.InitInactivityTimer)
                    activeAlarmViewmodel.onEvent(ActiveAlarmEvent.StopAudio)
                },
                onStartAudio = { activeAlarmViewmodel.onEvent(ActiveAlarmEvent.StartAudio) },
                showDismissScreen = showDismissScreen,
                isWakeUpCheckActive = alarm.wakeUpCheck != 0,
                onLeave = { activeAlarmViewmodel.onEvent(ActiveAlarmEvent.FinishActivity) }
            )
        }
    }
}

@SuppressLint("ClickableViewAccessibility")
@OptIn(ExperimentalAnimationApi::class)
@Composable
fun ActiveAlarmScreenContent(
    taskMask: Int,
    uncompletedTasksMask: Int,
    configState: TasksConfigUiState,
    cardRetypeExecutionUiState: CardRetypeExecutionUiState?,
    mathExecutionUiState: MathExecutionUiState?,
    stepAwayOverlayUiState: StepAwayOverlayUiState,

    alarmNote: String,

    isSnoozeAvailable: Boolean,
    isWakeUpCheckActive: Boolean,

    onEvent: (TaskManagementEvent) -> Unit,
    onSnooze: () -> Unit,
    onDismiss: () -> Unit,
    onStartAudio: () -> Unit,

    onLeave: () -> Unit,

    showDismissScreen: Boolean
) {
    //theme
    val colorScheme = MaterialTheme.colorScheme
    val isDark = LocalIsDark.current
    val surfaceOpacity = LocalSurfaceOpacity.current
    val bottomVertGradBrush = remember {
        Brush.verticalGradient(
            listOf(
                Color.Transparent,
                Color.Black.copy(alpha = 0.5f),
                Color.Black.copy(alpha = 0.8f),
            )
        )
    }

    val hasAvailableTasks = remember(taskMask) { taskMask != 0 }

    val topVertGradBrush = remember {
        Brush.verticalGradient(
            listOf(
                Color.Black.copy(alpha = 0.8f),
                Color.Black.copy(alpha = 0.7f),
                Color.Black.copy(alpha = 0.3f),
                Color.Transparent
            )
        )
    }


    val view = LocalView.current
    DisposableEffect(Unit) {
        val windowInsetsController = ViewCompat.getWindowInsetsController(view)
        // Set status bar to transparent
        (view.context as? ComponentActivity)?.window?.let { window ->
            window.statusBarColor = android.graphics.Color.TRANSPARENT
        }
        windowInsetsController?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        onDispose {
            // Clean up
        }
    } // Make status bar transparent


    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // flags
    var showDismissOverlay by rememberSaveable { mutableStateOf(true) } // dismiss screen (time dismiss snooze)
    var shouldLeave by rememberSaveable { mutableStateOf(false) }

    var showStepAwayOverlay by remember { mutableStateOf(false) }

    LaunchedEffect(showDismissScreen) {
        if (showDismissScreen) {
            onStartAudio()
            showDismissOverlay = true
        }
    }


    // inactivity timer
    var inactivityTimer by remember { mutableStateOf(0) }
    var isPhoneMoving by remember { mutableStateOf(false) }
    var lastActivityTime by remember { mutableStateOf(System.currentTimeMillis()) }
    val inactivityTimeout = 60_000L // 1 minute

    var currentTime by remember { mutableStateOf(System.currentTimeMillis()) }

    // counters
    val tasksCompleted = (taskMask xor uncompletedTasksMask).countOneBits()
    val tasksForCompletion = taskMask.countOneBits()

    val alarmBackgroundImageUrl = LocalAlarmBackgroundImage.current
    var isImageLoaded by remember { mutableStateOf(false) }
    val imageAlpha by animateFloatAsState(
        targetValue = if (isImageLoaded) 1f else 0f,
        animationSpec = tween(
            durationMillis = 400,
            easing = FastOutSlowInEasing
        ),
        label = "image_alpha"
    )
    BackHandler() {
        if (!showDismissOverlay) {
            showDismissOverlay = true
        }
    }


    ////////////////////===========================
    // CONTENT ===================================
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.surfaceVariant)
    ) {


        if (alarmBackgroundImageUrl.isNotEmpty() && surfaceOpacity < 0.95) {
            val file = remember(alarmBackgroundImageUrl) {
                File(
                    context.filesDir,
                    alarmBackgroundImageUrl
                )
            }
            if (file.exists()) {
                AsyncImage(
                    model = Uri.fromFile(file),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(imageAlpha),
                    contentScale = ContentScale.Crop,
                    onSuccess = { isImageLoaded = true },
                    onError = { isImageLoaded = true },
                    placeholder = ColorPainter(colorScheme.surfaceVariant)
                )
            }
        } else {
            // Fallback if file doesn't exist
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            )
        }



        if (hasAvailableTasks || !shouldLeave) {
            TaskScreen(
                taskMask = taskMask,
                uncompletedTasksMask = uncompletedTasksMask,
                configState = configState,
                cardRetypeExecutionUiState = cardRetypeExecutionUiState,
                mathExecutionUiState = mathExecutionUiState,
                onEvent = onEvent,
                onShowDismissOverlay = { showDismissOverlay = true },
                onStepAway = { onEvent(TaskManagementEvent.StartStepAway) },
                stepAwayTimeRemaining = 0,
                modifier = Modifier.fillMaxSize(),
                alarmBackgroundImageUrl = alarmBackgroundImageUrl,

                onLeave = { shouldLeave = true}
            )

        }


        // Animated transition between screens
        AnimatedContent(
            targetState = !showDismissOverlay,
            transitionSpec = {
                fadeIn(animationSpec = tween(800)) with
                        fadeOut(animationSpec = tween(300)) using
                        SizeTransform(clip = false)
            },
            contentKey = { it }
        ) { showTaskScreen ->
            if (showTaskScreen) {
                Box(Modifier.fillMaxSize()) {

                }
            } else {
                /** ==================== Background Image - top level ========================== **/


                /** ==================== Alarm Screen ========================== **/

                Box(
                    Modifier
                        .fillMaxSize()
                        .background(colorScheme.surfaceVariant)
                )

                // Background Image with fade-in
                if (alarmBackgroundImageUrl.isNotEmpty() && surfaceOpacity < 0.95) {
                    val file = remember(alarmBackgroundImageUrl) {
                        File(
                            context.filesDir,
                            alarmBackgroundImageUrl
                        )
                    }
                    if (file.exists()) {
                        AsyncImage(
                            model = Uri.fromFile(file),
                            contentDescription = null,
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(imageAlpha),
                            contentScale = ContentScale.Crop,
                            onSuccess = { isImageLoaded = true },
                            onError = { isImageLoaded = true },
                        )
                    }
                }

                // Gradient overlays
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(500.dp)
                            .background(brush = topVertGradBrush)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                            .background(brush = bottomVertGradBrush)
                    )
                }



                LaunchedEffect(Unit) {
                    while (true) {
                        currentTime = System.currentTimeMillis()
                        val msInMinute = currentTime % 60_000
                        val delayMs = 60_000 - msInMinute
                        delay(delayMs)
                    }
                }

                val calendar = remember(currentTime) {
                    Calendar.getInstance().apply { timeInMillis = currentTime }
                }

                val dateFormat =
                    SimpleDateFormat("MMM dd\u2003EEE", LocalLocale.current.platformLocale)
                val dateString = dateFormat.format(calendar.time)
                val hours = calendar.get(Calendar.HOUR_OF_DAY)
                val minutes = calendar.get(Calendar.MINUTE)

                val buttonTextColor = if (isDarkTheme())
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                else
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)

                // Main content - with top padding for status bar
                Column(
                    modifier = Modifier
                        .fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.weight(1f))

                    Column(
                        modifier = Modifier,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = dateString,
                            fontSize = 17.9.sp,
                            color = Color.White.copy(alpha = 0.9f),
                            letterSpacing = 1.82.sp,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = String.format("%02d", hours),
                            fontSize = 110.8.sp,
                            fontWeight = FontWeight.Light,
                            letterSpacing = 16.sp,
                            color = Color.White.copy(alpha = 0.83f),
                        )
                        Text(
                            text = String.format("%02d", minutes),
                            fontSize = 110.8.sp,
                            fontWeight = FontWeight.Light,
                            letterSpacing = 16.sp,
                            color = Color.White.copy(alpha = 0.83f),
                        )
                    }

                    if (alarmNote.isNotEmpty()) {
                        Box(Modifier.weight(2.2f), contentAlignment = Alignment.TopCenter) {

                            AlarmNoteCard(
                                modifier = Modifier
                                    .fillMaxWidth(0.86f)
                                    .padding(top = 35.dp),
                                noteText = alarmNote, colorScheme = colorScheme
                            )
                        }
                    } else {

                        Spacer(Modifier.weight(2.1f))
                    }

                    // Buttons
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Button(
                            modifier = Modifier
                                .fillMaxWidth(0.85f)
                                .heightIn(min = 70.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colorScheme.secondaryContainer.copy(alpha = 0.9f),
                                contentColor = Color.White
                            ),
                            border = BorderStroke(
                                1.dp,
                                colorScheme.onTertiaryContainer.copy(alpha = 0.12f)
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                            onClick = {
                                if (taskMask != 0) { onDismiss() ; showDismissOverlay = false }
                                else {
                                    shouldLeave = true
                                }



                            }
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "dismiss alarm",
                                    color = if (isDark) Color.White.copy(alpha = 0.77f) else colorScheme.onTertiary,
                                    textAlign = TextAlign.Center,
                                    fontSize = 16.sp,
                                    fontWeight = if (isDark) FontWeight.Bold else FontWeight.ExtraBold,
                                    letterSpacing = 0.5.sp
                                )

                                if (hasAvailableTasks) {
                                    Text(
                                        text = "open selected tasks",
                                        color = if (isDark) Color.White.copy(alpha = 0.55f) else Color.White,
                                        textAlign = TextAlign.Center,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }



                        val showSnooze = remember { isSnoozeAvailable}
                        if (showSnooze) {
                            Spacer(Modifier.height(12.dp))

                            OutlinedButton(
                                modifier = Modifier
                                    .fillMaxWidth(0.7f)
                                    .heightIn(54.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color.White.copy(alpha = 0.1f),
                                    contentColor = Color.White
                                ),
                                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.4f)),
                                onClick = onSnooze
                            ) {
                                Text(
                                    text = "snooze",
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                        }
                        // Secondary button - Dismiss
                    }


                    Spacer(Modifier.weight(0.5f))

                }
            }


            /** ==================== Step Away Overlay ========================== **/
            AnimatedVisibility(
                visible = stepAwayOverlayUiState.isActive,
                enter = fadeIn(animationSpec = tween(300)) +
                        scaleIn(initialScale = 0.95f, animationSpec = tween(300)),
                exit = fadeOut(animationSpec = tween(300)) +
                        scaleOut(targetScale = 0.95f, animationSpec = tween(300))
            ) {
                StepAwayOverlay(onReturn = { onEvent(TaskManagementEvent.StopStepAway) })
            }

            /** ==================== Custom Status Bar Overlay ========================== **/


        }


        AnimatedVisibility(
            visible = shouldLeave,
            enter = fadeIn(tween(600)) + scaleIn(
                initialScale = 0.95f,
                animationSpec = tween(300)
            ),
            exit = fadeOut(tween(300))
//                    + scaleOut(targetScale = 0.95f, animationSpec = tween(600))
        ) {

            var showWakeUpCheckText by remember { mutableStateOf(false) }
            Box(Modifier
                .fillMaxSize()
                .background(colorScheme.background.copy(0.5f)), contentAlignment = Alignment.Center){



                AnimatedVisibility(
                    visible = showWakeUpCheckText,
                    enter = fadeIn(tween(666)),
                    exit = fadeOut(tween(1500))
//                    + scaleOut(targetScale = 0.95f, animationSpec = tween(600))
                ) {
                Text(
                    "wake up check due",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colorScheme.inverseSurface.copy(0.8f),
//                                                textAlign = TextAlign.Center,
                )
                }


            }


            LaunchedEffect(Unit){
                delay(450)

               if(isWakeUpCheckActive){
                   showWakeUpCheckText = true
                   delay(1500)
                   showWakeUpCheckText = false
                   delay(300)
               }else{
                   delay(100)
               }

                onLeave()
            }

        }


    }
}


@Composable
fun rememberCurrentTimeState(): State<String> {
    val currentTime = remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        while (true) {
            val calendar = Calendar.getInstance()
            val hours = calendar.get(Calendar.HOUR_OF_DAY)
            val minutes = calendar.get(Calendar.MINUTE)
            currentTime.value = String.format("%02d:%02d", hours, minutes)
            delay(1000)
        }
    }
    return currentTime
}

@Composable
fun rememberCurrentDate(): State<String> {
    val currentDate = remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        while (true) {
            val calendar = Calendar.getInstance()
            val dateFormat = SimpleDateFormat("MMMM dd, EEEE", Locale.getDefault())
            currentDate.value = dateFormat.format(calendar.time)
            delay(1000)
        }
    }
    return currentDate
}


@Composable
fun WindowScaleTracker() {
    val view = LocalView.current
    var isWindowShrinking by remember { mutableStateOf(false) }

    DisposableEffect(view) {
        val listener = ViewTreeObserver.OnDrawListener {
            // Check the current width/height of the view
            if (view.width > 0 && view.height > 0) {
                Log.d("view has changed", "kasdkf")
                // Compare against a stored full size using ViewConfiguration or saved state
                // If view.width < previousWidth, trigger your logic
            }
        }
        view.viewTreeObserver.addOnDrawListener(listener)

        onDispose {
            view.viewTreeObserver.removeOnDrawListener(listener)
        }
    }
}