package mob.alarm.solupp.features.common.edit_alarm.presentation.taskManagement.components.config

// Android
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image

// Compose Animation
import androidx.compose.foundation.BorderStroke

// Compose Foundation
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape

// Compose Material Icons
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*

// Compose Material3
import androidx.compose.material3.*

// Compose Runtime
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable

// Compose UI
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Coil
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest
import coil3.size.Size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Kotlin Serialization
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

// Project - Core
import mob.alarm.solupp.core.ui.theme.LocalSkipReroll
import mob.alarm.solupp.features.card_vault.data.Tag
import mob.alarm.solupp.features.card_vault.presentation.components.TagFilterDialog
import mob.alarm.solupp.features.common.alarm_tasks.TaskManagementEvent
import mob.alarm.solupp.features.common.alarm_tasks.TasksConfigUiState
import mob.alarm.solupp.features.common.alarm_tasks.data.*
import mob.alarm.solupp.features.common.components.AnimatedToggleThumb
import mob.alarm.solupp.features.common.components.SliderBottomSheet
import mob.alarm.solupp.features.common.alarm_tasks.data.documentation.ConfigsDocumentation
import mob.alarm.solupp.features.common.noteEditor.DocumentationInfo
import mob.alarm.solupp.features.common.noteEditor.NoteDialog
import mob.alarm.solupp.features.settings.data.AppDataStore
import org.burnoutcrew.reorderable.ReorderableItem
import org.burnoutcrew.reorderable.detectReorderAfterLongPress
import org.burnoutcrew.reorderable.rememberReorderableLazyListState
import org.burnoutcrew.reorderable.reorderable
import org.koin.compose.koinInject

