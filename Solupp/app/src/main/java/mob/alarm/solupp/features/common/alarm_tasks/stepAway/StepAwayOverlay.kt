package mob.alarm.solupp.features.common.alarm_tasks.stepAway
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.sin
import androidx.compose.ui.graphics.Path

@Composable
fun StepAwayOverlay(
    onReturn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme

    // Simple remember - that's it!
    val colors = remember(colorScheme) {
        ColorCache(
            background = colorScheme.background.copy(alpha = 0.8f),
            title = colorScheme.onSurface.copy(alpha = 0.94f),
            subtitle = colorScheme.onSurface.copy(alpha = 0.66f),
            hint = colorScheme.onSurface.copy(alpha = 0.5f)
        )
    }


    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { onReturn() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            HorizontalSlowWaves(waveColor = colorScheme.onSurface)

            Spacer(modifier = Modifier.height(27.dp))

            Text(
                text = "step away",
                fontSize = 27.5.sp,
                fontWeight = FontWeight.Medium,
                color = colors.title,
                letterSpacing = 4.sp
            )

            Spacer(modifier = Modifier.height(15.dp))

            Text(
                text = "timer paused",
                fontSize = 15.sp,
                color = colors.subtitle,
                lineHeight = 14.sp
            )

            Spacer(modifier = Modifier.height(50.dp))

            Text(
                text = "tap anywhere to resume",
                fontSize = 13.2.sp,
                color = colors.hint
            )
        }
    }
}

// Data class to hold cached colors
private data class ColorCache(
    val background: Color,
    val title: Color,
    val subtitle: Color,
    val hint: Color
)

@Composable
fun HorizontalSlowWaves(
    modifier: Modifier = Modifier,
    waveColor: Color = Color.White
) {
    val density = LocalDensity.current
    val infiniteTransition = rememberInfiniteTransition()

    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2 * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        )
    )

    // Cache pixel values as Float directly - no need for Dp intermediate
    val strokeWidthPx = remember(density) {
        2.dp.value * density.density  // Direct multiplication instead of toPx()
    }


    val waveSpacingPx = remember(density) {
        13.2.dp.value * density.density
    }
    val waveAmplitudePx = remember(density) {
        4.44.dp.value * density.density  // Noticeable but smooth 3.3
    }

    val waveFrequency = remember(density) {
        0.0444f / (density.density )  // Slow, sweeping waves 0.058
    }
    // Pre-compute wave frequency more efficiently

    val phaseShift = 12.5f

    // Cache colors with better memory efficiency
    val colors = remember(waveColor) {
        arrayOf(  // Using array instead of list for slightly better performance
            waveColor.copy(alpha = 0.5f),
            waveColor.copy(alpha = 0.7f),
            waveColor.copy(alpha = 0.9f)
        )
    }

    // Cache stroke style
    val strokeStyle = remember(strokeWidthPx) {
        Stroke(width = strokeWidthPx)
    }

    // Pre-compute dimensions
    val widthDp = 180.dp
    val heightDp = 50.dp

    Box(
        modifier = modifier
            .width(widthDp)
            .height(heightDp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val centerY = size.height / 2

            // Optimize step calculation
            val steps = maxOf(20, (width / 2f).toInt())  // pixelsPerStep is always 2f
            val stepSize = width / steps

            // Pre-calculate sine values once
            val sineValues = FloatArray(steps + 1) { index ->
                sin(index * stepSize * waveFrequency + phase)
            }

            // Cache wave amplitude and spacing for faster access
            val amp = waveAmplitudePx
            val spacing = waveSpacingPx

            for (i in 0..2) {
                val yOffset = (i - 1) * spacing
                val wavePhase = phase + i * phaseShift

                val path = Path()
                var xPos = 0f
                var y = centerY + yOffset + amp * sin(wavePhase)
                path.moveTo(xPos, y)

                var step = 1
                while (step <= steps) {
                    xPos += stepSize
                    y = centerY + yOffset + amp * sineValues[step]
                    path.lineTo(xPos, y)
                    step++
                }

                drawPath(
                    path = path,
                    color = colors[i],
                    style = strokeStyle
                )
            }
        }
    }
}

//AnimatedVisibility(
//visible = showStepAwayOverlay,
//enter = fadeIn(animationSpec = tween(300)) +
//scaleIn(initialScale = 0.95f, animationSpec = tween(300)),
//exit = fadeOut(animationSpec = tween(300)) +
//scaleOut(targetScale = 0.95f, animationSpec = tween(300))
//) {
//
//    StepAwayOverlay(onReturn = { showStepAwayOverlay = false })
//
//}
