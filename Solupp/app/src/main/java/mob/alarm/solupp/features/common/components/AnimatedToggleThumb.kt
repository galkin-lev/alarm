package mob.alarm.solupp.features.common.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun AnimatedToggleThumb(
    isEnabled: Boolean,
    colorScheme: ColorScheme,
    modifier: Modifier = Modifier
) {
    // Toggle background animation
    val toggleBgColor by animateColorAsState(
        targetValue = if (isEnabled)
            colorScheme.primary.copy(alpha = 0.25f)
        else
            colorScheme.surfaceVariant.copy(alpha = 0.9f),
        animationSpec = tween(durationMillis = 300)
    )

    // Thumb color animation
    val thumbColor by animateColorAsState(
        targetValue = if (isEnabled)
            colorScheme.primary.copy(0.75f)
        else
            colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
        animationSpec = tween(durationMillis = 300)
    )

    val thumbBorderColor by animateColorAsState(
        targetValue = if (isEnabled)
            colorScheme.primary.copy(alpha = 0.5f)
        else
            colorScheme.outlineVariant.copy(alpha = 0.4f),
        animationSpec = tween(durationMillis = 300)
    )

    val dotColor by animateColorAsState(
        targetValue = if (isEnabled)
            colorScheme.onPrimary.copy(alpha = 0.7f)
        else
            colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
        animationSpec = tween(durationMillis = 300)
    )

    val headOffsetX by animateFloatAsState(
        targetValue = if (isEnabled) 30f else 3f,
        animationSpec = tween(durationMillis = 300)
    )

    Box(
        modifier = modifier
            .height(28.dp)
            .width(55.dp)
            .clip(CircleShape)
            .background(toggleBgColor)
            .animateContentSize()
    ) {
        // Thumb with animated position
        Box(
            modifier = Modifier
                .offset(
                    x = (headOffsetX).dp,
                    y = 3.dp
                )
                .size(22.dp)
                .clip(CircleShape)
                .background(thumbColor)
                .border(
                    width = 0.5.dp,
                    color = thumbBorderColor,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            // Small indicator dot with animated color
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
    }
}



