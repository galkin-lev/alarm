package mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.components.daySection

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import mob.alarm.solupp.core.ui.theme.LocalGradient
import mob.alarm.solupp.core.ui.theme.LocalIsDark
import mob.alarm.solupp.features.common.edit_alarm.presentation.SoundTab.sound_list_item.drawPreMadeGradient
import mob.alarm.solupp.features.common.edit_alarm.presentation.SoundTab.sound_list_item.getDarkGradient
import mob.alarm.solupp.features.common.edit_alarm.presentation.SoundTab.sound_list_item.getLightGradient
import kotlin.math.abs




@Composable
fun DaysSelectionSection(
    days: () -> Int = { AlarmDays.DEFAULT },
    onDaysChange: (Int) -> Unit = {},
    onCalendarDatesSelected: (List<Long>) -> Unit = {},
    selectedDates: List<Long> = emptyList(),
    gradientModifier: Modifier = Modifier
) {
    var currentDays by remember { mutableIntStateOf(days()) }
    var showDatePicker by remember { mutableStateOf(false) }

    // Drag state
    var initialDaysSnapshot by remember { mutableIntStateOf(days()) }
    var startDayIndex by remember { mutableIntStateOf(-1) }
    var currentDragIndex by remember { mutableIntStateOf(-1) }
    var isDragging by remember { mutableStateOf(false) }
    var dragStartY by remember { mutableStateOf(0f) }

    val colorScheme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val density = LocalDensity.current



    val gradient = LocalGradient.current
//    val isDark = LocalIsDark.current
//    val randomSeed = remember { (2..22).random() }
//
//    val gradientModifier = remember(gradient, isDark, randomSeed) {
//        if (gradient) {
//            Modifier.drawBehind {
//                drawPreMadeGradient(
//                    size = size,
//                    colorScheme = colorScheme,
//                    gradient = if (isDark) {
//                        getDarkGradient(randomSeed)
//                    } else {
//                        getLightGradient(randomSeed)
//                    }
//                )
//            }
//        } else {
//            Modifier
//                .fillMaxWidth()
//                .background(colorScheme.surfaceDim)
//        }
//    }

    val styleSelected = remember {
        typography.labelMedium.copy(
//            color = colorScheme.tertiary.copy(0.9f),
            color = colorScheme.onTertiaryContainer.copy(0.7f),
            fontWeight = FontWeight.ExtraBold
        )
    }
    val styleUnselected = remember() {
        typography.labelMedium.copy(
            color = colorScheme.onSurface.copy(alpha = 0.34f),
            fontWeight = FontWeight.SemiBold
        )
    }
    val bgSelected = remember {
        if(gradient){
            colorScheme.background.copy(0.1f)
        }else colorScheme.onTertiaryContainer.copy(alpha = 0.04f)
    }
    val bgUnselected = remember {
        if(gradient) {
            colorScheme.surface.copy(0.8f)
        } else colorScheme.background
    }

    val outlineColor = remember {
        colorScheme.outline.copy(0.4f)
    }

    val shadeColor = remember {
        colorScheme.primary.copy(0.2f)
    }

    val animatedTint by animateColorAsState(
        targetValue = if (selectedDates.isEmpty()) {
            colorScheme.onSurface.copy(alpha = 0.4f)
        } else {
            colorScheme.primary.copy(alpha = 0.66f)
        },
        animationSpec = spring(stiffness = 45f),
        label = "tint"
    )

    val animatedBorderAlpha by animateFloatAsState(
        targetValue = if (selectedDates.isEmpty()) 0f else 0.5f,
        animationSpec = spring(stiffness = 45f),
        label = "borderAlpha"
    )


    LaunchedEffect(days) { currentDays = days() }



    if (showDatePicker) {
        MultiDatePickerBottomSheet(
            onDismiss = { showDatePicker = false },
            onDatesSelected = { selectedDates ->
                onCalendarDatesSelected(selectedDates)
            },
            selectedDates = selectedDates
        )
    }





    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 3.dp, vertical = 5.dp)
            .height(52.dp)
            .border(0.7.dp, color = outlineColor, shape = CircleShape)
            .padding(horizontal = 5.dp),

