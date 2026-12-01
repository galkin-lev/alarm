package mob.alarm.solupp.features.common.edit_alarm.presentation.SoundTab

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mob.alarm.solupp.core.ui.theme.LocalAddNewToDefault

import mob.alarm.solupp.features.common.data.AlarmSoundWithMetadata
import mob.alarm.solupp.features.common.edit_alarm.EditAlarmEvent
import mob.alarm.solupp.features.common.edit_alarm.presentation.SoundTab.sound_list_item.SoundListItem



@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EditAlarmSoundTab(
    alarmSoundsWithMetadata: List<AlarmSoundWithMetadata>,
    onEvent: (EditAlarmEvent) -> Unit,
    rotationAngle: () -> Float,
    currentTime: () -> Int,
    playingSoundUri: String?,
    duration: Int,
) {

    Log.d("SoundTab", " Recompose")



    val addNewToDefault = LocalAddNewToDefault.current

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->

        if (uris.isNotEmpty()) {
            val urisList = uris.map { it.toString() }

            if (addNewToDefault){
                onEvent(EditAlarmEvent.AddMultipleSoundsAndSaveMultipleSoundsToDefaultAlarm(urisList))
            } else {
                onEvent(EditAlarmEvent.AddMultipleSounds(urisList))
            }

        }
    }

    val listState = rememberLazyListState()

// Configure the prefetch distance

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(13.3.dp),
        state = listState,
    ) {
        item(key = "add_sound_button") {
            AddSoundButton(audioPicker)
        }

        if (alarmSoundsWithMetadata.isEmpty()) {
            item(key = "empty_state") {
                EmptyState()
            }
        }
            items(
                items = alarmSoundsWithMetadata,
                key = { it.alarmSound.uri }
            ) { soundWithMetadata ->
                val soundUri = soundWithMetadata.alarmSound.uri

                SoundListItem(
                    soundWithMetadata = soundWithMetadata,
                    isPlaying = playingSoundUri == soundUri,
                    rotationAngle = rotationAngle,
                    currentTime = currentTime,
                    totalDuration = duration,
                    onPlayToggle = { onEvent(EditAlarmEvent.TogglePlaySound(soundUri)) },
                    onRemove = { onEvent(EditAlarmEvent.RemoveSound(soundUri)) },
                    onUpdateDaysPT = { days -> onEvent(EditAlarmEvent.UpdateSoundDaysPT(soundUri, days)) },
                    onUpdateDaysPO = { days -> onEvent(EditAlarmEvent.UpdateSoundDaysPO(soundUri, days)) },
                    onSeek = { position -> onEvent(EditAlarmEvent.SeekAudio(position)) }
                )
            }

            if(alarmSoundsWithMetadata.size > 2){

                item(key = "delete_all") {
                    DeleteAllSection(onEvent, listState)
                }
            }
        }

}

@Composable
private fun AddSoundButton(audioPicker: ActivityResultLauncher<String>) {
    Card(
        modifier = Modifier
            .padding(top=4.dp)
            .offset(y=2.dp)
            .fillMaxWidth()
            .clickable { audioPicker.launch("audio/*") },
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(width = 0.6.dp, color = MaterialTheme.colorScheme.tertiary.copy(0.5f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add sound", tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text( text= "Add sound", fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun EmptyState() {
    Box(Modifier.fillMaxWidth()){
        Text(
            text = "no sounds added",
            modifier = Modifier.padding(top = 250.dp).align(Alignment.Center),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DeleteAllSection(
    onEvent: (EditAlarmEvent) -> Unit,
    listState: LazyListState
) {
    var deleteAlarm by remember { mutableStateOf(false) }
    val textColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.5f)


    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 77.dp, top = 4.5.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        if (deleteAlarm) {
            LaunchedEffect(deleteAlarm) {
                if (deleteAlarm) {
                    listState.animateScrollToItem(listState.layoutInfo.totalItemsCount - 1)
                }
            }

            DeleteConfirmationUI(
                onConfirm = {
                    onEvent(EditAlarmEvent.ClearAllSounds)
                    deleteAlarm = false
                },
                onCancel = { deleteAlarm = false },
                textColor = textColor
            )
        } else {
            Text(
                text = "delete All sounds",
                color = textColor.copy(0.5f),
                modifier = Modifier.clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) {
                    deleteAlarm = true
                }
            )
        }
    }
}

@Composable
private fun DeleteConfirmationUI(
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    textColor: Color
) {
    Column(
        modifier = Modifier.height(50.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Are you sure?",
            color = textColor.copy(0.6f)
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "yes",
                color = textColor,
                modifier = Modifier.clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) { onConfirm() }
            )

            Box(
                modifier = Modifier
                    .height(15.dp)
                    .width(0.7.dp)
                    .background(textColor.copy(0.7f))
            )

            Text(
                text = "no",
                color = textColor,
                modifier = Modifier.clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) { onCancel() }
            )
        }
    }
}






