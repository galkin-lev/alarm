package mob.alarm.solupp.features.alarm.alarm_active.screen.components

import android.util.Log
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mob.alarm.solupp.core.ui.theme.LocalSkipReroll
import mob.alarm.solupp.core.ui.theme.utils.noRippleClickable
import mob.alarm.solupp.features.common.alarm_tasks.TaskManagementEvent

@Composable
fun ActiveAlarmBackButton(
    showPauseBtn: Boolean,
    onBack: () -> Unit,
    onStepAway: () -> Unit,
    onLeave: () -> Unit,
    onSkipRerollIncrement: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme

    val currentPoints = LocalSkipReroll.current

    LaunchedEffect(currentPoints) {
        Log.d("askdfj", " current points: ${currentPoints}")
    }

//    val windowInsets = WindowInsets.navigationBars
//    val bottomPadding = (windowInsets.getBottom(
//        LocalDensity.current
//    )/6f).dp

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            modifier = Modifier
                .padding(start = 14.dp, end = 9.dp)
                .size(20.dp)
                .noRippleClickable(onBack),
            imageVector = Icons.Default.ArrowBackIosNew,
            tint = colorScheme.onBackground.copy(alpha = 0.5f),
            contentDescription = "go back"
        )

        Spacer(Modifier.weight(1f))



                Text(
                    text = currentPoints.toString(),
                    modifier = Modifier.padding(end=14.dp).noRippleClickable(onSkipRerollIncrement),
                    style = MaterialTheme.typography.bodyMedium,
                    textDecoration = TextDecoration.Underline,
                    color = colorScheme.onBackground.copy(0.32f),
                )



        Surface(
            shape = CircleShape,
            color = colorScheme.surfaceContainerLowest.copy(alpha = 0.56f),
            modifier = Modifier.padding(4.dp).clip(CircleShape).clickable(){ if(showPauseBtn) onStepAway() else onLeave() }
        ) {

            androidx.compose.animation.AnimatedContent(
                targetState = showPauseBtn,
                transitionSpec = { fadeIn() togetherWith fadeOut() }
            ) { flag ->
                Text(
                    text = if(flag) "pause" else "leave",
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                    fontSize = 14.sp,
//                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onBackground.copy(0.35f)
                )

            }
        }

    }
}