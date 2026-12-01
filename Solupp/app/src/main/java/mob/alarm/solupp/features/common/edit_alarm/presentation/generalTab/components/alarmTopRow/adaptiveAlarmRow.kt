package mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.components.alarmTopRow

import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.SettingsBackupRestore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import mob.alarm.solupp.R
import mob.alarm.solupp.core.ui.theme.LocalSurfaceOpacity

enum class AlarmLayoutMode {
    FULL,
    COMPACT,
    MINIMAL
}

@Composable
fun AdaptiveAlarmRow(
    alarmDays: Int = 0,
    alarmTime: Int = 0,
    skipUntilTimestamp: Long? = null,
    selectedDates: List<Long> = emptyList(),
    onPreviewAlarm: () -> Unit,
    onSkipOnce: () -> Unit = {},
    isSkipActive: Boolean = false,
    isEnabled: Boolean = false,
    onToggleEnabled: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val timeText = remember(alarmDays, alarmTime, selectedDates, skipUntilTimestamp) {
        getAlarmRingText(
            alarmDays = alarmDays,
            alarmTime = alarmTime,
            selectedDates = selectedDates,
            nextRingTimestamp = skipUntilTimestamp
        )
    }

    val surfaceOpacity = LocalSurfaceOpacity.current
    val colorScheme = MaterialTheme.colorScheme
    val density = LocalDensity.current

    val horizontalDividerModifier = remember {
        Modifier
            .fillMaxWidth()
            .height(0.5.dp)
            .background(
                brush = Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0.0f to colorScheme.outlineVariant.copy(surfaceOpacity.coerceIn(0.3f, 1f)),
                        0.9f to colorScheme.outlineVariant.copy(surfaceOpacity.coerceIn(0.3f, 1f)),
                        1.0f to Color.Transparent
                    )
                )
            )
    }

    var previousLayoutMode by remember { mutableStateOf(AlarmLayoutMode.COMPACT) }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val maxWidthPx = constraints.maxWidth
        val maxWidthDp = with(density) { maxWidthPx.toDp() }
        val safeMaxWidth = (maxWidthPx * 0.95f).toInt()
        val showFullLayout = maxWidthDp > 700.dp

        SubcomposeLayout(
            modifier = Modifier.wrapContentHeight()
        ) { constraints ->
            val measureUnconstrained = constraints.copy(maxWidth = Constraints.Infinity)

            // Measure FULL layout - but with a special version that doesn't show "off" overlay
            val fullPlaceables = subcompose("full_measure") {
                // Use a version that always considers the text WITHOUT the "off" overlay
                UnifiedLayoutForMeasurement(
                    timeText = timeText,
                    onPreviewAlarm = onPreviewAlarm,
                    onSkipOnce = onSkipOnce,
                    dividerModifier = horizontalDividerModifier,
                    colorScheme = colorScheme,
                    isSkipActive = isSkipActive,
                    isEnabled = true, // Force enabled for measurement
                    onToggleEnabled = { onToggleEnabled(!isEnabled) },
                    layoutMode = AlarmLayoutMode.FULL
                )
            }
            val fullWidth = fullPlaceables.first().measure(measureUnconstrained).width

            val compactPlaceables = subcompose("compact_measure") {
                UnifiedLayoutForMeasurement(
                    timeText = timeText,
                    onPreviewAlarm = onPreviewAlarm,
                    onSkipOnce = onSkipOnce,
                    dividerModifier = horizontalDividerModifier,
                    colorScheme = colorScheme,
                    isSkipActive = false,
                    isEnabled = true, // Force enabled for measurement
                    onToggleEnabled = { onToggleEnabled(!isEnabled) },
                    layoutMode = AlarmLayoutMode.COMPACT
                )
            }
            val compactWidth = compactPlaceables.first().measure(measureUnconstrained).width

            val minimalPlaceables = subcompose("minimal_measure") {
                UnifiedLayoutForMeasurement(
                    timeText = timeText,
                    onPreviewAlarm = onPreviewAlarm,
                    onSkipOnce = onSkipOnce,
                    dividerModifier = horizontalDividerModifier,
                    colorScheme = colorScheme,
                    isSkipActive = isSkipActive,
                    isEnabled = true, // Force enabled for measurement
                    onToggleEnabled = { onToggleEnabled(!isEnabled) },
                    layoutMode = AlarmLayoutMode.MINIMAL
                )
            }
            val minimalWidth = minimalPlaceables.first().measure(measureUnconstrained).width

            // Determine which layout to use based on measurements WITHOUT "off" overlay
            val newLayoutMode = when {
                showFullLayout && fullWidth <= safeMaxWidth -> AlarmLayoutMode.FULL
                compactWidth <= safeMaxWidth -> AlarmLayoutMode.COMPACT
                else -> AlarmLayoutMode.MINIMAL
            }

            // Only log when mode changes
            if (newLayoutMode != previousLayoutMode) {
                Log.d("AdaptiveAlarmRow", "Layout mode changed: $previousLayoutMode -> $newLayoutMode")
                Log.d("AdaptiveAlarmRow", "Available: ${maxWidthPx}px (safe: ${safeMaxWidth}px)")
                Log.d("AdaptiveAlarmRow", "Widths - FULL: ${fullWidth}px, COMPACT: ${compactWidth}px, MINIMAL: ${minimalWidth}px")
                previousLayoutMode = newLayoutMode
            }

            // Compose the final layout with the actual isEnabled value
            val finalPlaceable = subcompose("final_layout") {
                UnifiedLayout(
                    timeText = timeText,
                    onPreviewAlarm = onPreviewAlarm,
                    onSkipOnce = onSkipOnce,
                    dividerModifier = horizontalDividerModifier,
                    colorScheme = colorScheme,
                    isSkipActive = isSkipActive,
                    isEnabled = isEnabled, // Use actual isEnabled for display
                    onToggleEnabled = { onToggleEnabled(!isEnabled) },
                    layoutMode = newLayoutMode
                )
            }.first().measure(constraints)

            layout(finalPlaceable.width, finalPlaceable.height) {
                finalPlaceable.placeRelative(0, 0)
            }
        }
    }
}

