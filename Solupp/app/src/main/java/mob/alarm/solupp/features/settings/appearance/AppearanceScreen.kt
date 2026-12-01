package mob.alarm.solupp.features.settings.appearance

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import mob.alarm.solupp.core.navigation.koinScopedViewModel
import mob.alarm.solupp.core.ui.theme.LocalGradient
import mob.alarm.solupp.core.ui.theme.LocalSurfaceOpacity
import mob.alarm.solupp.core.ui.theme.model.BuiltInThemePresets
import mob.alarm.solupp.core.ui.theme.model.ThemeMode
import mob.alarm.solupp.features.settings.appearance.utils.ImageThumbnail
import mob.alarm.solupp.features.settings.presentation.components.ColorPresetsHeaderTab
import mob.alarm.solupp.features.settings.presentation.components.OpacitySlider
import mob.alarm.solupp.features.settings.presentation.components.SettingsToggleCard
import mob.alarm.solupp.features.common.components.TopBar
import org.koin.androidx.compose.koinViewModel
import java.io.File

// Material 3 default animation specs
private val MaterialEasing = FastOutSlowInEasing

@Composable
fun AppearanceScreen(
    onBack: () -> Unit
) {
    val viewModel: AppearanceViewModel = koinScopedViewModel()

    val state by viewModel.uiState.collectAsStateWithLifecycle()


    BackHandler {
        onBack()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopBar(
            goBack = onBack,
            text =  "appearance" ,
            rightButtonText = { false },
            rightButtonCallBack = {},
        )

        AppearanceScreenContent(
            themeMode = state.themeMode,
            selectedPresetId = state.selectedPresetId,
            alarmImg = state.alarmImg,
            alarmImgList = state.alarmImgList,
            onEvent = viewModel::onEvent
        )
    }
}

