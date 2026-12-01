package mob.alarm.solupp.core.ui.theme.utils

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun TextWithFadeOutClip(
    modifier: Modifier = Modifier,
    fadeWidth: Dp = 75.dp,
    fadeColor: Color,
    fadeStartProgress: Float = 0.7f,
    content: @Composable () -> Unit
) {
    val scrollState = rememberScrollState()

    val fadeAlpha by remember(scrollState.value, scrollState.maxValue) {
        derivedStateOf {
            if (scrollState.maxValue <= 0) {
                1f
            } else {
                val progress = scrollState.value.toFloat() / scrollState.maxValue.toFloat()
                when {
                    progress < fadeStartProgress -> 1f
                    progress >= 1f -> 0f
                    else -> 1f - ((progress - fadeStartProgress) / (1f - fadeStartProgress))
                }
            }
        }
    }

    Box(
        modifier = modifier.height(IntrinsicSize.Min)
    ) {
        // Scrollable content
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
        ) {
            content()
        }

        // Fade overlay
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(fadeWidth)
                .fillMaxHeight().clip(RoundedCornerShape(9.dp))
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            fadeColor.copy(alpha = (0.5f * fadeAlpha))
                        )
                    )
                )
        )
    }
}