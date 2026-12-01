package mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.components

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import mob.alarm.solupp.core.ui.theme.LocalSurfaceOpacity
import mob.alarm.solupp.features.common.edit_alarm.presentation.SoundTab.sound_list_item.PhaseButtons

@Composable
fun VolumeSlider(
    viewmodelPTVolume: Float,
    viewmodelPOVolume: Float,
    onPTVolumeSave: (Float) -> Unit = {},
    onPOVolumeSave: (Float) -> Unit = {},
) {

    val opacity = LocalSurfaceOpacity.current

    val MAX_PHASE_1_VOLUME = 0.505f


    var localPOVolume by remember { mutableStateOf(viewmodelPOVolume) }
    var localPTVolume by remember { mutableStateOf(viewmodelPTVolume) }
    var phase by remember { mutableStateOf(false) }
    Log.d("Volume recomposition", "viewmodel: ${viewmodelPOVolume} , local:${localPOVolume}")

    val colorScheme = MaterialTheme.colorScheme

    val textColor = remember { colorScheme.onBackground.copy(0.7f) }
    val percentColor = remember { colorScheme.onBackground }


    val sliderColor = remember { if(opacity!=0.87f) colorScheme.primary.copy(alpha = 0.12f + opacity*0.22f) else colorScheme.inverseOnSurface }






    LaunchedEffect(viewmodelPOVolume, viewmodelPTVolume) {
        localPOVolume = viewmodelPOVolume
        localPTVolume = viewmodelPTVolume
    }





            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 3.dp, end = 3.dp, top = 10.dp)
                    .drawBehind {
                        val strokeWidth = 0.5.dp.toPx()
                        val color = colorScheme.onSurfaceVariant.copy(alpha = 0.2f)

                        drawLine(
                            color = color,
                            start = Offset(size.width * 0.5f, 0f),
                            end = Offset(size.width - 25f, 0f),
                            strokeWidth = strokeWidth
                        )

                        drawLine(
                            color = color,
                            start = Offset(25f, size.height + 4f),
                            end = Offset(size.width - 25f, size.height + 4f),
                            strokeWidth = strokeWidth
                        )
                    }
            ) {
                // Declare state variables
                var availableWidth by remember { mutableStateOf(0) }
                val textMeasurer = rememberTextMeasurer()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    PhaseButtons(
                        selected = phase,
                        onToggle = { phase = !phase }
                    )

                    // Text that adapts: "Alarm Volume" → "Volume" → disappears
                    var availableWidth by remember { mutableStateOf(0) }
                    val textMeasurer = rememberTextMeasurer()

                    // Measure the text widths
                    val fullTextWidth = textMeasurer.measure(
                        text = "Alarm Volume",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.W600
                        )
                    ).size.width

                    val shortTextWidth = textMeasurer.measure(
                        text = "Volume",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.W600
                        )
                    ).size.width

                    // Use a layout modifier to get the actual available width
                    val displayText = remember(availableWidth) {
                        when {
                            availableWidth >= fullTextWidth -> "Alarm Volume"
                            availableWidth >= shortTextWidth -> "Volume"
                            else -> ""
                        }
                    }

                    // Spacer that takes up the remaining space, and we measure it
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .onGloballyPositioned { coordinates ->
                                // This gives us the actual space available for text
                                val newWidth = coordinates.size.width
                                if (availableWidth != newWidth) {
                                    availableWidth = newWidth
                                }
                            }
                    ) {
                        if (displayText.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = displayText,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.W600,
                                    color = textColor,
                                    modifier = Modifier.offset(y = (-4).dp, x = (-2).dp)
                                )
                            }
                        }
                    }

                    Text(
                        modifier = Modifier
                            .offset(x = (-9).dp, y = (-5).dp),
                        text = "${(localPTVolume * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.W600,
                        color = textColor
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Slider(
                    value = localPTVolume,
                    onValueChange = { newVolume ->
                        if (phase) {
                            localPOVolume = newVolume * MAX_PHASE_1_VOLUME
                        } else {
                            localPTVolume = newVolume
                        }
                    },
                    onValueChangeFinished = {
                        if (phase) {
                            onPOVolumeSave(localPOVolume)
                        } else {
                            onPTVolumeSave(localPTVolume)
                        }
                    },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = sliderColor,
                        activeTrackColor = sliderColor,
                        inactiveTrackColor = colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.padding(start = 9.dp, end = 16.dp)
                )

                GhostVolumeIndicator(
                    volume = localPOVolume,
                    label = "p1",
                    max_volume = MAX_PHASE_1_VOLUME
                )
            }

}


@Composable
fun GhostVolumeIndicator(
    volume: Float,
    label: String,
    max_volume: Float = 1f
) {
    val colorScheme = MaterialTheme.colorScheme


    // Ghost label and percentage
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = colorScheme.surface,
            )
            .padding(start = 13.dp, end = 15.dp, top = 7.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.offset(y= (-0.5).dp)

        )


        Box(
            modifier = Modifier
                .weight(1f)
                .height(4.dp)

        ) {
            Box(
                modifier = Modifier
                    .padding(start = 10.dp, end = 12.dp)
                    .fillMaxWidth(volume * (1f / max_volume))
                    .fillMaxHeight()

                    .background(
                        color = colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(2.dp)
                    )

            )
        }


        Text(
            text = "${(volume*100).toInt()}%",
            style = MaterialTheme.typography.labelSmall,
//            fontWeight = FontWeight.SemiBold,
            color = colorScheme.onSurfaceVariant.copy(alpha = 0.66f),
            modifier = Modifier.offset(y= (-1).dp)
        )
    }


}