package mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import mob.alarm.solupp.features.common.components.AnimatedToggleThumb
import kotlin.math.roundToInt

private enum class SnoozeCountOption(val value: Int, val label: String) {
    OFF(0, "off"),
    ONCE(1, "once"),
    TWICE(2, "twice"),
    HALVED(-1, "halved"),
    INFINITE(-2, "infinite");

    companion object {
        fun fromInt(value: Int): SnoozeCountOption =
            entries.firstOrNull { it.value == value } ?: OFF

        fun next(current: SnoozeCountOption): SnoozeCountOption =
            entries[(current.ordinal + 1) % entries.size]
    }
}

@Composable
fun SnoozeWakeUpCard(
    snoozeDuration: Int,
    snoozeCount: Int,
    wakeUpTime: Int,
    onSnoozeDurationChange: (Int) -> Unit,
    onSnoozeCountChange: (Int) -> Unit,
    onWakeUpTimeChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val pixelsPerStep = with(density) { 20.dp.toPx() }

    val isWakeUpEnabled = wakeUpTime > 0
    val shape = remember { RoundedCornerShape(12.dp) }
    val textColor = remember { colorScheme.onSurfaceVariant.copy(alpha = 0.83f) }

    Box(
        modifier = modifier
            .padding(start = 5.2.dp , end = 4.5.dp)
            .fillMaxWidth()
            .drawWithCache {
                val cornerRadius = CornerRadius(12.dp.toPx())
                val offset1 = 1.3.dp.toPx()
                val offset2 = 4.dp.toPx()
                val shadowSoft = colorScheme.onBackground.copy(alpha = 0.13f)
                val shadowBase = colorScheme.tertiary.copy(alpha = 0.25f)

                onDrawBehind {
                    drawRoundRect(
                        color = shadowSoft,
                        topLeft = Offset(offset1, offset1),
                        size = size,
                        cornerRadius = cornerRadius
                    )
                    drawRoundRect(
                        color = shadowBase,
                        topLeft = Offset(offset2, offset2),
                        size = size,
                        cornerRadius = cornerRadius
                    )
                }
            }
            .clip(shape)
            .background(colorScheme.surface, shape)
            .border(
                width = 1.dp,
                color = colorScheme.outline.copy(alpha = 0.3f),
                shape = shape
            )
            .padding(horizontal = 14.dp, vertical = 13.dp),

        ) {
        Column {
            // Snooze Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
//                    .clip(shape)
//                    .border(
//                        width = 0.5.dp,
//                        color = colorScheme.outline.copy(alpha = 0.4f),
//                        shape = shape
//                    )
//                    .padding(start = 8.dp, end=3.dp)
                ,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SnoozeDurationDrag(
                    durationMinutes = snoozeDuration,
                    onDurationChanged = onSnoozeDurationChange,
                    pixelsPerStep = pixelsPerStep,
                    snoozeCount = snoozeCount,
                    modifier = Modifier.weight(0.6f)
                )

                VerticalDivider(
                    modifier = Modifier.height(24.dp),
                    color = colorScheme.outline.copy(0.3f),
                    thickness = 1.dp
                )

                SnoozeCountCycleButton(
                    selected = SnoozeCountOption.fromInt(snoozeCount),
                    onClick = {
                        val next = SnoozeCountOption.next(
                            SnoozeCountOption.fromInt(snoozeCount)
                        )
                        onSnoozeCountChange(next.value)
                    },
                    modifier = Modifier.weight(0.4f)
                )
            }
            Spacer(Modifier.height(13.5.dp))

            // Wake Up Row - Full width toggle with text inside
            WakeUpToggle(
                isEnabled = isWakeUpEnabled,
                wakeUpTime = wakeUpTime,
                onToggle = { enabled ->
                    onWakeUpTimeChange(if (enabled) 5 else 0)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                onTimeChange = { onWakeUpTimeChange(it) }
            )
        }
    }
}

