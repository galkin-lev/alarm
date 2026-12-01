package mob.alarm.solupp.features.common.alarm_tasks.stepAway

import android.app.Service
import android.content.Context
import android.graphics.drawable.Drawable
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.runtime.*
import androidx.compose.runtime.retain.retain
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest
import coil3.size.Size
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import mob.alarm.solupp.core.ui.theme.LocalGradient
import mob.alarm.solupp.core.ui.theme.LocalIsDark

import mob.alarm.solupp.features.common.alarm_tasks.TaskManagementEvent
import mob.alarm.solupp.features.common.alarm_tasks.TasksConfigUiState
import mob.alarm.solupp.features.common.alarm_tasks.data.*
import mob.alarm.solupp.core.ui.theme.LocalSurfaceOpacity
import mob.alarm.solupp.core.ui.theme.utils.TextWithFadeOutClip
import mob.alarm.solupp.core.ui.theme.utils.noRippleClickable
import mob.alarm.solupp.features.common.alarm_tasks.openApp.components.SwipeToCancelSlider
import mob.alarm.solupp.features.card_vault.card_vault_textEditor.CardVaultTextEditor
import mob.alarm.solupp.features.card_vault.data.Tag
import mob.alarm.solupp.features.card_vault.presentation.components.TagFilterDialog
import mob.alarm.solupp.features.card_vault.presentation.components.TagSelectionDialog
import mob.alarm.solupp.features.card_vault.presentation.components.confirmationDialog.ConfirmationDialog
import mob.alarm.solupp.features.card_vault.presentation.components.confirmationDialog.ConfirmationState
import mob.alarm.solupp.features.common.alarm_tasks.*
import mob.alarm.solupp.features.common.alarm_tasks.cardRetype.reviewTextEditor.AddSentenceTextEditor
import mob.alarm.solupp.features.common.alarm_tasks.cardRetype.reviewTextEditor.NavigationDirection
import mob.alarm.solupp.features.common.alarm_tasks.cardRetype.reviewTextEditor.ReviewCardTextEditor
import mob.alarm.solupp.features.common.alarm_tasks.math.MathExecutionDialog
import mob.alarm.solupp.features.common.data.launchToken
import mob.alarm.solupp.features.common.edit_alarm.presentation.SoundTab.sound_list_item.drawPreMadeGradient
import mob.alarm.solupp.features.common.edit_alarm.presentation.SoundTab.sound_list_item.getDarkGradient
import mob.alarm.solupp.features.common.edit_alarm.presentation.SoundTab.sound_list_item.getLightGradient
import mob.alarm.solupp.features.common.noteEditor.TextState
import mob.alarm.solupp.features.common.noteEditor.WordUndoManager
import mob.alarm.solupp.features.common.util.setLongSaver

// ============================================================
// ANIMATION HELPERS
// ============================================================

@Composable
private fun rememberTitleAnimation(
    isExpanded: Boolean,
    isCompleted: Boolean = false,
    density: Density
): TitleAnimationState {
    val initialOffsetX = with(density) { 4.dp.toPx() }
    val targetOffsetX = with(density) { (-5.5).dp.toPx() }
    val targetOffsetY = with(density) { (-4).dp.toPx() }

    val shouldAnimate = isExpanded && !isCompleted

    val scale by animateFloatAsState(
        targetValue = if (shouldAnimate) 0.88f else 1f,
        animationSpec = tween(500, easing = FastOutSlowInEasing),
        label = "title_scale"
    )

    val offsetX by animateFloatAsState(
        targetValue = if (shouldAnimate) targetOffsetX else initialOffsetX,
        animationSpec = tween(500, easing = FastOutSlowInEasing),
        label = "title_offset_x"
    )

    val offsetY by animateFloatAsState(
        targetValue = if (shouldAnimate) targetOffsetY else 0f,
        animationSpec = tween(500, easing = FastOutSlowInEasing),
        label = "title_offset_y"
    )

    return TitleAnimationState(
        scale = scale,
        offsetX = offsetX,
        offsetY = offsetY,
        initialOffsetX = initialOffsetX,
        targetOffsetX = targetOffsetX,
        targetOffsetY = targetOffsetY
    )
}

private data class TitleAnimationState(
    val scale: Float,
    val offsetX: Float,
    val offsetY: Float,
    val initialOffsetX: Float,
    val targetOffsetX: Float,
    val targetOffsetY: Float
)

