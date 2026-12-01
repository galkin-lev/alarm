package mob.alarm.solupp.features.alarm.alarm_active.screen.components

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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.with
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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
import mob.alarm.solupp.features.alarm.alarm_active.ActiveAlarmEvent
import mob.alarm.solupp.features.alarm.alarm_active.screen.components.AlarmNoteCard
import mob.alarm.solupp.features.alarm.alarm_active.screen.components.TaskScreen
import mob.alarm.solupp.features.common.alarm_tasks.CardRetypeExecutionUiState
import mob.alarm.solupp.features.common.alarm_tasks.MathExecutionUiState
import mob.alarm.solupp.features.common.alarm_tasks.StepAwayOverlayUiState
import mob.alarm.solupp.features.common.alarm_tasks.TaskManagementViewModel
import mob.alarm.solupp.features.common.alarm_tasks.TasksConfigUiState
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf




@Composable
fun TaskCompletionOverlay(
    isWakeUpCheckEnabled: Boolean,
    onLeave: () -> Unit
) {
    val completionPhrases = listOf(
        "Finished",
        "No pending tasks",
        "All taken care of",
        "Nothing left to do",
        "Done",
        "Nothing remaining"
    )

    val randomPhrase = remember { completionPhrases.random() }

    var showPhrase by remember { mutableStateOf(false) }
    var showWakeUpText by remember { mutableStateOf(false) }
    var shouldLeave by remember { mutableStateOf(false) }

    val colorScheme = MaterialTheme.colorScheme

    LaunchedEffect(Unit) {
        // 1. Show overlay
        delay(300)

        // 2. Show completion phrase
        showPhrase = true

        // 3. If wake up check is enabled, show second text after delay
        if (isWakeUpCheckEnabled) {
            delay(1000) // Show first text for 1s
            showWakeUpText = true
            delay(1200) // Show both for 1.2s
        } else {
            delay(1200) // Show phrase for 1.2s
        }

        // 4. Trigger leave
        shouldLeave = true
        delay(400)
        onLeave()
    }

    AnimatedVisibility(
        visible = shouldLeave,
        enter = fadeIn(tween(600)) + scaleIn(
            initialScale = 0.95f,
            animationSpec = tween(300)
        ),
        exit = fadeOut(tween(300))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colorScheme.background.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp, vertical = 48.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Main completion phrase - bigger and bolder
                AnimatedVisibility(
                    visible = showPhrase,
                    enter = fadeIn(tween(500))
                ) {
                    Text(
                        text = randomPhrase,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 32.sp
                        ),
                        color = colorScheme.onBackground,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }

                // Wake up check text - positioned below
                if (isWakeUpCheckEnabled) {
                    Spacer(modifier = Modifier.height(24.dp))

                    AnimatedVisibility(
                        visible = showWakeUpText,
                        enter = fadeIn(tween(500))
                    ) {
                        Text(
                            text = "Wake up check due",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = 24.sp
                            ),
                            color = colorScheme.onBackground.copy(alpha = 0.8f),
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}