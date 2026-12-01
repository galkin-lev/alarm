// features/common/edit_alarm/presentation/EditAlarmScreen.kt
package mob.alarm.solupp.features.common.edit_alarm.presentation

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.Uri
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import mob.alarm.solupp.core.ui.theme.LocalAlarmBackgroundImage
import mob.alarm.solupp.core.ui.theme.LocalSurfaceOpacity
import mob.alarm.solupp.features.common.edit_alarm.EditAlarmEvent
import mob.alarm.solupp.features.common.edit_alarm.EditAlarmViewModel
import mob.alarm.solupp.features.common.edit_alarm.presentation.SoundTab.EditAlarmSoundTab
import mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.EditAlarmGeneralTab
import mob.alarm.solupp.features.settings.presentation.components.SettingsTabRow
import mob.alarm.solupp.features.common.components.TopBar
import mob.alarm.solupp.features.common.data.Alarm
import mob.alarm.solupp.features.common.edit_alarm.presentation.taskManagement.TaskManagementDialog
import org.koin.androidx.compose.koinViewModel
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("CoroutineCreationDuringComposition")
@Composable
fun EditAlarmScreen(
    alarmId: Long?,
    onBack: () -> Unit,
    onNavigateToCardVault: () -> Unit,
    onPreviewAlarm: (Alarm, String) -> Unit
) {

    Log.d("EditAlarmScreen", "Recompose")


    val viewModel: EditAlarmViewModel = koinViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val rotationState by viewModel.rotationState.collectAsStateWithLifecycle()

    val colorScheme = colorScheme


    val tabs = listOf("General", "Sound")
    val pagerState = rememberPagerState(
        initialPage = 0,
        initialPageOffsetFraction = 0f
    ) { tabs.size }

//    val snapDistance = 1
    val threshold = 0.166f

    val flingBehavior = PagerDefaults.flingBehavior(
        state = pagerState,
        pagerSnapDistance = PagerSnapDistance.atMost(4),
        snapPositionalThreshold = threshold
    )


    val coroutineScope = rememberCoroutineScope()







    var showDiscardDialog by remember { mutableStateOf(false) }

    BackHandler {
        Log.d("backhandler", "current page = ${pagerState.currentPage} , showDiscard dialog=${showDiscardDialog}")

        if (pagerState.currentPage == 1) {

            coroutineScope.launch {

                pagerState.animateScrollToPage(
                    0,
                    animationSpec = tween(
                        durationMillis = 380,
                    )
                )
            }

        } else {

            if (viewModel.hasUnsavedChanges()) {
                 showDiscardDialog = true
            } else {
                onBack()
            }

        }

        Log.d("backhandler", "current page = ${pagerState.currentPage} , showDiscard dialog=${showDiscardDialog}")

    }



    // ============================================================
    // TRACK IF WE'VE SHOWN THE SYSTEM VOLUME DIALOG
    // ============================================================
//    var hasShownSystemVolumeDialog by remember { mutableStateOf(false) }
//    val content = LocalContext.current
    // ============================================================
    // SHOW SYSTEM VOLUME DIALOG WHEN USER FIRST OPENS SOUND TAB
    // ============================================================
//    LaunchedEffect(pagerState.currentPage) {
//        val currentPage = pagerState.currentPage
//
//        // If user navigated to Sound tab (index 1) for the first time
//        if (currentPage == 1 && !hasShownSystemVolumeDialog) {
//            // Small delay to let the tab render first
//
//            // Show system volume dialog
//            showSystemMediaVolumeDialog(context = content )
//            hasShownSystemVolumeDialog = true
//
//            Log.d("EditAlarmScreen", "🔊 System volume dialog shown for first time")
//        }
//    }


    var pendingNavigation by remember { mutableStateOf<PendingNavigation?>(null) }

    LaunchedEffect(pendingNavigation) {
        when (pendingNavigation) {
            PendingNavigation.CARD_VAULT -> { if(viewModel.hasUnsavedChanges()) { showDiscardDialog = true } else onNavigateToCardVault() }
            PendingNavigation.PREVIEW_ALARM ->  {
                onPreviewAlarm(uiState.alarm ?: Alarm(),
                    viewModel.getPTSoundsForDay(AlarmDays.getTodayBitmask() ).randomOrNull()?.alarmSound?.uri ?: ""
                )
            pendingNavigation = null
            }
            else -> {}
        }
    }

    LaunchedEffect(
        rotationState.playingSoundUri
    ) { Log.d("rotationState", "screen recomposition") }



//    var titleText: String by remember {mutableStateOf("")}

    // Single LaunchedEffect for loading
    LaunchedEffect(Unit) {
        // Only load once when screen is first composed
        if (!viewModel.isDataLoaded) {
            viewModel.isDataLoaded = true
            when {
                alarmId == null -> {
                    viewModel.onEvent(EditAlarmEvent.LoadDefaultForNewAlarm)
//                    titleText = "New Alarm"
                }
//                alarmId == 0L -> {
//                    viewModel.onEvent(EditAlarmEvent.LoadDefaultAlarm)
////                    titleText = "Default Alarm"
//                }
                else -> {
                    viewModel.onEvent(EditAlarmEvent.LoadAlarm(alarmId))
//                    titleText = "Edit Alarm"
                }
            }
        }
    }




        // Content based on state
        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                    ,
                    contentAlignment = Alignment.Center
                ) {
//                    CircularProgressIndicator()
                }
            }

            uiState.alarm != null -> {

                val currentAlarm = uiState.alarm!!

                Column(modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)) {
                    TopBar(
                        goBack = {
                            if (pagerState.currentPage == 0) {
                               if(viewModel.hasUnsavedChanges()) { showDiscardDialog = true } else { onBack() }
                            } else {
                                coroutineScope.launch {

                                    pagerState.animateScrollToPage(
                                        0,
                                        animationSpec = tween(
                                            durationMillis = 300,
                                            easing = LinearOutSlowInEasing
                                        )
                                    )
                                }
                            }
                        },
                        alarmId = alarmId,
                        rightButtonText = {  (pagerState.currentPage == 0)  },
                        rightButtonCallBack = {
                            viewModel.onEvent(EditAlarmEvent.SaveAlarm)
                            onBack()
                        }
                    )

                    Box(modifier = Modifier.weight(1f)) {
                        HorizontalPager(
                            modifier = Modifier.fillMaxSize(),
                            state = pagerState,
                            beyondViewportPageCount = 2,
                            userScrollEnabled = true,
                            flingBehavior = flingBehavior

                        ) { page ->
                            when (page) {
                                0 -> {
                                    EditAlarmGeneralTab(
                                        onNavigateAway = {
                                            pendingNavigation = it
                                                         },
                                        alarm = currentAlarm,
                                        isDefault = uiState.isDefault,
                                        onEvent = viewModel::onEvent,
                                        selectedDates = uiState.selectedDates

                                    )
                                }
                                1 -> {
                                    val currentTime by rememberUpdatedState(rotationState.currentTime)
                                    val rotationAngle by rememberUpdatedState(rotationState.currentAngle)

                                    EditAlarmSoundTab(
                                        alarmSoundsWithMetadata = uiState.alarmSoundsWithMetadata,
                                        onEvent = viewModel::onEvent,
                                        rotationAngle = { rotationAngle },
                                        currentTime = { currentTime },
                                        playingSoundUri = rotationState.playingSoundUri,
                                        duration = rotationState.duration,
                                    )
                                }
                            }
                        }

                        // Tab row at bottom
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter)
                        ) {
                            SettingsTabRow(
                                selectedTabIndex = {pagerState.currentPage},
                                onTabSelected = { index ->
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(
                                            index,
                                            animationSpec = tween(
                                                durationMillis = 380,
                                            )
                                        )
                                    }
                                }
                            )
                        }



                        if (showDiscardDialog) {
                            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

                            ModalBottomSheet(
                                onDismissRequest = {
                                    showDiscardDialog = false
                                    pendingNavigation = null
                                                   },
                                sheetState = sheetState,
                                dragHandle = null,
                                sheetGesturesEnabled = false,
                                scrimColor = Color.Black.copy(alpha = 0.7f),
                                tonalElevation = 15.dp,
                            ) {
                                val opacity = LocalSurfaceOpacity.current
                                val colorScheme = MaterialTheme.colorScheme


                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding( vertical = 24.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    item("text") {


                                            Text(
                                                modifier = Modifier
                                                    .align(Alignment.CenterHorizontally)
                                                    .padding(top = 7.dp),
                                                text = "leave with unsaved changes" ,
                                                textAlign = TextAlign.Center,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = colorScheme.onBackground.copy(alpha = 0.63f),
                                                letterSpacing = 1.5.sp,

                                            )
                                        }


                                    item("spacer") {
                                        Spacer(modifier = Modifier.height(21.dp))
                                    }

                                    item("confirmation_buttons") {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp,),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Spacer(Modifier.weight(0.11f))
                                            Text(
                                                text = "cancel",
                                                color = colorScheme.onSurface,
                                                modifier = Modifier
                                                    .clickable(
                                                        interactionSource = remember { MutableInteractionSource() },
                                                        indication = null
                                                    ) {
                                                        coroutineScope.launch {
                                                            sheetState.hide()
                                                            pendingNavigation = null
                                                            showDiscardDialog = false
                                                        }
                                                    }
                                                    .align(Alignment.CenterVertically),
                                                fontSize = 13.5.sp
                                            )
                                            Spacer(Modifier.weight(0.23f))
                                            Text(
                                                text = "save",
                                                color = colorScheme.onSurface,
                                                modifier = Modifier
                                                    .clickable(
                                                        interactionSource = remember { MutableInteractionSource() },
                                                        indication = null
                                                    ) {
                                                        coroutineScope.launch {
                                                            sheetState.hide()
                                                            viewModel.onEvent(EditAlarmEvent.SaveAlarm)
                                                            showDiscardDialog = false
                                                            if(pendingNavigation == null) onBack() else onNavigateToCardVault()
                                                        }
                                                    }
                                                    .align(Alignment.CenterVertically),
                                                fontSize = 13.5.sp
                                            )

                                            Spacer(Modifier.weight(0.5f))

                                            Button(
                                                onClick = {
                                                    coroutineScope.launch {
                                                        sheetState.hide()
                                                        viewModel.discardChanges()
                                                        showDiscardDialog = false
                                                        if(pendingNavigation == null) onBack() else onNavigateToCardVault()
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors().copy(containerColor = colorScheme.inverseOnSurface),
                                                modifier = Modifier.wrapContentHeight()
                                            ) {
                                                Text(" leave ", fontSize = 13.4.sp, color = colorScheme.onSurface, textAlign = TextAlign.Center)
                                            }
                                            Spacer(Modifier.weight(0.03f))


                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }



    AnimatedVisibility(
        visible = uiState.isTaskManagementDialogOpened,
        enter = fadeIn(tween(600)),
        exit = fadeOut(tween(400))
    ) {


        TaskManagementDialog(
            selectedTaskIds = uiState.alarm?.tasks ?: 0,
            onDismiss = { viewModel.onEvent(EditAlarmEvent.DismissTaskManagementDialog) },
            onTasksUpdated = {
                Log.d("current alarm tasks onTasksUpdateed", "${it}")

                viewModel.onEvent(EditAlarmEvent.UpdateTasks(it)) },
            onNavigateToCardVault = { pendingNavigation = PendingNavigation.CARD_VAULT },
        )
    }

}

enum class PendingNavigation {
    CARD_VAULT,
    PREVIEW_ALARM
}


// ============================================================
// SHOW SYSTEM MEDIA VOLUME DIALOG (HEADPHONES/MEDIA STREAM)
// ============================================================
//private fun showSystemMediaVolumeDialog(context: android.content.Context) {
//    try {
//        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
//
//        // Get current media volume and max volume
//        val currentVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
//        val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
//
//        // Check if headphones are plugged in
//        val isHeadphonesPlugged = audioManager.isWiredHeadsetOn ||
//                audioManager.isBluetoothA2dpOn
//
//        Log.d("VolumeControl", "🎧 Headphones plugged: $isHeadphonesPlugged")
//        Log.d("VolumeControl", "🔊 Current media volume: $currentVolume/$maxVolume")
//
//        // Show media volume slider - works for both headphones and speakers
//        audioManager.setStreamVolume(
//            AudioManager.STREAM_MUSIC,  // Media/headphone stream
//            currentVolume,              // Keep current volume (don't change it)
//            AudioManager.FLAG_SHOW_UI   // Show the slider UI
//        )
//
//        // Alternative: Use adjustStreamVolume for minimal volume change
//        // audioManager.adjustStreamVolume(
//        //     AudioManager.STREAM_MUSIC,
//        //     AudioManager.ADJUST_SAME,     // Don't change volume
//        //     AudioManager.FLAG_SHOW_UI     // Show the slider
//        // )
//
//        Log.d("VolumeControl", "✅ Media volume slider displayed")
//
//    } catch (e: Exception) {
//        Log.e("VolumeControl", "Failed to show media volume dialog", e)
//
//        // Fallback method for some devices
//        try {
//            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
//            audioManager.adjustVolume(AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI)
//        } catch (e2: Exception) {
//            Log.e("VolumeControl", "Fallback method also failed", e2)
//        }
//    }
//}
//
//// Optional: Helper function to check headphone status
//private fun isHeadphonesConnected(context: Context): Boolean {
//    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
//
//    return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
//        val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
//        devices.any { device ->
//            device.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
//                    device.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
//                    device.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
//                    device.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
//        }
//    } else {
//        audioManager.isWiredHeadsetOn || audioManager.isBluetoothA2dpOn
//    }
//}