// ============================================================
// MAIN CONTENT
// ============================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskExecutionContent(
    selectedBitmask: Int,
    uncompletedTasksMask: Int,
    configState: TasksConfigUiState,
    mathState: MathExecutionUiState?,
    cardRetypeState: CardRetypeExecutionUiState?,
    onEvent: (TaskManagementEvent) -> Unit,
    modifier: Modifier = Modifier,

    onLeave: () -> Unit
) {
    val selectedTasks = TaskId.fromBitmaskToList(selectedBitmask)
    val scope = rememberCoroutineScope()


    val lightLock = !(configState.lightLockConfig?.lock ?: false && !TaskId.isTaskCompleted(
        uncompletedTasksMask,
        TaskId.LIGHT_LOCK
    ))

    var expandAll: Boolean? by rememberSaveable { mutableStateOf(null) }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
//            .padding(16.dp)
        ,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        selectedTasks.forEach { taskId ->
            val isCompleted = TaskId.isTaskCompleted(uncompletedTasksMask, taskId)

            when (taskId) {
                TaskId.LIGHT_LOCK -> {
                    val configState = configState
                    configState.lightLockConfig?.let {
                        LightLockTaskCard(
                            isCompleted = isCompleted,
                            luxThreshold = configState.lightLockConfig.lux,
                            holdDuration = configState.lightLockConfig.time,
                            lockActive = configState.lightLockConfig.lock,
                            onEvent = onEvent,
                            expandAll = expandAll
                        )
                    }
                }

                TaskId.MATH -> {

                    mathState?.let {
                        MathTaskCard(
                            isCompleted = isCompleted,
                            state = it,
                            onEvent = onEvent,
                            enabled = lightLock
                        )
                    }

                }


                TaskId.CARD_RETYPE -> {

                    // ✅ State
                    var showAdd by rememberSaveable { mutableStateOf(false) }
                    var showReview by rememberSaveable { mutableStateOf(false) }
                    var showEdit by rememberSaveable { mutableStateOf(false) }
                    var showTagManagementDialog by rememberSaveable { mutableStateOf(false) }
                    var showTagFilterDialog by rememberSaveable { mutableStateOf(false) }


                    Log.d(
                        " tag filters: ",
                        "included=${configState.cardRetypeConfig?.tags?.include}  | excluded=${configState.cardRetypeConfig?.tags?.exclude}"
                    )
                    // ✅ Selected tags for add sentence - List of Long IDs, initialized from config includes
                    var addSentenceTagIds by rememberSaveable(stateSaver = setLongSaver) {
                        mutableStateOf(configState.cardRetypeConfig?.tags?.include ?: emptySet())
                    }

                    // ✅ Undo managers - text is retained here
                    val addUndoManager = retain("add_undo_manager") { WordUndoManager() }
                    val reviewUndoManager = retain("review_undo_manager") { WordUndoManager() }

                    // ============ HELPERS ============

                    fun getCurrentReviewId(): Long {
                        return cardRetypeState?.currentSentence?.id ?: -1L
                    }

                    fun getSelectedTags(): List<Tag> {
                        return cardRetypeState?.allTags?.filter { it.id in addSentenceTagIds }
                            ?: emptyList()
                    }

                    fun getCurrentSentenceTags(): List<Tag> {
                        val tagIds = cardRetypeState?.currentSentenceTags ?: emptySet()
                        return cardRetypeState?.allTags?.filter { it.id in tagIds } ?: emptyList()
                    }

                    fun clearAddUndoManager() {
                        addUndoManager.states.clear()
                        addUndoManager.states.add(TextState("", 0))
                        addUndoManager.currentIndex = 0
                    }

                    fun clearReviewUndoManager() {
                        reviewUndoManager.states.clear()
                        reviewUndoManager.states.add(TextState("", 0))
                        reviewUndoManager.currentIndex = 0
                    }

                    // ============ NAVIGATION ============
                    // ============ ADD DIALOG INACTIVITY TIMER ============

                    var addDialogTtl by remember { mutableStateOf(800_000L) } // 800 seconds
                    var addDialogOpenTime by remember { mutableStateOf(0L) }
                    var addInactivityJob by remember { mutableStateOf<Job?>(null) }

                    fun startAddDialogTimer() {
                        addDialogOpenTime = System.currentTimeMillis()
                        onEvent(TaskManagementEvent.PauseInactivityTimer)

                        addInactivityJob = scope.launch {
                            Log.d("start ttl add", " ${addDialogTtl}")
                            delay(addDialogTtl)
                            Log.d("fire alarm  ttl add", " ${addDialogTtl}")

                            onEvent(TaskManagementEvent.InactivityTimerFire)
                        }
                    }

                    fun resetAddDialogTimer(startNew: Boolean = false) {
                        addDialogOpenTime = 0L
                        addDialogTtl = 800_000L
                        addInactivityJob?.cancel()

                        Log.d("ttl reset", "${addDialogTtl}")

                        if (startNew) {

                            addInactivityJob = scope.launch {

                                addDialogOpenTime = System.currentTimeMillis()
                                Log.d("start ttl add", " ${addDialogTtl}")

//                                Log.d("start ttl add", " ${addDialogTtl}")
                                delay(addDialogTtl)
//                                Log.d("fire alarm  ttl add", " ${addDialogTtl}")
                                onEvent(TaskManagementEvent.InactivityTimerFire)
                                addInactivityJob?.cancel()

                            }
                        } else {
//                            Log.d("cancel ttl add", " ${addDialogTtl}")
                            onEvent(TaskManagementEvent.ResumeInactivityTimer)

                        }

                    }


                    // Function to stop the add dialog timer
                    fun stopAddDialogTimer() {
                        val currentTime = System.currentTimeMillis()
                        if (addDialogOpenTime > 0) {
                            addDialogTtl -= (currentTime - addDialogOpenTime)

                            Log.d("ttl stop", "time passed: ${currentTime - addDialogOpenTime}, time ramaining ${addDialogTtl}")

                        }


//                        Log.d("cancel ttl add", " ${addDialogTtl}")
                        addInactivityJob?.cancel()
                        addInactivityJob = null
                        onEvent(TaskManagementEvent.ResumeInactivityTimer)
                    }


                    fun handleAddNavigation(direction: NavigationDirection, content: String) {

                        onEvent(
                            TaskManagementEvent.SaveAddSentence(
                                content,
                                addSentenceTagIds.toSet()
                            )
                        )
                        clearAddUndoManager()

                        when (direction) {
                            NavigationDirection.BACK -> {
                                resetAddDialogTimer(startNew = false)
                                showAdd = false
                                addInactivityJob?.cancel()
                                onEvent(TaskManagementEvent.ResumeInactivityTimer)
                            }

                            else -> {
                                resetAddDialogTimer(startNew = true)
                                // FORWARD - editor stays open, ViewModel loads new card
                            }
                        }
                    }

                    fun handleReviewNavigation(direction: NavigationDirection, reviewText: String) {
                        if (reviewText.isNotBlank()) {
                            onEvent(TaskManagementEvent.OnCardReviewed(reviewText))
                            clearReviewUndoManager()
                        }
                        when (direction) {
                            NavigationDirection.BACK -> {
                                showReview = false
                            }

                            else -> {

                                // FORWARD - editor stays open, ViewModel loads new card
                            }
                        }
                    }

                    // ============ UI ============
                    val confirmationState = remember { ConfirmationState() }

                    fun showConfirmation(message: String, action: () -> Unit) {
                        confirmationState.showConfirmation(message, action)
                    }







                    cardRetypeState?.let {
                        CardRetypeTaskCard(
                            isCompleted = isCompleted,
                            state = cardRetypeState,
                            onEvent = onEvent,
                            config = configState.cardRetypeConfig,
                            enabled = lightLock,
                            onOpenTagFilterDialog = {
                                if (lightLock) showTagFilterDialog = true
                            },
                            onAddPressed = {
                                if (lightLock) {
                                    showAdd = true
                                    startAddDialogTimer()
                                }
                            },
                            onReviewPressed = {
                                if (lightLock) {
                                    scope.launch {
                                        onEvent(TaskManagementEvent.StartCardRetype)
                                        showReview = true
                                    }
                                }
                            },
                            expandAll = if(lightLock){ expandAll } else false
                        )


                        // ✅ Add Sentence Editor
                        if (showAdd) {
                            AddSentenceTextEditor(
                                undoManager = addUndoManager,
                                selectedTags = getSelectedTags(),
                                onDismiss = {
                                    showAdd = false
                                    stopAddDialogTimer()

                                },
                                onOpenTagManagementDialog = { showTagManagementDialog = true },
//                                onNavigate = ::handleAddNavigation
                                onNavigate = ::handleAddNavigation
                            )
                        }

                        val hasLoaded = cardRetypeState.currentCharForCompletion != -1

                        var showCardRetypeTaskCompleted by rememberSaveable(cardRetypeState.cardsForCompletion) {
                            mutableStateOf(
                                false
                            )
                        }

                        LaunchedEffect(isCompleted) {
                            if (isCompleted) {
                                delay(300)
                                showCardRetypeTaskCompleted = true
                                delay(1180)
                                showCardRetypeTaskCompleted = false

                            }
                        }


                        // ✅ Review Sentence Editor
                        if (showReview && hasLoaded) {
                            val currentSentence = cardRetypeState?.currentSentence

                            ReviewCardTextEditor(
                                showTaskCompleted = showCardRetypeTaskCompleted,

                                undoManager = reviewUndoManager,
                                card = currentSentence,
                                selectedTags = getCurrentSentenceTags(),
                                targetChars = cardRetypeState.currentCharForCompletion,
                                cardsCompleted = cardRetypeState?.cardsCompleted ?: 0,
                                cardsForCompletion = cardRetypeState?.cardsForCompletion ?: 4,
                                onDismiss = { showReview = false },
                                onOpenTagManagementDialog = { showTagManagementDialog = true },
                                onNavigate = ::handleReviewNavigation,
                                onEditSentence = {
                                    showEdit = true
                                },
                                onEditCard = {
                                    onEvent(TaskManagementEvent.UpdateCurrentCard(it))
                                },
                                onSuspend = {
                                    currentSentence?.id?.let {
                                        onEvent(TaskManagementEvent.ToggleSuspended(it))
                                    }
                                },
                                onDelete = {
                                    val sentenceId = currentSentence?.id

                                    sentenceId?.let {

                                        showConfirmation(
                                            "permanently delete card #${currentSentence.id}",
                                            {
                                                scope.launch {
                                                    // First dismiss the dialog
                                                    onEvent(TaskManagementEvent.DeleteSentence(it))
                                                }
                                            }
                                        )
                                    }
                                },
                                isComplete = TaskId.isTaskCompleted(
                                    uncompletedTasksMask,
                                    TaskId.CARD_RETYPE
                                ),
                                onProceedWithFallback = { onEvent(TaskManagementEvent.ProceedWithFallback) },
                                onEditTagFilter = { showTagFilterDialog = true },
                                onReroll = {
                                    onEvent(TaskManagementEvent.CardRetypeReroll(useReroll = true))
                                    clearReviewUndoManager()

                                },
                                onSkip = {
                                    onEvent(TaskManagementEvent.CardRetypeSkip)
                                    clearReviewUndoManager()

                                },

                                )







                            if (showEdit) {
                                val currentSentence = cardRetypeState?.currentSentence

                                if (currentSentence != null) {
                                    CardVaultTextEditor(
                                        onDismiss = {
                                            showEdit = false
                                        },
                                        onSave = {
                                            onEvent(TaskManagementEvent.UpdateCurrentCard(it))
                                        },
                                        onDelete = {
                                            showConfirmation(
                                                "permanently delete card #${currentSentence.id}",
                                                {
                                                    scope.launch {
                                                        onEvent(
                                                            TaskManagementEvent.DeleteSentence(
                                                                currentSentence.id
                                                            )
                                                        )
                                                        showEdit = false
                                                    }
                                                }
                                            )
                                        },
                                        onSuspend = {
                                            onEvent(
                                                TaskManagementEvent.ToggleSuspended(
                                                    currentSentence.id
                                                )
                                            )
                                        },
                                        onOpenTagManagementDialog = {
                                            showTagManagementDialog = true
                                        },
                                        sentence = currentSentence,
                                        selectedTags = getCurrentSentenceTags(),
                                        outsideDarkening = 0.3f,
                                        showMoreHoriz = false,
                                    )
                                }
                            }


                        }

                        // ✅ Edit Sentence Editor (CardVaultTextEditor)

                        if (showTagFilterDialog) {
                            TagFilterDialog(
                                title = "select tags",
                                availableTags = cardRetypeState?.allTags ?: emptyList(),
                                selectedTags = configState.cardRetypeConfig?.tags?.include
                                    ?: emptySet(),
                                deselectedTags = configState.cardRetypeConfig?.tags?.exclude
                                    ?: emptySet(),
                                onDismiss = { showTagFilterDialog = false },
                                onConfirm = { includeTagIds, excludeTagIds ->
                                    onEvent(
                                        TaskManagementEvent.SaveTagFilters(
                                            includeTagIds,
                                            excludeTagIds
                                        )
                                    )
                                    showTagFilterDialog = false
                                },
                                onCreateTag = { name, color, onSuccess ->
                                    onEvent(TaskManagementEvent.CreateTag(name, color, onSuccess))
                                },
                                onEditTag = { onEvent(TaskManagementEvent.UpdateTag(it)) },
                                onDeleteTag = { onEvent(TaskManagementEvent.DeleteTag(it)) },
                                radioButtonAlwaysEnabled = false
                            )
                        }

                        // ✅ Tag Dialogs
                        if (showTagManagementDialog) {

                            TagSelectionDialog(
                                title = "tags",
                                availableTags = cardRetypeState?.allTags ?: emptyList(),
                                selectedTagIds = if (showAdd) {
                                    addSentenceTagIds.toSet()
                                } else {
                                    cardRetypeState?.currentSentenceTags ?: emptySet()
                                },
                                onDismiss = { showTagManagementDialog = false },


                                onConfirm = { tagIds ->
                                    if (showAdd) {
                                        addSentenceTagIds = tagIds
                                    } else {
                                        val sentenceId = cardRetypeState.currentSentence?.id
                                        if (sentenceId != null && sentenceId != -1L) {
                                            onEvent(
                                                TaskManagementEvent.SaveSentenceTags(
                                                    sentenceId,
                                                    tagIds
                                                )
                                            )
                                        }
                                    }
                                    showTagManagementDialog = false
                                },


                                onCreateTag = { name, color, onSuccess ->
                                    onEvent(TaskManagementEvent.CreateTag(name, color, onSuccess))
                                },
                                onEditTag = { tag ->
                                    onEvent(TaskManagementEvent.UpdateTag(tag))
                                },
                                onDeleteTag = { tagId ->
                                    onEvent(TaskManagementEvent.DeleteTag(tagId))
                                }
                            )
                        }


                        // ============================================================
                        // CONFIRMATION BOTTOM SHEET (MOVED OUTSIDE SCAFFOLD)
                        // ============================================================
                        if (confirmationState.showConfirmationSheet) {
                            val sheetState = rememberModalBottomSheetState(
                                skipPartiallyExpanded = true
                            )
                            ConfirmationDialog(
                                sheetState = sheetState,
                                confirmationState = confirmationState,
                                coroutineScope = scope,
                                colorScheme = colorScheme
                            )
                        }
                    }
                }


                TaskId.OPEN_APP -> {
                    configState.openAppConfig?.let {

                        OpenAppTaskCard(
                            isCompleted = isCompleted,
                            config = configState.openAppConfig,
                            onEvent = onEvent,
                            enabled = lightLock,

                            onLeave = onLeave
                        )
                    }
                }
            }


        }


        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)

                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            // ✅ This triggers on EVERY drag movement, even small ones
                            // Check if we've passed the threshold
                            if (dragAmount < -10f) {
                                expandAll = false
                                // Keep isDragging true - visual feedback stays
                            } else if (dragAmount > 10f) {
                                expandAll = true
                                // Keep isDragging true - visual feedback stays
                            }
                        },
                        onDragEnd = {
                            expandAll = null
                        }
                    )
                }
        )