// New composable for measurement only - always shows "enabled" state
@Composable
private fun UnifiedLayoutForMeasurement(
    timeText: String,
    onPreviewAlarm: () -> Unit,
    onSkipOnce: () -> Unit,
    dividerModifier: Modifier,
    colorScheme: androidx.compose.material3.ColorScheme,
    isSkipActive: Boolean,
    isEnabled: Boolean, // Always true for measurement
    onToggleEnabled: () -> Unit,
    layoutMode: AlarmLayoutMode
) {
    // Same as UnifiedLayout but without the "off" overlay
    var expandedText by remember { mutableStateOf("skip") }

    val isFullMode = layoutMode == AlarmLayoutMode.FULL
    val isCompactMode = layoutMode == AlarmLayoutMode.COMPACT
    val isMinimalMode = layoutMode == AlarmLayoutMode.MINIMAL

    val previewExpanded = expandedText == "preview"
    val skipExpanded = expandedText == "skip"

    val iconColor = remember { colorScheme.onSurfaceVariant.copy(alpha = 0.5f) }
    val textColor = remember { colorScheme.onSurfaceVariant.copy(alpha = 0.55f) }
    val disabledColor = Color.Gray.copy(alpha = 0.3f)

    Row(
        modifier = Modifier
            .padding(top = 10.dp, bottom = 5.dp, end = 3.dp)
            .wrapContentWidth(),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Time text WITHOUT "off" overlay (always enabled for measurement)
        Box(
            modifier = Modifier.clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) {
                onToggleEnabled()
            }
        ) {
            TextWithLines(text = timeText)
            // No "off" overlay - this is the key difference!
        }

        Column(
            modifier = Modifier.padding(start = 15.dp)
        ) {
            Box(modifier = dividerModifier)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                // Preview icon
                IconButton(
                    onClick = {
                        if (isEnabled) {
                            when {
                                isFullMode || isMinimalMode -> onPreviewAlarm()
                                isCompactMode && previewExpanded -> onPreviewAlarm()
                                isCompactMode -> expandedText = "preview"
                            }
                        }
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayCircle,
                        contentDescription = "Test Ring",
                        tint = if (isEnabled) iconColor else disabledColor,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Preview text
                AnimatedVisibility(
                    visible = when {
                        isMinimalMode -> false
                        isFullMode -> isEnabled
                        isCompactMode -> previewExpanded && isEnabled
                        else -> false
                    },
                    enter = fadeIn() + expandHorizontally(),
                    exit = fadeOut() + shrinkHorizontally()
                ) {
                    Text(
                        text = "preview",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isEnabled) textColor else disabledColor,
                        modifier = Modifier
                            .then(
                                if (isCompactMode) Modifier.padding(end = 8.dp)
                                else Modifier
                            )
                            .clickable(
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() }
                            ) {
                                if (isEnabled) onPreviewAlarm()
                            },
                        maxLines = 1
                    )
                }

                // Skip icon
                IconButton(
                    onClick = {
                        if (isEnabled) {
                            when {
                                isFullMode || isMinimalMode -> onSkipOnce()
                                isCompactMode && skipExpanded -> onSkipOnce()
                                isCompactMode -> expandedText = "skip"
                            }
                        }
                    },
                    modifier = Modifier
                        .size(36.dp)
                        .then(
                            if (isFullMode) Modifier.padding(start = 20.dp)
                            else Modifier
                        )
                ) {
                    if (isSkipActive) {
                        Icon(
                            imageVector = Icons.Default.SettingsBackupRestore,
                            contentDescription = "unskip",
                            tint = if (isEnabled) iconColor else disabledColor,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.skip_one2),
                            contentDescription = "skip",
                            tint = if (isEnabled) iconColor else disabledColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Skip text
                AnimatedVisibility(
                    visible = when {
                        isMinimalMode -> false
                        isFullMode -> isEnabled
                        isCompactMode -> skipExpanded && isEnabled
                        else -> false
                    },
                    enter = fadeIn() + expandHorizontally(),
                    exit = fadeOut() + shrinkHorizontally()
                ) {
                    Text(
                        text = if (isSkipActive) "unskip" else "skip once",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isEnabled) textColor else disabledColor,
                        modifier = Modifier
                            .then(
                                when {
                                    isMinimalMode -> Modifier
                                    isFullMode -> Modifier
                                        .padding(start = 11.dp)
                                        .offset(x = -1.dp)
                                    isCompactMode -> Modifier.padding(horizontal = 2.dp)
                                    else -> Modifier
                                }
                            )
                            .clickable(
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() }
                            ) {
                                if (isEnabled) onSkipOnce()
                            },
                        maxLines = 1
                    )
                }
            }
            Box(modifier = dividerModifier)
        }
    }
}
@Composable
private fun UnifiedLayout(
    timeText: String,
    onPreviewAlarm: () -> Unit,
    onSkipOnce: () -> Unit,
    dividerModifier: Modifier,
    colorScheme: androidx.compose.material3.ColorScheme,
    isSkipActive: Boolean,
    isEnabled: Boolean,
    onToggleEnabled: () -> Unit,
    layoutMode: AlarmLayoutMode
) {
    // State for compact mode - which text is currently visible ("skip" or "preview")
    var expandedText by remember { mutableStateOf("skip") }

    // Debounce for skip active state to prevent rapid toggling
    var debouncedIsSkipActive by remember { mutableStateOf(isSkipActive) }
    var skipToggleJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    // Update debounced value with delay
    LaunchedEffect(isSkipActive) {
        // Cancel any pending job
        skipToggleJob?.cancel()

        // Create new job with delay
        skipToggleJob = launch {
            delay(220) // 300ms debounce delay
            debouncedIsSkipActive = isSkipActive
        }
    }

    // Clean up on disposal
    DisposableEffect(Unit) {
        onDispose {
            skipToggleJob?.cancel()
        }
    }

    val isFullMode = layoutMode == AlarmLayoutMode.FULL
    val isCompactMode = layoutMode == AlarmLayoutMode.COMPACT
    val isMinimalMode = layoutMode == AlarmLayoutMode.MINIMAL

    val previewExpanded = expandedText == "preview"
    val skipExpanded = expandedText == "skip"

    val iconColor = remember { colorScheme.onSurfaceVariant.copy(alpha = 0.5f) }
    val textColor = remember { colorScheme.onSurfaceVariant.copy(alpha = 0.55f) }
    val disabledColor = Color.Gray.copy(alpha = 0.3f)

    Row(
        modifier = Modifier
            .padding(top = 10.dp, bottom = 5.dp, end = 3.dp)
            .wrapContentWidth(),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Time text with disabled overlay
        Box(
            modifier = Modifier
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) {
                    onToggleEnabled()
                }
        ) {
            TextWithLines(text = timeText)

            if (!isEnabled) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(3.dp))
                        .background(colorScheme.surfaceVariant.copy(alpha = 0.65f))
                        .padding(horizontal = 16.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "off",
                        color = colorScheme.secondary.copy(0.8f),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                    )
                }
            }
        }

        Column(
            modifier = Modifier.padding(start = 15.dp)
        ) {
            Box(modifier = dividerModifier)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                // Preview icon - always visible
                IconButton(
                    onClick = {
                        if (isEnabled) {
                            when {
                                isFullMode || isMinimalMode -> onPreviewAlarm()
                                isCompactMode && previewExpanded -> onPreviewAlarm()
                                isCompactMode -> expandedText = "preview"
                            }
                        }
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayCircle,
                        contentDescription = "Test Ring",
                        tint = if (isEnabled) iconColor else disabledColor,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Preview text - visible in full mode, or in compact when preview is expanded
                AnimatedVisibility(
                    visible = when {
                        isFullMode -> isEnabled
                        isCompactMode -> previewExpanded && isEnabled
                        else -> false
                    },
                    enter = fadeIn() + expandHorizontally(),
                    exit = fadeOut() + shrinkHorizontally()
                ) {
                    Text(
                        text = "preview",
                        style = MaterialTheme.typography.bodyMedium,
                        color = textColor,
                        modifier = Modifier
                            .then(
                                if (isCompactMode) Modifier.padding(end = 8.dp)
                                else Modifier
                            )
                            .clickable(
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() }
                            ) {
                                if (isEnabled) onPreviewAlarm()
                            },
                        maxLines = 1
                    )
                }

                // Skip icon - always visible
                IconButton(
                    onClick = {
                        if (isEnabled) {
                            when {
                                isFullMode || isMinimalMode -> onSkipOnce()
                                isCompactMode && skipExpanded -> onSkipOnce()
                                isCompactMode -> expandedText = "skip"
                            }
                        }
                    },
                    modifier = Modifier
                        .size(36.dp)
                        .then(
                            if (isFullMode) Modifier.padding(start = 20.dp)
                            else Modifier
                        )
                ) {
                    if (isSkipActive) {  // Use debounced value here
                        Icon(
                            imageVector = Icons.Default.SettingsBackupRestore,
                            contentDescription = "unskip",
                            tint = if (isEnabled) iconColor else disabledColor,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.skip_one2),
                            contentDescription = "skip",
                            tint = if (isEnabled) iconColor else disabledColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                AnimatedVisibility(
                    visible = when {
                        isFullMode -> isEnabled
                        isCompactMode -> skipExpanded && isEnabled
                        else -> false
                    },
                    enter = fadeIn() + expandHorizontally(),
                    exit = fadeOut() + shrinkHorizontally()
                ) {
                    Text(
                        text = if (debouncedIsSkipActive) "unskip" else "skip once",  // Use debounced value here
                        style = MaterialTheme.typography.bodyMedium,
                        color = textColor,
                        modifier = Modifier
                            .then(
                                when {
                                    isMinimalMode -> Modifier
                                    isFullMode -> Modifier
                                        .padding(start = 11.dp)
                                        .offset(x = -1.dp)
                                    isCompactMode -> Modifier.padding(horizontal = 2.dp)
                                    else -> Modifier
                                }
                            )
                            .clickable(
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() }
                            ) {
                                if (isEnabled) onSkipOnce()
                            },
                        maxLines = 1
                    )
                }
            }
            Box(modifier = dividerModifier)
        }
    }
}
///**
// * Helper function to format a timestamp into full readable text
// * @param timestamp The timestamp to format
// * @param currentTime Current time for comparison
// * @return Formatted string like "Monday, December 25 at 8:30 AM"
// */
//fun formatTimestampFull(
//    timestamp: Long
//): String {
//    val dayFormat = SimpleDateFormat("EEEE", Locale.getDefault()) // Full day name
//    val dateFormat = SimpleDateFormat("MMMM d", Locale.getDefault()) // Full month name
//    val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault()) // Time with AM/PM
//
//    val dayStr = dayFormat.format(timestamp)
//    val dateStr = dateFormat.format(timestamp)
//    val timeStr = timeFormat.format(timestamp)
//
//    return "$dayStr, $dateStr at $timeStr"
//}