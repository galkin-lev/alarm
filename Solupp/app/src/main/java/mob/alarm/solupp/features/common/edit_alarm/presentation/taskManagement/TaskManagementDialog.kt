package mob.alarm.solupp.features.common.edit_alarm.presentation.taskManagement

import android.net.Uri
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import mob.alarm.solupp.core.ui.theme.LocalAlarmBackgroundImage
import mob.alarm.solupp.core.ui.theme.LocalSurfaceOpacity
import mob.alarm.solupp.features.common.alarm_tasks.TaskManagementEvent
import mob.alarm.solupp.features.common.alarm_tasks.TaskManagementViewModel
import mob.alarm.solupp.features.common.alarm_tasks.data.*
import mob.alarm.solupp.features.common.edit_alarm.presentation.taskManagement.components.config.ConfigsContent
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import java.io.File
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.Brush
import mob.alarm.solupp.core.ui.theme.utils.noRippleClickable
import mob.alarm.solupp.features.common.alarm_tasks.stepAway.StepAwayOverlay
import mob.alarm.solupp.features.common.alarm_tasks.stepAway.TaskExecutionContent

enum class TaskManagementMode {
    SELECTION,
    PREVIEW,
    CONFIGS
}

@Composable
fun TaskManagementDialog(
    selectedTaskIds: Int,
    onDismiss: () -> Unit,
    onTasksUpdated: (Int) -> Unit,
    onNavigateToCardVault: () -> Unit
) {



    BackHandler {
        onDismiss()
    }



    val colorScheme = MaterialTheme.colorScheme

    val taskViewModel: TaskManagementViewModel = koinViewModel(
        parameters = { parametersOf(0b11111111, false) }
    )
    var localSelectedBitmask by remember { mutableIntStateOf(selectedTaskIds) }

    var currentMode by rememberSaveable { mutableStateOf(TaskManagementMode.SELECTION) }

    val surfaceOpacity = LocalSurfaceOpacity.current

    val configState by taskViewModel.configState.collectAsState()

    // ✅ CORRECT WAY: Collect the nullable StateFlow as State
    val cardRetypeStateFlow = taskViewModel.cardRetypeExecution
    val cardRetypeState by cardRetypeStateFlow?.collectAsState() ?: remember {
        mutableStateOf(null)
    }

    val mathStateFlow = taskViewModel.mathExecution
    val mathState by mathStateFlow?.collectAsState() ?: remember {
        mutableStateOf(null)
    }

    Log.d("TaskManagement", "rECOMPOSE")

    val selectedCount = TaskId.fromBitmask(localSelectedBitmask).size
    val totalCount = TaskId.values().size

    val context = LocalContext.current
    val alarmBackgroundImageUrl = LocalAlarmBackgroundImage.current

    var isImageLoaded by remember { mutableStateOf(false) }
    val imageAlpha by animateFloatAsState(
        targetValue = if (isImageLoaded) 1f else 0f,
        animationSpec = tween(
            durationMillis = 400,
            easing = FastOutSlowInEasing
        ),
        label = "image_alpha"
    )

    // Background Image with fade-in
    if (alarmBackgroundImageUrl.isNotEmpty() && surfaceOpacity < 0.95) {
        val file = remember(alarmBackgroundImageUrl) { File(context.filesDir, alarmBackgroundImageUrl) }
        if (file.exists()) {
            AsyncImage(
                model = Uri.fromFile(file),
                contentDescription = null,
                modifier = Modifier.fillMaxSize().alpha(imageAlpha),
                contentScale = ContentScale.Crop,
                onSuccess = { isImageLoaded = true },
                onError = { isImageLoaded = true }
            )
        }
    }

    var showStepAwayOverlay by rememberSaveable { mutableStateOf(false) }

    Box(
    modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { }
    ) {
        // Dark overlay
        Box(
            modifier = Modifier.fillMaxSize()
                .background(colorScheme.surface.copy(alpha = surfaceOpacity.opacityWithLimit(0.5f)))
        )

        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            HeaderRow(
                currentMode = currentMode,
                selectedCount = selectedCount,
                totalCount = totalCount
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Content
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (currentMode) {
                    TaskManagementMode.SELECTION -> {
                        SelectionContent(
                            localSelectedBitmask = localSelectedBitmask,
                            onToggleSelect = { taskId ->
                                val newBitmask = localSelectedBitmask xor taskId.bitmask
                                localSelectedBitmask = newBitmask
                                onTasksUpdated(newBitmask)
                            }
                        )
                    }
                    TaskManagementMode.PREVIEW -> {
                         Column(
//                             verticalArrangement = Arrangement.spacedBy(15.dp),
                         ){
                            TaskExecutionContent(
                                selectedBitmask = 0b11111111,
                                uncompletedTasksMask = taskViewModel.uncompletedTasksMask.collectAsState().value,
                                configState = configState,
                                mathState = mathState!!,
                                cardRetypeState = cardRetypeState,
                                onEvent = taskViewModel::onEvent,
                                modifier = Modifier.fillMaxWidth(),
                                onLeave = {}
                            )



                             Row(
                                 modifier = Modifier
                                     .fillMaxWidth().padding(top = 3.dp)
                                     .background(
                                         brush = Brush.horizontalGradient(
                                             colors = listOf(
                                                 Color.Transparent,
                                                 colorScheme.surfaceContainerLowest.copy(alpha = 0.73f),
                                                 Color.Transparent
                                             )
                                         )
                                     ),
                                 horizontalArrangement = Arrangement.SpaceEvenly
                             ) {
                                    Text(
                                        text = "reset",
                                        modifier = Modifier.padding(horizontal = 20.dp).clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ){taskViewModel.resetTasks()},
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colorScheme.onBackground.copy(0.35f)
                                    )
                                    Text(
                                        text = "pause",
                                        modifier = Modifier.padding(horizontal = 20.dp).clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null

                                        ){
                                            showStepAwayOverlay = true
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colorScheme.onBackground.copy(0.35f)
                                    )
                                }



                        }


                    }
                    TaskManagementMode.CONFIGS -> {
                        ConfigsContent(
                            configState = configState,
                            allTags = cardRetypeState?.allTags ?: emptyList(),
                            onEvent = taskViewModel::onEvent,
                            onSaveConfig = { taskId, configJson ->
                                taskViewModel.onEvent(
                                    TaskManagementEvent.SaveTaskConfig(
                                        taskId,
                                        configJson
                                    )
                                )
                            },
                            onResetConfig = { taskId ->
                                taskViewModel.resetTaskConfig(taskId)
                            },
                            navigateToCardVault = { onNavigateToCardVault() },
                            onSaveSkipReroll = { taskViewModel.onEvent(TaskManagementEvent.SetSkipReroll(it))},
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Bottom bar with mode switcher
            BottomModeSwitcher(
                currentMode = currentMode,
                onBack = {
                    onDismiss()
                },
                onModeChange = { currentMode = it }
            )



        }
        AnimatedVisibility(
            visible = showStepAwayOverlay,
            enter = fadeIn(animationSpec = tween(300)) +
                    scaleIn(initialScale = 0.95f, animationSpec = tween(300)),
            exit = fadeOut(animationSpec = tween(300)) +
                    scaleOut(targetScale = 0.95f, animationSpec = tween(300))
        ) {

                StepAwayOverlay(onReturn = { showStepAwayOverlay = false })

        }

    }

    // ============================================================
    // TAG MANAGEMENT DIALOGS
    // ============================================================

    // Debug log when dialog state changes


    // Check if tag management dialog should be shown
//    if (cardRetypeState?.isTagManagementDialogOpened == true) {
//
//        // Determine which dialog to show based on isCardRetypeOpened
//        if (cardRetypeState!!.isCardRetypeOpened) {
//            // ============================================================
//            // TAG SELECTION DIALOG - For current sentence tags
//            // ============================================================
//            TagSelectionDialog(
//                title = "sentence tags",
//                availableTags = cardRetypeState!!.allTags,
//                selectedTagIds = cardRetypeState!!.currentSentenceWithTagIds.tagIds.toSet(),
//                onDismiss = {
//                    taskViewModel.onEvent(TaskManagementEvent.CloseTagManagementDialog)
//                },
//                onConfirm = { selectedIds ->
//                    taskViewModel.onEvent(
//                        TaskManagementEvent.ApplySentenceTags(selectedIds)
//                    )
//                },
//                onCreateTag = { name, color, onSuccess ->
//                    taskViewModel.onEvent(
//                        TaskManagementEvent.CreateTag(name, color, onSuccess)
//                    )
//                },
//                onEditTag = { tag ->
//                    taskViewModel.onEvent(
//                        TaskManagementEvent.UpdateTag(tag)
//                    )
//                },
//                onDeleteTag = { tagId ->
//                    taskViewModel.onEvent(
//                        TaskManagementEvent.DeleteTag(tagId)
//                    )
//                }
//            )
//        } else {
//            // ============================================================
//            // TAG FILTER DIALOG - For config include/exclude
//            // ============================================================
//            val currentConfig = configState.cardRetypeConfig
//            val includeTags = currentConfig?.tags?.include ?: emptyList()
//            val excludeTags = currentConfig?.tags?.exclude ?: emptyList()
//
//            TagFilterDialog(
//                title = "tag filters",
//                availableTags = cardRetypeState!!.allTags,
//                onDismiss = {
//                    taskViewModel.onEvent(TaskManagementEvent.CloseTagManagementDialog)
//                },
//                onConfirm = { selectedIds, deselectedIds ->
//                    taskViewModel.onEvent(
//                        TaskManagementEvent.SaveTagFilters(
//                            selectedIds.toList(),
//                            deselectedIds.toList()
//                        )
//                    )
//                },
//                onCreateTag = { name, color, onSuccess ->
//                    taskViewModel.onEvent(
//                        TaskManagementEvent.CreateTag(name, color, onSuccess)
//                    )
//                },
//                onEditTag = { tag ->
//                    taskViewModel.onEvent(
//                        TaskManagementEvent.UpdateTag(tag)
//                    )
//                },
//                onDeleteTag = { tagId ->
//                    taskViewModel.onEvent(
//                        TaskManagementEvent.DeleteTag(tagId)
//                    )
//                },
//                selectedTags = includeTags.toSet(),
//                deselectedTags = excludeTags.toSet(),
//                radioButtonAlwaysEnabled = true
//            )
//        }
//    }
}

// ============================================================
// HEADER
// ============================================================
@Composable
private fun HeaderRow(
    currentMode: TaskManagementMode,
    selectedCount: Int,
    totalCount: Int
) {
    val colorScheme = MaterialTheme.colorScheme

    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 40.dp, bottom = 10.dp, start = 2.dp, end = 12.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            text = when (currentMode) {
                TaskManagementMode.SELECTION -> "alarm task\nselection"
                TaskManagementMode.PREVIEW -> "task\npreview"
                TaskManagementMode.CONFIGS -> "task\nsettings"
            },
            color = colorScheme.onBackground.copy(alpha = 0.85f),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 24.sp,
            modifier = Modifier.weight(1f)
        )

        if (currentMode == TaskManagementMode.SELECTION) {
            Text(
                "$selectedCount/$totalCount",
                color = colorScheme.primary,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

// ============================================================
// MODE 1: SELECTION
// ============================================================
@Composable
private fun SelectionContent(
    localSelectedBitmask: Int,
    onToggleSelect: (TaskId) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(TaskId.values().toList()) { taskId ->
            val isSelected = TaskId.isTaskSelected(localSelectedBitmask, taskId)
            SelectionCard(
                taskId = taskId,
                isSelected = isSelected,
                onToggleSelect = { onToggleSelect(taskId) }
            )
        }
    }
}

@Composable
private fun SelectionCard(
    taskId: TaskId,
    isSelected: Boolean,
    onToggleSelect: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val surfaceOpacity = LocalSurfaceOpacity.current
    val textAlpha = 1f - surfaceOpacity * 0.2f

    Card(
        modifier = Modifier.fillMaxWidth().clickable(indication = null, interactionSource=remember {MutableInteractionSource() }) { onToggleSelect() },
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected)
                colorScheme.surfaceVariant.copy(alpha = 0.8f)
            else
                colorScheme.surfaceContainerLowest.copy(alpha = 0.93f)
        ),
        border = if (isSelected)
            BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.4f))
        else
            BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.3f)),
        
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    getTaskTitle(taskId),
                    color = if (isSelected) colorScheme.primary.copy(alpha = textAlpha)
                    else colorScheme.onBackground.copy(alpha = textAlpha),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    if (isSelected) "selected" else getTaskDescription(taskId),
                    color = if (isSelected) colorScheme.primary.copy(alpha = 0.6f)
                    else colorScheme.onBackground.copy(alpha = 0.5f),
                    fontSize = 11.sp
                )
            }

            if (isSelected) {
                Box(
                    modifier = Modifier.size(22.dp).clip(RoundedCornerShape(50))
                        .background(colorScheme.primary.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Check, "selected",
                        tint = colorScheme.primary.copy(alpha = 0.7f), modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}



// ============================================================
// BOTTOM MODE SWITCHER
// ============================================================
@Composable
private fun BottomModeSwitcher(
    currentMode: TaskManagementMode,
    onBack: () -> Unit,
    onModeChange: (TaskManagementMode) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            modifier = Modifier.padding(start = 14.dp, end = 9.dp).size(20.dp).noRippleClickable( onBack ),
            imageVector = Icons.Default.ArrowBackIosNew,
            tint = colorScheme.onBackground.copy(alpha = 0.5f),
            contentDescription = "go back"
        )

        Surface(
            shape = CircleShape,
            color = colorScheme.surfaceContainerLowest.copy(alpha = 0.66f),
            modifier = Modifier.padding(4.dp)
        ) {
            Row(
                modifier = Modifier.padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ModeToggleButton(
                    icon = Icons.Default.Checklist,
                    isSelected = currentMode == TaskManagementMode.SELECTION,
                    onClick = { onModeChange(TaskManagementMode.SELECTION) }
                )
                ModeToggleButton(
                    icon = Icons.Default.PlayArrow,
                    isSelected = currentMode == TaskManagementMode.PREVIEW,
                    onClick = { onModeChange(TaskManagementMode.PREVIEW) }
                )
                ModeToggleButton(
                    icon = Icons.Default.Settings,
                    isSelected = currentMode == TaskManagementMode.CONFIGS,
                    onClick = { onModeChange(TaskManagementMode.CONFIGS) }
                )
            }
        }
    }
}

