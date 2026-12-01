package mob.alarm.solupp.features.settings.alarm_defaults.components

import mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.components.alarmTopRow.TextWithLines
import android.util.Log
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import mob.alarm.solupp.core.ui.theme.LocalSurfaceOpacity

@Composable
fun AdaptiveAlarmDefaultsRow(
    onPreviewAlarm: () -> Unit,
    modifier: Modifier = Modifier
) {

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

    // ---- NEW: track first launch to show unfolded compact initially ----
    var isFirstLaunch by remember { mutableStateOf(true) }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val maxWidthPx = constraints.maxWidth
        val maxWidthDp = with(density) { maxWidthPx.toDp() }
        val safeMaxWidth = (maxWidthPx * 0.95f).toInt()

        // ---- NEW: only allow full layout if available width > 1000.dp ----
        val showFullLayout = maxWidthDp > 300.dp

        SubcomposeLayout { constraints ->
            val measureUnconstrained = constraints.copy(maxWidth = Constraints.Infinity)

            // Measure FULL layout only if allowed
            val fullWidth = if (showFullLayout) {
                val fullPlaceables = subcompose("full") {
                    FullLayout(
                        timeText = "Added time",
                        onPreviewAlarm = onPreviewAlarm,
                        dividerModifier = horizontalDividerModifier,
                        colorScheme = colorScheme,
                    )
                }
                fullPlaceables.first()
                    .measure(measureUnconstrained)
                    .width
                    .also { w ->
                        Log.d(
                            "AdaptiveAlarmRow",
                            "FULL measured: ${w}px (${with(density) { w.toDp() }}dp)"
                        )
                    }
            } else {
                Int.MAX_VALUE // skip full layout
            }

            // Measure MINIMAL layout
            val minimalPlaceables = subcompose("minimal") {
                MinimalLayout(
                    timeText = "Added time",
                    onPreviewAlarm = onPreviewAlarm,
                    colorScheme = colorScheme,
                    dividerModifier = horizontalDividerModifier,
                )
            }
            val minimalWidth = minimalPlaceables.first()
                .measure(measureUnconstrained)
                .width

            val layoutType = when {
                fullWidth <= safeMaxWidth -> "FULL"
                else -> "MINIMAL"
            }

            // Render chosen layout with actual constraints
            val finalPlaceable = when (layoutType) {
                "FULL" -> subcompose("full_final") {
                    FullLayout(
                        timeText = "Added time",
                        onPreviewAlarm = onPreviewAlarm,
                        dividerModifier = horizontalDividerModifier,
                        colorScheme = colorScheme,
                    )
                }.first().measure(constraints)

                else -> subcompose("minimal_final") {
                    MinimalLayout(
                        timeText = "Added time",
                        onPreviewAlarm = onPreviewAlarm,
                        colorScheme = colorScheme,
                        dividerModifier = horizontalDividerModifier,
                    )
                }.first().measure(constraints)
            }


            layout(finalPlaceable.width, finalPlaceable.height) {
                finalPlaceable.placeRelative(0, 0)
            }



        }
    }
}


@Composable
private fun FullLayout(
    timeText: String,
    onPreviewAlarm: () -> Unit,
    dividerModifier: Modifier,
    colorScheme: ColorScheme,
) {
    Row(
        modifier = Modifier
            .padding(top = 10.dp, bottom = 5.dp, end = 3.dp)
            .wrapContentWidth(),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextWithLines(text = timeText)

        val unfoldedColor = remember { colorScheme.onSurfaceVariant.copy(alpha = 0.45f) }

        Column(
            modifier = Modifier.padding(start = 15.dp)
        ) {
            Box(modifier = dividerModifier)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                IconButton(
                    onClick = onPreviewAlarm,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayCircle,
                        contentDescription = "Test Ring",
                        tint = unfoldedColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = "preview",
                    style = MaterialTheme.typography.bodyMedium,
                    color = unfoldedColor,
                    modifier = Modifier.clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) { onPreviewAlarm() }
                )

                // Only show skip icon and text if showSkipButton
            }
            Box(modifier = dividerModifier)
        }
    }
}

@Composable
private fun MinimalLayout(
    timeText: String,
    onPreviewAlarm: () -> Unit,
    colorScheme: ColorScheme,
    dividerModifier: Modifier,
) {
    Row(
        modifier = Modifier
            .padding(top = 10.dp, bottom = 5.dp, end = 3.dp)
            .wrapContentWidth(),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextWithLines(text = timeText)

        val foldedColor = remember { colorScheme.onSurfaceVariant.copy(alpha = 0.5f) }

        Column(
            modifier = Modifier.padding(start = 15.dp)
        ) {
            Box(modifier = dividerModifier)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                IconButton(
                    onClick = onPreviewAlarm,
                    modifier = Modifier.size(36.dp)
                ) {



                    Icon(
                        imageVector = Icons.Default.PlayCircle,
                        contentDescription = "Test Ring",
                        tint = foldedColor,
                        modifier = Modifier.size(18.dp)
                    )


                }

                // Only show skip icon if showSkipButton
            }
            Box(modifier = dividerModifier)
        }
    }
}