// --------------- Draggable duration (editing only) ---------------
@Composable
private fun SnoozeDurationDrag(
    durationMinutes: Int,
    onDurationChanged: (Int) -> Unit,
    pixelsPerStep: Float,
    snoozeCount: Int,
    modifier: Modifier = Modifier
) {
    var currentDuration by remember { mutableStateOf(durationMinutes) }
    var dragOffset by remember { mutableStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    val colorScheme = MaterialTheme.colorScheme
    var isEditing by remember { mutableStateOf(false) }
//
//    val iconScale by animateFloatAsState(
//        targetValue = if (isDragging && isEditing) 1.1f else 1f,
//        animationSpec = tween(durationMillis = 300, easing = LinearEasing)
//    )
//
//    val containerScale by animateFloatAsState(
//        targetValue = if (isDragging && isEditing) 1.01f else 1f,
//        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy)
//    )

    val containerAlpha = if (isEditing) 1f else 0.5f
    val textAlpha = if (isEditing) 0.83f else 0.5f
    val textAlpha2 = if (isEditing || snoozeCount == 0) 0.5f else 0.83f
    val isStrikethrough = snoozeCount == 0
    val textColor = remember(textAlpha) { colorScheme.onSurfaceVariant.copy(alpha = textAlpha) }
    val snoozeColor = remember(textAlpha2) { colorScheme.onSurfaceVariant.copy(alpha = textAlpha2) }

    val haptic = LocalHapticFeedback.current


    LaunchedEffect(durationMinutes) {
        if (!isDragging) currentDuration = durationMinutes
    }
    LaunchedEffect(isStrikethrough) {
        if (isStrikethrough) {
            isEditing = false
        }
    }

    val context = LocalContext.current
    val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator

    Box(
        modifier = modifier
            .height(32.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                colorScheme.surfaceBright.copy(alpha = containerAlpha * 0.7f)
            )

            .pointerInput(isEditing, Unit) {
                if (isEditing) {
                    detectDragGestures(
                        onDragStart = { isDragging = true },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            dragOffset += dragAmount.x
                            val steps = (dragOffset / pixelsPerStep).roundToInt()
                            if (steps != 0) {
                                val newDuration = (currentDuration + steps * 5)
                                    .coerceIn(5, 180)
                                    .let { (it / 5) * 5 }
                                if (newDuration != currentDuration) {
                                    currentDuration = newDuration
                                    dragOffset -= steps * pixelsPerStep

                                    haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                                }
                            }
                        },
                        onDragEnd = {
                            isDragging = false
                            dragOffset = 0f
                            onDurationChanged(currentDuration)
                        },
                        onDragCancel = {
                            isDragging = false
                            dragOffset = 0f
                        }
                    )
                }
            }
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) {
                if (!isDragging && !isStrikethrough) isEditing = !isEditing
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(0.6f),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "snooze",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = snoozeColor
                )
                Icon(
                    imageVector = Icons.Default.SwapHoriz,
                    contentDescription = if (isEditing) "drag to adjust, tap to close" else "tap to edit",
                    tint = colorScheme.onSurfaceVariant.copy(
                        alpha = if (isEditing) 0.66f else 0.36f
                    ),
                    modifier = Modifier
                        .size(13.dp)

                )
            }

            Text(
                text = formatMinutes(currentDuration),
                fontSize = 11.4.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.Monospace,
                color = if (isStrikethrough) textColor.copy(0.5f) else textColor,
                letterSpacing = 0.3.sp,
                modifier = Modifier.drawWithCache {
                    onDrawBehind {
                        if (isStrikethrough) {
                            val strokeWidth = 2.dp.toPx()
                            val y = size.height / 2
                            drawLine(
                                color = snoozeColor,
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = strokeWidth
                            )
                        }
                    }
                }
            )
        }
    }
}

