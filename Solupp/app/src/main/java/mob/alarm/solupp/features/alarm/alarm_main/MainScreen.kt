package mob.alarm.solupp.features.alarm.alarm_main

import android.app.Activity
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import mob.alarm.solupp.core.navigation.koinScopedViewModel
import mob.alarm.solupp.core.ui.theme.LocalGradient
import mob.alarm.solupp.core.ui.theme.LocalIsDark
import mob.alarm.solupp.core.ui.theme.LocalSurfaceOpacity
import mob.alarm.solupp.features.alarm.alarm_main.components.AlarmListItem
import mob.alarm.solupp.features.alarm.alarm_main.components.MainTopBar
import mob.alarm.solupp.features.card_vault.CardVaultEvent
import mob.alarm.solupp.features.card_vault.presentation.components.confirmationDialog.ConfirmationDialog
import mob.alarm.solupp.features.card_vault.presentation.components.confirmationDialog.ConfirmationState
import org.koin.androidx.compose.koinViewModel
import kotlin.math.min

@Composable
fun MainScreen(
//    navController: NavController,  // ← Pass this from NavHost
    onNavigateToSettings: () -> Unit,
    onNavigateToEditAlarm: (Long) -> Unit,
    onNavigateToAddAlarm: () -> Unit
) {
    val viewModel: MainViewModel = koinScopedViewModel()

    val state by viewModel.uiState.collectAsStateWithLifecycle()



    var fabClicked by remember { mutableStateOf(false) }

    LaunchedEffect(state.pendingNavigation) {
        state.pendingNavigation?.let { intent ->
            when (intent) {
                NavigationIntent.AddAlarm -> {
                    onNavigateToAddAlarm()
                    delay(500)
                    viewModel.clearNavigation()
                    fabClicked = false  // ← Reset after navigation
                }
                is NavigationIntent.EditAlarm -> {

                    onNavigateToEditAlarm(intent.alarmId)
                    delay(500)
                    viewModel.clearNavigation()
                    fabClicked = false  // ← Reset after navigation
                }
            }
        }
    }
    // NO debounce, NO isNavigating, NO custom locks

    MainScreenContent(
        state = state,
        onEvent = viewModel::onEvent,
        onNavigateToSettings = onNavigateToSettings
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreenContent(
    state: MainUiState,
    onEvent: (MainEvent) -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = LocalIsDark.current
    val opacity = LocalSurfaceOpacity.current
    val density = LocalDensity.current

    val coroutineScope = rememberCoroutineScope()




    val isGradientEnabled = LocalGradient.current
    // Card colors - same as CardVault
    val isPureBlack = colorScheme.background == Color.Black
    val cardColor = remember(isGradientEnabled, colorScheme) {
        when {
            isPureBlack -> {
                colorScheme.inverseOnSurface.copy(alpha = 0.22f + (opacity * 0.1f))
            }
            isDark -> {
                colorScheme.tertiaryFixedDim.copy(alpha = 0.14f + (opacity * 0.12f))
            }
            else -> {
                colorScheme.surfaceVariant.copy(alpha = 0.33f)
            }
        }
    }

    val selectedCardColor = remember {
        when {
            isDark -> {
                colorScheme.inverseOnSurface.copy(alpha = 0.66f)
            }
            else -> {
                colorScheme.tertiaryFixedDim.copy(alpha = 0.144f)
            }
        }
    }


    val listState = rememberLazyListState()

    // Convert 120dp to pixels using LocalDensity
//    val maxFadeOffsetPx = with(density) { 120.dp.toPx() }

//    val fadeStartOffsetPx = with(density) { 0.dp.toPx() }
    val fadeEndOffsetPx = with(density) { 98.dp.toPx() }



    val allSelected = state.selectedAlarmIds.isNotEmpty() &&
            state.selectedAlarmIds.size == state.enabledAlarms.size + state.disabledAlarms.size

// 2. Check if ALL enabled alarms are selected
    val allEnabledSelected = state.enabledAlarms.isNotEmpty() &&
            state.enabledAlarms.all { state.selectedAlarmIds.contains(it.alarm.id) }

// 3. Check if ALL selected alarms are enabled
    val allSelectedEnabled = state.selectedAlarmIds.isNotEmpty() &&
            (state.enabledAlarms + state.disabledAlarms)
                .filter { state.selectedAlarmIds.contains(it.alarm.id) }
                .all { it.isEnabled }

// 4. Check if ALL selected alarms are skipped
    val allSelectedSkipped = state.selectedAlarmIds.isNotEmpty() &&
            (state.enabledAlarms + state.disabledAlarms)
                .filter { state.selectedAlarmIds.contains(it.alarm.id) }
                .all { it.isSkipped }

// Then pass to MainTopBar:



    val confirmationState = remember { ConfirmationState() }

    // Helper to show confirmation - can be called from anywhere
    fun showConfirmation(message: String, action: () -> Unit) {
        confirmationState.showConfirmation(message, action)
    }

    val isNotEmpty = remember(state.enabledAlarms, state.disabledAlarms) { state.enabledAlarms.isEmpty() && state.disabledAlarms.isEmpty() }

    val context = LocalContext.current

    BackHandler {
        if(state.isSelectionMode){

            onEvent(MainEvent.DeselectAll)
        }else  {
            val action = {

                onEvent(MainEvent.OnLeave)

                (context as? Activity)?.finishAndRemoveTask() ?: Unit


            }

            showConfirmation("finish and close the window", action) }
    }

    Scaffold(
        topBar = {
            MainTopBar(
                isNotEmpty = isNotEmpty,

                selectedCount = state.selectedAlarmIds.size,
//                totalCount = state.enabledAlarms.size + state.disabledAlarms.size,
                onSelectAll = { onEvent(MainEvent.SelectAll) },
                onDeselectAll = { onEvent(MainEvent.DeselectAll) },
                onSelectEnabled = { onEvent(MainEvent.SelectEnabled) },
                onDeselectEnabled = { onEvent(MainEvent.DeselectEnabled) },
//                onDeleteSelected = { onEvent(MainEvent.DeleteSelectedAlarms) },
                onSkipSelected = { onEvent(MainEvent.SkipSelectedAlarms) },
                onEnableSelected = { enabled ->
                    onEvent(MainEvent.EnableSelectedAlarms(enabled))
                },
                allSelected = allSelected,
                allEnabledSelected = allEnabledSelected,
                allSelectedEnabled = allSelectedEnabled,
                allSelectedSkipped = allSelectedSkipped,


                onSettingsClick = onNavigateToSettings,


                onDeleteSelected = {
                    val action = { onEvent(MainEvent.DeleteSelectedAlarms) }

                    showConfirmation("selected alarms will be permanently deleted", action) }
            )
        },
        floatingActionButton = {
            if (!state.isSelectionMode) {
                FloatingActionButton(
                    onClick = { onEvent(MainEvent.NavigateToEditAlarm(-1L)) },
                    containerColor = colorScheme.onSecondary,
                    contentColor = colorScheme.onSurface.copy(0.75f),

                    ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Alarm")
                }
            }
        }
    ) { paddingValues ->


        try {
            Log.d("skip timestamp", "timestamp = ${state.enabledAlarms.first().alarm.skipUntilTimestamp}")

        } catch (e: Exception){}



        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 8.dp)
        ) {



                item("header") {
                    AnimatedVisibility(
                        visible = !state.isSelectionMode && state.nextAlarm != null,
                        enter = fadeIn(
                            animationSpec = tween(
                                durationMillis = 500,
                                easing = FastOutSlowInEasing
                            )
                        ),
                        exit = ExitTransition.None
                    ) {
//            if (!state.isSelectionMode && state.nextAlarm != null) {

                        if(state.enabledAlarms.isNotEmpty()) {
                        var lastNotNullNextAlarmRingTime by remember { mutableStateOf("") }

                        LaunchedEffect(state.nextAlarm?.timeUntilRing) {
                            state.nextAlarm?.timeUntilRing?.let {
                                lastNotNullNextAlarmRingTime = it
                            }

                        }

                        // Calculate fade based on scroll position
                        val firstVisibleIndex = listState.firstVisibleItemIndex
                        val firstVisibleOffset = listState.firstVisibleItemScrollOffset

                        // Header is at index 0, so fade when it's partially scrolled
                        val headerAlpha = if (firstVisibleIndex == 0) {
                            // When header is partially visible, fade based on offset
                            val fadeProgress =
                                ((firstVisibleOffset) / (fadeEndOffsetPx)).coerceIn(0f, 1f)
                            1f - fadeProgress
                        } else {
                            // Header is fully scrolled away
                            0f
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, top = 8.dp, bottom = 4.dp)
                                .graphicsLayer {
                                    alpha = headerAlpha
                                }
                        ) {


                                Text(
                                text = "next alarm",
                                style = MaterialTheme.typography.labelMedium,
                                color = colorScheme.onSurfaceVariant.copy(alpha = 0.5f * headerAlpha),
                                fontSize = 11.sp,
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = lastNotNullNextAlarmRingTime,
                                style = MaterialTheme.typography.headlineMedium,
                                color = colorScheme.onSurface.copy(alpha = 0.9f * headerAlpha)
                            )
                        }
//                }
                    }


                }
            }
            // Header item - scrolls with the list with fade effect
            when {
                state.isLoading -> {
                    item("loading") {
                        Box(
                            modifier = Modifier
                                .fillParentMaxSize()
                                .height(200.dp),
                            contentAlignment = Alignment.Center
                        ) {
//                            CircularProgressIndicator()
                        }
                    }
                }
                isNotEmpty -> {
                    item("empty") {
                        Box(modifier = Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center){
                            Text(
                                text = "no alarms\n\n",
                                fontSize = 22.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                else -> {
                    // Enabled alarms
                    items(
                        items = state.enabledAlarms,
                        key = { it.alarm.id!! }
                    ) { item ->
                        AlarmListItem(
                            modifier = Modifier.animateItem(),
                            displayItem = item,
                            isSelected = state.selectedAlarmIds.contains(item.alarm.id),
                            isSelectionMode = state.isSelectionMode,
                            onToggle = { onEvent(MainEvent.ToggleAlarm(item.alarm.id!!)) },
                            onSkip = { onEvent(MainEvent.SkipAlarm(item.alarm.id!!)) },
                            onDelete = { onEvent(MainEvent.DeleteAlarm(item.alarm.id!!)) },
                            onSelect = { onEvent(MainEvent.SelectAlarm(item.alarm.id!!)) },
                            onEdit = { onEvent(MainEvent.NavigateToEditAlarm(item.alarm.id!!)) },
                            cardColor = if(isGradientEnabled) null else cardColor ,
                            selectedCardColor = selectedCardColor
                        )
                    }

                    // Disabled alarms header
                    if (state.disabledAlarms.isNotEmpty()) {
                        item("disabled_header") {

                            Text(
                                text = "disabled",
                                style = MaterialTheme.typography.labelMedium,
                                color = colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
//                                fontSize = 11.sp,
                                modifier = Modifier
                                    .animateItem()
                                    .padding(vertical = 7.dp, horizontal = 10.dp)
                            )
                        }
                    }

                    // Disabled alarms
                    items(
                        items = state.disabledAlarms,
                        key = { it.alarm.id!! }
                    ) { item ->
                        AlarmListItem(
                            modifier = Modifier.animateItem(),
                            displayItem = item,
                            isSelected = state.selectedAlarmIds.contains(item.alarm.id),
                            isSelectionMode = state.isSelectionMode,
                            onToggle = { onEvent(MainEvent.ToggleAlarm(item.alarm.id!!)) },
                            onSkip = { onEvent(MainEvent.SkipAlarm(item.alarm.id!!)) },
                            onDelete = { onEvent(MainEvent.DeleteAlarm(item.alarm.id!!)) },
                            onSelect = { onEvent(MainEvent.SelectAlarm(item.alarm.id!!)) },
                            onEdit = { onEvent(MainEvent.NavigateToEditAlarm(item.alarm.id!!)) },
                            cardColor = cardColor,
                            selectedCardColor = selectedCardColor
                        )
                    }
                }
            }

            item("bottom_spacer") {
                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }



    if (confirmationState.showConfirmationSheet) {
        val sheetState = rememberModalBottomSheetState(
            skipPartiallyExpanded = true
        )
        ConfirmationDialog(
            sheetState = sheetState,
            confirmationState = confirmationState,
            coroutineScope = coroutineScope,
            colorScheme = colorScheme
        )
    }
}
//@Composable
//private fun EmptyState(modifier: Modifier) {
//    Box( modifier = modifier.fillMaxWidth().fillMaxHeight()){
//        Text(
//            text = "no alarms",
//            fontSize = 17.sp,
//            color = MaterialTheme.colorScheme.onSurfaceVariant
//        )
//
//    }
//}

//@Composable
//fun Modifier.debouncedClickWithFeedback(
//    enabled: Boolean = true,
//    debounceMs: Long = 300L,
//    onClick: () -> Unit
//): Modifier {
//    var isClickable by remember { mutableStateOf(true) }
//    val scope = rememberCoroutineScope()
//
//    return this.clickable(
//        enabled = enabled && isClickable,
//        interactionSource = remember { MutableInteractionSource() },
//        onClick = {
//            if (isClickable) {
//                isClickable = false
//                onClick()
//                scope.launch {
//                    delay(debounceMs)
//                    isClickable = true
//                }
//            }
//        }
//    )
//}