package mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun FoldableFadeInEditor(
    fadeCurve: Float,
    onFadeCurveChange: (Float) -> Unit,
    gradientModifier: Modifier = Modifier
) {
    // Define the max value as a constant - change this to adjust the range
    val MAX_FADE_VALUE = 140f

    var localFadeCurve by remember { mutableStateOf(fadeCurve) }

    LaunchedEffect(fadeCurve) {
        localFadeCurve = fadeCurve
    }

    val colorScheme = MaterialTheme.colorScheme

    val surfaceColor = remember { colorScheme.surfaceVariant.copy(alpha = 0.15f) }
    val gridColor = remember { colorScheme.outline.copy(0.45f) }
    val outlineColor = remember { colorScheme.outline.copy(0.3f) }
    val graphBackground = remember { colorScheme.onTertiaryContainer.copy(0.05f) }

    val shadeColor = remember {
        colorScheme.primary.copy(0.1f)
    }
    val bgSelected = remember {
        colorScheme.onTertiaryContainer.copy(alpha = 0.04f)
    }

    val shape = remember { RoundedCornerShape(12.dp) }

    val settingsBorderModifier = remember(colorScheme) {
        Modifier
            .padding(horizontal = 2.5.dp)
            .border(0.7.dp, color = outlineColor, shape = shape)
            .padding(3.dp)
            .background(colorScheme.onTertiaryContainer.copy(alpha = 0.015f))
            .clip(shape)
            .fillMaxWidth()
    }

    var expanded by remember { mutableStateOf(false) }
    var changeFadeInToZero by remember { mutableStateOf(false) }

    // Disabled if value is 0f
    val fadeInEnabled by remember(localFadeCurve) {
        mutableStateOf(localFadeCurve > 0.75f)
    }

    fun onFadeInEnabledChange() {
        if (fadeInEnabled) {
            expanded = false
            changeFadeInToZero = true
        } else {
            onFadeCurveChange(70f) // Set to 70f when enabled
            changeFadeInToZero = false
        }
    }

    LaunchedEffect(changeFadeInToZero) {
        if (changeFadeInToZero) {
            delay(100)
            onFadeCurveChange(0f)
        }
    }

    // Animation specs to match
    val textFadeInSpec = tween<Float>(450)

    Column(
        modifier = settingsBorderModifier.then(gradientModifier),
        verticalArrangement = Arrangement.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    val shadeColor = shadeColor
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                shadeColor,
                                Color.Transparent,
                            ),
                            startY = 0f,
                            endY = size.height * 0.66f
                        ),
                        topLeft = Offset(0f, 0f),
                        size = Size(size.width, size.height)
                    )
                }
                .padding(horizontal = 13.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "fade in",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Box(
                    modifier = Modifier
                        .wrapContentWidth()
                        .height(24.dp)
                        .clip(shape)
                        .background(
                            if (fadeInEnabled) colorScheme.primary.copy(alpha = 0.15f)
                            else Color.Black.copy(0.15f)
                        )
                        .clickable { onFadeInEnabledChange() }
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (fadeInEnabled) {
                        Text(
                            text = "enabled",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.sp,
                            color = colorScheme.primary
                        )
                    } else {
                        Text(
                            text = "disabled",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(0.5f)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Animated visibility with matching animation specs
                AnimatedVisibility(
                    visible = fadeInEnabled,
                    enter = fadeIn(animationSpec = textFadeInSpec, initialAlpha = 0f),
                ) {
                    Text(
                        modifier = Modifier.padding(horizontal = 7.dp),
                        text = if(fadeInEnabled)"${localFadeCurve.toInt()}s" else "",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = colorScheme.onSurface
                    )
                }

                if (fadeInEnabled) {
                    IconButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = if (expanded)
                                Icons.Default.KeyboardArrowUp
                            else
                                Icons.Default.KeyboardArrowDown,
                            contentDescription = if (expanded) "Collapse" else "Expand",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = fadeInEnabled && expanded,
            enter = expandVertically(animationSpec = tween(450)) + fadeIn(
                animationSpec = tween(450),
                initialAlpha = 0f
            ),
            exit = shrinkVertically(animationSpec = tween(600)) + fadeOut(
                animationSpec = tween(200),
                targetAlpha = 0f
            ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(70.dp)
                    .clip(shape)
                    .background(graphBackground)
                    .padding(3.dp)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDrag = { change, _ ->
                                change.consume()
                                // Calculate percentage (0f to 1f) from drag position
                                val percentage = (change.position.x / size.width)
                                    .coerceIn(0f, 1f)
                                // Map to 0-MAX_FADE_VALUE range and round to 2 decimal places
                                val newValue = (percentage * MAX_FADE_VALUE * 100).roundToInt() / 100f
                                localFadeCurve = newValue
                            },
                            onDragEnd = {
                                onFadeCurveChange(localFadeCurve)
                            }
                        )
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val width = size.width
                    val height = size.height
                    val padding = 8.dp.toPx()
                    val graphWidth = width - padding * 2
                    val graphHeight = height - padding * 2

                    val startX = padding
                    val startY = height - padding
                    val endX = width - padding
                    val endY = padding

                    // Normalize the value for positioning (0 to 1 range)
                    val normalizedValue = (localFadeCurve / MAX_FADE_VALUE).coerceIn(0f, 1f)
                    val cornerX = startX + graphWidth * normalizedValue
                    val cornerY = endY

                    // Grid lines
                    // Vertical lines (every 20%)
                    for (i in 0..5) {
                        val x = startX + graphWidth * (i / 5f)
                        drawLine(
                            color = gridColor,
                            start = Offset(x, startY),
                            end = Offset(x, endY),
                            strokeWidth = 0.5.dp.toPx()
                        )
                    }

                    // Horizontal lines
                    for (i in 1..3) {
                        val y = startY - graphHeight * (i / 4f)
                        drawLine(
                            color = gridColor,
                            start = Offset(startX, y),
                            end = Offset(endX, y),
                            strokeWidth = 0.5.dp.toPx()
                        )
                    }

                    // Draw fade curve
                    val path = Path().apply {
                        moveTo(startX, startY)
                        lineTo(cornerX, cornerY)
                        lineTo(endX, cornerY)
                    }

                    // Glow effect
                    drawPath(
                        path = path,
                        color = shadeColor,
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                    )

                    drawPath(
                        path = path,
                        color = colorScheme.secondary.copy(0.7f),
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Draggable handle
                    drawCircle(
                        color = colorScheme.primary.copy(0.7f),
                        radius = 7.dp.toPx(),
                        center = Offset(cornerX, cornerY)
                    )
                }
            }
        }
    }
}