//        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Icon(
            imageVector = Icons.Default.CalendarToday,
            contentDescription = "Pick dates",
            tint = animatedTint,
            modifier = Modifier
                            .padding(3.dp)
                            .border(
                                1.dp,
                                color = colorScheme.primary.copy(alpha = animatedBorderAlpha),
                                CircleShape
                            )
                            .padding(7.dp)


                .size(18.dp)
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) { showDatePicker = true }
        )



        Row(
            modifier = Modifier
                .weight(1f)
                .height(42.dp)
                .clip(CircleShape)
//                .border(0.26.dp, color = outlineColor, shape = RoundedCornerShape(20.dp))
                .drawWithCache {
                    val lineColor = colorScheme.outlineVariant.copy(alpha = 0.15f)
                    val stroke = Stroke(width = 0.5.dp.toPx())
                    val topY = size.height * 0.2f
                    val bottomY = size.height * 0.8f
                    onDrawBehind {
                        drawLine(
                            color = lineColor,
                            start = Offset(-20f, topY),
                            end = Offset(size.width + 20f, topY),
                            strokeWidth = stroke.width
                        )
                        drawLine(
                            color = lineColor,
                            start = Offset(0f, bottomY),
                            end = Offset(size.width, bottomY),
                            strokeWidth = stroke.width
                        )
                    }
                }
                .then(gradientModifier)
//                .background(colorScheme.surfaceVariant.copy(alpha = 0.3f))
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            val day = getDayFromOffset(offset.x, size.width.toFloat())
                            if (day != null) {
                                currentDays = AlarmDays.toggleDay(currentDays, day)
                                initialDaysSnapshot = currentDays
                                startDayIndex = AlarmDays.daysList.indexOf(day)
                                currentDragIndex = startDayIndex
                                dragStartY = offset.y
                                isDragging = true
                            }
                        },
                        onDragEnd = {
                            // Only commit if we haven't already handled a vertical gesture
                            if (isDragging) {
                                onDaysChange(currentDays)
                            }
                            isDragging = false
                            startDayIndex = -1
                            currentDragIndex = -1
                        },
                        onDragCancel = {
                            // Revert to snapshot on cancel
                            currentDays = initialDaysSnapshot
                            onDaysChange(initialDaysSnapshot)
                            isDragging = false
                            startDayIndex = -1
                            currentDragIndex = -1
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()

                            val currentDay =
                                getDayFromOffset(change.position.x, size.width.toFloat())
                            val currentIndex =
                                if (currentDay != null) AlarmDays.daysList.indexOf(currentDay) else -1

//                            if (currentIndex == currentDragIndex) return@detectDragGestures


                            // Check for vertical movement from start position
                            val verticalDistance = abs(change.position.y - dragStartY)
                            val verticalThreshold = with(density) { 50.dp.toPx() }

                            if (verticalDistance > verticalThreshold &&
                                currentIndex == startDayIndex &&
                                startDayIndex != -1
                            ) {
                                // Toggle the starting day
                                val startDayChar = AlarmDays.daysList[startDayIndex]
                                val wasSelected =
                                    AlarmDays.hasDay(initialDaysSnapshot, startDayChar)

                                if (wasSelected) {
                                    currentDays =
                                        AlarmDays.toggleDay(initialDaysSnapshot, startDayChar)
                                }


                                onDaysChange(currentDays)
                                isDragging = false
                                startDayIndex = -1
                                currentDragIndex = -1
                                return@detectDragGestures
                            }

                            // Handle horizontal drag
                            if (currentDay != null && currentIndex != currentDragIndex) {
                                currentDragIndex = currentIndex

                                val rangeStart = minOf(startDayIndex, currentDragIndex)
                                val rangeEnd = maxOf(startDayIndex, currentDragIndex)

                                var newDays = initialDaysSnapshot

//                                 Log.d("DaysSe", "rangeStart=${rangeStart} , rangeEnd=${rangeEnd}")
                                if (rangeStart == -1) {
                                    newDays = AlarmDays.removeDay(
                                        days = newDays,
                                        day = AlarmDays.daysList[rangeEnd]
                                    )
                                    change.consume()
                                    isDragging = false
                                    return@detectDragGestures
                                } else {
                                    for (i in rangeStart..rangeEnd) {
                                        if (i == startDayIndex) continue
                                        val dayChar = AlarmDays.daysList[i]
                                        newDays = AlarmDays.toggleDay(newDays, dayChar)
                                    }
                                }

                                currentDays = newDays
                            }
                        }
                    )
                },
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AlarmDays.daysList.forEachIndexed { index, dayChar ->
                val isSelected = AlarmDays.hasDay(currentDays, dayChar)
                val isFirst = index == 0
                val isLast = index == AlarmDays.daysList.lastIndex


                Text(
                    text = dayChar.lowercase(),
                    style = if (isSelected) styleSelected else styleUnselected,

                    textAlign = TextAlign.Center,

                    modifier = Modifier

                        .weight(1f)
                        .fillMaxHeight()
                        .clip(
                            when {
                                isFirst && isSelected -> RoundedCornerShape(
                                    topStart = 22.dp, bottomStart = 22.dp,
                                    topEnd = 0.dp, bottomEnd = 0.dp
                                )

                                isLast && isSelected -> RoundedCornerShape(
                                    topStart = 0.dp, bottomStart = 0.dp,
                                    topEnd = 22.dp, bottomEnd = 22.dp
                                )

                                else -> RoundedCornerShape(0.dp)
                            }
                        )
                        .background(
                            if (isSelected) bgSelected else bgUnselected
                        )
                        .drawBehind {
                            // horizontal line below   - ok
//                            if (isSelected) {
//                                val lineColor = outlineColor // or any color you want
//                                val lineHeight = 1.dp.toPx() // thickness of the line
//                                val padding = 2.dp.toPx() // padding from bottom
//
//                                drawLine(
//                                    color = lineColor,
//                                    start = Offset(0f, size.height - padding),
//                                    end = Offset(size.width , size.height - padding),
//                                    strokeWidth = lineHeight
//                                )
//                            }

                            if (isSelected) {
                                val shadeColor = shadeColor // Adjust transparency as needed
                                val fadeHeight = size.height * 0.6f // Shade covers bottom 50%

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
                        }

                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (!isDragging) {
                                val newDays = AlarmDays.toggleDay(currentDays, dayChar)
                                currentDays = newDays
                                onDaysChange(newDays)
                            }
                        }
                        .wrapContentHeight(Alignment.CenterVertically)
                )

            }
        }
    }


}

