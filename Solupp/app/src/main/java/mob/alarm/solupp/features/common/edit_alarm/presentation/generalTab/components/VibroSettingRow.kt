package mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.components

import android.util.Log
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import mob.alarm.solupp.core.ui.theme.LocalSurfaceOpacity
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun VibroSettingRow(
    viewmodelVibro: Int,
    onVibroChange: (Int) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val textColor = colorScheme.onSurface.copy(alpha = 0.8f)

    var showVibrationBottomSheet by remember { mutableStateOf(false) }

    val vibroMode by remember(viewmodelVibro) { mutableStateOf(


        when {
            viewmodelVibro >= 255 -> "${viewmodelVibro} · Max"
            viewmodelVibro > 200 -> "${viewmodelVibro} · Very Strong"
            viewmodelVibro > 135 -> "${viewmodelVibro} · Strong"
            viewmodelVibro > 65 -> "${viewmodelVibro} · Medium"
            viewmodelVibro > 0 -> "${viewmodelVibro} · Weak"
            else -> "Off"
        }
    )
    }

    // Bottom Sheet
    if (showVibrationBottomSheet) {
        VibrationBottomSheet(
            onDismiss = { showVibrationBottomSheet = false },
            onSelectVibroValue = {
                onVibroChange(it)
//                                 showVibrationBottomSheet = false
            },
            selectedVibroValue = viewmodelVibro
        )
    }

    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth().offset(y= (-6).dp)
            .clickable {
                showVibrationBottomSheet = true
            }
            .padding(horizontal = 20.dp, vertical = 5.dp)
    ) {
        Text(
            text = "VibrAtion",
            style = MaterialTheme.typography.labelMedium,
            color = textColor,
        )

        Text(
            text = vibroMode,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Normal,
            color = textColor.copy(0.66f)
        )
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VibrationBottomSheet(
    onDismiss: () -> Unit,
    onSelectVibroValue: (Int) -> Unit,
    selectedVibroValue: Int
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    var localVibro by remember { mutableStateOf(selectedVibroValue) }

    Log.d("selectedVibroValue (inCalendar)", "${selectedVibroValue}")

    ModalBottomSheet(
        onDismissRequest = { onDismiss() },
        sheetState = sheetState,
        dragHandle = null,
        sheetGesturesEnabled = false,
        scrimColor = Color.Black.copy(alpha = 0.7f),
        tonalElevation = 15.dp,
    ) {
        val opacity = LocalSurfaceOpacity.current
        val colorScheme = MaterialTheme.colorScheme
        val sliderColor = remember { if(opacity!=0.87f) colorScheme.primary.copy(alpha = 0.12f + opacity*0.3f) else colorScheme.inverseOnSurface }
        val tickColor = remember {colorScheme.onSurfaceVariant.copy(alpha = 0.15f)}




        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
        ) {
            item("slider") {


                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            modifier = Modifier.padding(start = 5.dp),
                            text = "vibrAtion",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            modifier = Modifier.offset(x = (-8.dp), y = 2.dp),
                            text = localVibro.toString(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))


                    Slider(
                        value = localVibro.toFloat(),
                        onValueChange = { localVibro = it.toInt() },
                        valueRange = 0f..255f,
                        steps = 257,

                        colors = SliderDefaults.colors(
                            thumbColor = sliderColor,
                            activeTrackColor = sliderColor,
                            activeTickColor = sliderColor,
                            inactiveTrackColor = tickColor,
                            inactiveTickColor =  tickColor,
                        )
                    )
                }


            }

            item("spacer") {
                Spacer(modifier = Modifier.height(18.dp))
            }



            item("confirmation_buttons") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "  cancel  ",
                        color = colorScheme.onSurface,
                        modifier = Modifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {

                                scope.launch {
                                    sheetState.hide()
                                    onDismiss()
                                }

                            }
//                            .padding(horizontal = 16.dp)
                            .align(Alignment.CenterVertically),
                        fontSize = 13.5.sp
                    )

                    Spacer(modifier = Modifier.width(50.dp))

                    Button(
                        onClick = {
                            onSelectVibroValue(localVibro.toInt())
                            scope.launch {
                                sheetState.hide()
                                onDismiss()
                            }
                        },
                        colors = ButtonDefaults.buttonColors().copy(containerColor = colorScheme.inverseOnSurface) ,
                        modifier = Modifier.wrapContentHeight()
                    ) {
                        Text("  apply  ", fontSize = 13.4.sp,                        color = colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}