@Composable
private fun ModeToggleButton(
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme

    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(if (isSelected) colorScheme.primary.copy(alpha = 0.25f) else Color.Transparent)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon, null,
            tint = if (isSelected) colorScheme.primary else colorScheme.onBackground.copy(alpha = 0.4f),
            modifier = Modifier.size(24.dp)
        )
    }
}

// ============================================================
// HELPERS
// ============================================================
fun getTaskTitle(taskId: TaskId): String = when (taskId) {
    TaskId.LIGHT_LOCK -> "light lock"
    TaskId.MATH -> "math"
    TaskId.CARD_RETYPE -> "card retype"
    TaskId.OPEN_APP -> "open app"
}

fun getTaskDescription(taskId: TaskId): String = when (taskId) {
    TaskId.LIGHT_LOCK -> "step into bright place"
    TaskId.MATH -> "solve math problems"
    TaskId.CARD_RETYPE -> "review/add cards"
    TaskId.OPEN_APP -> "launch specific app"
}

fun Float.opacityWithLimit(min: Float = 0.3f): Float = min + (this * this * (1f - min))

@Composable
fun AlarmBackground() {
    val context = LocalContext.current
    val alarmBackgroundImageUrl = LocalAlarmBackgroundImage.current
    val surfaceOpacity = LocalSurfaceOpacity.current

    var isImageLoaded by remember { mutableStateOf(false) }

    val imageLoader = remember(context) {
        ImageLoader.Builder(context)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .build()
    }

    val imageAlpha by animateFloatAsState(
        targetValue = if (isImageLoaded) 1f else 0f,
        animationSpec = tween(durationMillis = 500),
        label = "image_alpha"
    )

    if (alarmBackgroundImageUrl.isNotEmpty() && surfaceOpacity < 0.95f) {
        val file = remember(alarmBackgroundImageUrl) {
            File(context.filesDir, alarmBackgroundImageUrl)
        }

        if (file.exists()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(Uri.fromFile(file))
                    .memoryCacheKey(alarmBackgroundImageUrl)
                    .diskCacheKey(alarmBackgroundImageUrl)
                    .build(),
                imageLoader = imageLoader,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(imageAlpha),
                contentScale = ContentScale.Crop,
                onSuccess = {
                    isImageLoaded = true
                },
                onError = {
                    isImageLoaded = true
                }
            )
        }
    }
}