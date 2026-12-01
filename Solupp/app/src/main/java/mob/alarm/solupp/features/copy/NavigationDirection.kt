//package mob.alarm.solupp.features.copy
//
//import android.util.Log
//import androidx.activity.compose.BackHandler
//import androidx.compose.animation.AnimatedVisibility
//import androidx.compose.animation.core.Animatable
//import androidx.compose.animation.core.Easing
//import androidx.compose.animation.core.FastOutSlowInEasing
//import androidx.compose.animation.core.LinearOutSlowInEasing
//import androidx.compose.animation.core.tween
//import androidx.compose.animation.fadeIn
//import androidx.compose.animation.fadeOut
//import androidx.compose.animation.scaleIn
//import androidx.compose.animation.scaleOut
//import androidx.compose.foundation.background
//import androidx.compose.foundation.layout.*
//import androidx.compose.foundation.shape.CircleShape
//import androidx.compose.material.icons.Icons
//import androidx.compose.material.icons.filled.*
//import androidx.compose.material3.*
//import androidx.compose.runtime.*
//import androidx.compose.ui.Modifier
//import androidx.compose.ui.draw.clip
//import androidx.compose.ui.input.pointer.pointerInput
//import androidx.compose.ui.text.input.TextFieldValue
//import androidx.compose.ui.unit.dp
//import kotlinx.coroutines.Job
//import kotlinx.coroutines.delay
//import kotlinx.coroutines.launch
//import mob.alarm.solupp.features.common.noteEditor.toggleBig
//import mob.alarm.solupp.features.common.noteEditor.toggleMarkdown
//import mob.alarm.solupp.features.common.noteEditor.toggleSmall
//import mob.alarm.solupp.features.common.noteEditor.toggleSpoiler
//import mob.alarm.solupp.features.common.noteEditor.toggleUnderline
//import androidx.compose.foundation.border
//import androidx.compose.foundation.clickable
//import androidx.compose.foundation.combinedClickable
//import androidx.compose.foundation.gestures.detectDragGestures
//import androidx.compose.foundation.gestures.detectHorizontalDragGestures
//import androidx.compose.foundation.interaction.MutableInteractionSource
//import androidx.compose.foundation.layout.Arrangement
//import androidx.compose.foundation.shape.RoundedCornerShape
//import androidx.compose.foundation.text.BasicTextField
//import androidx.compose.material.icons.outlined.ClearAll
//import androidx.compose.ui.Alignment
//import androidx.compose.ui.draw.clipToBounds
//import androidx.compose.ui.focus.FocusRequester
//import androidx.compose.ui.focus.focusRequester
//import androidx.compose.ui.platform.LocalDensity
//import androidx.compose.ui.text.TextStyle
//import androidx.compose.ui.text.style.TextAlign
//import androidx.compose.ui.unit.IntOffset
//import androidx.compose.ui.unit.sp
//import mob.alarm.solupp.features.common.noteEditor.toggleStrikethrough
//import kotlin.math.pow
//import kotlin.math.roundToInt
//import kotlin.ranges.coerceIn
//
//
//import mob.alarm.solupp.core.ui.theme.utils.noRippleClickable
//import kotlin.math.min
//
//// ✅ Navigation Direction
//enum class NavigationDirection {
//    BACK,
//    FORWARD
//}
//
//// ✅ Overlay Actions
//enum class ShouldSaveResult {
//    SAVE_DISABLED,
//    SAVE,
//    NO_ACTION
//}
//
//@Composable
//fun SwipeableBottomToolbar(
//    modifier: Modifier = Modifier,
//    textFieldValue: TextFieldValue,
//    applyFormat: (String, Int) -> Unit,
//    canUndo: Boolean,
//    canRedo: Boolean,
//    applyUndo: () -> Unit,
//    applyRedo: () -> Unit,
//    colorScheme: ColorScheme,
//    onNavigate: (NavigationDirection) -> Unit,
//    onClear: () -> Unit,
//    onCancel: () -> Unit,
//    shouldSave: () -> ShouldSaveResult,
//    saveButtonText: String = "save card",
//    textFieldFocusRequester: FocusRequester,
//    onDismiss: () -> Unit,
//) {
//    val scope = rememberCoroutineScope()
//    val density = LocalDensity.current
//    val overlayFocusRequester = remember { FocusRequester() }
//
//    // ✅ State for toolbar swipe
//    var swipeOffset by remember { mutableFloatStateOf(0f) }
//    val maxSwipeDistance = 200.dp
//    val maxPx = with(density) { maxSwipeDistance.toPx() }
//    val swipeThreshold = maxPx * 0.3f
//
//    // ✅ State for navigation flow
//    var showOverlay by remember { mutableStateOf(false) }
//    var isNavigating by remember { mutableStateOf(false) }
//    var pendingDirection by remember { mutableStateOf(NavigationDirection.BACK) }
//    var overlayState by remember { mutableStateOf(ShouldSaveResult.NO_ACTION) }
//
//    // ✅ Track if we're currently swiping
//    var isSwiping by remember { mutableStateOf(false) }
//
//
//
//    LaunchedEffect(showOverlay) {
//        if (showOverlay) {
//            delay(50)
//            overlayFocusRequester.requestFocus() // Switch to phantom
//        } else {
//            delay(50)
//            textFieldFocusRequester.requestFocus() // ✅ Switch BACK to main
//        }
//    }
//
//
//    // ✅ Single dismiss function
//    fun dismiss() {
//        Log.d("SwipeableBottomToolbar", "dismiss: Clearing all state")
//        isNavigating = false
//        showOverlay = false
//        pendingDirection = NavigationDirection.BACK
//        swipeOffset = 0f
//        isSwiping = false
//        overlayState = ShouldSaveResult.NO_ACTION
//    }
//
//
//
//    // ✅ Start the navigation flow
//    fun startNavigationFlow(direction: NavigationDirection) {
//        if (isNavigating) {
//            Log.d("SwipeableBottomToolbar", "Already navigating, ignoring swipe")
//            return
//        }
//
//        isNavigating = true
//        pendingDirection = direction
//        swipeOffset = 0f
//        isSwiping = false
//
//        Log.d("SwipeableBottomToolbar", "startNavigationFlow: direction=$direction")
//
//        scope.launch {
//            try {
//                overlayState = shouldSave()
//
//
//                if (overlayState != ShouldSaveResult.NO_ACTION) {
//                    showOverlay = true
//                    overlayFocusRequester.requestFocus()
//                } else if(direction == NavigationDirection.BACK){
//
//                    onDismiss()
//                } else {
//
//                    dismiss()
//
//                    onCancel()
//                    textFieldFocusRequester.requestFocus()
//                }
//            } catch (e: Exception) {
//                Log.e("SwipeableBottomToolbar", "Error in navigation flow", e)
//                dismiss()
//                textFieldFocusRequester.requestFocus()
//            }
//        }
//    }
//
//
//
//    Box(
//        modifier = modifier
//            .fillMaxWidth()
//            .padding(start = 9.dp, end = 9.dp, top = 4.dp, bottom = 4.dp)
//            .pointerInput(showOverlay) {
//                if (!showOverlay) {
//                    detectDragGestures(
//                        onDragStart = {
//                            if (!isNavigating && !showOverlay) {
//                                isSwiping = true
//                                swipeOffset = 0f
//                            }
//                        },
//                        onDrag = { change, dragAmount ->
//                            change.consume()
//                            if (isSwiping && !isNavigating && !showOverlay) {
//                                val newOffset = (swipeOffset + dragAmount.x).coerceIn(-maxPx, maxPx)
//                                swipeOffset = newOffset
//                            }
//                        },
//                        onDragEnd = {
//                            if (isSwiping && !isNavigating && !showOverlay) {
//                                val offset = swipeOffset
//
//                                when {
//                                    offset > swipeThreshold -> {
//                                        Log.d("SwipeableBottomToolbar", "Swipe Right → Forward")
//                                        isSwiping = false
//                                        startNavigationFlow(NavigationDirection.BACK)
//                                    }
//                                    offset < -swipeThreshold -> {
//                                        Log.d("SwipeableBottomToolbar", "Swipe Left → Back")
//                                        isSwiping = false
//                                        startNavigationFlow(NavigationDirection.FORWARD)
//                                    }
//                                    else -> {
//                                        val distance = kotlin.math.abs(swipeOffset)
//                                        val normalizedDistance = (distance / maxPx).coerceIn(0f, 1f)
//                                        val duration =
//                                            (150 + normalizedDistance * normalizedDistance * 350).toInt()
//                                                .coerceIn(270, 500)
//
//                                        scope.launch {
//                                            val animatable = Animatable(swipeOffset)
//                                            animatable.animateTo(
//                                                targetValue = 0f,
//                                                animationSpec = tween(
//                                                    durationMillis = duration,
//                                                    easing = FastOutSlowInEasing
//                                                )
//                                            )
//                                            swipeOffset = 0f
//                                            isSwiping = false
//                                        }
//                                    }
//                                }
//                            } else {
//                                swipeOffset = 0f
//                                isSwiping = false
//                            }
//                        },
//                        onDragCancel = {
//                            isSwiping = false
//                            swipeOffset = 0f
//                        }
//                    )
//                }
//            }
//    ) {
//        // ✅ Invisible TextField that holds focus when overlay is visible
//        BasicTextField(
//            value = "",
//            onValueChange = {},
//            modifier = Modifier
//                .size(0.dp)
//                .focusRequester(overlayFocusRequester),
//            textStyle = TextStyle(fontSize = 0.sp)
//        )
//
//        // ✅ Main toolbar
//        BottomToolbar(
//            textFieldValue = textFieldValue,
//            applyFormat = applyFormat,
//            canUndo = canUndo,
//            canRedo = canRedo,
//            applyUndo = applyUndo,
//            applyRedo = applyRedo,
//            colorScheme = colorScheme,
//        )
//
//        // ✅ Overlay with AnimatedVisibility
//        Box(modifier = Modifier.matchParentSize().clip(CircleShape)) {
//            AnimatedVisibility(
//                visible = showOverlay && overlayState != ShouldSaveResult.NO_ACTION,
//                enter = fadeIn(
//                    animationSpec = tween(
//                        durationMillis = 300,
//                        easing = FastOutSlowInEasing
//                    )
//                ) + scaleIn(
//                    initialScale = 0.99f,
//                    animationSpec = tween(
//                        durationMillis = 300,
//                        easing = FastOutSlowInEasing
//                    )
//                ),
//                exit = fadeOut(
//                    animationSpec = tween(
//                        durationMillis = 0,
//                        easing = FastOutSlowInEasing
//                    )
//                )
//
//            ) {
//                SwipeableNavigationOverlay(
//                    onSave = {
//                        onNavigate(pendingDirection)
//                        dismiss()
//                        textFieldFocusRequester.requestFocus()
//                    },
//                    onClear = {
//                        scope.launch {
//                            onClear()
//                            dismiss()
//                            textFieldFocusRequester.requestFocus()
//                        }
//                    },
//                    onCancel = {
//                        dismiss()
//                        onCancel()
//                        textFieldFocusRequester.requestFocus()
//                    },
//                    colorScheme = colorScheme,
//                    saveButtonText = saveButtonText
//                )
//            }
//        }
//    }
//}
//
//@Composable
//fun SwipeableNavigationOverlay(
//    onSave: () -> Unit,
//    onClear: () -> Unit,
//    onCancel: () -> Unit,
//    colorScheme: ColorScheme,
//    saveButtonText: String
//) {
//
//    BackHandler() {
//        onCancel()
//    }
//
//    val density = LocalDensity.current
//    val coroutineScope = rememberCoroutineScope()
//
//    // ✅ Swipe state - EXACTLY like CardVaultItem
//    val swipeThreshold = remember(density) {
//        with(density) { 54.dp.toPx() }
//    }
//    val offsetX = remember { Animatable(0f) }
//
//    Box(
//        modifier = Modifier
//            .fillMaxSize()
//            .background(colorScheme.surface) // Solid background
//    ) {
//        // ✅ Background action indicator - FIXED: Position it correctly
//        Row(
//            modifier = Modifier
//                .fillMaxSize()
//                .border(1.dp, colorScheme.outlineVariant, CircleShape)
//                .clip(CircleShape)
//                .clickable {
//                    coroutineScope.launch {
//                        onClear()
//                    }
//                },
//            horizontalArrangement = Arrangement.SpaceBetween,
//            verticalAlignment = Alignment.CenterVertically
//        ) {
//            // Spacer to push icon to the right
//            Spacer(modifier = Modifier.weight(1f))
//
//            Icon(
//                Icons.Outlined.ClearAll,
//                contentDescription = "Clear all",
//                tint = colorScheme.primary.copy(
//                    alpha = ((-offsetX.value / swipeThreshold).coerceIn(
//                        0f,
//                        1f
//                    )).pow(2f) * 0.75f
//                ),
//                modifier = Modifier
//                    .offset(x = (-19).dp)
//                    .size(23.7.dp)
//            )
//        }
//
//        // ✅ Swipeable overlay - FIXED: Only allow negative offset (move left)
//        Card(
//            modifier = Modifier
//                .fillMaxSize()
//                .offset {
//                    // Only move left (negative values), never right (positive)
//                    IntOffset(min(offsetX.value.roundToInt(), 0), 0)
//                }
//                .clip(CircleShape)
//                .pointerInput(Unit) {
//                    detectHorizontalDragGestures(
//                        onDragEnd = {
//                            coroutineScope.launch {
//                                if (offsetX.value < -swipeThreshold * 0.85f) {
//                                    // Swipe left far enough - stay open
//                                } else {
//                                    // Snap back to 0
//                                    val distance = kotlin.math.abs(offsetX.value)
//                                    val normalizedDistance =
//                                        (distance / swipeThreshold).coerceIn(0f, 1f)
//                                    val duration =
//                                        (150 + normalizedDistance * normalizedDistance * 350).toInt()
//                                            .coerceIn(270, 500)
//                                    val smallDistanceThreshold = distance / 2
//
//                                    offsetX.animateTo(
//                                        targetValue = 0f,
//                                        animationSpec = tween(
//                                            durationMillis = duration,
//                                            easing = Easing { t ->
//                                                if (distance < smallDistanceThreshold) {
//                                                    t
//                                                } else {
//                                                    val progress =
//                                                        (distance - smallDistanceThreshold) / (swipeThreshold - smallDistanceThreshold)
//                                                    val easedProgress =
//                                                        progress.coerceIn(0f, 1f)
//                                                    val linearWeight =
//                                                        (1f - easedProgress) * 0.3f
//                                                    val cubicWeight = 1f - linearWeight
//                                                    val cubicEased = 1f - (1f - t).pow(3f)
//                                                    (linearWeight * t) + (cubicWeight * cubicEased)
//                                                }
//                                            }
//                                        )
//                                    )
//                                }
//                            }
//                        },
//                        onHorizontalDrag = { _, dragAmount ->
//                            coroutineScope.launch {
//                                // Only allow negative values (left swipe), limit to -swipeThreshold
//                                offsetX.snapTo(
//                                    (offsetX.value + dragAmount).coerceIn(
//                                        -swipeThreshold,
//                                        0f
//                                    )
//                                )
//                            }
//                        }
//                    )
//                },
//            shape = CircleShape,
//            colors = CardDefaults.cardColors(
//                containerColor = colorScheme.surfaceDim
//            ),
//        ) {
//            Row(
//                modifier = Modifier
//                    .fillMaxSize()
//                    .border(1.dp, colorScheme.outlineVariant.copy(0.4f), CircleShape)
//                    .padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
//                horizontalArrangement = Arrangement.spacedBy(13.dp),
//                verticalAlignment = Alignment.CenterVertically
//            ) {
//                Text(
//                    "cancel",
//                    fontSize = 12.8.sp,
//                    textAlign = TextAlign.Center,
//                    modifier = Modifier
//                        .weight(0.3f)
//                        .noRippleClickable(onCancel)
//                )
//
//                Button(
//                    onClick = onSave,
//                    modifier = Modifier.weight(0.7f),
//                    shape = RoundedCornerShape(50),
//                ) {
//                    Text(saveButtonText, fontSize = 13.sp)
//                }
//            }
//        }
//    }
//}
//
//@Composable
//fun BottomToolbar(
//    modifier: Modifier = Modifier,
//    textFieldValue: TextFieldValue,
//    applyFormat: (String, Int) -> Unit,
//    canUndo: Boolean,
//    canRedo: Boolean,
//    applyUndo: () -> Unit,
//    applyRedo: () -> Unit,
//    colorScheme: ColorScheme
//) {
//    val coroutineScope = rememberCoroutineScope()
//
//    Card(
//        modifier = modifier,
//        shape = CircleShape,
//        colors = CardDefaults.cardColors(containerColor = colorScheme.surfaceDim),
//        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
//    ) {
//        Row(
//            modifier = Modifier
//                .fillMaxWidth()
//                .padding(
//                    start = 8.5.dp,
//                    end = 18.6.dp,
//                    top = 4.dp,
//                    bottom = 4.dp
//                ),
//            verticalAlignment = Alignment.CenterVertically,
//            horizontalArrangement = Arrangement.SpaceBetween
//        ) {
//            // Text formatting buttons
//            Box(
//                modifier = Modifier
//                    .border(1.dp, colorScheme.outlineVariant.copy(0.6f), CircleShape)
//                    .padding(4.dp)
//            ) {
//                Row(
//                    horizontalArrangement = Arrangement.spacedBy(2.dp),
//                    verticalAlignment = Alignment.CenterVertically
//                ) {
//                    // Bold Button
//                    Box(
//                        modifier = Modifier
//                            .size(36.dp)
//                            .noRippleClickable {
//
//
//                                toggleMarkdown(textFieldValue) { newValue ->
//                                    applyFormat(
//                                        newValue.text,
//                                        newValue.selection.start
//                                    )
//                                }
//                            },
//                        contentAlignment = Alignment.Center
//                    ) {
//                        Icon(
//                            Icons.Default.FormatBold, "Bold",
//                            tint = colorScheme.onSurfaceVariant,
//                            modifier = Modifier.size(20.dp)
//                        )
//                    }
//
//                    Box(
//                        modifier = Modifier
//                            .width(1.dp)
//                            .height(24.dp)
//                            .background(colorScheme.outlineVariant)
//                    )
//
//                    // Underline/Strikethrough combo
//                    val items = listOf(0, 1)
//                    var currentIndex by remember { mutableStateOf(0) }
//                    var dragOffset by remember { mutableFloatStateOf(0f) }
//                    val density = LocalDensity.current
//                    val iconSizePx = with(density) { 36.dp.toPx() }
//
//                    Box(
//                        modifier = Modifier
//                            .size(36.dp)
//                            .noRippleClickable {
//                                val currentMode = items[currentIndex]
//                                when (currentMode) {
//                                    0 -> toggleUnderline(textFieldValue) { newValue ->
//                                        applyFormat(
//                                            newValue.text,
//                                            newValue.selection.start
//                                        )
//                                    }
//                                    1 -> toggleStrikethrough(textFieldValue) { newValue ->
//                                        applyFormat(
//                                            newValue.text,
//                                            newValue.selection.start
//                                        )
//                                    }
//                                }
//                            },
//                        contentAlignment = Alignment.Center
//                    ) {
//                        Box(
//                            modifier = Modifier
//                                .fillMaxSize()
//                                .clipToBounds()
//                                .pointerInput(Unit) {
//                                    detectDragGestures(
//                                        onDragStart = { dragOffset = 0f },
//                                        onDrag = { change, dragAmount ->
//                                            change.consume()
//                                            dragOffset = (dragOffset + dragAmount.y).coerceIn(
//                                                -iconSizePx,
//                                                iconSizePx
//                                            )
//                                        },
//                                        onDragEnd = {
//                                            if (dragOffset > iconSizePx * 0.3f) {
//                                                currentIndex = (currentIndex + 1).mod(items.size)
//                                            } else if (dragOffset < -iconSizePx * 0.3f) {
//                                                currentIndex = (currentIndex - 1).mod(items.size)
//                                            }
//                                            dragOffset = 0f
//                                        },
//                                        onDragCancel = { dragOffset = 0f }
//                                    )
//                                }
//                        ) {
//                            val prevIndex = (currentIndex - 1).mod(items.size)
//                            Icon(
//                                if (items[prevIndex] == 0) Icons.Default.FormatUnderlined
//                                else Icons.Default.FormatStrikethrough,
//                                if (items[prevIndex] == 0) "Apply Underline" else "Apply Strikethrough",
//                                tint = colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
//                                modifier = Modifier
//                                    .size(20.dp)
//                                    .offset { IntOffset(0, (dragOffset - iconSizePx).toInt()) }
//                                    .align(Alignment.Center)
//                            )
//
//                            Icon(
//                                if (items[currentIndex] == 0) Icons.Default.FormatUnderlined
//                                else Icons.Default.FormatStrikethrough,
//                                if (items[currentIndex] == 0) "Apply Underline" else "Apply Strikethrough",
//                                tint = colorScheme.onSurfaceVariant,
//                                modifier = Modifier
//                                    .size(20.dp)
//                                    .offset { IntOffset(0, dragOffset.toInt()) }
//                                    .align(Alignment.Center)
//                            )
//
//                            val nextIndex = (currentIndex + 1).mod(items.size)
//                            Icon(
//                                if (items[nextIndex] == 0) Icons.Default.FormatUnderlined
//                                else Icons.Default.FormatStrikethrough,
//                                if (items[nextIndex] == 0) "Apply Underline" else "Apply Strikethrough",
//                                tint = colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
//                                modifier = Modifier
//                                    .size(20.dp)
//                                    .offset { IntOffset(0, (dragOffset + iconSizePx).toInt()) }
//                                    .align(Alignment.Center)
//                            )
//                        }
//                    }
//
//                    Box(
//                        modifier = Modifier
//                            .width(1.dp)
//                            .height(24.dp)
//                            .background(colorScheme.outlineVariant)
//                    )
//
//                    // Big Button
//                    Box(
//                        modifier = Modifier
//                            .size(36.dp)
//                            .noRippleClickable {
//                                toggleBig(textFieldValue) { newValue ->
//                                    applyFormat(
//                                        newValue.text,
//                                        newValue.selection.start
//                                    )
//                                }
//                            },
//                        contentAlignment = Alignment.Center
//                    ) {
//                        Icon(
//                            Icons.Default.TextIncrease, "Big",
//                            tint = colorScheme.onSurfaceVariant,
//                            modifier = Modifier.size(20.dp)
//                        )
//                    }
//
//                    Box(
//                        modifier = Modifier
//                            .width(1.dp)
//                            .height(24.dp)
//                            .background(colorScheme.outlineVariant)
//                    )
//
//                    // Small Button
//                    Box(
//                        modifier = Modifier
//                            .size(36.dp)
//                            .noRippleClickable {
//                                toggleSmall(textFieldValue) { newValue ->
//                                    applyFormat(
//                                        newValue.text,
//                                        newValue.selection.start
//                                    )
//                                }
//                            },
//                        contentAlignment = Alignment.Center
//                    ) {
//                        Icon(
//                            Icons.Default.TextDecrease, "Small",
//                            tint = colorScheme.onSurfaceVariant,
//                            modifier = Modifier.size(20.dp)
//                        )
//                    }
//
//                    Box(
//                        modifier = Modifier
//                            .width(1.dp)
//                            .height(24.dp)
//                            .background(colorScheme.outlineVariant)
//                    )
//
//                    // Spoiler Button
//                    Box(
//                        modifier = Modifier
//                            .size(36.dp)
//                            .noRippleClickable {
//                                toggleSpoiler(textFieldValue) { newValue ->
//                                    applyFormat(
//                                        newValue.text,
//                                        newValue.selection.start
//                                    )
//                                }
//                            },
//                        contentAlignment = Alignment.Center
//                    ) {
//                        Icon(
//                            Icons.Default.VisibilityOff, "Spoiler",
//                            tint = colorScheme.onSurfaceVariant,
//                            modifier = Modifier.size(20.dp)
//                        )
//                    }
//                }
//            }
//
//            Spacer(modifier = Modifier.width(8.dp))
//
//            // Bullet Button - fixed with proper size and alignment
//            Box(
//                modifier = Modifier
//                    .size(36.dp)
//                    .noRippleClickable {
//                        val text = textFieldValue.text
//                        val cursor = textFieldValue.selection.start
//                        val atLineStart = cursor == 0 || (cursor > 0 && text[cursor - 1] == '\n')
//                        val prefix = if (atLineStart) "" else "\n"
//                        val newText = text.substring(0, cursor) + prefix + "• " + text.substring(cursor)
//                        val newCursor = cursor + prefix.length + 2
//                        applyFormat(newText, newCursor)
//                    },
//                contentAlignment = Alignment.Center
//            ) {
//                Icon(
//                    Icons.Default.FormatListBulleted,
//                    "Bullet",
//                    tint = colorScheme.onSurfaceVariant,
//                    modifier = Modifier.size(20.dp)
//                )
//            }
//            Spacer(modifier = Modifier.weight(1f))
//
//            Row(
//                horizontalArrangement = Arrangement.End,
//                verticalAlignment = Alignment.CenterVertically
//            ) {
//                var undoRedoJob by remember { mutableStateOf<Job?>(null) }
//
//                // Undo Button
//                Box(
//                    modifier = Modifier
//                        .size(35.dp)
//                        .combinedClickable(
//                            interactionSource = remember { MutableInteractionSource() },
//                            indication = null,
//                            onClick = {
//                                if (canUndo) applyUndo()
//                            },
//                            onLongClick = {
//                                if (canUndo) {
//                                    undoRedoJob = coroutineScope.launch {
//                                        while (canUndo) {
//                                            applyUndo()
//                                            delay(125)
//                                        }
//                                    }
//                                }
//                            },
//                            onLongClickLabel = "Auto undo"
//                        )
//                        .pointerInput(Unit) {
//                            awaitPointerEventScope {
//                                while (true) {
//                                    awaitPointerEvent().changes.forEach { change ->
//                                        if (!change.pressed) {
//                                            undoRedoJob?.cancel()
//                                        }
//                                    }
//                                }
//                            }
//                        }
//                ) {
//                    Icon(
//                        Icons.Default.Undo,
//                        "Undo (hold for auto)",
//                        tint = if (canUndo) colorScheme.onSurfaceVariant
//                        else colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
//                        modifier = Modifier
//                            .size(20.4.dp)
//                            .align(Alignment.Center)
//                    )
//                }
//
//                // Redo Button
//                Box(
//                    modifier = Modifier
//                        .size(35.dp)
//                        .combinedClickable(
//                            interactionSource = remember { MutableInteractionSource() },
//                            indication = null,
//                            onClick = {
//                                if (canRedo) applyRedo()
//                            },
//                            onLongClick = {
//                                if (canRedo) {
//                                    undoRedoJob = coroutineScope.launch {
//                                        while (canRedo) {
//                                            applyRedo()
//                                            delay(125)
//                                        }
//                                    }
//                                }
//                            },
//                            onLongClickLabel = "Auto redo"
//                        )
//                        .pointerInput(Unit) {
//                            awaitPointerEventScope {
//                                while (true) {
//                                    awaitPointerEvent().changes.forEach { change ->
//                                        if (!change.pressed) {
//                                            undoRedoJob?.cancel()
//                                        }
//                                    }
//                                }
//                            }
//                        }
//                ) {
//                    Icon(
//                        Icons.Default.Redo,
//                        "Redo (hold for auto)",
//                        tint = if (canRedo) colorScheme.onSurfaceVariant
//                        else colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
//                        modifier = Modifier
//                            .size(20.4.dp)
//                            .align(Alignment.Center)
//                    )
//                }
//            }
//        }
//    }
//}