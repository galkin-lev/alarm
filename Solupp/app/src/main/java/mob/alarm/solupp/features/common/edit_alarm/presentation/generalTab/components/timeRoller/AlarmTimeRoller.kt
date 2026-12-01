package mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.components.timeRoller

import android.util.Log
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay


@Composable
fun AlarmTimeRoller(
    modifier: Modifier = Modifier,
    initialHour: () -> Int = { 7 },
    initialMinute: () -> Int = { 30 },
    onTimeChanged: (hour: Int, minute: Int) -> Unit = { _, _ -> }
) {
    Log.d("TimePicker", "Recompose")



    val infiniteOffset = Int.MAX_VALUE / 2

    // Hours pager
    val hourPagerState = rememberPagerState(
        initialPage = infiniteOffset + initialHour(),  // No -1 offset for 0-based
        pageCount = { Int.MAX_VALUE }
    )
    val selectedHour = remember {
        derivedStateOf {
            ((hourPagerState.currentPage - infiniteOffset) % 24 + 24) % 24  // Returns 0-23
        }
    }
    val isHourScrolling = remember { derivedStateOf { hourPagerState.isScrollInProgress } }

    // Minutes pager
    val minutePagerState = rememberPagerState(
        initialPage = infiniteOffset + initialMinute(),
        pageCount = { Int.MAX_VALUE }
    )
    val selectedMinute = remember {
        derivedStateOf {
            ((minutePagerState.currentPage - infiniteOffset) % 60 + 60) % 60
        }
    }
    val isMinuteScrolling = remember { derivedStateOf { minutePagerState.isScrollInProgress } }

    // Combined scrolling state - true only when BOTH are idle
    val bothIdle by remember {
        derivedStateOf { !isHourScrolling.value && !isMinuteScrolling.value }
    }

    // Memoize the time change callback to prevent unnecessary LaunchedEffect triggers
    val onTimeChangedStable = rememberUpdatedState(onTimeChanged)

    // Fire callback only when both pagers become idle
    LaunchedEffect(bothIdle) {
        if (bothIdle) {
            onTimeChangedStable.value(selectedHour.value, selectedMinute.value)
        }
    }

    Column(
        modifier = modifier
            .padding(horizontal = 3.dp)
            .fillMaxWidth()
            .background(Color.Transparent)
            .clip(RoundedCornerShape(22.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Hours roller - memoized to prevent recomposition when minutes change
        key("hour_roller") {



            SingleRoller(
                pagerState = hourPagerState,
                infiniteOffset = infiniteOffset,
                items = (0..23).toList(),
                format = { "%02d".format(it) },
                isScrolling = isHourScrolling.value,
                snapDistance = 5,
                threshold = 0.2f,
                itemWidth = 200.dp,
                rollerHeight = 125.dp,
                modifier = Modifier.fillMaxWidth(),
                moveUp = false,
                selectedOffsetDp = 12.dp,
                fontSizeIncrease = 21f,
                moveDuration = 2000,
                returnDuration = 600,
            )
        }

        key("divider"){
            // Extracted divider - recompositions isolated here

            TimePickerDivider(
                isHourScrolling = isHourScrolling.value,
                isMinuteScrolling = isMinuteScrolling.value
            )
        }


        // Minutes roller - memoized to prevent recomposition when hours change
        key("minute_roller") {
            SingleRoller(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = -1.dp),
                pagerState = minutePagerState,
                infiniteOffset = infiniteOffset,
                items = (0..59).toList(),
                format = { "%02d".format(it) },
                isScrolling = isMinuteScrolling.value,
                snapDistance = 12,
                threshold = 0.1f,
                itemWidth = 200.dp,
                rollerHeight = 110.dp,
                moveUp = true,
                selectedOffsetDp = 14.dp,
                fontSizeIncrease = 16f,
                moveDuration = 1300,
                returnDuration = 600,
            )
        }

    }
}

// Extract divider to isolate its recompositions
@Composable
private fun TimePickerDivider(
    isHourScrolling: Boolean,
    isMinuteScrolling: Boolean
) {
    val isAnyScrolling = isHourScrolling || isMinuteScrolling

    // --- Divider state sequence ---
    var showIdle by remember { mutableStateOf(true) }
    var showIdleLong by remember { mutableStateOf(false) }

    LaunchedEffect(isAnyScrolling) {
        if (isAnyScrolling) {
            showIdle = false
            showIdleLong = false
        } else {
            delay(3650)
            showIdle = true
            delay(950)
            if (showIdle) {
                showIdleLong = true
            }
        }
    }

    // Dynamic target for the line length
    val lineProgress by animateFloatAsState(
        targetValue = when {
            !showIdle       -> 1.5f
            showIdleLong    -> 0.6f
            else            -> 0.01f
        },
        animationSpec = tween(
            durationMillis = 1250,
            easing = LinearOutSlowInEasing
        ),
        label = "lineProgress"
    )

    val dividerColor = Color(0xFF3A3A3C)

    val outerAlpha by animateFloatAsState(
        targetValue = if (showIdleLong) 0.45f else 0.8f,
        animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
        label = "outerAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .padding(horizontal = 32.dp)
            .background(Color.Transparent),
        contentAlignment = Alignment.Center
    ) {
        // Left bar
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction = 0.5f * lineProgress)
                .height(1.dp)
                .align(Alignment.CenterStart)
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            dividerColor.copy(alpha = outerAlpha),
                            dividerColor
                        ),
                        startX = 0f,
                        endX = Float.POSITIVE_INFINITY
                    )
                )
        )

        // Right bar
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction = 0.5f * lineProgress)
                .height(1.dp)
                .align(Alignment.CenterEnd)
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            dividerColor,
                            dividerColor.copy(alpha = outerAlpha),
                            Color.Transparent
                        ),
                        startX = 0f,
                        endX = Float.POSITIVE_INFINITY
                    )
                )
        )

        // Center dot
        Box(
            modifier = Modifier
                .size(4.dp)
                .graphicsLayer {
                    alpha = (lineProgress * 0.9f).coerceIn(0f, 1f)
                }
                .background(
                    color = dividerColor,
                    shape = RoundedCornerShape(50)
                )
        )
    }
}