// ============================================================
// MODE 3: CONFIGS - SINGLE SCROLLABLE SURFACE
// ============================================================
// ============================================================
// MODE 3: CONFIGS - SINGLE SCROLLABLE SURFACE
// ============================================================
@Composable
fun ConfigsContent(
    configState: TasksConfigUiState,
    allTags: List<Tag>,
    onEvent: (TaskManagementEvent) -> Unit,
    onSaveConfig: (TaskId, String) -> Unit,
    onResetConfig: (TaskId) -> Unit,
    navigateToCardVault: () -> Unit,
    onSaveSkipReroll: (Double) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val json = remember { Json {
        encodeDefaults = true;
        prettyPrint = true;
        ignoreUnknownKeys = true } }

    val skipReroll = LocalSkipReroll.current
    val appDataStore: AppDataStore = koinInject()
    val coroutineScope = rememberCoroutineScope()
    var showSkipRerollSheet by remember { mutableStateOf(false) }

    // ============ Note Editor State ============
    var activeTaskId by remember { mutableStateOf<TaskId?>(null) }

    // Store configs per task - persists across editor close/reopen
    var noteEditorConfigs by remember {
        mutableStateOf<Map<TaskId, NoteEditorConfig>>(emptyMap())
    }

    // ✅ Update card retype editor content when config changes (remove tags)
//    LaunchedEffect(configState.cardRetypeConfig) {
//        configState.cardRetypeConfig?.let { config ->
//            // ✅ Remove tags from the config before showing in editor
//            val jsonWithoutTags = ConfigsDocumentation.removeTagsFromCardRetypeConfig(
//                json.encodeToString(config)
//            )
//
//            // Only update if there's no existing editor state or it's the same
//            val existing = noteEditorConfigs[TaskId.CARD_RETYPE]
//            if (existing == null || existing.json != jsonWithoutTags) {
//                noteEditorConfigs = noteEditorConfigs + (TaskId.CARD_RETYPE to NoteEditorConfig(
//                    json = jsonWithoutTags,
//                    error = null
//                ))
//            }
//        }
//    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = colorScheme.surfaceContainerLowest.copy(alpha = 0.93f)
        ),
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.3f)),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(3.dp),
            contentPadding = PaddingValues(top = 3.dp, bottom = 14.dp, end = 3.dp),
        ) {
            item("light_lock") {
                LightLockSection(
                    config = configState.lightLockConfig,
                    onSave = { onSaveConfig(TaskId.LIGHT_LOCK, json.encodeToString(it)) },
                    onReset = { onResetConfig(TaskId.LIGHT_LOCK) }
                )
            }

            item("math") {
                MathSection(
                    config = configState.mathConfig,
                    onReset = {
                        noteEditorConfigs = noteEditorConfigs - TaskId.MATH
                        onResetConfig(TaskId.MATH)
                    },
                    onOpenNoteEditor = {
                        val existing = noteEditorConfigs[TaskId.MATH]
                        noteEditorConfigs = noteEditorConfigs + (TaskId.MATH to NoteEditorConfig(
                            json = existing?.json ?: configState.mathConfig?.let { json.encodeToString(it) } ?: "",
                            error = existing?.error
                        ))
                        activeTaskId = TaskId.MATH
                    },
                    error = noteEditorConfigs[TaskId.MATH]?.error,
                    json = json
                )
            }

            item("card_vault") {
                CardRetypeSection(
                    config = configState.cardRetypeConfig,
                    allTags = allTags ,
                    onEvent = onEvent,
                    onReset = {
                        noteEditorConfigs = noteEditorConfigs - TaskId.CARD_RETYPE
                        onResetConfig(TaskId.CARD_RETYPE)
                    },
                    onOpenNoteEditor = {
                        // ✅ Get the JSON without tags (already prepared in LaunchedEffect)
                        val existing = noteEditorConfigs[TaskId.CARD_RETYPE]
                        val jsonWithoutTags = existing?.json ?: run {
                            // Fallback: generate without tags
                            configState.cardRetypeConfig?.let { config ->
                                ConfigsDocumentation.removeTagsFromCardRetypeConfig(
                                    json.encodeToString(config)
                                )
                            } ?: ""
                        }

                        noteEditorConfigs = noteEditorConfigs + (TaskId.CARD_RETYPE to NoteEditorConfig(
                            json = jsonWithoutTags,
                            error = existing?.error
                        ))
                        activeTaskId = TaskId.CARD_RETYPE
                    },
                    error = noteEditorConfigs[TaskId.CARD_RETYPE]?.error,
                    json = json,
                    navigateToCardVault = navigateToCardVault
                )
            }

            item("open_app") {
                OpenAppSection(
                    config = configState.openAppConfig,
                    onSave = { onSaveConfig(TaskId.OPEN_APP, json.encodeToString(it)) },
                    onReset = { onResetConfig(TaskId.OPEN_APP) }
                )
            }

            item("skip_reroll") {
                HorizontalDivider(
                    color = colorScheme.outline.copy(alpha = 0.35f),
                    modifier = Modifier.padding(vertical = 10.dp)
                )

                SettingsRow(
                    label = "skip/reroll",
                    value = "${skipReroll}",
                    onClick = { showSkipRerollSheet = true },
                    modifier = Modifier.padding(start = 15.dp, end = 10.dp)
                )
                Text(
                    text = "Allows to skip or change the task. Resets weekly.\nSkip consumes 1.0 point | Reroll consumes 0.5 points",
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurface.copy(alpha = 0.4f),
                    modifier = Modifier.padding(start = 19.dp, end = 10.dp, bottom = 6.dp),
                    fontSize = 11.sp
                )
            }
        }
    }

    // ============ Note Editor Dialog ============
    if (activeTaskId != null) {
        val taskId = activeTaskId!!
        val config = noteEditorConfigs[taskId] ?: return

        val documentation = ConfigsDocumentation.getDocumentation(taskId)
        val docInfo = DocumentationInfo(
            error = config.error,
            documentation = documentation
        )

        NoteDialog(
            documentationInfo = docInfo,
            onDismiss = {
                activeTaskId = null
            },
            initialText = config.json,
            onSave = { editedJson ->
                // Validate the config
                val (validatedJson, validationError) = ConfigsDocumentation.validateConfig(
                    taskId,
                    editedJson
                )

                if (validationError != null) {
                    noteEditorConfigs = noteEditorConfigs + (taskId to NoteEditorConfig(
                        json = editedJson,
                        error = validationError
                    ))
                    activeTaskId = null
                    return@NoteDialog
                }

                try {
                    when (taskId) {
                        TaskId.CARD_RETYPE -> {
                            // ✅ Get current tags from configState
                            val currentConfig = configState.cardRetypeConfig
                            val includeTags = currentConfig?.tags?.include ?: emptySet()
                            val excludeTags = currentConfig?.tags?.exclude ?: emptySet()

                            // ✅ Add tags back to the JSON before saving
                            val jsonWithTags = ConfigsDocumentation.addTagsToCardRetypeConfig(
                                validatedJson,
                                includeTags,
                                excludeTags
                            )

                            // ✅ Save the full config with tags
                            onSaveConfig(taskId, jsonWithTags)
                        }
                        TaskId.MATH -> {
                            // Math doesn't have tags, just save as is
                            onSaveConfig(taskId, validatedJson)
                        }
                        else -> return@NoteDialog
                    }

                    // Success - clear config and close
                    noteEditorConfigs = noteEditorConfigs - taskId
                    activeTaskId = null

                } catch (e: Exception) {
                    noteEditorConfigs = noteEditorConfigs + (taskId to NoteEditorConfig(
                        json = editedJson,
                        error = "Error while parsing, check the log section for details"
                    ))
                    activeTaskId = null
                }
            },
            dialogueTopBarText = when (taskId) {
                TaskId.CARD_RETYPE -> "Card review config"
                TaskId.MATH -> "Math config"
                else -> "Edit config"
            }
        )
    }
    // don't forget to remove multiplier
    // don't forget to remove multiplier
    // don't forget to remove multiplier
    // don't forget to remove multiplier
    // don't forget to remove multiplier
    // don't forget to remove multiplier
    // don't forget to remove multiplier
    // don't forget to remove multiplier
    // don't forget to remove multiplier
    // don't forget to remove multiplier
    // don't forget to remove multiplier
    // don't forget to remove multiplier
    // don't forget to remove multiplier
    // don't forget to remove multiplier
    // don't forget to remove multiplier
    // don't forget to remove multiplier

    if (showSkipRerollSheet) {
        SliderBottomSheet(
            title = "skip/reroll count",
            value = skipReroll.toFloat(),
            valueRange = 0f..20f,
            suffix = " ",
            stepSize = 0.5f,
            decimalPlaces = 1,
            onDismiss = { showSkipRerollSheet = false },
            onApply = {
                coroutineScope.launch {
                    onSaveSkipReroll(it.toDouble())
                }
                showSkipRerollSheet = false
            }
        )
    }
}