//        MyExpandableBar(expandAll = expandAll, onExpandChange = { expandAll = it} ,
////            colorScheme = colorScheme,
//            modifier = Modifier.fillMaxWidth().weight(1f))
//        Box(
//            modifier = Modifier
//                .fillMaxWidth()
//                .height(50.dp).noRippleClickable{
//                    expandAll = true
//                }.padding(top = 5.dp, bottom = 24.dp)
//                .background(
//                    brush = Brush.horizontalGradient(
//                        colors = listOf(
//                            Color.Transparent,
//                            colorScheme.surfaceContainerLowest.copy(alpha = 0.73f),
//                            Color.Transparent
//                        )
//                    )
//                )
//                ,
//            contentAlignment = Alignment.Center
//        ) {
//            Box(
//                modifier = Modifier
//                    .fillMaxWidth(0.24f)
//                    .height(4.dp) // Height of the line
//                     // Width of the line
//                    .background(
//                        color = colorScheme.secondary.copy(0.27f),
//                        shape = CircleShape // Makes it fully rounded
//                    ).clickable{expandAll = !expandAll }
//            )
//
//        }

    }
}

enum class EditorMode {
    ADD,
    REVIEW
}


fun Modifier.Companion.taskCardPadding(): Modifier = Modifier
    .fillMaxWidth()
    .padding(start = 18.dp, end = 14.dp, bottom = 14.dp, top = 14.dp)


