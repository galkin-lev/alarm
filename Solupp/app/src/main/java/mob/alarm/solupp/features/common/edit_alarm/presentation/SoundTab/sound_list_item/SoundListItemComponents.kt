package mob.alarm.solupp.features.common.edit_alarm.presentation.SoundTab.sound_list_item

import AlarmDays.daysList
import android.util.Log
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mob.alarm.solupp.features.common.data.AlarmSound
import mob.alarm.solupp.features.common.edit_alarm.components.sound_list_item.SoundDurationBadge


// no excessive recompositions, stable
@Composable
fun DaysAndDurationSection(
    sound: AlarmSound,
    duration: Int,
    isPlaying: Boolean,
    onPlayToggle: () -> Unit,
    colorScheme: ColorScheme,
) {


    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {

        Row(
            horizontalArrangement = Arrangement.spacedBy(5.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.offset(y = -2.dp, x = 10.dp)
//            modifier = Modifier.offset(y = -4.dp, x = 14.dp)
        ) {
            daysList.forEach { dayChar ->
                val isSelectedPT = AlarmDays.hasDay(sound.daysPT, dayChar)
                val isSelectedPO = AlarmDays.hasDay(sound.daysPO, dayChar)

                DayText(
                    dayChar = dayChar,
                    isSelectedPT = isSelectedPT,
                    isSelectedPO = isSelectedPO,
                    colorScheme = colorScheme
                )
            }
        }

        SoundDurationBadge(
            duration = duration,
            fileUri = sound.uri,
            isPlaying = isPlaying,
            onPlayToggle = onPlayToggle
        )
    }
}

@Composable
private fun DayText(
    dayChar: Char,
    isSelectedPT: Boolean,
    isSelectedPO: Boolean,
    colorScheme: ColorScheme
) {

    val phaseTwoIndicator = remember(isSelectedPO) {
        if (isSelectedPO) {
            Modifier.drawBehind {
                drawLine(
                    color = colorScheme.secondary.copy(0.8f),
                    start = Offset(0f, size.height),
                    end = Offset(size.width, size.height),
                    strokeWidth = 1.dp.toPx()
                )
            }
        } else {
            Modifier
        }
    }


    Text(
        text = dayChar.toString(),
        fontSize = 12.sp,
        fontWeight = if (isSelectedPT) FontWeight.Bold else FontWeight.Normal,
        color = if (isSelectedPT)
            colorScheme.primary
        else
            colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
        letterSpacing = 0.7.sp,
        modifier = phaseTwoIndicator
    )
}

// ============== DAY PICKER SECTION ==============
//@Composable
//fun DayPickerSection(
////    visible: Boolean,
//    sound: AlarmSound,
//    onUpdatePTDays: (Int) -> Unit,
//    onUpdatePODays: (Int) -> Unit,
//    colorScheme: ColorScheme,
//) {
////    var phase by remember { mutableStateOf(false) }
////    val content = remember(sound) {
////        @Composable {
////            Column {
////                Spacer(modifier = Modifier.height(10.dp))
////                Divider(
////                    color = colorScheme.outlineVariant.copy(alpha = 0.25f),
////                    thickness = 0.5.dp
////                )
////                Spacer(modifier = Modifier.height(10.dp))
////
////                DayToggleRow(
////                    sound = sound,
////                    onUpdatePTDays = onUpdatePTDays,
////                    onUpdatePODays = onUpdatePODays,
////                    phase = phase
////                )
////
////                Spacer(modifier = Modifier.height(13.dp))
////
////                PresetButtonsRow(
////                    onUpdatePTDays = onUpdatePTDays,
////                    onUpdatePODays = onUpdatePODays,
////                    daysPT = sound.daysPT,
////                    daysPO = sound.daysPO,
////                    changePhase = { phase = it },
////                    phase = phase
////                )
////            }
////        }
////    }
//
//
////        Column {
////            Divider(
////                color = colorScheme.outlineVariant.copy(alpha = 0.25f),
////                thickness = 0.5.dp,
////                modifier = Modifier.padding(vertical = 10.dp)
////            )
////
////            DayToggleRow(
////                sound = sound,
////                onUpdatePTDays = onUpdatePTDays,
////                onUpdatePODays = onUpdatePODays,
////                phase = phase
////            )
////
////            Spacer(modifier = Modifier.height(13.dp))
////
////            PresetButtonsRow(
////                onUpdatePTDays = onUpdatePTDays,
////                onUpdatePODays = onUpdatePODays,
////                daysPT = sound.daysPT,
////                daysPO = sound.daysPO,
////                changePhase = { phase = it },
////                phase = phase,
////                colorScheme = colorScheme
////            )
////        }
//
//
////        content()
//
//}

// ============== DAY TOGGLE ROW ==============
@Composable
fun DayToggleRow(
    sound: AlarmSound,
    onUpdatePTDays: (Int) -> Unit,
    onUpdatePODays: (Int) -> Unit,
    phase: Boolean
) {


    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        daysList.forEach { dayChar ->
            val isSelectedPT = AlarmDays.hasDay(sound.daysPT, dayChar)
            val isSelectedPO = AlarmDays.hasDay(sound.daysPO, dayChar)

            // Stable key for each toggle
            key(dayChar) {
                DayToggleButtonSmall(
                    dayChar = dayChar,
                    isSelectedPT = isSelectedPT,
                    isSelectedPO = isSelectedPO,
                    phase = phase,
                    onClick = {
                        if (phase) {
                            val newDays = if (isSelectedPO) {
                                AlarmDays.removeDay(sound.daysPO, dayChar)
                            } else {
                                AlarmDays.addDay(sound.daysPO, dayChar)
                            }
                            onUpdatePODays(newDays)


                        } else {
                            val newDays = if (isSelectedPT) {
                                AlarmDays.removeDay(sound.daysPT, dayChar)
                            } else {
                                AlarmDays.addDay(sound.daysPT, dayChar)
                            }
                            onUpdatePTDays(newDays)

                        }

                    }
                )
            }
        }
    }
}

