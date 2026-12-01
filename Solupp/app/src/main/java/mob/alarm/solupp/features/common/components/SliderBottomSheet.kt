package mob.alarm.solupp.features.common.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.CircleShape

// Compose Material3
import androidx.compose.material3.*

// Compose Runtime
import androidx.compose.runtime.*

// Compose UI
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import kotlinx.coroutines.delay
import kotlinx.coroutines.launch


import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SliderBottomSheet(
    title: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    suffix: String,
    stepSize: Float = 1f,
    decimalPlaces: Int = 0,
    onDismiss: () -> Unit,
    onApply: (Float) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var localValue by remember { mutableFloatStateOf(value) }
    val colorScheme = MaterialTheme.colorScheme

    val displayValue = when {
        decimalPlaces > 0 -> String.format("%.${decimalPlaces}f", localValue)
        else -> localValue.toInt().toString()
    }

    val steps = if (stepSize > 0f && valueRange.endInclusive > valueRange.start) {
        ((valueRange.endInclusive - valueRange.start) / stepSize).toInt() - 1
    } else {
        0
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        sheetGesturesEnabled = false,
        scrimColor = Color.Black.copy(alpha = 0.7f),
        tonalElevation = 15.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 26.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = title,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.onSurface,
                    maxLines = 2,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "$displayValue$suffix",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = FontFamily.Monospace,
                    color = colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp),
                    )
            }

            Slider(
                value = localValue,
                onValueChange = { rawValue ->
                    localValue = if (stepSize > 0f) {
                        val snapped = (rawValue / stepSize).roundToInt() * stepSize
                        snapped.coerceIn(valueRange.start, valueRange.endInclusive)
                    } else {
                        rawValue
                    }
                },
                valueRange = valueRange,
                steps = steps.coerceAtLeast(0),
                colors = SliderDefaults.colors(
                    thumbColor = colorScheme.primary,
                    activeTrackColor = colorScheme.primary,
                    inactiveTrackColor = colorScheme.surfaceVariant.copy(alpha = 0.3f)
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp, start= 5.dp, end = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatStepValue(valueRange.start, decimalPlaces) + suffix,
                    fontSize = 11.sp,
                    color = colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatStepValue(valueRange.endInclusive, decimalPlaces) + suffix,
                    fontSize = 11.sp,
                    color = colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            sheetState.hide()
                            delay(100.milliseconds)
                            onDismiss()
                        }
                    },
                    modifier = Modifier,
                    border = null,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = colorScheme.onSurface
                    )
                ) {
                    Text(text = "cancel", fontSize = 13.sp)
                }
                Spacer(modifier = Modifier.width(50.dp))
                Button(
                    onClick = {
                        onApply(localValue)
                        scope.launch {
                            sheetState.hide()
                            delay(100)
                            onDismiss()
                        }
                    },
                    modifier = Modifier.wrapContentSize(),
                    shape = CircleShape
                ) {
                    Text(text = "  apply  ", fontSize = 13.sp)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

private fun formatStepValue(value: Float, decimalPlaces: Int): String {
    return if (decimalPlaces > 0) {
        String.format("%.${decimalPlaces}f", value)
    } else {
        value.toInt().toString()
    }
}