// ============================================================
// LIGHT LOCK TASK CARD - With lux indicator in title row
// ============================================================
@Composable
private fun LightLockTaskCard(
    isCompleted: Boolean,
    holdDuration: Int = 5,
    luxThreshold: Int = 100,
    lockActive: Boolean = false,
    onEvent: (TaskManagementEvent) -> Unit,
    expandAll: Boolean?,
) {
    val context = LocalContext.current
    val colorScheme = colorScheme
    val surfaceOpacity = LocalSurfaceOpacity.current
    val textAlpha = 1f - surfaceOpacity * 0.2f
    val density = LocalDensity.current

    var brightness by remember { mutableStateOf(0f) }

    var isExpanded by rememberSaveable { mutableStateOf(false) }

    var isSensorActive by remember { mutableStateOf(false) }

    var wasClosed by remember { mutableStateOf(true) }

    // Fixed offset for lux meter (not animated)
    val luxOffset = (-4).dp

    // Calculate progress (max = 3x threshold)
    val maxLux = luxThreshold * 3f
    val progress = (brightness / maxLux).coerceIn(0f, 1f)

    val darkerError = remember {
        colorScheme.error.copy(
            red = colorScheme.error.red * 0.88f,
            green = colorScheme.error.green * 0.66f,
            blue = colorScheme.error.blue * 0.66f
        )
    }
    // Determine color based on brightness relative to threshold
    val progressColor = when {
        brightness > luxThreshold * 2 -> Color.White.copy(alpha = 0.9f)
        brightness > luxThreshold -> colorScheme.secondary
        brightness > luxThreshold / 2 -> colorScheme.error
        else -> darkerError
    }

    // Sensor listener
    var sensorManager by remember { mutableStateOf<SensorManager?>(null) }
    var lightSensor by remember { mutableStateOf<Sensor?>(null) }
    var sensorListener by remember { mutableStateOf<SensorEventListener?>(null) }

    // Simple isActive state
    var isActive by remember { mutableStateOf(false) }
    var belowThresholdStartTime by remember { mutableStateOf(0L) }

    // Coroutine scope
    val coroutineScope = rememberCoroutineScope()
    var checkJob by remember { mutableStateOf<Job?>(null) }


    val isDark = LocalIsDark.current
    val gradient = LocalGradient.current

    val lightLockModifier = remember(isCompleted) {
        if (gradient && lockActive && !isCompleted) {
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colorScheme.primary)
                .drawBehind {
                    drawPreMadeGradient(
                        size = size,
                        colorScheme = colorScheme,
                        gradient = if (isDark) {
                            getDarkGradient(launchToken)
                        } else {
                            getLightGradient(launchToken)
                        }
                    )
                }
//                .background(colorScheme.outline.copy(0.0f))


        } else {
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (isCompleted)
                        colorScheme.surfaceVariant.copy(alpha = 0.8f)
                    else
                        colorScheme.surfaceContainerLowest.copy(alpha = 0.93f)
                )
        }

    }

    LaunchedEffect(expandAll) {
        expandAll?.let {
            isExpanded = expandAll
            coroutineScope.launch {
                delay(200)
                wasClosed = true
            }
        }

    }


    // Activate sensor when expanded, kill when closed or completed
    LaunchedEffect(isExpanded, isCompleted) {
        if (isExpanded && !isCompleted) {

            // Activate sensor
            val manager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
            val sensor = manager.getDefaultSensor(Sensor.TYPE_LIGHT)

            if (sensor != null) {
                val listener = object : SensorEventListener {
                    override fun onSensorChanged(event: SensorEvent?) {
                        event?.let {
                            val currentLux = it.values[0]
                            brightness = currentLux


                            // SIMPLE LOGIC:
                            if (currentLux >= luxThreshold) {
                                // Above threshold - activate immediately
                                if (!isActive) {
                                    isActive = true
                                }
                                // Reset the below-threshold timer
                                belowThresholdStartTime = 0L
                                checkJob?.cancel()
                            } else {
                                // Below threshold - start timer if not already started
                                if (belowThresholdStartTime == 0L) {
                                    belowThresholdStartTime = System.currentTimeMillis()

                                    // Start check job
                                    checkJob?.cancel()
                                    checkJob = coroutineScope.launch {
                                        delay(4000) // 4 seconds
                                        // Check if still below threshold after 4 seconds
                                        if (brightness < luxThreshold) {
                                            isActive = false
                                            belowThresholdStartTime = 0L
                                        } else {
                                            belowThresholdStartTime = 0L
                                        }
                                    }
                                } else {
                                    // Timer already running - check if 4 seconds have passed
                                    val elapsed =
                                        System.currentTimeMillis() - belowThresholdStartTime
                                    if (elapsed >= 4000 && isActive) {
                                        isActive = false
                                        belowThresholdStartTime = 0L
                                        checkJob?.cancel()
                                    }
                                }
                            }
                        }
                    }

                    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                    }
                }

                manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL)
                sensorManager = manager
                lightSensor = sensor
                sensorListener = listener
                isSensorActive = true
            } else {
            }
        } else {
            sensorListener?.let { listener ->
                sensorManager?.unregisterListener(listener)
            }
            sensorManager = null
            lightSensor = null
            sensorListener = null
            isSensorActive = false
            isActive = false
            belowThresholdStartTime = 0L
            checkJob?.cancel()
        }
    }

    // Clean up on dispose
    DisposableEffect(Unit) {
        onDispose {
            sensorListener?.let { listener ->
                sensorManager?.unregisterListener(listener)
            }
            checkJob?.cancel()
        }
    }

    val animation = rememberTitleAnimation(isExpanded, isCompleted, density)

    val outlineColor = colorScheme.outline.copy(0.24f)

    val selectedBorderColor = colorScheme.primary.copy(alpha = 0.4f)

    Card(
        modifier = lightLockModifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (!isCompleted) {

                    isExpanded = !isExpanded
                    coroutineScope.launch {
                        delay(200)
                        wasClosed = true

                    }


                }
            },
