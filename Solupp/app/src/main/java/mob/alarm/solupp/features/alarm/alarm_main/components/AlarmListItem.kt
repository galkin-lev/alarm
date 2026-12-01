package mob.alarm.solupp.features.alarm.alarm_main.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import mob.alarm.solupp.R
import mob.alarm.solupp.core.ui.theme.LocalGradient
import mob.alarm.solupp.core.ui.theme.LocalIsDark
import mob.alarm.solupp.features.alarm.alarm_main.AlarmDisplayItem
import mob.alarm.solupp.features.common.components.AnimatedToggleThumb
import mob.alarm.solupp.features.common.edit_alarm.presentation.SoundTab.sound_list_item.drawPreMadeGradient
import mob.alarm.solupp.features.common.edit_alarm.presentation.SoundTab.sound_list_item.getDarkGradient
import mob.alarm.solupp.features.common.edit_alarm.presentation.SoundTab.sound_list_item.getLightGradient
import mob.alarm.solupp.features.common.edit_alarm.presentation.SoundTab.sound_list_item.gradientBackground
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

private val daysList = listOf('M', 'T', 'W', 'R', 'F', 'S', 'U')

@Composable
fun AlarmListItem(
    modifier: Modifier = Modifier,
    displayItem: AlarmDisplayItem,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    onToggle: () -> Unit,
    onSkip: () -> Unit,
    onDelete: () -> Unit,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    cardColor: Color?, // null = use gradient, non-null = solid color
    selectedCardColor: Color
) {
    val colorScheme = MaterialTheme.colorScheme
    val alarm = displayItem.alarm
    val isSkipped = displayItem.isSkipped
    val isEnabled = displayItem.isEnabled
    val coroutineScope = rememberCoroutineScope()

    val isDark = LocalIsDark.current

    val density = LocalDensity.current
    val swipeThreshold = remember(density) {
        with(density) { 66.dp.toPx() }
    }

    val offsetX = remember { Animatable(0f) }

    val shape = RoundedCornerShape(14.dp)
    val outlineColor = colorScheme.outline.copy(alpha = 0.15f)

    // Single alpha multiplier for text when skipped
    val textAlpha by animateFloatAsState(
        targetValue = if (isSkipped) 0.7f else 1f,
        animationSpec = tween(
            durationMillis = 600,
            easing = FastOutSlowInEasing
        ),
        label = "textAlpha"
    )

    val gradientIndex = remember { alarm.id!!.toInt() % 20 }
    val shadeColor = remember { if(cardColor != null) colorScheme.primary.copy(alpha = 0.17f) else colorScheme.secondary.copy(0.5f) }

    // Card background: null = gradient, non-null = solid color
    val appearanceModifier = remember(
        shape,
        outlineColor,
        colorScheme,
        cardColor
    ) {
        cardColor?.let {
            Modifier
                .background(
                    color = cardColor,
                    shape = shape
                )
                .clip(shape)
        } ?: Modifier.gradientBackground(
            isEnabled = true,
            shape = shape,
            outlineColor = outlineColor,
            gradient = if (isDark) {
                getDarkGradient(gradientIndex)
            } else {
                getLightGradient(gradientIndex)
            },
            colorScheme = colorScheme
        )
    }

    val selectedModifier = if (isSelected) {
        Modifier.drawBehind {
            drawRect(
                color = selectedCardColor.copy(alpha = 0.6f),
                size = size
            )
        }
    } else {
        Modifier
    }

    val shadeModifier = Modifier.then(
        if (isSelected && shadeColor != Color.Transparent) {
            Modifier.drawBehind {
                val fadeHeight = size.height * 0.66f
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            shadeColor
                        ),
                        startY = size.height - fadeHeight,
                        endY = size.height
                    ),
                    topLeft = Offset(0f, size.height - fadeHeight),
                    size = Size(size.width, fadeHeight)
                )
            }
        } else Modifier
    )

    val finalCardModifier = appearanceModifier
        .then(selectedModifier)
        .then(shadeModifier)

    Box(
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .matchParentSize()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(R.drawable.skip_one2),
                contentDescription = null,
                tint = colorScheme.primary.copy(
                    alpha = ((offsetX.value / swipeThreshold).coerceIn(
                        0f,
                        1f
                    )).pow(2f) * 0.6f
                ),
                modifier = Modifier.size(20.dp)
            )

            Icon(
                Icons.Default.Delete,
                contentDescription = null,
                tint = colorScheme.error.copy(
                    alpha = ((-offsetX.value / swipeThreshold).coerceIn(
                        0f,
                        1f
                    )).pow(2f) * 0.6f
                ),
                modifier = Modifier
                    .size(22.dp)
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) { onDelete() }
            )
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .clip(shape)
                .pointerInput(isSelectionMode) {
                    if (!isSelectionMode) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                coroutineScope.launch {
                                    if (offsetX.value > swipeThreshold - 30f) {
                                        onSkip()
                                        val distance = kotlin.math.abs(offsetX.value)
                                        val duration = (400 + distance * 0.8f).toInt().coerceIn(400, 1000)

                                        offsetX.animateTo(
                                            targetValue = 0f,
                                            animationSpec = tween(
                                                durationMillis = duration,
                                                easing = FastOutSlowInEasing
                                            )
                                        )
                                    } else if (offsetX.value < -swipeThreshold + 30f) {
                                        // EMPTY - no delete on swipe
                                    } else {
                                        val distance = kotlin.math.abs(offsetX.value)

                                        val normalizedDistance =
                                            (distance / swipeThreshold).coerceIn(0f, 1f)
                                        val duration =
                                            (150 + normalizedDistance * normalizedDistance * 350).toInt()
                                                .coerceIn(270, 500)
                                        val smallDistanceThreshold = distance / 2

                                        offsetX.animateTo(
                                            targetValue = 0f,
                                            animationSpec = tween(
                                                durationMillis = duration,
                                                easing = Easing { t ->
                                                    if (distance < smallDistanceThreshold) {
                                                        t
                                                    } else {
                                                        val progress =
                                                            (distance - smallDistanceThreshold) / (swipeThreshold - smallDistanceThreshold)
                                                        val easedProgress =
                                                            progress.coerceIn(0f, 1f)

                                                        val linearWeight =
                                                            (1f - easedProgress) * 0.3f
                                                        val cubicWeight = 1f - linearWeight

                                                        val cubicEased = 1f - (1f - t).pow(3f)
                                                        (linearWeight * t) + (cubicWeight * cubicEased)
                                                    }
                                                }
                                            )
                                        )
                                    }
                                }
                            },
                            onHorizontalDrag = { _, dragAmount ->
                                coroutineScope.launch {
                                    offsetX.snapTo(
                                        (offsetX.value + dragAmount).coerceIn(
                                            -swipeThreshold,
                                            swipeThreshold
                                        )
                                    )
                                }
                            }
                        )
                    }
                }
                .combinedClickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = {
                        if (isSelectionMode) {
                            onSelect()
                        } else {
                            onEdit()
                        }
                    },
                    onLongClick = { onSelect() }
                ),
            shape = shape,
            colors = CardDefaults.cardColors(
                containerColor = Color.Transparent
            ),
        ) {
            Column(
                modifier = finalCardModifier
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                // Top row: Time + Label + Skipped badge + Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left side: Time + Label + Skipped badge
                    FlowRow(
//                        horizontalArrangement = Arrangement.spacedBy(8.dp),
//                        verticalArrangement  = Arrangement.Center,
                        itemVerticalAlignment = Alignment.CenterVertically
                    ) {
                        // MAIN TIME
                        Text(
                            text = String.format("%02d:%02d", alarm.time / 60, alarm.time % 60),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (!isEnabled) {
                                colorScheme.onSurface.copy(alpha = 0.4f)
                            } else {
                                colorScheme.onSurface.copy(alpha = 0.9f * textAlpha)
                            }
                        )

                        // ✅ Label Chip (if label exists and not empty)
                        if (!alarm.label.isNullOrBlank()) {
                            Spacer(Modifier.width(14.dp))

                            Surface(
                                shape = CircleShape,
                                color = colorScheme.inverseSurface.copy(0.6f),
                                modifier = Modifier
                                    .wrapContentHeight()
                            ) {
                                Text(
                                    text = alarm.label!!.take(12), // Limit to 12 characters
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.background,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }else{
                            Spacer(Modifier.width(4.dp))
                        }

                        // Animated skipped badge
                        AnimatedVisibility(
                            visible = isSkipped,
                            enter = fadeIn(
                                animationSpec = tween(
                                    durationMillis = 600,
                                    easing = FastOutSlowInEasing
                                )
                            ) + scaleIn(
                                initialScale = 0.9f,
                                animationSpec = tween(
                                    durationMillis = 550,
                                    easing = FastOutSlowInEasing
                                )
                            ),
                            exit = fadeOut(
                                animationSpec = tween(
                                    durationMillis = 480,
                                    easing = LinearOutSlowInEasing
                                )
                            ) + scaleOut(
                                targetScale = 0.9f,
                                animationSpec = tween(
                                    durationMillis = 530,
                                    easing = LinearOutSlowInEasing
                                )
                            )
                        ) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = colorScheme.error.copy(alpha = 0.1f),
                                modifier = Modifier.padding(horizontal = 10.dp)
                            ) {
                                Text(
                                    text = "skipped",
                                    color = colorScheme.error.copy(alpha = 0.75f),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 9.sp,
                                    letterSpacing = 0.2.sp,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }

                    // Right side: Toggle
                    Row(
//                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedToggleThumb(
                            isEnabled = isEnabled,
                            colorScheme = colorScheme,
                            modifier = Modifier.wrapContentSize(unbounded = true).clickable(
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() }
                            ) { onToggle() }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Bottom row: Days + Time until ring
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Days row
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        daysList.forEach { dayChar ->
                            val isSelectedDay = AlarmDays.hasDay(alarm.days, dayChar)

                            DayText(
                                dayChar = dayChar,
                                isSelected = isSelectedDay,
                                colorScheme = colorScheme,
                                isEnabled = isEnabled
                            )
                        }
                    }

                    // Time until ring
                    if (isEnabled) {
                        Text(
                            text = displayItem.timeUntilRing,
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.primary.copy(alpha = 0.8f * textAlpha),
                            fontWeight = FontWeight.Medium,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DayText(
    dayChar: Char,
    isSelected: Boolean,
    colorScheme: ColorScheme,
    isEnabled: Boolean
) {
    Text(
        text = dayChar.toString(),
        fontSize = 12.sp,
        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.ExtraLight,
        color = when {
            isSelected && isEnabled -> colorScheme.primary
            isSelected && !isEnabled -> colorScheme.onSurface.copy(alpha = 0.4f)
            else -> colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
        },
        letterSpacing = 0.6.sp
    )
}