//@Composable
//private fun SoundListItemWrapper(
//    soundWithMetadata: AlarmSoundWithMetadata,
//    isReady: Boolean,
//    isPlaying: Boolean,
//    rotationAngle: () -> Float,
//    currentTime: () -> Int,
//    totalDuration: Int,
//    onEvent: (EditAlarmEvent) -> Unit
//) {
//    val soundUri = soundWithMetadata.alarmSound.uri
//
//    // Use Crossfade for automatic animation between placeholder and content
//    Crossfade(
//        targetState = isReady,
//        animationSpec = tween(
//            durationMillis = 300,
//            easing = FastOutSlowInEasing
//        )
//    ) { ready ->
//        if (ready) {
//            // Actual content with the same fixed height container
//            Box(
//                modifier = Modifier
//                    .fillMaxWidth()
//                    .animateContentSize()
//            ) {
//                SoundListItem(
//                    soundWithMetadata = soundWithMetadata,
//                    isPlaying = isPlaying,
//                    rotationAngle = rotationAngle,
//                    currentTime = currentTime,
//                    totalDuration = totalDuration,
//                    onPlayToggle = { onEvent(EditAlarmEvent.TogglePlaySound(soundUri)) },
//                    onRemove = { onEvent(EditAlarmEvent.RemoveSound(soundUri)) },
//                    onUpdateDaysPT = { days -> onEvent(EditAlarmEvent.UpdateSoundDaysPT(soundUri, days)) },
//                    onUpdateDaysPO = { days -> onEvent(EditAlarmEvent.UpdateSoundDaysPO(soundUri, days)) },
//                    onSeek = { position -> onEvent(EditAlarmEvent.SeekAudio(position)) }
//                )
//            }
//        } else {
//            // Placeholder shows instantly
//            SoundListItemPlaceholder()
//        }
//    }
//}

@Composable
private fun SoundListItemPlaceholder(
    modifier: Modifier = Modifier
) {
    val containerColor = MaterialTheme.colorScheme.surfaceDim
    val placeholderColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 3.dp)
            .height(85.5.dp)
            .shadow(
                elevation = 6.dp,
                shape = RoundedCornerShape(12.dp),
                clip = false,
                spotColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.8f),
                ambientColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.66f)
            ),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = containerColor
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 4.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 11.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Placeholder album art - Circle shape, darker, no icon
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(placeholderColor)
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Placeholder text
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(placeholderColor)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.66f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(placeholderColor)
                )
            }

            Column(
                modifier = Modifier.padding(end = 5.dp),
                horizontalAlignment = Alignment.End,
            ) {
                Spacer(Modifier.height(20.dp))
                Box(
                    modifier = Modifier
                        .width(155.dp)
                        .height(27.dp)
                        .clip(RoundedCornerShape(50.dp))
                        .background(placeholderColor)
                )
            }
        }
    }
}