//        elevation = CardDefaults.cardElevation( if(!isCompleted && lockActive){20.dp} else 0.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent
        ),
        border =

            if (isCompleted)
                BorderStroke(1.dp, selectedBorderColor)
            else
                BorderStroke(1.dp, outlineColor),


        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(tween(500, easing = FastOutSlowInEasing))
                .padding(14.dp)
        ) {
            // Title row with checkmark centered vertically
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "light lock",
                            color = if (isCompleted) colorScheme.primary.copy(alpha = textAlpha)
                            else colorScheme.onBackground.copy(alpha = textAlpha),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.graphicsLayer {
                                scaleX = animation.scale
                                scaleY = animation.scale
                                translationX = animation.offsetX
                                translationY = animation.offsetY
                            }
                        )

                        if (wasClosed || isExpanded && !isCompleted) {
                            // Lux indicator - simple fade in/out with FIXED offset
                            AnimatedVisibility(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 3.dp),
                                visible = isExpanded && !isCompleted,
                                enter = fadeIn(tween(1000)),
                                exit = ExitTransition.None
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .offset(y = luxOffset),
                                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Progress bar: Fixed size, measured first
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(colorScheme.surfaceVariant)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(progress)
                                                .fillMaxHeight()
                                                .background(progressColor)
                                        )
                                    }

                                    // Text: Takes remaining space, but shrinks if content is short
                                    Text(
                                        text = "${brightness.toInt()} lux",
                                        color = colorScheme.onBackground.copy(alpha = 0.6f),
                                        fontSize = 8.2.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Clip,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier
                                            .padding(horizontal = 6.5.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Subtext - disappears instantly when expanded
                    if (!isExpanded || isCompleted) {
                        Text(
                            if (isCompleted) "completed" else "tap to start",
                            color = if (isCompleted) colorScheme.primary.copy(alpha = 0.6f)
                            else colorScheme.onBackground.copy(alpha = 0.5f),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.graphicsLayer {
                                translationX = animation.initialOffsetX
                            }
                        )
                    }
                }

                AnimatedVisibility(
                    visible = isCompleted,
                    enter = fadeIn(
                        animationSpec = tween(
                            durationMillis = 600,
                            easing = FastOutSlowInEasing
                        )
                    ),
                    exit = ExitTransition.None // No exit animation
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(
                                colorScheme.primary.copy(
                                    alpha = 0.15f
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Check, null,
                            tint = colorScheme.primary.copy(
                                alpha = 0.7f
                            ),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            // Expanded content - only swipe slider remains here with fade in
            if (wasClosed || isExpanded && !isCompleted) {
                AnimatedVisibility(
                    visible = isExpanded && !isCompleted,
                    enter = fadeIn(tween(600)),
                    exit = ExitTransition.None
                ) {
                    Spacer(Modifier.height(3.dp))
                    SwipeToCancelSlider(
                        onComplete = {
                            onEvent(TaskManagementEvent.CompleteLightLock)
                            isExpanded = false
                        },
                        modifier = Modifier
                            .fillMaxWidth(),
                        isActive = isActive,
                        holdDuration = holdDuration,
                        onHoldStart = { Log.d("onHoldStarts", " sdkfa") },
                        onHoldFinish = { Log.d("onHoldFinish", " sdkfa") },
                    )

                    wasClosed = false
                }
            }
        }
    }
}


// ============================================================
// MATH TASK CARD
// ============================================================
@Composable
private fun MathTaskCard(
    isCompleted: Boolean,
    state: MathExecutionUiState,
    onEvent: (TaskManagementEvent) -> Unit,
    enabled: Boolean = true
) {
    val colorScheme = colorScheme
    val surfaceOpacity = LocalSurfaceOpacity.current
    val textAlpha = 1f - surfaceOpacity * 0.2f
    val outlineColor = colorScheme.outline.copy(0.24f)
    val selectedBorderColor = colorScheme.primary.copy(alpha = 0.4f)

    var showDialog by rememberSaveable { mutableStateOf(false) }
    val totalProblems = state.problemsForCompletion
//    val isCompleted = state.problemsCompleted >= totalProblems && totalProblems > 0

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    if (!isCompleted && state.problemsForCompletion != 0) {
                        showDialog = true
                        if (state.currentProblem == null) {
                            onEvent(TaskManagementEvent.StartMath)
                        }
                    } else {
                        onEvent(TaskManagementEvent.MathCheckAutoComplete)
                    }
                }
            ),
        colors = CardDefaults.cardColors(
            containerColor = if (isCompleted)
                colorScheme.surfaceVariant.copy(alpha = 0.8f)
            else
                colorScheme.surfaceContainerLowest.copy(alpha = 0.93f)
        ),
        border = if (isCompleted)
            BorderStroke(1.dp, selectedBorderColor)
        else
            BorderStroke(1.dp, outlineColor),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.taskCardPadding(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "math",
                    color = if (isCompleted) colorScheme.primary.copy(alpha = textAlpha)
                    else colorScheme.onBackground.copy(alpha = textAlpha),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = if (state.problemsCompleted >= totalProblems && totalProblems != 0) "completed" else if (totalProblems != 0) "${state.problemsCompleted}/$totalProblems solved" else "auto-completed",
                    color = if (isCompleted) colorScheme.primary.copy(alpha = 0.6f)
                    else colorScheme.onBackground.copy(alpha = 0.5f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }






            AnimatedVisibility(
                visible = isCompleted,
                enter = fadeIn(
                    animationSpec = tween(
                        durationMillis = 600,
                        easing = FastOutSlowInEasing
                    )
                ),
                exit = ExitTransition.None
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(
                            colorScheme.primary.copy(
                                alpha = 0.15f
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Check, null,
                        tint = colorScheme.primary.copy(
                            alpha = 0.7f
                        ),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }

    if (showDialog) {
        MathExecutionDialog(
            state = state,
            onDismiss = { showDialog = false },
            onEvent = onEvent
        )
    }
}

// ============================================================
// CARD RETYPE TASK CARD - With title animation
// ============================================================

// ============================================================
// CARD RETYPE TASK CARD - Ultra Slim & Compact
// ============================================================

@Composable
private fun CardRetypeTaskCard(
    state: CardRetypeExecutionUiState,
    isCompleted: Boolean,
    config: CardRetypeConfig?,
    enabled: Boolean = true,

    // callbacks
    onEvent: (TaskManagementEvent) -> Unit,
    onOpenTagFilterDialog: () -> Unit,
    onAddPressed: () -> Unit,
    onReviewPressed: () -> Unit,
    expandAll: Boolean?

) {
    val colorScheme = colorScheme
    val surfaceOpacity = LocalSurfaceOpacity.current
    val textAlpha = 1f - surfaceOpacity * 0.2f
    val density = LocalDensity.current
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    var wasClosed by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()

    val totalCards = remember(state.cardsForCompletion) { state.cardsForCompletion }

    val animation = rememberTitleAnimation(isExpanded = isExpanded, density = density)

    // Get available modes - "normal" moved to second position
    val availableModes = remember(config) {
        val presetModes = config?.mode?.presets?.keys?.toList() ?: emptyList()
        // Put "normal" as second (index 1), presets first
        if (presetModes.isNotEmpty()) {
            listOf(presetModes.first(), "normal") + presetModes.drop(1)
        } else {
            listOf("normal")
        }
    }

    var currentModeIndex by remember { mutableStateOf(0) }

    LaunchedEffect(expandAll) {
        expandAll?.let {
            isExpanded = expandAll
            scope.launch {
                delay(200)
                wasClosed = true
            }

            if (expandAll) onEvent(TaskManagementEvent.CardRetypeCheckAutoComplete)
        }

    }


    LaunchedEffect(config?.mode?.active) {
        val activeMode = config?.mode?.active ?: "normal"
        currentModeIndex = availableModes.indexOf(activeMode).coerceAtLeast(0)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled,
                onClick = {
                    if (!isExpanded) {
                        if (totalCards == 0 && !isCompleted) onEvent(TaskManagementEvent.CardRetypeCheckAutoComplete)
                        else isExpanded = true
                    }

                }
            ),
        colors = CardDefaults.cardColors(
            containerColor = if (isCompleted)
                colorScheme.surfaceVariant.copy(alpha = 0.8f)
            else
                colorScheme.surfaceContainerLowest.copy(alpha = 0.93f)
        ),
        border = if (isCompleted)
            BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.4f))
        else
            BorderStroke(1.dp, colorScheme.outline.copy(0.24f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(tween(500, easing = FastOutSlowInEasing))
                .padding(14.dp)
        ) {
            // Title row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "card retype",
                            color = if (isCompleted) colorScheme.primary.copy(alpha = textAlpha)
                            else colorScheme.onBackground.copy(alpha = textAlpha),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .graphicsLayer {
                                    scaleX = animation.scale
                                    scaleY = animation.scale
                                    translationX = animation.offsetX
                                    translationY = animation.offsetY
                                }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    enabled = enabled
                                ) {
                                    isExpanded = !isExpanded
                                    scope.launch {
                                        delay(200)
                                        wasClosed = true
                                    }
                                }
                        )


                        val textAlpha by animateFloatAsState(
                            targetValue = if (isExpanded && isCompleted) 0.6f else if (isExpanded) 0.5f else 0f,
                            animationSpec = if (isExpanded) {
                                tween(1100)  // ✅ Fade in slowly
                            } else {
                                tween(300)  // ✅ Fade out instantly!
                            },
                        )
                        if (isExpanded) {

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 4.dp)
                                    .graphicsLayer {
                                        // ✅ Fade in/out with alpha
                                        translationY = animation.targetOffsetY
                                        translationX = animation.targetOffsetX
                                    }
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                Text(
                                    text = "${state.cardsCompleted}/$totalCards reviewed",
                                    color = if (isCompleted) colorScheme.primary.copy(alpha = textAlpha)
                                    else colorScheme.onBackground.copy(alpha = textAlpha),
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    textDecoration = TextDecoration.Underline,
                                    textAlign = TextAlign.Start,
                                    modifier = Modifier.noRippleClickable {
                                        isExpanded = !isExpanded
                                        scope.launch {
                                            delay(200)
                                            wasClosed = true
                                        }
                                    }
                                )
                            }


                            Spacer(Modifier.weight(1f))
                        }
                    }

                    if (!isExpanded) {
                        Text(
                            text = if (state.cardsCompleted >= totalCards && totalCards != 0) "completed" else if (totalCards != 0) "${state.cardsCompleted}/$totalCards solved" else "auto-completed",
                            color = if (isCompleted) colorScheme.primary.copy(alpha = 0.6f)
                            else colorScheme.onBackground.copy(alpha = 0.5f),
                            fontSize = 11.sp,
                            maxLines = 1,
                            modifier = Modifier
                                .graphicsLayer {
                                    translationX = animation.initialOffsetX
                                }
                        )
                    }
                }

                AnimatedVisibility(
                    visible = isCompleted && !isExpanded,
                    enter = fadeIn(
                        animationSpec = tween(
                            durationMillis = 600,
                            easing = FastOutSlowInEasing
                        )
                    ),
                    exit = ExitTransition.None
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(
                                if (isExpanded) Color.Transparent else colorScheme.primary.copy(
                                    alpha = 0.15f
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Check, null,
                            tint = if (isExpanded) Color.Transparent else colorScheme.primary.copy(
                                alpha = 0.7f
                            ),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            // Expanded content - ULTRA SLIM
            if (wasClosed || isExpanded) {
                AnimatedVisibility(
                    visible = isExpanded,
                    enter = fadeIn(tween(400)),
                    exit = ExitTransition.None
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                    ) {
                        // Single row: Tags | Mode | Actions
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(28.dp), // Super slim
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Tags button - small icon only
                            TagButton(
                                onClick = onOpenTagFilterDialog,
                                modifier = Modifier
                                    .width(28.dp)
                                    .height(28.dp)
                            )

                            // Mode pager - slim
                            ModePager(
                                modes = availableModes,
                                currentIndex = currentModeIndex,
                                onModeChange = { newIndex ->
                                    val newMode = availableModes[newIndex]
                                    if (newMode != config?.mode?.active) {
                                        onEvent(TaskManagementEvent.ChangeCardRetypeMode(newMode))
                                    }
                                },
                                colorScheme = colorScheme,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(28.dp)
                            )

                            // Action buttons - text only, no icons
                            ActionButton(
                                text = "add",
                                onClick = onAddPressed,
                                modifier = Modifier
                                    .weight(0.6f)
                                    .height(28.dp)
                            )

                            ActionButton(
                                text = "review",
                                onClick = onReviewPressed,
                                isPrimary = true,
                                modifier = Modifier
                                    .weight(0.6f)
                                    .height(28.dp)
                            )
                        }

                        wasClosed = false
                    }
                }
            }
        }
    }
}

