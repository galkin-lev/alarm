package mob.alarm.solupp.features.common.edit_alarm.presentation.SoundTab.sound_list_item

import android.util.Log
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import mob.alarm.solupp.core.ui.theme.LocalGradient
import mob.alarm.solupp.core.ui.theme.LocalIsDark
import mob.alarm.solupp.features.common.data.AlarmSound
import mob.alarm.solupp.features.common.data.AlarmSoundWithMetadata
//import mob.alarm.solupp.features.common.edit_alarm.components.RotationState
import kotlin.time.Duration.Companion.milliseconds

// Days list constant

@Composable
fun SoundListItem(
    soundWithMetadata: AlarmSoundWithMetadata,
//    rotationState: RotationState,

    isPlaying: Boolean,
    rotationAngle: () -> Float,
    currentTime: () -> Int,
    totalDuration: Int,
    onPlayToggle: () -> Unit,
    onSeek: (Int) -> Unit,
    onRemove: () -> Unit,
    onUpdateDaysPT: (Int) -> Unit,
    onUpdateDaysPO: (Int) -> Unit,
) {


    val colorScheme = MaterialTheme.colorScheme

    Log.d("Recompose", "SoundListItem")



    // Local state
    var showDeleteOverlay by remember { mutableStateOf(false) }
    var showDayPicker by remember { mutableStateOf(false) }

//    val gradientIndex = remember { soundWithMetadata.gradientIndex }



    // Get color scheme
    val isDark = LocalIsDark.current


    val gradient = LocalGradient.current

    val index = remember {soundWithMetadata.gradientIndex}

    val premadeGradient = remember {  if (isDark) {
        getDarkGradient(index)
    } else {
        getLightGradient(index)
    } }

    val soundListItemModifier = remember(gradient){
        if(gradient){
            Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawPreMadeGradient(
                        size = size,
                        colorScheme = colorScheme,
                        gradient =  premadeGradient
                    )
                }

        }else{
            Modifier.fillMaxWidth().background(colorScheme.background)
        }

    }





    // Reset overlay when sound changes
    LaunchedEffect(soundWithMetadata.alarmSound.uri) {
        showDeleteOverlay = false
        showDayPicker = false
    }

    val sound = remember(soundWithMetadata) { soundWithMetadata.alarmSound }
    val title = remember(soundWithMetadata) { soundWithMetadata.title }
    val duration = remember(soundWithMetadata) { soundWithMetadata.duration }
    val albumArtPath = remember(soundWithMetadata) { soundWithMetadata.albumArtPath }

    // Stable callbacks
    val currentOnPlayToggle by rememberUpdatedState(onPlayToggle)
    val currentOnSeek by rememberUpdatedState(onSeek)
    val currentOnRemove by rememberUpdatedState(onRemove)
    val currentOnUpdateDaysPT by rememberUpdatedState(onUpdateDaysPT)
    val currentOnUpdateDaysPO by rememberUpdatedState(onUpdateDaysPO)




    /**
     * heavy shadow
     * Card(
     *         modifier =  Modifier
     *             .padding(horizontal = 3.dp)
     *             .fillMaxWidth()
     *             .shadow(
     *                 elevation = 4.dp,
     *                 shape = RoundedCornerShape(12.dp),
     *                 clip = false,
     *                 spotColor = colorScheme.tertiary.copy(alpha = 0.8f),
     *                 ambientColor = colorScheme.onBackground.copy(alpha = 0.6f)
     *             )
     *             .clip(RoundedCornerShape(12.dp)).combinedClickable(
     *                 onClick = { showDayPicker = !showDayPicker },
     *                 onLongClick = { showDeleteOverlay = true },
     *                 indication = null,  // This removes the ripple effect
     *                 interactionSource = remember { MutableInteractionSource() }
     *             ),
     *         shape = RoundedCornerShape(12.dp),
     *
     *         ) {
     * **/


    Box(
        modifier = Modifier
            .padding(horizontal = 3.dp)  // shadow space
            .fillMaxWidth()

            .drawWithCache {
                val cornerRadius = CornerRadius(12.dp.toPx())
                val offset1 = 2.dp.toPx()
                val offset2 = 4.dp.toPx()

                val shadowBase = colorScheme.tertiary.copy(alpha = 0.25f)
                val shadowSoft = colorScheme.onBackground.copy(alpha = 0.13f)

                onDrawBehind {

                    drawRoundRect(
                        color = shadowSoft,
                        topLeft = Offset(offset1, offset1),
                        size = size,
                        cornerRadius = cornerRadius
                    )

                    drawRoundRect(
                        color = shadowBase,
                        topLeft = Offset(offset2, offset2),
                        size = size,
                        cornerRadius = cornerRadius
                    )
                }
            }
            .clip(RoundedCornerShape(12.dp))
            .background(colorScheme.surface, RoundedCornerShape(12.dp))
            .border(
                width = 0.5.dp,
                color = colorScheme.outline.copy(alpha = 0.4f),
                shape = RoundedCornerShape(12.dp)
            )
            .combinedClickable(
                onClick = { showDayPicker = !showDayPicker
                          Log.d("card color", "${soundWithMetadata.gradientIndex}")
                          },
                onLongClick = { showDeleteOverlay = true },
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            )
    ) {

                Column(
                    modifier = soundListItemModifier.padding(start = 10.dp, end = 14.dp, top = 10.dp, bottom = 10.dp)
                ) {

                    SoundListItemMainContent(
                        sound = sound,
                        title = title,
                        duration = duration,
                        albumArtPath = albumArtPath,
                        isPlaying = isPlaying,
                        animatedAngle = rotationAngle,
                        currentTime = currentTime,
                        totalDuration = totalDuration,
                        onPlayToggle = currentOnPlayToggle,
                        onSeek = currentOnSeek,
                        colorScheme = colorScheme,
//                        gradientIndex = gradientIndex
                    )


                    AnimatedVisibility(
                        visible = showDayPicker,
                        enter = expandVertically(animationSpec = tween(450)) + fadeIn(
                            animationSpec = tween(450),
                            initialAlpha = 0f
                        ),
                        exit = shrinkVertically(animationSpec = tween(600)) + fadeOut(
                            animationSpec = tween(300),
                            targetAlpha = 0.3f
                        )
                    ) {

                        var phase by remember { mutableStateOf(false) }
                        val isEveryday = if (phase) sound.daysPO == AlarmDays.ALL_DAYS else sound.daysPT == AlarmDays.ALL_DAYS
                        val onEverydayToggle = {
                            val newDays = if (isEveryday) AlarmDays.DEFAULT else AlarmDays.ALL_DAYS
                            if (phase) onUpdateDaysPO(newDays) else onUpdateDaysPT(newDays)
                        }



                        Column {
                            Divider(
                                color = colorScheme.outlineVariant.copy(alpha = 0.25f),
                                thickness = 0.5.dp,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )

                            DayToggleRow(
                                sound = sound,
                                onUpdatePTDays = currentOnUpdateDaysPT,
                                onUpdatePODays = currentOnUpdateDaysPO,
                                phase = phase
                            )

                            Spacer(modifier = Modifier.height(13.dp))

                            PresetButtonsRow(
                                changePhase = { phase = it },
                                phase = phase,
                                colorScheme = colorScheme,
                                onEverydayToggle = onEverydayToggle,
                                isEveryday = isEveryday
                            )
                        }


                    }
                }

                Box(modifier = Modifier.matchParentSize()) {
                    DeleteOverlaySection(
                        visible = showDeleteOverlay,
                        onRemove = currentOnRemove,
                        onCancel = { showDeleteOverlay = false },
                        colorScheme = colorScheme,
                    )
                }
            }


}

