package mob.alarm.solupp.features.alarm.alarm_active.screen.components

import android.content.Context
import android.graphics.Point
import android.net.Uri
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import coil3.compose.AsyncImage
import mob.alarm.solupp.core.ui.theme.LocalSurfaceOpacity
import mob.alarm.solupp.features.alarm.alarm_active.screen.opacityWithLimit
import mob.alarm.solupp.features.common.alarm_tasks.CardRetypeExecutionUiState
import mob.alarm.solupp.features.common.alarm_tasks.MathExecutionUiState
import mob.alarm.solupp.features.common.alarm_tasks.TaskManagementEvent
import mob.alarm.solupp.features.common.alarm_tasks.TasksConfigUiState
import mob.alarm.solupp.features.common.alarm_tasks.stepAway.TaskExecutionContent
import java.io.File
import java.time.LocalTime

@Composable
fun TaskScreen(
    taskMask: Int,
    uncompletedTasksMask: Int,
    configState: TasksConfigUiState,
    cardRetypeExecutionUiState: CardRetypeExecutionUiState?,
    mathExecutionUiState: MathExecutionUiState?,
    onEvent: (TaskManagementEvent) -> Unit,
    onShowDismissOverlay: () -> Unit,
    onStepAway: () -> Unit,
    stepAwayTimeRemaining: Int,
    alarmBackgroundImageUrl: String,
    modifier: Modifier = Modifier,

    onLeave: () -> Unit

) {
    val colorScheme = MaterialTheme.colorScheme
    val surfaceOpacity = LocalSurfaceOpacity.current
    val context = LocalContext.current

    // Calculate counters
    val tasksCompleted = (taskMask xor uncompletedTasksMask).countOneBits()
    val tasksForCompletion = taskMask.countOneBits()

    var inProgress by remember(tasksCompleted) { mutableStateOf( tasksCompleted != tasksForCompletion) }

    val timeOfDay =    getTimeOfDayText(LocalTime.now().hour)


    Box(modifier){

        if (alarmBackgroundImageUrl.isNotEmpty() && surfaceOpacity<0.95) {
            val file = remember(alarmBackgroundImageUrl) { File(context.filesDir, alarmBackgroundImageUrl) }
            if (file.exists()) {
                AsyncImage(
                    model = Uri.fromFile(file),
                    contentDescription = "Background",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
        }
        Box(
            modifier = modifier
                .background(colorScheme.surface.copy(alpha = surfaceOpacity.opacityWithLimit(0.5f)))
        )


        val context = LocalContext.current
        val density = LocalDensity.current

        // This ALWAYS works - gets the actual navigation bar height from system resources

        Column(
            modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {

            Spacer(Modifier.height(20.dp))
            // Header - using Material Theme colors
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 40.dp, bottom = 8.dp, start = 10.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = "${timeOfDay}\ntasks",
                    color = colorScheme.onBackground.copy(alpha = 0.85f),
                    fontSize = 23.sp,
                    textAlign = TextAlign.Start,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                )

//
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {


                    Text(
                        text = "$tasksCompleted/${tasksForCompletion}",
                        color = colorScheme.onBackground.copy(alpha = 0.6f),
                        fontSize = 12.5.sp,
                        textAlign = TextAlign.End,
                        modifier = Modifier
                            .padding(bottom = 5.dp, top = 4.dp)
                            .fillMaxWidth(0.76f)
                    )

                    LinearProgressIndicator(
                        progress = tasksCompleted.toFloat() / tasksForCompletion,
                        modifier = Modifier
                            .fillMaxWidth(0.8f)
                            .padding(start = 10.dp)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = colorScheme.primary,
                        trackColor = colorScheme.surfaceVariant
                    )

                }


            }


            Spacer(modifier = Modifier.height(20.dp))


//            Column(
//                modifier = Modifier
//                    .weight(1f)
//                    .fillMaxWidth(),
//                verticalArrangement = Arrangement.spacedBy(15.dp),
//            ) {
                TaskExecutionContent(
                    selectedBitmask = 0b11111111,
                    uncompletedTasksMask = uncompletedTasksMask,
                    configState = configState,
                    mathState = mathExecutionUiState,
                    cardRetypeState = cardRetypeExecutionUiState,
                    onEvent = onEvent,
                    modifier = Modifier.weight(1f).fillMaxWidth(),

                    onLeave = onLeave
                )

//            }

            Spacer(modifier = Modifier.height(12.dp))

            // Bottom bar with mode switcher
            ActiveAlarmBackButton(
                onBack =                     onShowDismissOverlay,
                onStepAway = { onEvent(TaskManagementEvent.StartStepAway) },
                onSkipRerollIncrement = { onEvent(TaskManagementEvent.SkipRerollRandomIncrement) },
                showPauseBtn = inProgress,
                onLeave = onLeave,
            )


        }

    }



}

fun getTimeOfDayText(hour: Int): String {
//    val hour = LocalTime.now().hour

    return when (hour) {
        in 3..11 -> "morning"
        in 12..16 -> "afternoon"
        in 17..21 -> "evening"
        else -> "night" // 22,23,0,1,2
    }
}