// ============================================================
// TAG BUTTON - Icon only
// ============================================================

@Composable
private fun TagButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = colorScheme

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .border(
                width = 1.dp,
                color = colorScheme.outline.copy(alpha = 0.15f),
                shape = RoundedCornerShape(6.dp)
            )
            .background(colorScheme.surfaceVariant.copy(alpha = 0.3f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Default.Label,
            contentDescription = "Tags",
            modifier = Modifier.size(14.dp),
            tint = colorScheme.onBackground.copy(alpha = 0.4f)
        )
    }
}

// ============================================================
// MODE PAGER - Ultra Slim
// ============================================================

// ============================================================
// MODE PAGER - With click to snap
// ============================================================
@Composable
private fun ModePager(
    modes: List<String>,
    currentIndex: Int,
    onModeChange: (Int) -> Unit,
    colorScheme: ColorScheme,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(
        initialPage = currentIndex,
        pageCount = { modes.size }
    )

    val scope = rememberCoroutineScope()
    var isAnimating by remember { mutableStateOf(false) }
    var tapJob by remember { mutableStateOf<Job?>(null) }

    // Sync with external changes
    LaunchedEffect(currentIndex) {
        if (pagerState.currentPage != currentIndex) {
            pagerState.scrollToPage(currentIndex)
        }
    }

    // Handle page changes from user scroll
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { page ->
            if (page != currentIndex && !isAnimating) {
                onModeChange(page)
            }
        }
    }

    var pagerWidth by remember { mutableFloatStateOf(0f) }

    // Custom fling behavior - very sensitive threshold
    val flingBehavior = PagerDefaults.flingBehavior(
        state = pagerState,
        pagerSnapDistance = PagerSnapDistance.atMost(1),
        snapPositionalThreshold = 0.05f
    )

    HorizontalPager(
        state = pagerState,
        flingBehavior = flingBehavior,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(colorScheme.surfaceVariant.copy(alpha = 0.3f))
            .border(
                width = 1.dp,
                color = colorScheme.outline.copy(alpha = 0.08f),
                shape = RoundedCornerShape(6.dp)
            )
            .onSizeChanged { size ->
                pagerWidth = size.width.toFloat()
            }
            .pointerInput(modes.size) {
                detectTapGestures(
                    onTap = { offset ->
                        if (pagerWidth > 0f) {
                            val isLeftHalf = offset.x < pagerWidth / 2

                            // Process tap in separate coroutine
                            tapJob?.cancel()
                            tapJob = scope.launch {
                                val currentPage = pagerState.currentPage
                                val targetPage = if (isLeftHalf) {
                                    (currentPage - 1).coerceAtLeast(0)
                                } else {
                                    (currentPage + 1).coerceAtMost(modes.size - 1)
                                }

                                if (targetPage != currentPage) {
                                    isAnimating = true
                                    pagerState.animateScrollToPage(targetPage)
                                    onModeChange(targetPage)
                                    isAnimating = false
                                }
                            }
                        }
                    }
                )
            },
        userScrollEnabled = !isAnimating
    ) { page ->
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = modes[page],
                color = if (page == pagerState.currentPage)
                    colorScheme.onBackground.copy(0.7f)
                else
                    colorScheme.onBackground.copy(alpha = 0.3f),
                fontSize = if (page == pagerState.currentPage) 11.sp else 10.sp,
                fontWeight = if (page == pagerState.currentPage) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
// ============================================================
// ACTION BUTTON - Ultra Slim, text only
// ============================================================

@Composable
private fun ActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isPrimary: Boolean = false
) {
    val colorScheme = colorScheme

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(
                if (isPrimary)
                    colorScheme.primary.copy(alpha = 0.10f)
                else
                    Color.Transparent
            )
            .border(
                width = if (isPrimary) 0.dp else 1.dp,
                color = colorScheme.outline.copy(alpha = 0.15f),
                shape = RoundedCornerShape(6.dp)
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled
            ) { onClick() }
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = if (isPrimary) FontWeight.SemiBold else FontWeight.Medium,
            color = if (isPrimary) colorScheme.secondary.copy(0.8f) else colorScheme.onBackground.copy(
                alpha = 0.6f
            )
        )
    }
}


