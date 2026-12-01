package mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.components.alarmTopRow

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun TextWithLines(
    text: String,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val textColor = remember { colorScheme.onSurfaceVariant.copy(0.7f) }

    val paddingHorizontal = 16.dp
    val paddingVertical = 5.dp

    // Cache paths - they only change if size changes
    val pathCache = remember {
        object {
            var topPath = Path()
            var bottomPath = Path()
            var lastWidth = 0f
            var lastHeight = 0f
        }
    }

    Box(
        modifier = modifier
            .wrapContentWidth()
            .drawBehind {
                val strokeWidth = 0.7.dp.toPx()
                val halfHeight = size.height / 2
                val cornerRadius = 3.dp.toPx()

                // Only rebuild if size changed
                if (pathCache.lastWidth != size.width || pathCache.lastHeight != size.height) {
                    pathCache.topPath = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(size.width - cornerRadius, 0f)
                        arcTo(
                            rect = Rect(
                                left = size.width - cornerRadius * 2,
                                top = 0f,
                                right = size.width,
                                bottom = cornerRadius * 2
                            ),
                            startAngleDegrees = -90f,
                            sweepAngleDegrees = 90f,
                            forceMoveTo = false
                        )
                        lineTo(size.width, halfHeight)
                    }

                    pathCache.bottomPath = Path().apply {
                        moveTo(size.width, halfHeight)
                        lineTo(size.width, size.height - cornerRadius)
                        arcTo(
                            rect = Rect(
                                left = size.width - cornerRadius * 2,
                                top = size.height - cornerRadius * 2,
                                right = size.width,
                                bottom = size.height
                            ),
                            startAngleDegrees = 0f,
                            sweepAngleDegrees = 90f,
                            forceMoveTo = false
                        )
                        lineTo(0f, size.height)
                    }

                    pathCache.lastWidth = size.width
                    pathCache.lastHeight = size.height
                }

                drawPath(
                    path = pathCache.topPath,
                    color = textColor,
                    style = Stroke(
                        width = strokeWidth,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                drawPath(
                    path = pathCache.bottomPath,
                    color = textColor,
                    style = Stroke(
                        width = strokeWidth,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
            .padding(
                horizontal = paddingHorizontal,
                vertical = paddingVertical
            )
    ) {
        // Animated content with smooth card-like transition
        AnimatedContent(
            targetState = text,
            transitionSpec = {
                // Smooth card slide effect
                ContentTransform(
                    targetContentEnter = slideInVertically(
                        initialOffsetY = { it / 3 }, // Subtle slide
                        animationSpec = tween(
                            durationMillis = 250,
                            easing = FastOutSlowInEasing
                        )
                    ) + fadeIn(
                        animationSpec = tween(
                            durationMillis = 200,
                            easing = FastOutSlowInEasing
                        )
                    ),
                    initialContentExit = slideOutVertically(
                        targetOffsetY = { -it / 3 },
                        animationSpec = tween(
                            durationMillis = 250,
                            easing = FastOutSlowInEasing
                        )
                    ) + fadeOut(
                        animationSpec = tween(
                            durationMillis = 200,
                            easing = FastOutSlowInEasing
                        )
                    )
                ) using SizeTransform(clip = false)
            },
            label = "time_text_animation"
        ) { currentText ->
            Text(
                text = currentText,
                color = textColor,
                fontSize = 13.sp
            )
        }
    }
}