package mob.alarm.solupp.features.common.alarm_tasks.openApp.components

import android.util.Log
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import mob.alarm.solupp.core.ui.theme.LocalSurfaceOpacity
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeToCancelSlider(
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean,
    holdDuration: Int , // Duration in seconds

    onHoldStart: () -> Unit,
    onHoldFinish: () -> Unit
) {

    val colorScheme = MaterialTheme.colorScheme
    // Phase states
    var holdProgress by remember { mutableStateOf(0f) }
    var dragProgress by remember { mutableStateOf(0f) }
    var phase by remember { mutableStateOf(0) } // 0 = hold, 1 = drag, 2 = cancel
    var initialHoldSide by remember { mutableStateOf(0) }
    var holdJob by remember { mutableStateOf<Job?>(null) }
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val requiredHoldDuration = (holdDuration * 1000).toLong() // Convert seconds to milliseconds
    var startDragX by remember { mutableStateOf(0f) }

    // Animation state for text fade-in
    var isDragTextVisible by remember { mutableStateOf(false) }

    val textAlpha by animateFloatAsState(
        targetValue = if (isDragTextVisible && phase == 1) 1f else 0f,
        animationSpec = tween(durationMillis = 300),
        label = "text_fade"
    )

    val requiredDragDistance = with(LocalDensity.current) { 190.dp.toPx() }

    val surfaceOpacity = LocalSurfaceOpacity.current

    var isHolding by remember { mutableStateOf(false) }

    Column(horizontalAlignment = Alignment.End) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(70.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    if (!isActive) {
                        colorScheme.surfaceContainerHighest.copy(alpha = 0.3f * surfaceOpacity)
                    } else {
                        // Use surface container with very subtle contrast
                        colorScheme.surfaceContainer.copy(alpha = 0.5f * surfaceOpacity)
                    }
                )
                .border(
                    width = 1.dp,
                    color = when {
                        !isActive -> colorScheme.outline.copy(alpha = 0.15f)
                        else -> colorScheme.outline.copy(alpha = 0.1f)
                    },
                    shape = RoundedCornerShape(14.dp)
                )
                .pointerInput(Unit) {
                    if (!isActive) {
//                        return@pointerInput
                    }

                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val down = event.changes.firstOrNull() ?: continue

                            if (phase == 0 && down.pressed) {
                                // Call onHoldStart when user touches

                                onHoldStart() // TODO starts and finishes on complete

                                initialHoldSide = if (down.position.x > size.width / 2) 1 else -1

                                holdJob = coroutineScope.launch {
                                    val startTime = System.currentTimeMillis()
                                    val durationMs = requiredHoldDuration
                                    while (System.currentTimeMillis() - startTime < durationMs) {
                                        val elapsed = System.currentTimeMillis() - startTime
                                        holdProgress = elapsed.toFloat() / durationMs.toFloat()
                                        delay(16)
                                    }
                                    holdProgress = 1f
                                    phase = 1
                                    startDragX = down.position.x
                                    isDragTextVisible = true // Trigger fade-in animation
                                    haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                                    holdJob = null
                                }

                                var dragStarted = false

                                while (true) {
                                    val dragEvent = awaitPointerEvent()
                                    val change = dragEvent.changes.firstOrNull() ?: break

                                    if (!change.pressed) {
                                        holdJob?.cancel()
                                        if (phase == 0) {
                                            holdProgress = 0f
                                            // Call onHoldFinish when user releases before hold completes
                                            onHoldFinish()
                                        } else if (phase == 1) {
                                            phase = 0
                                            holdProgress = 0f
                                            dragProgress = 0f
                                            isDragTextVisible = false // Hide text on cancel
                                            // Call onHoldFinish when user releases during drag
                                            onHoldFinish()
                                        }
                                        break
                                    }

                                    if (phase == 1 && !dragStarted) {
                                        dragStarted = true
                                        startDragX = change.position.x
                                    }

                                    if (phase == 1 && dragStarted) {
                                        val currentX = change.position.x
                                        val dragDistance = when (initialHoldSide) {
                                            1 -> startDragX - currentX
                                            -1 -> currentX - startDragX
                                            else -> 0f
                                        }

                                        dragProgress =
                                            (dragDistance / requiredDragDistance).coerceIn(0f, 1f)

                                        if (dragProgress >= 1f) {
                                            haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                                            holdJob?.cancel()


                                            coroutineScope.launch {
                                                delay(111)
                                                onComplete()
                                                phase = 0
                                                holdProgress = 0f
                                                dragProgress = 0f
                                                initialHoldSide = 0
                                                isDragTextVisible = false
                                            }

                                            break
                                        }
                                    }

                                    change.consume()
                                }
                            }
                        }
                    }
                }
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = when {
                        !isActive -> "not bright enough"
                        phase == 1 -> when (initialHoldSide) {
                            1 -> "← drag left ←"
                            -1 -> "→ drag right →"
                            else -> "drag"
                        }
                        else -> "hold to activate"
                    },
                    fontSize = 14.sp,
                    fontWeight = when {
                        !isActive -> FontWeight.Light
                        else -> FontWeight.Normal
                    },
                    color = when {
                        !isActive -> colorScheme.onSurface.copy(alpha = 0.3f)
                        phase == 1 -> colorScheme.onSurface.copy(alpha = 0.5f * textAlpha)
                        else -> colorScheme.onSurface.copy(alpha = 0.35f)
                    },
                    modifier = Modifier.graphicsLayer {
                        alpha = when {
                            !isActive -> 1f
                            phase == 1 -> textAlpha
                            else -> 1f
                        }
                    }
                )
            }

            // Hold progress bar - fills from left to right
            if (phase == 0 && holdProgress > 0f && isActive) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(holdProgress)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            colorScheme.primary.copy(
                                alpha = 0.25f * surfaceOpacity
                            )
                        )
                )
            }

            // Drag progress bar - fills from the side where you started dragging
            if (phase == 1 && dragProgress > 0f && isActive) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(),
                    contentAlignment = if (initialHoldSide == 1) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(dragProgress)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                colorScheme.primary.copy(
                                    alpha = 0.35f * surfaceOpacity
                                )
                            )
                    )
                }
            }
        }
    }
}