// ============================================================
// ============================================================
// OPEN APP TASK CARD
// ============================================================
@Composable
private fun OpenAppTaskCard(
    isCompleted: Boolean,
    config: OpenAppConfig?,
    onEvent: (TaskManagementEvent) -> Unit,
    enabled: Boolean = true,

    onLeave: () -> Unit,
    ) {
    val colorScheme = colorScheme
    val surfaceOpacity = LocalSurfaceOpacity.current
    val textAlpha = 1f - surfaceOpacity * 0.2f
    val density = LocalDensity.current
    val context = LocalContext.current

    // Get the first app package as primary
    var primaryAppPackage by remember { mutableStateOf(config?.appPackages?.firstOrNull()) }

    val appName = remember(primaryAppPackage) {
        primaryAppPackage?.let { pkg ->
            try {
                context.packageManager.getApplicationLabel(
                    context.packageManager.getApplicationInfo(pkg, 0)
                ).toString()
            } catch (e: Exception) {
                primaryAppPackage
            }
        } ?: "no apps found, you can update the apps list in task settings."
    }

    var isExpanded by rememberSaveable { mutableStateOf(false) }
    var wasClosed by remember { mutableStateOf(true) }

    val outlineColor = colorScheme.outline.copy(0.24f)
    val selectedBorderColor = colorScheme.primary.copy(alpha = 0.4f)

    // Load app icons for all packages
    val appIcons = remember(isExpanded) {
        config?.appPackages?.mapNotNull { pkg ->
            try {
                val appInfo = context.packageManager.getApplicationInfo(pkg, 0)
                AppIconInfo(
                    packageName = pkg,
                    name = context.packageManager.getApplicationLabel(appInfo).toString(),
                    icon = appInfo.loadIcon(context.packageManager)
                )
            } catch (e: Exception) {
                null
            }
        } ?: emptyList()
    }
    // Use the same title animation as Light Lock
    val animation = rememberTitleAnimation(isExpanded = isExpanded, density = density)

    val scope = rememberCoroutineScope()

    val cardColors = remember(isCompleted) {
        if (isCompleted)
            colorScheme.surfaceVariant.copy(alpha = 0.8f)
        else
            colorScheme.surfaceContainerLowest.copy(alpha = 0.93f)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {

                if (!isCompleted) {
                    isExpanded = !isExpanded
                    scope.launch {
                        delay(200)
                        wasClosed = !wasClosed
                    }
                } else {
                    primaryAppPackage?.let { pkg ->
                        scope.launch {
                            onEvent(TaskManagementEvent.CompleteOpenApp(
                                pkg,
                                context = context ,
                                onResult = { success, shouldLeave ->
                                    if(success && shouldLeave) onLeave()
                                }
                                ))
                        }
                    }

                }


            },
        colors = CardDefaults.cardColors(
            containerColor = cardColors
        ),
        border = if (isCompleted)
            BorderStroke(1.dp, selectedBorderColor)
        else
            BorderStroke(1.dp, outlineColor),
        shape = RoundedCornerShape(12.dp),

        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(tween(500, easing = FastOutSlowInEasing))
                .padding(14.dp)
        ) {
            // Row containing: Column(title, appname) | Divider + Icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Column for title and app name
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "open app",
                            color = if (isCompleted) colorScheme.primary.copy(alpha = textAlpha)
                            else colorScheme.onBackground.copy(alpha = textAlpha),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .zIndex(0f)
                                .graphicsLayer {
                                    scaleX = animation.scale
                                    scaleY = animation.scale
                                    translationX = animation.offsetX
                                    translationY = animation.offsetY
                                }
                                .clickable(
                                    enabled = enabled,
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    isExpanded = !isExpanded
                                    scope.launch {
                                        delay(200)
                                        wasClosed = !wasClosed
                                    }


                                }

                        )
                        val appNameAlpha by animateFloatAsState(
                            targetValue = if (isExpanded) 0.5f else 0f,
                            animationSpec = if (isExpanded) {
                                tween(1100)  // ✅ Fade in slowly
                            } else {
                                tween(300)  // ✅ Fade out instantly!
                            },
                            label = "appNameFade"
                        )
                        if (isExpanded) {

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(
                                        enabled = enabled,
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        isExpanded = !isExpanded
                                        scope.launch {
                                            delay(200)
                                            wasClosed = !wasClosed
                                        }


                                    }
                                    .padding(start = 4.dp)
                                    .graphicsLayer {
                                        // ✅ Fade in/out with alpha
                                        translationY = animation.targetOffsetY
                                        translationX = animation.targetOffsetX
                                    }
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                Text(
                                    text = appName.lowercase(),
                                    color = colorScheme.onBackground.copy(alpha = appNameAlpha),
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    textDecoration = TextDecoration.Underline,
                                    textAlign = TextAlign.Start,
                                )
                            }

                        }
                    }

                    if (!isExpanded) {
                        if (isCompleted) {
                            Text(
                                text = "completed",
                                color = colorScheme.primary.copy(alpha = 0.6f),
                                fontSize = 11.sp,
                                maxLines = 1,
                                modifier = Modifier
                                    .graphicsLayer {
                                        translationX = animation.initialOffsetX
                                    }
                                    .clickable(
                                        enabled = enabled,
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        isExpanded = !isExpanded
                                        scope.launch {
                                            delay(200)
                                            wasClosed = !wasClosed
                                        }


                                    }
                            )
                        } else {
                            TextWithFadeOutClip(
                                modifier = Modifier.fillMaxWidth(),
                                fadeWidth = 80.dp,
                                fadeColor = cardColors,
                            ) {
                                Text(
                                    text = appName.lowercase(),
                                    color = colorScheme.onBackground.copy(alpha = 0.5f),
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    modifier = Modifier
                                        .graphicsLayer {
                                            translationX = animation.initialOffsetX
                                        }
                                        .clickable(
                                            enabled = enabled,
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            isExpanded = !isExpanded
                                            scope.launch {
                                                delay(200)
                                                wasClosed = !wasClosed
                                            }


                                        }

                                )
                            }
                        }
                    }
                }

                if (!isExpanded && !isCompleted) {

                    Box(
                        modifier = Modifier
                            .padding(end = 3.dp, start = 22.dp)
                            .fillMaxWidth(0.5f)
//                            .fillMaxWidth(0.28f)
                            .height(44.dp)
//                            .height(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(
                                enabled = enabled,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = colorScheme.background.copy(0.88f))
                            ) {

                                scope.launch {
                                    onEvent(
                                        TaskManagementEvent.CompleteOpenApp(
                                            packageName = primaryAppPackage ?: "",
                                            context = context,
                                            onResult = { success, shouldLeave ->
                                                if(success && shouldLeave) onLeave()
                                            }
                                        )

                                    )
                                }


                            }
                            .background(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
//                                            colorScheme.primary.copy(alpha = 0.13f),
                                        colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                        colorScheme.secondaryContainer.copy(alpha = 0.03f),
//                                            Color.Transparent
                                    )
                                )
                            )
                            .border(
                                width = 1.dp,
                                color = colorScheme.secondary.copy(alpha = 0.04f),
                                shape = RoundedCornerShape(12.dp)
                            )
                    ) {
                        Icon(
                            Icons.Default.OpenInNew,
                            contentDescription = "Open app",
                            tint = colorScheme.onBackground.copy(alpha = 0.27f),
                            modifier = Modifier
                                .padding(horizontal = 18.dp)
                                .size(20.dp)

                                .align(Alignment.Center)
                        )
                    }

                }
                AnimatedVisibility(
                    visible = isCompleted && !isExpanded,
                    enter = fadeIn(
                        animationSpec = tween(
                            durationMillis = 600,
                            easing = FastOutSlowInEasing
                        )
                    ),
                    exit = ExitTransition.None // No exit animation
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (!isCompleted) 0.dp else 22.dp)
                            .clip(CircleShape)
                            .background(
                                if (isExpanded) Color.Transparent else colorScheme.primary.copy(
                                    alpha = 0.15f
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Check, null,
                            tint = if (isExpanded) Color.Transparent else colorScheme.primary.copy(
                                alpha = 0.7f
                            ),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }


                // Checkbox only when completed


            }

            // Expanded content - app icons row
            if (wasClosed || isExpanded) {
                AnimatedVisibility(
                    visible = isExpanded,
                    enter = fadeIn(tween(600)),
                    exit = ExitTransition.None
                ) {
                    Spacer(Modifier.height(3.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        appIcons.forEach { appInfo ->
                            AppIconItem(
                                appInfo = appInfo,
                                isPrimary = appInfo.packageName == primaryAppPackage,
                                onIconClick = {
                                    scope.launch {
                                        onEvent(

                                            TaskManagementEvent.CompleteOpenApp(
                                                packageName = appInfo.packageName,
                                                context = context,
                                                onResult = { success, shouldLeave ->
                                                    if(success && shouldLeave) onLeave()
                                                }
//                                            onResult = { success -> if(success) isExpanded=false  }
                                            )
                                        )
                                    }


                                },
                                onIconLongPress = {
                                    scope.launch {
                                        onEvent(
                                            TaskManagementEvent.MakePrimary(
                                                packageName = appInfo.packageName,
                                                context = context,
                                                onResult = { success ->
                                                    scope.launch {
                                                        val vibrator =
                                                            context.getSystemService(Service.VIBRATOR_SERVICE) as Vibrator

                                                        if (success) {
                                                            // Success - weak vibration or no vibration
                                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                                                vibrator.vibrate(
                                                                    VibrationEffect.createOneShot(
                                                                        30,
                                                                        20  // Very weak
                                                                    )
                                                                )
                                                            } else {
                                                                vibrator.vibrate(30)
                                                            }

                                                            delay(100)
                                                            primaryAppPackage = appInfo.packageName
                                                        } else {
                                                            // Failure - strong short vibration
                                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                                                vibrator.vibrate(
                                                                    VibrationEffect.createOneShot(
                                                                        40,
                                                                        VibrationEffect.DEFAULT_AMPLITUDE  // Full strength (255)
                                                                    )
                                                                )
                                                            } else {
                                                                vibrator.vibrate(100)
                                                            }
                                                        }
                                                    }
                                                }
                                            )
                                        )
                                    }


                                }
                            )
                        }
                    }

                    wasClosed = false
                }
            }
        }
    }
}