// stable
@Composable
private fun SoundListItemMainContent(
    sound: AlarmSound,
    title: String,
    duration: Int,
    albumArtPath: String?,
    isPlaying: Boolean,
    animatedAngle: () -> Float,
    currentTime: () -> Int,
    totalDuration: Int,
    onPlayToggle: () -> Unit,
    onSeek: (Int) -> Unit,
    colorScheme: ColorScheme,
//    gradientIndex: Int
) {


    Log.d("Recompose", "SoundListMainContent")

    /** ===================== FOR ROTATING ALBUM ART **/

    //  animation handling
    val animatedAngle = remember { Animatable(0f) }
    LaunchedEffect(isPlaying) {
        if (!isPlaying && animatedAngle.value > 0f) {
            val animation = createDiscAnimationFromRotationAngle(animatedAngle.value, AnimationType.DEFAULT)
            animatedAngle.animateTo(
                targetValue = 0f,
                animationSpec = animation
            )
        }
    }
    val plus by remember(isPlaying) { mutableStateOf(animatedAngle.value) }
    LaunchedEffect(isPlaying ) {
        if (isPlaying) { // if using animatedAngle() as key -> recompositions
            while(true){
                delay(16.milliseconds)
                animatedAngle.snapTo(animatedAngle() + plus)
            }
        }
    }

    /** ===================== FOR ROTATING ALBUM ART **/




    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AlbumArtSection(
                albumArtPath = albumArtPath,
                animatedAngle = { animatedAngle.value },
//                albumSeed = gradientIndex
            )

            Column(
                modifier = Modifier.weight(1f)
            ) {
                SoundNameSection(
                    title = title,
                    colorScheme = colorScheme
                )

                Spacer(modifier = Modifier.height(4.dp))



                DaysAndDurationSection(
                    sound = sound,
                    isPlaying = isPlaying,
                    onPlayToggle = onPlayToggle,
                    colorScheme = colorScheme,
                    duration = duration,
                )

            }
        }



        // Add the slim audio track seek bar
            SlimSeekBar(
                currentTime = currentTime,
                totalDuration = totalDuration,
                isPlaying = isPlaying,
                onSeek = onSeek,
                colorScheme = colorScheme,
            )



    }

}