@OptIn(ExperimentalAnimationApi::class)
@SuppressLint("SuspiciousIndentation")
@Composable
fun AppearanceScreenContent(
    themeMode: ThemeMode,
    selectedPresetId: String,
    alarmImg: String,
    alarmImgList: List<String>,
    onEvent: (AppearanceEvent) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val surfaceOpacity = LocalSurfaceOpacity.current
    val gradient = LocalGradient.current


    val mediaPickerLauncherAlarmBG = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            uri?.let {
                val fileName = saveMediaToInternalStorageAlarmBG(context = context, uri = it)
                scope.launch {
                    onEvent(AppearanceEvent.AlarmImgAdded(fileName))
                }
            }
        }
    )

    // Main container with background
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp)),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Theme Selection Section
            item("theme_mode") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp )
                ) {

                    Row(
                        modifier = Modifier
                            .fillMaxWidth().padding(top = 10.dp , bottom = 20.dp),

                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(0.1f)
                                .height(1.dp)
                                .background(colorScheme.outlineVariant)
                        )

                        Text(
                            text = "theme",
//                        style = MaterialTheme.typography.displayMedium,
                            fontSize = 16.sp,
                            color = colorScheme.onBackground.copy(alpha = 0.73f),
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(1.dp)
                                .background(colorScheme.outlineVariant)
                        )
                    }

                    val choices = remember { mutableStateListOf("dark", "light") }

                    // Segmented Button with default Material 3 animations
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .fillMaxWidth(0.85f)
                    ) {
                        choices.forEachIndexed { index, choice ->
                            SegmentedButton(
                                selected = (if (themeMode == ThemeMode.DARK || themeMode == ThemeMode.AMOLED) 0 else 1) == index,
                                onClick = {
                                    when (index) {
                                        1 -> onEvent(AppearanceEvent.ThemeModeChanged(ThemeMode.LIGHT))
                                        else -> onEvent(AppearanceEvent.ThemeModeChanged(ThemeMode.DARK))
                                    }
                                },
                                // Use default colors for smooth Material 3 animations
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = choices.count()
                                )
                            ) {
                                Text(
                                    text = choice,
                                    fontSize = 13.sp,
                                    modifier = Modifier
                                        .padding(vertical = 3.dp)
                                        .align(Alignment.CenterVertically),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Pure Dark / AMOLED switch with smooth visibility animation
                    AnimatedVisibility(
                        visible = themeMode == ThemeMode.DARK || themeMode == ThemeMode.AMOLED,
                        enter = fadeIn(
                            animationSpec = tween(
                                durationMillis = 800,
                                easing = MaterialEasing
                            )
                        ) + expandVertically(
                            animationSpec = tween(
                                durationMillis = 500,
                                easing = MaterialEasing
                            )
                        ),
                        exit = fadeOut(
                            animationSpec = tween(
                                durationMillis = 300,
                                easing = MaterialEasing
                            )
                        ) + shrinkVertically(
                            animationSpec = tween(
                                durationMillis = 500,
                                easing = MaterialEasing
                            )
                        )
                    ) {

                        Box(
                            modifier = Modifier
                                .padding(top = 10.dp, end = 5.dp)
                                .align(Alignment.CenterHorizontally)
                                .fillMaxWidth()
                                .wrapContentHeight()
                        ) {

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    " pure black dark mode",
                                    color = colorScheme.onBackground,
                                    fontSize = 12.sp,
                                    modifier = Modifier
                                        .align(Alignment.CenterVertically)
                                )
                                Spacer(Modifier.width(23.dp))

                                Switch(
                                    checked = themeMode == ThemeMode.AMOLED,
                                    onCheckedChange = {
                                        if (themeMode == ThemeMode.AMOLED) onEvent(
                                            AppearanceEvent.ThemeModeChanged(
                                                ThemeMode.DARK
                                            )
                                        ) else onEvent(AppearanceEvent.ThemeModeChanged(ThemeMode.AMOLED))
                                    }
                                )


                            }
                        }

                    }
                }
            }

            // Divider


            // Color Presets Section
            item("theme_color_preset") {
                ColorPresetsHeaderTab(
                    selectedTab = BuiltInThemePresets.getById(selectedPresetId),
                    onTabSelected = { new -> onEvent(AppearanceEvent.PresetChanged(new)) },
                    modifier = Modifier.padding(bottom = 15.dp, top = 5.dp)
                )
            }

            // Opacity Section
            item("opacity_slider") {


                OpacitySlider(
                    modifier =Modifier.padding(start = 14.dp, end = 4.dp),
                    currentOpacity = surfaceOpacity,
                    onOpacitySave = { newOpacity ->
                        Log.d("Appearance new opacity", newOpacity.toString())
                        onEvent(AppearanceEvent.OpacityChanged(newOpacity))
                    }
                )

            }

            item("gradient_toggle") {
                Spacer(Modifier.height(10.dp))
                SettingsToggleCard(
                    modifier = Modifier.padding(horizontal = 9.dp),
                    title = "Card background gradient",
                    checked = gradient,
                    onCheckedChange = { shouldEnable ->
                        onEvent(AppearanceEvent.GradientToggle(true))
                    }
                )

//                    Text(
//                        text = "▲ Gradient cards background",
//                        style = MaterialTheme.typography.bodySmall,
//                        fontSize = 11.sp,
//                        color = colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
//                        modifier = Modifier,
////                    textAlign = TextAlign.Justify
//                    )

            }

            // Divider
            item("section_divider") {
                Divider(
                    color = colorScheme.outlineVariant,
                    modifier = Modifier.padding(top = 19.dp, bottom = 10.dp)
                )
            }


            item("alarm_bg_image_selector") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Alarm background image",
                            color = colorScheme.primary.copy(alpha = 0.6f),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )

                        // Image count badge
                        if (alarmImgList.isNotEmpty()) {
                            Badge(
                                containerColor = colorScheme.primary,
                                modifier = Modifier.padding(start = 8.dp)
                            ) {
                                Text(
                                    text = "${alarmImgList.size}",
                                    color = colorScheme.onPrimary,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp), // More spacing
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        item(key = "add_button") {
                            Box(
                                modifier = Modifier
                                    .padding(start = 14.dp)
                                    .width(125.dp)
                                    .height(205.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colorScheme.surfaceVariant)
                                    .clickable {
                                        mediaPickerLauncherAlarmBG.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Add image",
                                        tint = colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(48.dp) // Larger icon
                                    )
                                    Text(
                                        modifier = Modifier.padding(top = 8.dp),
                                        text = "Add image",
                                        color = colorScheme.onSurfaceVariant,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        // Display images from the list - TWICE AS LARGE
                        items(
                            items = alarmImgList,
                            key = { img -> img }
                        ) { imageName ->
                            var showDelete by remember { mutableStateOf(false) }
                            val isSelected = alarmImg == imageName


                            Box(
                                modifier = Modifier
                                    .width(125.dp)
                                    .height(205.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected)
                                            colorScheme.primary.copy(alpha = surfaceOpacity)
                                        else
                                            colorScheme.surfaceVariant
                                    )
                                    .then(
                                        // Combined clickable for both short and long press
                                        if (!showDelete) {
                                            Modifier.combinedClickable(
                                                onClick = {
                                                    // Select this image
                                                    onEvent(
                                                        AppearanceEvent.AlarmImgChanged(
                                                            imageName
                                                        )
                                                    )
                                                },
                                                onLongClick = {
                                                    showDelete = true
                                                }
                                            )
                                        } else {
                                            // When showing delete, still allow clicking to dismiss
                                            Modifier.clickable {
                                                showDelete = false
                                            }
                                        }
                                    )
                                    .padding(3.dp),
                                contentAlignment = Alignment.Center
                            ) {

                                // Image thumbnail with caching and async loading
                                ImageThumbnail(
                                    filename = imageName,
                                    context = context,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(8.dp))

                                )

                                // Selection indicator
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .background(
                                                colorScheme.primary.copy(alpha = 0.15f)
                                            )
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(8.dp)
                                            .size(24.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(colorScheme.primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = colorScheme.onPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                // Delete button (appears on long press)
                                // Delete overlay - WITH SUBTLE CANCEL BUTTON
                                if (showDelete) {
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.Black.copy(alpha = 0.6f))
                                            .clickable {
                                                showDelete = false
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            // Delete button - Circular with icon
                                            Box(
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(RoundedCornerShape(50))
                                                    .background(
                                                        colorScheme.error
                                                    )
                                                    .clickable {
                                                        onEvent(
                                                            AppearanceEvent.AlarmImgRemoved(
                                                                imageName
                                                            )
                                                        )
                                                        showDelete = false
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Delete",
                                                    tint = colorScheme.background,
                                                    modifier = Modifier.size(28.dp)
                                                )
                                            }

                                            // Cancel - Text with subtle background
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(20.dp))
                                                    .background(Color.White.copy(alpha = 0.15f))
                                                    .clickable {
                                                        showDelete = false
                                                    }
                                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = "cancel",
                                                    color = Color.White,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Show hint when no images
                    if (alarmImgList.isEmpty()) {
                        Text(
                            text = "no images added",
                            color = colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 3.dp, start = 20.dp)
                        )
                    } else if (alarmImg.isBlank()) {
                        Text(
                            text = "no image selected",
                            color = colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 3.dp, start = 20.dp)
                        )
                    }
                }
            }

        }
    }
}

// Helper functions for saving media
fun saveMediaToInternalStorageAlarmBG(context: Context, uri: Uri): String {
    // Generate unique filename with timestamp
    val timestamp = System.currentTimeMillis()
    val fileName = "alarm_bg_${timestamp}.jpg"
    val file = File(context.filesDir, fileName)

    val inputStream = context.contentResolver.openInputStream(uri)
    val outputStream = file.outputStream()

    inputStream?.use { input ->
        outputStream.use { output ->
            input.copyTo(output)
        }
    }

    return fileName
}

fun saveMediaToInternalStorage(context: Context, uri: Uri): String {
    val extension = when (context.contentResolver.getType(uri)) {
        "video/mp4" -> ".mp4"
        "image/gif" -> ".gif"
        else -> ".jpg"
    }

    val fileName = "background$extension"
    val file = File(context.filesDir, fileName)

    val inputStream = context.contentResolver.openInputStream(uri)
    val outputStream = file.outputStream()

    inputStream?.use { input ->
        outputStream.use { output ->
            input.copyTo(output)
        }
    }

    return fileName
}