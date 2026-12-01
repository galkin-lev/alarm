//// features/common/edit_alarm/presentation/EditAlarmSoundTab.kt
//package mob.alarm.solupp.features.common.edit_alarm.presentation
//
//import android.util.Log
//import androidx.activity.compose.rememberLauncherForActivityResult
//import androidx.activity.result.contract.ActivityResultContracts
//import androidx.compose.animation.*
//import androidx.compose.animation.core.Animatable
//import androidx.compose.animation.core.Spring
//import androidx.compose.animation.core.spring
//import androidx.compose.foundation.background
//import androidx.compose.foundation.clickable
//import androidx.compose.foundation.combinedClickable
//import androidx.compose.foundation.layout.*
//import androidx.compose.foundation.lazy.LazyColumn
//import androidx.compose.foundation.lazy.items
//import androidx.compose.foundation.lazy.rememberLazyListState
//import androidx.compose.foundation.shape.CircleShape
//import androidx.compose.foundation.shape.RoundedCornerShape
//import androidx.compose.material.icons.Icons
//import androidx.compose.material.icons.filled.*
//import androidx.compose.material3.*
//import androidx.compose.runtime.*
//import androidx.compose.ui.Alignment
//import androidx.compose.ui.Modifier
//import androidx.compose.ui.draw.clip
//import androidx.compose.ui.graphics.Color
//import androidx.compose.ui.graphics.graphicsLayer
//import androidx.compose.ui.res.painterResource
//import androidx.compose.ui.text.font.FontWeight
//import androidx.compose.ui.unit.dp
//import androidx.compose.ui.unit.sp
//import coil3.compose.AsyncImage
//import mob.alarm.solupp.R
//import mob.alarm.solupp.features.common.data.data.Alarm
//import mob.alarm.solupp.features.common.data.data.AlarmSoundWithMetadata
//import mob.alarm.solupp.features.common.edit_alarm.EditAlarmEvent
//import mob.alarm.solupp.features.common.edit_alarm.RotationState
//import java.io.File
//
//@Composable
//fun EditAlarmSoundTab(
//    alarmSoundsWithMetadata: List<AlarmSoundWithMetadata>,
//    alarm: Alarm,
//    onEvent: (EditAlarmEvent) -> Unit,
//    rotationState: RotationState
//) {
//    val audioPicker = rememberLauncherForActivityResult(
//        contract = ActivityResultContracts.GetContent()
//    ) { uri ->
//        uri?.let {
//            onEvent(EditAlarmEvent.SelectAudio(it.toString()))
//        }
//    }
//
//    val listState = rememberLazyListState()
//    val isScrolling by remember { derivedStateOf { listState.isScrollInProgress } }
//
//    LazyColumn(
//        modifier = Modifier.fillMaxSize(),
//        verticalArrangement = Arrangement.spacedBy(12.dp),
//        state = listState
//    ) {
//        item(key = "add_sound_button") {
//            Card(
//                modifier = Modifier
//                    .fillMaxWidth()
//                    .clickable { audioPicker.launch("audio/*") },
//                colors = CardDefaults.cardColors(
//                    containerColor = MaterialTheme.colorScheme.surfaceVariant
//                ),
//                shape = RoundedCornerShape(12.dp)
//            ) {
//                Row(
//                    modifier = Modifier
//                        .fillMaxWidth()
//                        .padding(16.dp),
//                    horizontalArrangement = Arrangement.Center,
//                    verticalAlignment = Alignment.CenterVertically
//                ) {
//                    Icon(
//                        Icons.Default.Add,
//                        contentDescription = "Add Sound",
//                        tint = MaterialTheme.colorScheme.primary
//                    )
//                    Spacer(modifier = Modifier.width(8.dp))
//                    Text(
//                        "Add Sound",
//                        fontWeight = FontWeight.Medium,
//                        color = MaterialTheme.colorScheme.primary
//                    )
//                }
//            }
//        }
//
//        if (alarmSoundsWithMetadata.isEmpty()) {
//            item(key = "empty_state") {
//                Card(
//                    modifier = Modifier.fillMaxWidth(),
//                    colors = CardDefaults.cardColors(
//                        containerColor = MaterialTheme.colorScheme.surfaceVariant
//                    ),
//                    shape = RoundedCornerShape(12.dp)
//                ) {
//                    Text(
//                        text = "No sounds added. Tap 'Add Sound' to add one.",
//                        modifier = Modifier.padding(16.dp),
//                        color = MaterialTheme.colorScheme.onSurfaceVariant
//                    )
//                }
//            }
//        } else {
//            items(
//                items = alarmSoundsWithMetadata,
//                key = { it.alarmSound.uri }
//            ) { soundWithMetadata ->
//                val sound = soundWithMetadata.alarmSound
//
//                val isPlaying by remember(
//                    rotationState.isPlaying,
//                    rotationState.playingSoundUri,
//                    sound.uri
//                ) {
//                    derivedStateOf {
//                        rotationState.isPlaying && rotationState.playingSoundUri == sound.uri
//                    }
//                }
//
//                val rotationAngle by remember(isPlaying, rotationState.currentAngle) {
//                    derivedStateOf {
//                        if (isPlaying) rotationState.currentAngle else 0f
//                    }
//                }
//
//                SoundListItem(
//                    soundWithMetadata = soundWithMetadata,
//                    isPlaying = isPlaying,
//                    isScrolling = isScrolling,
//                    rotationAngle = rotationAngle,
//                    onPlayToggle = {
//                        onEvent(EditAlarmEvent.TogglePlaySound(sound.uri))
//                    },
//                    onRemove = {
//                        onEvent(EditAlarmEvent.RemoveSound(sound.uri))
//                    },
//                    onUpdateDays = { newDays ->
//                        onEvent(EditAlarmEvent.UpdateSoundDays(sound.uri, newDays))
//                    }
//                )
//            }
//
//            item(key = "clear_all_button") {
//                Button(
//                    onClick = {
//                        onEvent(EditAlarmEvent.StopAllSounds)
//                        onEvent(EditAlarmEvent.ClearAllSounds)
//                    },
//                    modifier = Modifier
//                        .fillMaxWidth()
//                        .height(48.dp),
//                    colors = ButtonDefaults.buttonColors(
//                        containerColor = MaterialTheme.colorScheme.errorContainer
//                    ),
//                    shape = RoundedCornerShape(12.dp)
//                ) {
//                    Text(
//                        "Clear All Sounds",
//                        color = MaterialTheme.colorScheme.error,
//                        fontWeight = FontWeight.Medium
//                    )
//                }
//            }
//        }
//    }
//}
//
//@Composable
//private fun SoundListItem(
//    soundWithMetadata: AlarmSoundWithMetadata,
//    isPlaying: Boolean,
//    isScrolling: Boolean,
//    rotationAngle: Float,
//    onPlayToggle: () -> Unit,
//    onRemove: () -> Unit,
//    onUpdateDays: (Int) -> Unit
//) {
//    val sound = soundWithMetadata.alarmSound
//    var showDeleteOverlay by remember { mutableStateOf(false) }
//    var showDayPicker by remember { mutableStateOf(false) }
//    val colorScheme = MaterialTheme.colorScheme
//
//    val animatedAngle = remember { Animatable(0f) }
//
//    LaunchedEffect(isPlaying) {
//        if (isPlaying) {
//            animatedAngle.snapTo(rotationAngle)
//        } else {
//            animatedAngle.animateTo(
//                targetValue = 0f,
//                animationSpec = spring(
//                    dampingRatio = Spring.DampingRatioMediumBouncy,
//                    stiffness = Spring.StiffnessMedium
//                )
//            )
//        }
//    }
//
//    LaunchedEffect(rotationAngle) {
//        if (isPlaying) {
//            animatedAngle.snapTo(rotationAngle)
//        }
//    }
//
//    LaunchedEffect(sound.uri) {
//        showDeleteOverlay = false
//    }
//
//    Box(
//        modifier = Modifier.fillMaxWidth()
//    ) {
//        Card(
//            modifier = Modifier
//                .fillMaxWidth()
//                .combinedClickable(
//                    onClick = { showDayPicker = !showDayPicker },
//                    onLongClick = { showDeleteOverlay = true }
//                ),
//            colors = CardDefaults.cardColors(
//                containerColor = colorScheme.surface
//            ),
//            shape = RoundedCornerShape(12.dp),
//            elevation = CardDefaults.cardElevation(2.dp)
//        ) {
//            Column(modifier = Modifier.padding(16.dp)) {
//                Row(
//                    modifier = Modifier.fillMaxWidth(),
//                    horizontalArrangement = Arrangement.spacedBy(12.dp),
//                    verticalAlignment = Alignment.CenterVertically
//                ) {
//                    // ✅ This recomposes (cheap - just reading a float)
//                    val currentAngle = if (isPlaying) rotationAngle else animatedAngle.value
//
//                    // ✅ Box with graphicsLayer - rotation at GPU level
//                    Box(
//                        modifier = Modifier
//                            .size(56.dp)
//                            .clip(CircleShape)
//                            .background(MaterialTheme.colorScheme.surfaceVariant)
//                            .graphicsLayer {
//                                rotationZ = currentAngle
//                            }
//                    ) {
//                        // ✅ StableImage - NEVER recomposes!
//                        StableImage(
//                            albumArtPath = soundWithMetadata.albumArtPath,
//                            title = soundWithMetadata.title
//                        )
//                    }
//
//                    Column(modifier = Modifier.weight(1f)) {
//                        Text(
//                            text = soundWithMetadata.title,
//                            fontWeight = FontWeight.Medium,
//                            fontSize = 15.sp,
//                            color = colorScheme.onBackground,
//                            maxLines = 1
//                        )
//
//                        Row(
//                            horizontalArrangement = Arrangement.spacedBy(2.dp),
//                            verticalAlignment = Alignment.CenterVertically
//                        ) {
//                            listOf('M', 'T', 'W', 'R', 'F', 'S', 'U').forEach { dayChar ->
//                                val isSelected = AlarmDays.hasDay(sound.days, dayChar)
//
//                                Text(
//                                    text = dayChar.toString(),
//                                    fontSize = 11.sp,
//                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
//                                    color = if (isSelected)
//                                        colorScheme.primary
//                                    else
//                                        colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
//                                    modifier = Modifier
//                                        .width(14.dp)
//                                        .padding(vertical = 1.dp)
//                                )
//                            }
//                        }
//
//                        if (soundWithMetadata.duration > 0) {
//                            Text(
//                                text = formatDuration(soundWithMetadata.duration),
//                                fontSize = 11.sp,
//                                color = colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
//                            )
//                        }
//                    }
//
//                    IconButton(
//                        onClick = onPlayToggle,
//                        modifier = Modifier.size(36.dp)
//                    ) {
//                        Icon(
//                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
//                            contentDescription = if (isPlaying) "Pause" else "Play",
//                            tint = colorScheme.primary
//                        )
//                    }
//                }
//
//                AnimatedVisibility(
//                    visible = showDayPicker,
//                    enter = expandVertically() + fadeIn(),
//                    exit = shrinkVertically() + fadeOut()
//                ) {
//                    Column {
//                        Spacer(modifier = Modifier.height(12.dp))
//                        Divider(color = colorScheme.outlineVariant.copy(alpha = 0.3f))
//                        Spacer(modifier = Modifier.height(12.dp))
//
//                        Row(
//                            modifier = Modifier.fillMaxWidth(),
//                            horizontalArrangement = Arrangement.SpaceEvenly
//                        ) {
//                            listOf('M', 'T', 'W', 'R', 'F', 'S', 'U').forEach { dayChar ->
//                                val isSelected = AlarmDays.hasDay(sound.days, dayChar)
//
//                                DayToggleButtonSmall(
//                                    dayChar = dayChar,
//                                    isSelected = isSelected,
//                                    onClick = {
//                                        val newDays = if (isSelected) {
//                                            AlarmDays.removeDay(sound.days, dayChar)
//                                        } else {
//                                            AlarmDays.addDay(sound.days, dayChar)
//                                        }
//                                        onUpdateDays(newDays)
//                                    }
//                                )
//                            }
//                        }
//
//                        Spacer(modifier = Modifier.height(8.dp))
//
//                        Row(
//                            modifier = Modifier.fillMaxWidth(),
//                            horizontalArrangement = Arrangement.spacedBy(4.dp)
//                        ) {
//                            Button(
//                                onClick = { onUpdateDays(0b01111111) },
//                                modifier = Modifier.weight(1f),
//                                colors = ButtonDefaults.outlinedButtonColors()
//                            ) {
//                                Text("All", fontSize = 11.sp)
//                            }
//                            Button(
//                                onClick = {
//                                    val weekdays = AlarmDays.M or AlarmDays.T or AlarmDays.W or AlarmDays.R or AlarmDays.F
//                                    onUpdateDays(weekdays)
//                                },
//                                modifier = Modifier.weight(1f),
//                                colors = ButtonDefaults.outlinedButtonColors()
//                            ) {
//                                Text("Weekdays", fontSize = 11.sp)
//                            }
//                            Button(
//                                onClick = { onUpdateDays(0b00000000) },
//                                modifier = Modifier.weight(1f),
//                                colors = ButtonDefaults.outlinedButtonColors()
//                            ) {
//                                Text("None", fontSize = 11.sp)
//                            }
//                        }
//                    }
//                }
//            }
//        }
//
//        if (showDeleteOverlay) {
//            Box(
//                modifier = Modifier
//                    .matchParentSize()
//                    .background(colorScheme.primary.copy(alpha = 0.85f))
//                    .clip(RoundedCornerShape(12.dp))
//                    .clickable { showDeleteOverlay = false },
//                contentAlignment = Alignment.Center
//            ) {
//                Row(
//                    modifier = Modifier
//                        .fillMaxWidth()
//                        .padding(horizontal = 32.dp),
//                    horizontalArrangement = Arrangement.spacedBy(16.dp),
//                    verticalAlignment = Alignment.CenterVertically
//                ) {
//                    Button(
//                        onClick = { showDeleteOverlay = false },
//                        modifier = Modifier
//                            .weight(1f)
//                            .height(48.dp),
//                        colors = ButtonDefaults.buttonColors(
//                            containerColor = Color.White.copy(alpha = 0.2f),
//                            contentColor = Color.White
//                        ),
//                        shape = RoundedCornerShape(10.dp)
//                    ) {
//                        Text("Cancel", fontWeight = FontWeight.Medium, fontSize = 14.sp)
//                    }
//
//                    Button(
//                        onClick = {
//                            onRemove()
//                            showDeleteOverlay = false
//                        },
//                        modifier = Modifier
//                            .weight(1f)
//                            .height(48.dp),
//                        colors = ButtonDefaults.buttonColors(
//                            containerColor = Color.White,
//                            contentColor = colorScheme.error
//                        ),
//                        shape = RoundedCornerShape(10.dp)
//                    ) {
//                        Icon(Icons.Default.Delete, contentDescription = "Delete", modifier = Modifier.size(18.dp))
//                        Spacer(modifier = Modifier.width(4.dp))
//                        Text("Delete", fontWeight = FontWeight.Medium, fontSize = 14.sp)
//                    }
//                }
//            }
//        }
//    }
//}
//
//
///**
// * Box(modifier = Modifier.graphicsLayer { rotationZ = angle }) {
// *     StableImage(title)  // Stable child
// * }
// */
//
//@Composable
//private fun StableImage(
//    albumArtPath: String?,
//    title: String
//) {
//    // This logs ONCE per sound - never during rotation!
//
//    if (albumArtPath != null) {
//        Log.d("Rotating Image", "recomposition : $title")
//        AsyncImage(
//            model = File(albumArtPath),
//            contentDescription = "Album Art",
//            modifier = Modifier.fillMaxSize(),
//            placeholder = painterResource(R.drawable.pm),
//            error = painterResource(R.drawable.pm)
//        )
//    } else {
////        Log.d("Rotating Image", "recomposition : $title")
//
//        AsyncImage(
//            model = R.drawable.pm,
//            contentDescription = "Album Art",
//            modifier = Modifier.fillMaxSize(),
//            placeholder = null,
//            error = null
//        )
//    }
//}
//
//private val defaultImages = listOf(
//    R.drawable.pm, R.drawable.tm,
//    R.drawable.fb, R.drawable.cj, R.drawable.sj
//)
//
//@Composable
//fun DayToggleButtonSmall(
//    dayChar: Char,
//    isSelected: Boolean,
//    onClick: () -> Unit
//) {
//    val colorScheme = MaterialTheme.colorScheme
//
//    Box(
//        modifier = Modifier
//            .size(32.dp)
//            .clip(CircleShape)
//            .background(
//                if (isSelected)
//                    colorScheme.primary
//                else
//                    colorScheme.surfaceVariant
//            )
//            .clickable { onClick() },
//        contentAlignment = Alignment.Center
//    ) {
//        Text(
//            text = dayChar.toString(),
//            color = if (isSelected)
//                colorScheme.onPrimary
//            else
//                colorScheme.onSurfaceVariant,
//            fontSize = 11.sp,
//            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
//        )
//    }
//}
//
//private fun formatDuration(seconds: Int): String {
//    val minutes = seconds / 60
//    val remainingSeconds = seconds % 60
//    return if (minutes > 0) {
//        String.format("%d:%02d", minutes, remainingSeconds)
//    } else {
//        "${seconds}s"
//    }
//}