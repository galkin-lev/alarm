package mob.alarm.solupp.features.alarm.alarm_active.screen.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.with
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import mob.alarm.solupp.features.common.edit_alarm.presentation.taskManagement.opacityWithLimit


@OptIn(ExperimentalAnimationApi::class)
@Composable
fun ActiveAlarmDarkOverlay(
    showDismissOverlay: Boolean,
    opacity: Float,
    colorScheme: ColorScheme,
    modifier: Modifier = Modifier,
) {

    val bottomVertGradBrush = remember {
        Brush.verticalGradient(
            listOf(
                Color.Transparent,
                Color.Black.copy(alpha = 0.5f),
                Color.Black.copy(alpha = 0.8f),
            )
        )
    }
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

    val overlayOpacity = opacity.opacityWithLimit(0.5f)




    AnimatedContent(
        targetState = !showDismissOverlay,
        transitionSpec = {
            fadeIn(animationSpec = tween(300)) with
                    fadeOut(animationSpec = tween(300))
        }
    ) { showTaskScreen ->
        if (showTaskScreen) {
            // + dark overlay
            Box(
                modifier = modifier
                    .background(colorScheme.surface.copy(alpha = overlayOpacity))
            )



        } else {

            Column(
                modifier = modifier ,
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
        }

    }
}