@Composable
fun DayToggleButtonSmall(
    dayChar: Char,
    isSelectedPT: Boolean,
    isSelectedPO: Boolean,
    phase: Boolean,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme

    val isSelected = if (phase) isSelectedPO else isSelectedPT

    val backgroundColor = when {
        isSelected && phase -> colorScheme.secondary.copy(alpha = 0.8f)
        isSelected && !phase -> colorScheme.primary.copy(alpha = 0.8f)
        else -> colorScheme.surfaceVariant
    }

    val contentColor = when {
        isSelected && phase -> colorScheme.onSecondary
        isSelected && !phase -> colorScheme.onPrimary
        else -> colorScheme.onSurfaceVariant
    }


    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(backgroundColor)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = dayChar.toString(),
            style = MaterialTheme.typography.headlineMedium.copy(
                platformStyle = PlatformTextStyle(
                    includeFontPadding = false
                ),
                lineHeight = 9.sp
            ),
            modifier = Modifier.align(Alignment.Center),
            color = contentColor,


            fontSize = 10.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
        )
    }


}





// ============== PRESET BUTTONS ==============
@Composable
fun PresetButtonsRow(
//    daysPT: Int,
//    daysPO: Int,
    onEverydayToggle: () -> Unit,
    isEveryday: Boolean,
//    onUpdatePTDays: (Int) -> Unit,
//    onUpdatePODays: (Int) -> Unit,
    changePhase: (Boolean) -> Unit,
    phase: Boolean,
    colorScheme: ColorScheme
) {
//    val colorScheme = MaterialTheme.colorScheme
    val checkboxColor = remember(phase) { if (phase) colorScheme.secondary.copy(alpha = 0.9f)
    else colorScheme.primary.copy(alpha = 0.9f) }


//    val isEveryday = if (phase) daysPO == AlarmDays.ALL_DAYS else daysPT == AlarmDays.ALL_DAYS
//    val onEverydayToggle = {
//        val newDays = if (isEveryday) AlarmDays.DEFAULT else AlarmDays.ALL_DAYS
//        if (phase) onUpdatePODays(newDays) else onUpdatePTDays(newDays)
//    }

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        PhaseButtons(selected = phase, onToggle = changePhase, modifier = Modifier.padding(top = 8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onEverydayToggle() }
//                .padding(horizontal = 10.dp)
                .padding(bottom = 3.dp, end = 5.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            Checkbox(
                checked = isEveryday,
                colors = CheckboxDefaults.colors().copy(
                    checkedBoxColor = checkboxColor,
                    checkedBorderColor = checkboxColor
                ),
                onCheckedChange = { onEverydayToggle() }
            )
            Text("everyday", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = colorScheme.onSurface)
        }
    }
}