@Composable
private fun AppIconItem(
    appInfo: AppIconInfo,
    isPrimary: Boolean,
    onIconClick: () -> Unit,
    onIconLongPress: () -> Unit
) {
    val colorScheme = colorScheme

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onIconClick,
                onLongClick = onIconLongPress
            )
            .background(
                if (isPrimary)
                    colorScheme.primary.copy(alpha = 0.12f)
                else
                    colorScheme.surfaceVariant.copy(alpha = 0.5f)
            )
            .border(
                width = if (isPrimary) 2.dp else 0.dp,
                color = colorScheme.primary.copy(alpha = 0.4f),
                shape = RoundedCornerShape(12.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        if (appInfo.icon != null) {
            Image(
                painter = rememberAsyncImagePainter(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(appInfo.icon)
                        .size(Size.ORIGINAL)
                        .build()
                ),
                contentDescription = appInfo.name,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Fit
            )
        } else {
            Icon(
                Icons.Default.Apps,
                contentDescription = appInfo.name,
                modifier = Modifier.size(24.dp),
                tint = colorScheme.onSurfaceVariant
            )
        }
    }
}

// Helper data class
private data class AppIconInfo(
    val packageName: String,
    val name: String,
    val icon: Drawable?
)

// TAG FILTER BUTTON
// ============================================================

//@Composable
//private fun TagFilterButton(
//    onClick: () -> Unit,
//    modifier: Modifier = Modifier
//) {
//    val colorScheme = MaterialTheme.colorScheme
//
//    Row(
//        modifier = modifier
//            .clip(RoundedCornerShape(12.dp))
//            .border(
//                width = 1.dp,
//                color = colorScheme.outline.copy(alpha = 0.3f),
//                shape = RoundedCornerShape(12.dp)
//            )
//            .background(Color.Transparent)
//            .clickable(
//                interactionSource = remember { MutableInteractionSource() },
//                indication = null
//            ) { onClick() }
//            .padding(horizontal = 10.dp, vertical = 4.dp),
//        verticalAlignment = Alignment.CenterVertically,
//        horizontalArrangement = Arrangement.spacedBy(6.dp)
//    ) {
//        Icon(
//            Icons.Default.Label,
//            contentDescription = null,
//            modifier = Modifier.size(14.dp),
//            tint = colorScheme.onBackground.copy(alpha = 0.4f)
//        )
//        Text(
//            text = "tags",
//            fontSize = 11.sp,
//            fontWeight = FontWeight.Medium,
//            color = colorScheme.onBackground.copy(alpha = 0.71f)
//        )
//    }
//}