@Composable
private fun SlimSeekBar(
    currentTime: () -> Int,  // In milliseconds
    totalDuration: Int,      // In milliseconds
    isPlaying: Boolean,
    onSeek: (Int) -> Unit,   // Expects milliseconds
    colorScheme: ColorScheme,
    modifier: Modifier = Modifier
){

    Log.d("Recompose", "SeekBar")

    AnimatedVisibility(
        visible = isPlaying,
        enter = expandVertically(
            animationSpec = tween(450),
            expandFrom = Alignment.Top
        ) + fadeIn(
            animationSpec = tween(450),
            initialAlpha = 0f
        ),
        exit = shrinkVertically(
            animationSpec = tween(700),
            shrinkTowards = Alignment.Top
        ) + fadeOut(
            animationSpec = tween(300),
            targetAlpha = 0.3f
        )
    ) {
//        Log.d("Recompose", "")


        var dragProgress by remember { mutableStateOf(0f) }
        var isDragging by remember { mutableStateOf(false) }
        var boxWidth by remember { mutableStateOf(0f) }

        val currentProgress = if (totalDuration > 0) {
            currentTime().toFloat() / totalDuration
        } else 0f

        // Use drag progress when dragging, otherwise use player progress
        val displayProgress = if (isDragging) dragProgress else currentProgress

        // Format time display (minutes:seconds)
        val currentDisplayTime = if (isDragging) {
            (dragProgress * totalDuration).toInt()
        } else {
            currentTime()
        }


        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(top = 4.dp, start = 5.dp),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatTimeMinutes(currentDisplayTime),
                fontSize = 10.sp,
                style = MaterialTheme.typography.bodySmall.copy(
                    platformStyle = PlatformTextStyle(
                        includeFontPadding = false
                    ),
                    lineHeight = 12.sp
                ),
                color = colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.width(36.dp) // Fixed width to prevent layout shifts
            )

            Spacer(modifier = Modifier.width(8.dp))

            // Seek bar - takes remaining space
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(24.dp) // Slightly taller for better touch target
                    .padding(horizontal = 4.dp)
                    .onGloballyPositioned { coordinates ->
                        boxWidth = coordinates.size.width.toFloat()
                    }
                    .pointerInput(boxWidth) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                if (boxWidth > 0f) {
                                    isDragging = true
                                    val progress = (offset.x / boxWidth).coerceIn(0f, 1f)
                                    dragProgress = progress
                                }
                            },
                            onDragEnd = {
                                if (boxWidth > 0f && isDragging) {
                                    val seekPosition = (dragProgress * totalDuration).toInt()
                                    onSeek(seekPosition)
                                    isDragging = false
                                }
                            },
                            onDragCancel = {
                                isDragging = false
                            }
                        ) { change, dragAmount ->
                            // Consume the event to prevent it from propagating
                            change.consume()
                            if (boxWidth > 0f) {
                                val progress = (change.position.x / boxWidth).coerceIn(0f, 1f)
                                dragProgress = progress
                            }
                        }
                    }
            ) {
                // Background track - fills from left to right
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .align(Alignment.CenterStart)
                        .background(
                            colorScheme.onSurface.copy(alpha = 0.15f),
                            RoundedCornerShape(2.dp)
                        )
                )

                // Progress fill - fills from left to right
                Box(
                    modifier = Modifier
                        .fillMaxWidth(displayProgress)
                        .height(2.dp)
                        .align(Alignment.CenterStart)
                        .background(
                            colorScheme.primary,
                            RoundedCornerShape(2.dp)
                        )
                )

                // Thumb (only show if total duration > 0)
                if (totalDuration > 0) {
                    val thumbSize = 10.dp
                    val thumbOffset = remember(boxWidth, displayProgress) {
                        if (boxWidth > 0f) {
                            ((displayProgress * (boxWidth - thumbSize.value)).toInt())
                        } else 0
                    }

                    Box(
                        modifier = Modifier
                            .size(thumbSize)
                            .align(Alignment.CenterStart)
                            .offset { IntOffset(
                                x = thumbOffset,
                                y = 0
                            )}
                            .background(
                                colorScheme.primary,
                                CircleShape
                            )
                            .border(
                                width = 1.5.dp,
                                color = colorScheme.surface,
                                shape = CircleShape
                            )
                    )
                }
            }



        }
    }
}