@Composable
fun PhaseButtons(
    selected: Boolean,  // phase1=true | phase2=false ig
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme

    Row(
        modifier = modifier
            .background(
                colorScheme.surfaceBright.copy(alpha = 0.5f),
                RoundedCornerShape(20.dp)
            )
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {



        TextButton(
            onClick = { onToggle(false) },
            colors = ButtonDefaults.textButtonColors(
                containerColor = if (!selected) colorScheme.surfaceDim.copy(0.8f) else Color.Transparent
            ),
            shape = RoundedCornerShape(50.dp),
            modifier = Modifier
//                .wrapContentHeight()
                .height(32.dp)

        ) {

            Text(
                "phase 2",
                color = if (selected) colorScheme.primary.copy(0.4f) else colorScheme.onSurface.copy(
                    0.6f
                ),
                fontSize = 11.sp,
                fontWeight = if (!selected) FontWeight.Medium else FontWeight.Normal,
                style = MaterialTheme.typography.labelSmall.copy(
                    platformStyle = PlatformTextStyle(
                        includeFontPadding = false
                    ),
                    lineHeight = 9.sp
                )
            )
        }


        TextButton(
            onClick = { onToggle(true) },
            colors = ButtonDefaults.textButtonColors(
                containerColor = if (selected) colorScheme.surfaceDim.copy(0.8f) else Color.Transparent
            ),
            shape = RoundedCornerShape(50.dp),
            modifier = Modifier
//                .wrapContentHeight()
                .height(32.dp)
        ) {
            Text(
                "phase 1",
                color = if (!selected) colorScheme.primary.copy(0.4f) else colorScheme.onSurface.copy(
                    0.6f
                ),
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                style = MaterialTheme.typography.labelSmall.copy(
                    platformStyle = PlatformTextStyle(
                        includeFontPadding = false
                    ),
                    lineHeight = 9.sp
                )
            )
        }

    }

}


@Composable
fun DeleteOverlaySection(
    visible: Boolean,
    onRemove: () -> Unit,
    onCancel: () -> Unit,
    colorScheme: ColorScheme,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(500)),
        exit = fadeOut(animationSpec = tween(500))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colorScheme.tertiary.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                .clip(RoundedCornerShape(12.dp))
                .clickable { onCancel() },
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onCancel,
                    modifier = Modifier.weight(1f),
                    colors = ButtonColors(
                        containerColor = colorScheme.surface,
                        contentColor = colorScheme.onSurface,
                        disabledContainerColor = colorScheme.surface,
                        disabledContentColor = colorScheme.onSurface
                    )
                ) {
                    Text(
                        "cancel",
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                    )
                }

                Button(
                    onClick = {
                        onRemove()
                        onCancel()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.errorContainer,
                        contentColor = colorScheme.onErrorContainer
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("delete", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }
        }
    }
}


// ============== HELPER EXTENSIONS ==============
//object AlarmDays {
//
//}