// --------------- Count button ---------------
@Composable
private fun SnoozeCountCycleButton(
    selected: SnoozeCountOption,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    SuggestionChip(
        onClick = onClick,
        label = {
            Text(
                text = selected.label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        },
        colors = SuggestionChipDefaults.suggestionChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = modifier.height(32.dp)
    )
}

// --------------- Wake Up Toggle (Full width with text inside) ---------------
@Composable
private fun WakeUpToggle(
    isEnabled: Boolean,
    wakeUpTime: Int,
    onToggle: (Boolean) -> Unit,
    onTimeChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    var showTimeControls by remember { mutableStateOf(false) }

    // Animate background colors
    val backgroundColor by animateColorAsState(
        targetValue = if (isEnabled)
            colorScheme.primary.copy(alpha = 0.25f)
        else
            colorScheme.surfaceVariant.copy(alpha = 0.77f),
        animationSpec = tween(durationMillis = 300)
    )

    val borderColor by animateColorAsState(
        targetValue = if (isEnabled)
            colorScheme.primary.copy(alpha = 0.37f)
        else
            colorScheme.outlineVariant.copy(alpha = 0.6f),
        animationSpec = tween(durationMillis = 300)
    )

    val textColor by animateColorAsState(
        targetValue = if (isEnabled)
            colorScheme.onSurfaceVariant.copy(0.8f)
        else
            colorScheme.onSurfaceVariant.copy(0.5f),
        animationSpec = tween(durationMillis = 300)
    )

    LaunchedEffect(isEnabled) {
        if (!isEnabled){
            delay(5000)
            showTimeControls = false
        }
    }

    // Determine if container should be clickable
    val isContainerClickable = !(showTimeControls && isEnabled)

    Box(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(backgroundColor)
            .border(
                width = 0.5.dp,
                color = borderColor,
                shape = RoundedCornerShape(18.dp)
            )
            .then(
                if (isContainerClickable) {
                    Modifier.clickable {
                        onToggle(!isEnabled)
                    }
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 6.dp, vertical = 4.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left side - Wake up check text
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 10.dp)
            ) {
                Text(
                    text = "wake up check",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = textColor,
                    modifier = Modifier.animateContentSize()
                )
                Spacer(Modifier.width(3.dp))

                // Show duration pill when enabled
                AnimatedVisibility(
                    visible = isEnabled,
                    enter = fadeIn(animationSpec = tween(300)) +
                            expandHorizontally(animationSpec = tween(300)),
                    exit = fadeOut(animationSpec = tween(50)) +
                            shrinkHorizontally(animationSpec = tween(50))
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Time pill with click to show controls
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    colorScheme.primary.copy(alpha = 0.15f)
                                )
                                .clickable {
                                    if (isEnabled) showTimeControls = !showTimeControls
                                }
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = if(wakeUpTime!=0) "${wakeUpTime}m" else ""  ,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = colorScheme.primary
                            )
                        }

                        // Plus and Minus buttons with animated visibility
                        AnimatedVisibility(
                            visible = showTimeControls && isEnabled,
                            enter = fadeIn(animationSpec = tween(200)) +
                                    expandHorizontally(animationSpec = tween(200)),
                            exit = fadeOut(animationSpec = tween(150)) +
                                    shrinkHorizontally(animationSpec = tween(150))
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Minus button
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(
                                            colorScheme.primary.copy(alpha = 0.12f)
                                        )
                                        .clickable {
                                            if (wakeUpTime > 1) {
                                                onTimeChange(wakeUpTime - 1)
                                            }
                                        }
                                        .padding(4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Remove,
                                        contentDescription = "Decrease time",
                                        modifier = Modifier.size(14.dp),
                                        tint = colorScheme.primary
                                    )
                                }

                                // Plus button
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(
                                            colorScheme.primary.copy(alpha = 0.12f)
                                        )
                                        .clickable {
                                            if (wakeUpTime < 60) {
                                                onTimeChange(wakeUpTime + 1)
                                            }
                                        }
                                        .padding(4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Increase time",
                                        modifier = Modifier.size(14.dp),
                                        tint = colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Separated toggle component
            AnimatedToggleThumb(
                isEnabled = isEnabled,
                colorScheme = colorScheme
            )
        }
    }
}

private fun formatMinutes(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return if (h > 0) "${h}h ${m}m" else "${m}m"
}