// Format time in minutes:seconds (00:00 format) from milliseconds
private fun formatTimeMinutes(ms: Int): String {
    val seconds = ms / 1000
    val minutes = seconds / 60
    val remainingSeconds = seconds % 60
    return String.format("%02d:%02d", minutes, remainingSeconds)
}

























// no recompositions, stable
@Composable
private fun SoundNameSection(
    title: String,
    colorScheme: ColorScheme
) {
    Log.d("Recompose", "")


    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.horizontalScroll(rememberScrollState()).padding(start = 4.dp)) {



                Text(
                    text = title,
                    fontWeight = FontWeight.W500,
                    fontSize = 13.sp,
                    color = colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Visible
                )

        }

        Box(
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp)
                .height(1.dp)
                .background(colorScheme.onSurface.copy(alpha = 0.12f))
        )
    }
}

// no recompositions - very stable
//@Composable
//private fun AlbumArtSection(
//    albumArtPath: String?,
//    animatedAngle: () -> Float,
//    colorScheme: ColorScheme,
//    modifier: Modifier
//) {
//
//    Box(
//        modifier = Modifier.size(60.dp),
//        contentAlignment = Alignment.Center
//    ) {
//        Box(
//            modifier = Modifier
//                .size(53.dp)
//                .background(colorScheme.primary.copy(0.3f), CircleShape),
//            contentAlignment = Alignment.Center
//        ) {
//            Box(
//                modifier = Modifier
//                    .size(48.dp)
//                    .clip(CircleShape)
//                    .background(MaterialTheme.colorScheme.surfaceVariant)
//                    .graphicsLayer {
//                        rotationZ = animatedAngle()
//                    }
//            ) {
//                StableImage(
//                    albumArtPath = albumArtPath,
//                )
//            }
//        }
//    }
//}


@Composable
private fun AlbumArtSection(
    albumArtPath: String?,
    animatedAngle: () -> Float,
//    albumSeed: Int
) {
    val colorScheme = MaterialTheme.colorScheme

    Log.d("AlbumArt", "recompose")

    Box(
        modifier = Modifier
            .size(48.dp)
            .drawWithCache {
                val radius = size.minDimension / 2 // 24dp
                val borderWidth = 1.5.dp.toPx()
                val outerRadius = radius + borderWidth


                val shadowBase = colorScheme.tertiary.copy(alpha = 0.25f)

                onDrawBehind {

                    drawCircle(
                        color = shadowBase,
                        radius = outerRadius,
                        center = Offset(outerRadius,radius)
                    )

                    drawCircle(
                        color = colorScheme.background,
                        radius = radius
                    )
                }

            },
        contentAlignment = Alignment.Center
    ) {

        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .graphicsLayer {
                    rotationZ = animatedAngle()
                }
        ) {
            StableImage(albumArtPath = albumArtPath
//                , albumSeed = albumSeed
            )
        }
    }
}