// ============================================================
// DATA CLASS FOR NOTE EDITOR
// ============================================================
data class NoteEditorConfig(
    val json: String,
    val error: String? = null  // Detailed error to show in editor
)

// ============================================================
// REUSABLE TASK COMPONENTS
// ============================================================

@Composable
private fun TaskContainer(
    title: String,
    isModified: Boolean,
    onReset: () -> Unit,
    content: @Composable () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {

        HorizontalDivider(
            color = colorScheme.outlineVariant.copy(alpha = 0.25f),
            modifier = Modifier.padding(vertical = 6.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
                color = colorScheme.onSurface
            )
            IconButton(
                onClick = { onReset() },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    Icons.Filled.Refresh,
                    contentDescription = "reset",
                    tint = colorScheme.onSurface.copy(alpha = 0.2f),
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        HorizontalDivider(
            color = colorScheme.outlineVariant.copy(alpha = 0.25f),
            modifier = Modifier.padding(vertical = 6.dp)
        )

        Column(
            modifier = Modifier.fillMaxWidth().padding(start = 10.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun TaskSaveButton(
    isModified: Boolean,
    onSave: () -> Unit
) {
    if (isModified) {
        Button(
            onClick = onSave,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .offset(x = (-5).dp)
                .height(36.dp),
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 14.dp),
        ) {
            Text(
                text = "save",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

// ============================================================
// LIGHT LOCK SECTION
// ============================================================
@Composable
private fun LightLockSection(
    config: LightLockConfig?,
    onSave: (LightLockConfig) -> Unit,
    onReset: () -> Unit
) {
    val scope = rememberCoroutineScope()




    var lux by remember { mutableIntStateOf(config?.lux ?: 100) }
    var time by remember { mutableIntStateOf(config?.time ?: 5) }
    var lock by remember { mutableStateOf(config?.lock ?: true) }
    var showLuxSheet by remember { mutableStateOf(false) }
    var showTimeSheet by remember { mutableStateOf(false) }

    var isModified by remember(lux, time, lock) { mutableStateOf(lux != config?.lux || time != config?.time || lock != config?.lock)}

    TaskContainer(
        title = "light lock",
        isModified = isModified,
        onReset = {

            scope.launch {
                onReset()
                delay(120) // == suspend

                lux = 100
                time = 5
                lock = true
            }

        }
    ) {
        SettingsRow(
            label = "brightness",
            value = "$lux lux",
            onClick = { showLuxSheet = true }
        )
        SettingsRow(
            label = "duration",
            value = "${time}s",
            onClick = { showTimeSheet = true }
        )
        SettingsToggleRow(
            label = "lock tasks",
            checked = lock,
            onToggle = { lock = !lock }
        )

        TaskSaveButton(
            isModified = isModified,
            onSave = {

                onSave(LightLockConfig(lux, time, lock))
                isModified = false

            }
        )
    }

    if (showLuxSheet) {
        SliderBottomSheet(
            title = "brightness threshold",
            value = lux.toFloat(),
            valueRange = 40f..800f,
            suffix = " lux",
            onDismiss = { showLuxSheet = false },
            onApply = { lux = it.toInt(); showLuxSheet = false }
        )
    }
    if (showTimeSheet) {
        SliderBottomSheet(
            title = "hold duration",
            value = time.toFloat(),
            valueRange = 1f..30f,
            suffix = "s",
            onDismiss = { showTimeSheet = false },
            onApply = { time = it.toInt(); showTimeSheet = false }
        )
    }
}

// ============================================================
// MATH SECTION
// ============================================================
@Composable
private fun MathSection(
    config: MathConfig?,
    onReset:  () -> Unit,
    onOpenNoteEditor: () -> Unit,
    error: String?,
    json: Json
) {
    val colorScheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()


//    var configJson by remember(config) { mutableStateOf(config?.let { json.encodeToString(it) } ?: "" ) }

    TaskContainer(
        title = "math",
        isModified = false,
        onReset = {scope.launch {
            onReset() }
        }
    ) {
        SettingsRow(
            label = "edit config (advanced)",
            value = "",
            onClick = {

                onOpenNoteEditor()
            }
        )

        if (error != null) {
            Text(
                text = "validation error, see the log section for details",
                fontSize = 11.sp,
                color = colorScheme.error.copy(0.5f),
                modifier = Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

// ============================================================
// CARD RETYPE SECTION
// ============================================================
@Composable
private fun CardRetypeSection(
    config: CardRetypeConfig?,
    allTags: List<Tag>,
    onEvent: (TaskManagementEvent) -> Unit,
    onReset:  () -> Unit,
    onOpenNoteEditor: (String) -> Unit,
    error: String?,
    json: Json,
    navigateToCardVault: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val textColor = remember { colorScheme.onBackground.copy(alpha = 0.8f) }

    val configJson = remember(config) {
        config?.let { json.encodeToString(it) } ?: ""
    }
    val scope = rememberCoroutineScope()

    var showTagFilterDialog by rememberSaveable { mutableStateOf(false) }



    TaskContainer(
        title = "card retype",
        isModified = false,
        onReset = {    scope.launch {

        onReset() }
        }
    ) {
        SettingsRow(
            label = "edit config (advanced)",
            value = "",
            onClick = {
                onOpenNoteEditor(configJson)
            }
        )

        if (error != null) {

            Text(
                text = "validation error, see the log section for details",
                fontSize = 11.sp,
                color = colorScheme.error.copy(0.5f),
                modifier = Modifier.padding(top = 4.dp, bottom = 11.dp),
                style = MaterialTheme.typography.labelSmall
            )

        }
        Row(
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.padding(top = 8.dp, bottom = 3.dp)
        ){
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .border(
                        width = 1.dp,
                        color = colorScheme.outline.copy(alpha = 0.3f),

                        shape = RoundedCornerShape(12.dp)
                    )
                    .background(
                        color = Color.Transparent
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showTagFilterDialog = true }
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Default.Label,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint =  textColor.copy(alpha = 0.4f)
                )
                Text(
                    text = "tags",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = textColor.copy(alpha = 0.71f),
                )
            }

            Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {

                var showLeaveButton by remember { mutableStateOf(false)}
                Text(
                    text = "Manage cards in card vault",
                    fontSize = 12.sp,
                    color = colorScheme.onPrimaryContainer.copy(0.5f),
                    modifier = Modifier.padding(start = 29.dp, end = 10.dp, bottom = 4.3.dp).clickable(){ showLeaveButton = !showLeaveButton }

                    ,
                    maxLines = 2,
                    style = MaterialTheme.typography.bodyMedium
                )

                if(showLeaveButton){
                    Text(
                        text = "leave",
                        fontSize = 12.sp,
                        color = colorScheme.onPrimaryContainer.copy(0.5f),
                        modifier = Modifier.padding( end = 2.dp, bottom = 4.3.dp).clickable(){ navigateToCardVault() }

                        ,
                        maxLines = 2,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

            }

        }



    }



    if(showTagFilterDialog){
        TagFilterDialog(
            title = "select tags",
            availableTags = allTags,
            selectedTags = config?.tags?.include ?: emptySet(),
            deselectedTags = config?.tags?.exclude ?: emptySet(),
            onDismiss = { showTagFilterDialog = false },
            onConfirm = { includeTagIds, excludeTagIds ->
                onEvent(TaskManagementEvent.SaveTagFilters(includeTagIds = includeTagIds , excludeTagIds = excludeTagIds))
                        },
            onCreateTag = {  name, color, onSuccess ->
                onEvent(TaskManagementEvent.CreateTag(name, color, onSuccess))
            },
            onEditTag = { onEvent(TaskManagementEvent.UpdateTag(it)) },
            onDeleteTag = { onEvent(TaskManagementEvent.DeleteTag(it)) },
            radioButtonAlwaysEnabled = false
        )
    }


}

// ============================================================
// OPEN APP SECTION
// ============================================================
@Composable
private fun OpenAppSection(
    config: OpenAppConfig?,
    onSave: (OpenAppConfig) -> Unit,
    onReset: suspend () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme

    var selectedPackages by remember { mutableStateOf(config?.appPackages ?: emptyList()) }
    var closeApp by remember { mutableStateOf(config?.closeAppIfAllTasksComplete ?: false) }

    var showAppPicker by remember { mutableStateOf(false) }

    var isModified by remember(selectedPackages, closeApp) { mutableStateOf(selectedPackages != config?.appPackages || closeApp != config?.closeAppIfAllTasksComplete ) }

    val scope = rememberCoroutineScope()


    val reorderState = rememberReorderableLazyListState(
        onMove = { from, to ->
            selectedPackages = selectedPackages.toMutableList().apply {
                add(to.index, removeAt(from.index))
            }
        }
    )

    TaskContainer(
        title = "open app",
        isModified = isModified,
        onReset = {    scope.launch {
            onReset()
            delay(120)

            closeApp = false
            selectedPackages = listOf("com.google.android.gm")
            }
        }
    ) {

        LazyColumn(
            state = reorderState.listState,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 200.dp)
                .reorderable(reorderState)
                .detectReorderAfterLongPress(reorderState),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(
                items = selectedPackages,
                key = { it }
            ) { pkg ->
                ReorderableItem(
                    state = reorderState,
                    key = pkg
                ) { isDragging ->

                    val appName = remember(pkg) {
                        try {
                            context.packageManager.getApplicationLabel(
                                context.packageManager.getApplicationInfo(pkg, 0)
                            ).toString()
                        } catch (e: Exception) {
                            pkg
                        }
                    }

                    Row(
                        modifier = Modifier
                            .padding(bottom = 4.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if(isDragging) colorScheme.surfaceContainerLow.copy(alpha = 1f)
                                else colorScheme.surfaceVariant.copy(alpha = 0.3f)
                            ) // Always the same color
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                        ,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = appName.lowercase(),
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = colorScheme.onSurface
                        )

                        IconButton(
                            onClick = { selectedPackages = selectedPackages - pkg },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = "remove",
                                tint = colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }

        // Selected apps
//        selectedPackages.forEach { pkg ->
//            val appName = remember(pkg) {
//                try {
//                    context.packageManager.getApplicationLabel(
//                        context.packageManager.getApplicationInfo(pkg, 0)
//                    ).toString()
//                } catch (e: Exception) {
//                    pkg
//                }
//            }
//
//            Row(
//                modifier = Modifier
//                    .fillMaxWidth()
//                    .clip(RoundedCornerShape(6.dp))
//                    .background(colorScheme.surfaceVariant.copy(alpha = 0.3f))
//                    .padding(horizontal = 10.dp, vertical = 7.dp),
//                verticalAlignment = Alignment.CenterVertically
//            ) {
//                Text(
//                    text = appName.lowercase(),
//                    fontSize = 12.sp,
//                    modifier = Modifier.weight(1f),
//                    maxLines = 1,
//                    overflow = TextOverflow.Ellipsis,
//                    color = colorScheme.onSurface
//                )
//                IconButton(
//                    onClick = { selectedPackages = selectedPackages - pkg },
//                    modifier = Modifier.size(24.dp)
//                ) {
//                    Icon(
//                        Icons.Filled.Close,
//                        contentDescription = "remove",
//                        tint = colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
//                        modifier = Modifier.size(14.dp)
//                    )
//                }
//            }
//
//            Spacer(modifier = Modifier.height(4.dp))
//        }

        // Add button
        OutlinedButton(
            onClick = { showAppPicker = true },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.36f)),
        ) {
            Text(
                text = "+ add app",
                fontSize = 12.sp,
                color = colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        SettingsToggleRow(
            label = "close solupp",
            checked = closeApp,
            onToggle = { closeApp = !closeApp }
        )

        TaskSaveButton(
            isModified = isModified,
            onSave = {
                onSave(OpenAppConfig(selectedPackages, closeApp))
                isModified = false

            }
        )
    }

    if (showAppPicker) {
        AppPickerBottomSheet(
            selectedPackages = selectedPackages,
            onAppSelected = { pkg ->
                if (pkg in selectedPackages) {
                    selectedPackages = selectedPackages - pkg
                } else {
                    selectedPackages = selectedPackages + pkg
                }
            },
            onDismiss = { showAppPicker = false }
        )
    }
}

// ============================================================
// REUSABLE ROWS
// ============================================================
@Composable
private fun SettingsRow(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(6.dp),
        color = Color.Transparent
    ) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f),
                color = colorScheme.onSurface.copy(alpha = 0.6f)
            )
            Text(
                text = value,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.Monospace,
                color = colorScheme.primary.copy(alpha = 0.8f)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = colorScheme.onSurfaceVariant.copy(alpha = 0.25f),
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun SettingsToggleRow(
    label: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(6.dp),
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f),
                color = colorScheme.onSurface.copy(alpha = 0.6f)
            )
            AnimatedToggleThumb(
                isEnabled = checked,
                colorScheme = colorScheme
            )
        }
    }
}

// ============================================================
// APP PICKER BOTTOM SHEET (WITH SEARCH) - OPTIMIZED
// ============================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppPickerBottomSheet(
    selectedPackages: List<String>,
    onAppSelected: (String) -> Unit,
    onDismiss: () -> Unit,
//    singleSelect: Boolean = false
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf("") }

    // Async loading state
    var installedApps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    // Load apps in background
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            installedApps = getInstalledApps(context)
        }
        isLoading = false
    }

    val filteredApps = remember(installedApps, searchQuery) {
        if (searchQuery.isBlank()) {
            installedApps
        } else {
            installedApps.filter { app ->
                app.name.contains(searchQuery, ignoreCase = true) ||
                        app.packageName.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        sheetGesturesEnabled = false,
        scrimColor = Color.Black.copy(alpha = 0.7f),
        tonalElevation = 15.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {


            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp, bottom = 16.dp, start = 9.dp, end = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text =  "select app",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.onSurface,
                    maxLines = 2,
                    modifier = Modifier.weight(1f)
                )
                if (selectedPackages.isNotEmpty()) {
                    Text(
                        text = "${selectedPackages.size} selected",
                        fontSize = 12.sp,
                        color = colorScheme.primary
                    )
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                placeholder = {
                    Text(
                        text = "search apps",
                        fontSize = 12.sp,
                        color = colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    )
                },
                leadingIcon = {
                    Icon(
                        Icons.Filled.Search,
                        contentDescription = "search",
                        tint = colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.size(18.dp)
                        ) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = "clear search",
                                tint = colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                textStyle = TextStyle(
                    fontSize = 12.sp,
                    color = colorScheme.onSurface
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colorScheme.outlineVariant.copy(alpha = 0.3f),
                    unfocusedBorderColor = colorScheme.outlineVariant.copy(alpha = 0.2f),
                    focusedContainerColor = colorScheme.surfaceVariant.copy(alpha = 0.2f),
                    unfocusedContainerColor = colorScheme.surfaceVariant.copy(alpha = 0.2f)
                ),
                shape = RoundedCornerShape(8.dp)
            )

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                colors = CardDefaults.cardColors(
                    containerColor = colorScheme.surfaceVariant.copy(alpha = 0.3f)
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                when {
                    isLoading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(32.dp),
                                    color = colorScheme.primary,
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = "loading apps...",
                                    fontSize = 12.sp,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    filteredApps.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (searchQuery.isNotEmpty())
                                    "no apps match \"${searchQuery.lowercase()}\""
                                else "no apps found",
                                fontSize = 12.sp,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            items(filteredApps, key = { it.packageName }) { app ->
                                val isSelected = app.packageName in selectedPackages

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            if (isSelected) colorScheme.primary.copy(alpha = 0.08f)
                                            else Color.Transparent
                                        )
                                        .clickable { onAppSelected(app.packageName) }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // App icon
                                    if (app.icon != null) {
                                        Image(
                                            painter = rememberAsyncImagePainter(
                                                model = ImageRequest.Builder(LocalContext.current)
                                                    .data(app.icon)
                                                    .size(Size.ORIGINAL)
                                                    .build()
                                            ),
                                            contentDescription = null,
                                            modifier = Modifier
                                                .size(52.dp)
                                                .padding(end = 18.dp)
                                                .clip(RoundedCornerShape(12.dp)),
                                            contentScale = ContentScale.Fit
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(52.dp)
                                                .padding(end = 18.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    colorScheme.surfaceVariant,
                                                    RoundedCornerShape(12.dp)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Default.Apps,
                                                contentDescription = null,
                                                modifier = Modifier.size(34.dp),
                                                tint = colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    // Text Column with horizontal scrolling
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .horizontalScroll(rememberScrollState()),
                                        verticalArrangement = Arrangement.SpaceAround
                                    ) {
                                        Text(
                                            text = app.name.lowercase(),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = app.packageName,
                                            fontSize = 10.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    // Checkmark - now with fixed width to prevent pushing
                                    Box(
                                        modifier = Modifier
                                            .width(if (isSelected) 24.dp else 0.dp)
                                            .size(20.dp)
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                Icons.Filled.CheckCircle,
                                                contentDescription = "selected",
                                                tint = colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    coroutineScope.launch {
                        sheetState.hide()
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.inverseOnSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
                    .height(40.dp),
                shape = CircleShape
            ) {
                Text(
                    text = "close",
                    fontSize = 12.sp,
                    color = colorScheme.onSurface,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

// Enhanced AppInfo with icon
data class AppInfo(
    val packageName: String,
    val name: String,
    val icon: Drawable? = null
)

// Optimized function with caching
private var cachedApps: List<AppInfo>? = null

fun getInstalledApps(context: Context): List<AppInfo> {
    // Return cache if available
    cachedApps?.let { return it }

    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
    }

    val apps = pm.queryIntentActivities(intent, 0)
        .map { resolveInfo ->
            AppInfo(
                packageName = resolveInfo.activityInfo.packageName,
                name = resolveInfo.loadLabel(pm).toString(),
                icon = resolveInfo.loadIcon(pm)
            )
        }
        .sortedBy { it.name.lowercase() }

    // Cache the result
    cachedApps = apps
    return apps
}

// Clear cache if needed (e.g., when app installs/uninstalls)
fun clearAppCache() {
    cachedApps = null
}