private fun getDayFromOffset(xPosition: Float, totalWidth: Float): Char? {
    if (totalWidth <= 0) return null
    val dayCount = AlarmDays.daysList.size
    val segmentWidth = totalWidth / dayCount
    val index = (xPosition / segmentWidth).toInt()
    return if (index in 0 until dayCount) AlarmDays.daysList[index] else null
}

// Returns a RoundedCornerShape matching your clip logic
fun getCornerShape(isFirst: Boolean, isLast: Boolean, isSelected: Boolean): RoundedCornerShape {
    return when {
        isFirst && isSelected -> RoundedCornerShape(
            topStart = 22.dp, bottomStart = 22.dp,
            topEnd = 0.dp, bottomEnd = 0.dp
        )
        isLast && isSelected -> RoundedCornerShape(
            topStart = 0.dp, bottomStart = 0.dp,
            topEnd = 22.dp, bottomEnd = 22.dp
        )
        else -> RoundedCornerShape(0.dp)
    }
}

fun DrawScope.drawCornerArc(
    center: Offset,
    radius: Float,
    startAngle: Float,
    sweepAngle: Float,
    color: Color,
    strokeWidth: Float
) {
    drawArc(
        color = color,
        topLeft = Offset(center.x - radius, center.y - radius),
        size = Size(radius * 2, radius * 2),
        startAngle = startAngle,
        sweepAngle = sweepAngle,
        useCenter = false,
        style = Stroke(
            width = strokeWidth,
            cap = StrokeCap.Round // This makes the corners look smooth
        )
    )
}