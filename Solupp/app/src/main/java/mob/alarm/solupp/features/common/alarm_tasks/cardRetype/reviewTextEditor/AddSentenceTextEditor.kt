package mob.alarm.solupp.features.common.alarm_tasks.cardRetype.reviewTextEditor

import android.annotation.SuppressLint
import android.view.Gravity
import android.view.Surface
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.zIndex
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import mob.alarm.solupp.features.common.noteEditor.camera_text_recognition.CameraTextRecognitionScreen
import mob.alarm.solupp.features.common.noteEditor.camera_text_recognition.WidgetLaunchPrefs
import mob.alarm.solupp.features.common.noteEditor.*
import mob.alarm.solupp.features.card_vault.data.Tag
import mob.alarm.solupp.features.common.alarm_tasks.cardRetype.reviewTextEditor.components.TagsRow
import kotlin.math.abs
import kotlin.ranges.coerceIn

@SuppressLint("SuspiciousIndentation")
@Composable
fun AddSentenceTextEditor(
    // ✅ Pass undo manager directly - SOURCE OF TRUTH for session state
    undoManager: WordUndoManager,

    // ✅ Selected tags for this sentence (managed by parent)
    selectedTags: List<Tag>,

    // ✅ Callbacks
    onDismiss: () -> Unit,              // User pressed back or clicked outside
    onOpenTagManagementDialog: () -> Unit,

    // ✅ Navigation callback - handles save/close logic
    onNavigate: (NavigationDirection, String) -> Unit,


    isWidget: Boolean = false
) {
    val colorScheme = MaterialTheme.colorScheme
    val textColor = remember { colorScheme.onBackground.copy(alpha = 0.8f) }
    val titleText = "New card"


    val tagChipColor = remember { colorScheme.onSurface.copy(0.56f) }
    val tagChipModifier = remember {
        Modifier
            .wrapContentHeight()
            .border(
                width = 0.6.dp,
                color = colorScheme.onSurfaceVariant.copy(alpha = 0.25f),
                shape = RoundedCornerShape(5.5.dp)
            )
            .background(color = Color.Transparent)
            .padding(horizontal = 9.dp, vertical = 1.8.dp)
    }

    // ✅ Get initial text DIRECTLY from undoManager
    var textFieldValue by remember {
        mutableStateOf(
            TextFieldValue(
                undoManager.getCurrentText(),
                TextRange(undoManager.getCurrentCursor())
            )
        )
    }

    // ✅ UNDO/REDO STATE - version counter
    var undoRedoVersion by remember { mutableStateOf(0) }
    val canUndo = remember(undoRedoVersion) { undoManager.canUndo }
    val canRedo = remember(undoRedoVersion) { undoManager.canRedo }

    fun updateUndoRedoState() {
        undoRedoVersion++
    }

    // ✅ UI State
    var isPreview by remember { mutableStateOf(false) }
    val revealedSpoilers = remember { mutableStateListOf<Int>() }
    val scrollState = rememberScrollState()
    var savedScrollPosition by remember { mutableStateOf(0) }
    val focusRequester = remember { FocusRequester() }

    var textSize by remember { mutableStateOf(16f) }
    var lineHeightSize by remember { mutableStateOf(19f) }
    val minTextSize = 8f
    val maxTextSize = 48f

    var containerHeight by remember { mutableStateOf(0) }
    var contentHeight by remember { mutableStateOf(0) }
    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    val selectionActive = textFieldValue.selection.start != textFieldValue.selection.end
    val coroutineScope = rememberCoroutineScope()
    var scrollUpdateJob by remember { mutableStateOf<Job?>(null) }



    DisposableEffect(Unit) { // update undo manager before closing
        onDispose {
            val currentText = textFieldValue.text
            val currentCursor = textFieldValue.selection.start
            if (currentText != undoManager.getCurrentText()) {
                undoManager.saveState(currentText, currentCursor)
            }
        }
    }


    // ============ DIRTY CHECK ============
    fun shouldSave(): ShouldSaveResult {

        isPreview = true

        val currentText = textFieldValue.text
        return when {
            currentText.isBlank() -> ShouldSaveResult.NO_ACTION
            else -> ShouldSaveResult.SAVE
        }
    }


    // ============ TEXT HANDLERS ============

    fun handleZoom(zoomChange: Float) {
        val newSize = textSize * zoomChange
        textSize = newSize.coerceIn(minTextSize, maxTextSize)
        lineHeightSize = (textSize * 1.1875f).coerceIn(10f, 57f)
    }

    fun togglePreview() {
        savedScrollPosition = scrollState.value
        isPreview = !isPreview
    }

    fun applyUndo() {
        undoManager.saveCurrentStateWithoutTruncating(
            textFieldValue.text,
            textFieldValue.selection.start
        )
        val state = undoManager.undo()
        if (state != null) {
            textFieldValue = TextFieldValue(state.text, TextRange(state.cursorPos))
            updateUndoRedoState()
        }
    }

    fun applyRedo() {
        undoManager.saveCurrentStateWithoutTruncating(
            textFieldValue.text,
            textFieldValue.selection.start
        )
        val state = undoManager.redo()
        if (state != null) {
            textFieldValue = TextFieldValue(state.text, TextRange(state.cursorPos))
            updateUndoRedoState()
        }
    }

    fun setTextWithUndo(text: String, cursorPos: Int = text.length) {
        undoManager.saveState(text, cursorPos)
        textFieldValue = TextFieldValue(text, TextRange(cursorPos))
        updateUndoRedoState()
    }

    fun onTextChange(newValue: TextFieldValue) {
        val oldText = textFieldValue.text
        val newText = newValue.text
        val cursorPos = newValue.selection.start

        if (newText == oldText) {
            textFieldValue = newValue
            return
        }


        val shouldSaveToUndo = when {
            newText.length < oldText.length -> true
            newText.length > oldText.length + 1 -> true
            newText.length > oldText.length -> {
                val insertedChar = newText[cursorPos - 1]
                insertedChar == ' ' || insertedChar == '\n'
            }

            else -> false
        }

        // Handle bullet list auto-completion
        if (newText.length > oldText.length) {
            val diff = newText.length - oldText.length
            if (diff == 1 && cursorPos > 0) {
                val insertedChar = newText[cursorPos - 1]
                if (insertedChar == '\n') {
                    val insertionPoint = cursorPos - 1
                    val lineStart = if (insertionPoint > 0) {
                        oldText.lastIndexOf('\n', insertionPoint - 1) + 1
                    } else 0
                    val previousLine = oldText.substring(lineStart, insertionPoint)
                    if (isBulletLine(previousLine)) {
                        val spaces = extractLeadingSpaces(previousLine)
                        val bulletPrefix = "$spaces• "
                        val beforeNewline = oldText.substring(0, insertionPoint)
                        val afterNewline = oldText.substring(insertionPoint)
                        val result = "$beforeNewline\n$bulletPrefix$afterNewline"
                        val newCursor = insertionPoint + 1 + bulletPrefix.length
                        undoManager.saveState(oldText, insertionPoint)
                        textFieldValue = TextFieldValue(result, TextRange(newCursor))
                        updateUndoRedoState()
                        return
                    }
                    val correctCursor = insertionPoint + 1
                    undoManager.saveState(oldText, insertionPoint)
                    undoManager.saveState(newText, correctCursor)
                    textFieldValue = TextFieldValue(newText, TextRange(correctCursor))
                    updateUndoRedoState()
                    return
                }
                if (insertedChar == ' ' && cursorPos == newText.length) {
                    if (shouldSaveToUndo) {
                        setTextWithUndo(newText, cursorPos)
                    } else {
                        textFieldValue = newValue
                    }
                    return
                }
            }
        }

        // Handle bullet removal
        if (newText.length < oldText.length) {
            val bulletRemoval = removeBulletPrefix(oldText, cursorPos + 1)
            if (bulletRemoval != null) {
                setTextWithUndo(bulletRemoval.first, bulletRemoval.second)
                return
            }

            val commonPrefix = oldText.commonPrefixWith(newText).length
            val commonSuffix = oldText.commonSuffixWith(newText).length
            val start = commonPrefix
            val endOld = oldText.length - commonSuffix
            if (endOld > start) {
                val deleted = oldText.substring(start, endOld)
                val containsWhitespace = ' ' in deleted || '\n' in deleted
                val isWholeWord = !containsWhitespace && run {
                    val before = if (start > 0) oldText[start - 1] else ' '
                    val after = if (endOld < oldText.length) oldText[endOld] else ' '
                    before.isWhitespace() && after.isWhitespace()
                }
                if (containsWhitespace || isWholeWord) {
                    setTextWithUndo(newText, cursorPos)
                    return
                }
            }

            if (!shouldSaveToUndo) {
                textFieldValue = newValue
                return
            }
            setTextWithUndo(newText, cursorPos)
            return
        }

        // Handle replacement (same length but different content)
        if (newText.length == oldText.length) {
            var shouldBlock = false
            for (i in oldText.indices) {
                if (oldText[i] != newText[i]) {
                    val oldChar = oldText[i]
                    val newChar = newText[i]
                    if (oldChar == '\n' && newChar.isLetter()) {
                        val charBefore = if (i > 0) oldText[i - 1] else ' '
                        val charAfter = if (i < oldText.length - 1) oldText[i + 1] else ' '
                        if (newChar == charBefore || newChar == charAfter) {
                            shouldBlock = true
                            break
                        }
                    }
                }
            }
            if (shouldBlock) {
                val safeCursor = cursorPos.coerceIn(0, oldText.length)
                textFieldValue = TextFieldValue(oldText, TextRange(safeCursor))
                return
            }
            setTextWithUndo(newText, cursorPos)
            return
        }

        // Fallback
        if (shouldSaveToUndo) {
            setTextWithUndo(newText, cursorPos)
        } else {
            textFieldValue = newValue
        }
    }

    // In AddSentenceTextEditor - add this helper function
    fun saveCurrentStateIfChanged() {
        val currentText = textFieldValue.text
        val currentCursor = textFieldValue.selection.start
        if (currentText != undoManager.getCurrentText()) {
            undoManager.saveState(currentText, currentCursor)
        }
    }


    fun applyFormat(text: String, cursorPos: Int) {
        val currentText = textFieldValue.text
        val selectionStart = textFieldValue.selection.start
        val selectionEnd = textFieldValue.selection.end

        if (text != currentText) {
            val endPosition = if (selectionStart == selectionEnd) {
                var end = selectionStart
                while (end < currentText.length && currentText[end].isLetterOrDigit()) {
                    end++
                }
                end
            } else {
                selectionEnd
            }

            // UNDO: cursor at the end of the word/selection (no tags)
            undoManager.saveState(currentText, endPosition)

            // REDO: cursor at the position after the closing tag (already calculated by toggle function)
            undoManager.saveState(text, cursorPos)

            textFieldValue = TextFieldValue(text, TextRange(cursorPos))
            updateUndoRedoState()
        }
    }


    // ============ SCROLLING ============
    LaunchedEffect(isPreview) {
        delay(50)
        scrollState.scrollTo(savedScrollPosition)
    }

    LaunchedEffect(
        textFieldValue,
        containerHeight,
        contentHeight,
        textLayoutResult,
        isPreview
    ) {
        if (isPreview || selectionActive) return@LaunchedEffect

        val layout = textLayoutResult ?: return@LaunchedEffect
        val containerH = containerHeight.toFloat()
        if (containerH <= 0f) return@LaunchedEffect

        scrollUpdateJob?.cancel()
        scrollUpdateJob = coroutineScope.launch {
            delay(20)
            try {
                val maxOffset = textFieldValue.text.length
                val cursorOffset = textFieldValue.selection.end.coerceIn(0, maxOffset)
                val cursorRect = layout.getCursorRect(cursorOffset)

                val maxScroll = (contentHeight - containerHeight).coerceAtLeast(0).toFloat()
                if (maxScroll <= 0f) return@launch

                val margin = containerH * 0.15f
                val scrollY = scrollState.value.toFloat()
                val visibleTop = scrollY
                val visibleBottom = scrollY + containerH

                val targetScroll = when {
                    cursorRect.bottom > visibleBottom - margin -> {
                        (cursorRect.bottom - containerH + margin)
                            .coerceAtLeast(0f)
                            .coerceAtMost(maxScroll)
                            .toInt()
                    }

                    cursorRect.top < visibleTop + margin -> {
                        (cursorRect.top - margin)
                            .coerceAtLeast(0f)
                            .coerceAtMost(maxScroll)
                            .toInt()
                    }

                    else -> null
                }

                targetScroll?.let { newScroll ->
                    val currentScroll = scrollState.value
                    val distance = abs(currentScroll - newScroll)

                    if (distance > 1) {
                        val duration = when {
                            distance > 200 -> 120
                            distance > 100 -> 80
                            distance > 50 -> 50
                            else -> 35
                        }

                        scrollState.animateScrollTo(
                            newScroll,
                            animationSpec = tween(
                                durationMillis = duration,
                                easing = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1.0f)
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                // Silent catch
            }
        }
    }

    val context = LocalContext.current
    // camera
    var showCamera by rememberSaveable { mutableStateOf(false) }


    LaunchedEffect(Unit){
        delay(60)
        showCamera = WidgetLaunchPrefs.getInitCamera(context) && isWidget
    }


        if (showCamera) {

            FullScreenDialog(
                onDismissRequest = { showCamera = false },
                bgColor = colorScheme.surfaceDim,
                content = {
                    CameraTextRecognitionScreen(
                        onDismiss = { showCamera = false },
                    )
                }
            )


        }



    // ============ UI ============
    Dialog(
        onDismissRequest = { onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window

        LaunchedEffect(window) {
            window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
            window?.setGravity(Gravity.BOTTOM)
            window?.setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colorScheme.scrim.copy(alpha = 0.4f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { onDismiss() }
                )
                .imePadding()
        ) {

            if (showCamera) {
                Box(Modifier
                    .fillMaxSize()
                    .background(colorScheme.surfaceDim)
                    .zIndex(1f))
            }

            Column(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    // Top Bar Card
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        shape = CircleShape,
                        colors = CardDefaults.cardColors(containerColor = colorScheme.surfaceDim),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            IconButton(
                                onClick = { onDismiss() },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    Icons.Default.ArrowBackIosNew,
                                    "Back",
                                    tint = colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            Text(
                                modifier = Modifier
                                    .padding(start = 10.dp)
                                    .clickable(
                                        indication = null,
                                        interactionSource = remember { MutableInteractionSource() }
                                    ) { onDismiss() },
                                text = titleText,
                                style = MaterialTheme.typography.displayMedium,
                                fontSize = 16.sp,
                                color = colorScheme.onBackground.copy(alpha = 0.73f)
                            )

                            Spacer(Modifier.weight(1f))
                            TextButton(
                                onClick = { togglePreview() },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                AnimatedContent(
                                    targetState = isPreview,
                                    transitionSpec = { fadeIn() togetherWith fadeOut() }
                                ) { preview ->
                                    Text(
                                        text = if (preview) "preview" else "edit",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }
                            }


                            // Camera button
                            val haptic = LocalHapticFeedback.current
                            Box(
                                modifier = Modifier
                                    .padding(start = 6.dp, end = 11.dp)
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .combinedClickable(
                                        onClick = { showCamera = true },
                                        onLongClick = {

                                            haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                                            val newValue = !WidgetLaunchPrefs.getInitCamera(context)
                                            WidgetLaunchPrefs.setInitCamera(context, newValue)
                                            Toast.makeText(
                                                context,
                                                if (newValue) "camera mode" else "camera mode canceled",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.PhotoCamera,
                                    "Camera",
                                    tint = colorScheme.onSurfaceVariant.copy(0.58f),
                                    modifier = Modifier.size(17.5.dp)
                                )
                            }

                        }
                    }

                    // TextBox/Preview Container
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 1.dp, horizontal = 10.dp)
                            .weight(1f),
                        shape = RoundedCornerShape(28.dp),
                        colors = CardDefaults.cardColors(containerColor = colorScheme.surfaceDim),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                    ) {
                        var showZoomIndicator by remember { mutableStateOf(false) }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(colorScheme.surfaceDim)
                                .padding(14.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .pointerInput(Unit) {
                                    var zoomJob: Job? = null
                                    awaitPointerEventScope {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val pressedChanges = event.changes.filter { it.pressed }

                                            if (pressedChanges.size >= 2) {
                                                val zoom = event.calculateZoom()
                                                if (zoom != 1f) {
                                                    handleZoom(zoom)
                                                    zoomJob?.cancel()
                                                    showZoomIndicator = true
                                                    zoomJob = coroutineScope.launch {
                                                        delay(4500)
                                                        showZoomIndicator = false
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                .onGloballyPositioned { coordinates ->
                                    containerHeight = coordinates.size.height
                                }
                        ) {
                            if (isPreview) {
                                val previewString = buildPreviewAnnotatedString(
                                    text = textFieldValue.text,
                                    revealedSpoilers = revealedSpoilers,
                                    colorScheme = colorScheme,
                                    currentTextSize = textSize
                                )

                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(scrollState)
                                ) {
                                    ClickableText(
                                        text = previewString,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(top = 4.dp),
                                        style = TextStyle(
                                            fontSize = textSize.sp,
                                            color = colorScheme.onSurface.copy(0.88f),
                                            fontWeight = FontWeight.W400,
                                            lineHeight = lineHeightSize.sp
                                        ),
                                        onClick = { offset ->
                                            previewString
                                                .getStringAnnotations("spoiler", offset, offset)
                                                .firstOrNull()?.let { annotation ->
                                                    val index =
                                                        annotation.item.toIntOrNull() ?: return@let
                                                    if (index in revealedSpoilers)
                                                        revealedSpoilers.remove(index)
                                                    else
                                                        revealedSpoilers.add(index)
                                                }
                                        }
                                    )
                                    Spacer(Modifier.weight(1f))
                                    Spacer(Modifier.height(14.dp))

                                    TagsRow(
                                        modifier = Modifier.padding(start = 2.dp, end = 1.dp),
                                        selectedTags = selectedTags,
                                        tagChipModifier = tagChipModifier,
                                        tagChipColor = tagChipColor,
                                        textColor = textColor,
                                        onOpenTagManagementDialog = onOpenTagManagementDialog,
                                        colorScheme = colorScheme
                                    )
                                }

                            } else {
                                // ✅ EDIT MODE
                                BasicTextField(
                                    value = textFieldValue,
                                    onValueChange = { onTextChange(it) },
                                    onTextLayout = { layoutResult ->
                                        textLayoutResult = layoutResult
                                    },
                                    keyboardOptions = KeyboardOptions(
                                        autoCorrect = false,
                                        keyboardType = KeyboardType.Text,
                                        imeAction = ImeAction.Default
                                    ),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(scrollState)
                                        .focusRequester(focusRequester)
                                        .onGloballyPositioned { coordinates ->
                                            contentHeight = coordinates.size.height
                                        },
                                    textStyle = TextStyle(
                                        fontSize = textSize.sp,
                                        color = colorScheme.onSurface.copy(0.88f),
                                        fontWeight = FontWeight.W400,
                                        lineHeight = lineHeightSize.sp
                                    ),
                                    cursorBrush = SolidColor(colorScheme.primary),
                                    decorationBox = { innerTextField ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(top = 4.dp, start = 2.dp, end = 1.dp)
                                        ) {
                                            innerTextField()
                                            Divider(
                                                color = colorScheme.onSurfaceVariant.copy(0.4f),
                                                thickness = 1.dp,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 4.dp)
                                            )
                                            Spacer(Modifier.weight(1f))
                                            Spacer(Modifier.height(5.dp))

                                            TagsRow(
                                                selectedTags = selectedTags,
                                                tagChipModifier = tagChipModifier,
                                                tagChipColor = tagChipColor,
                                                textColor = textColor,
                                                onOpenTagManagementDialog = onOpenTagManagementDialog,
                                                colorScheme = colorScheme
                                            )
                                        }
                                    }
                                )
                            }

                            // Zoom indicator
                            androidx.compose.animation.AnimatedVisibility(
                                visible = showZoomIndicator,
                                modifier = Modifier.align(Alignment.TopEnd),
                                enter = fadeIn(),
                                exit = fadeOut()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                        .background(
                                            colorScheme.scrim.copy(alpha = 0.25f),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .padding(horizontal = 7.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "${((textSize / 16f) * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurface.copy(alpha = 0.8f),
                                        modifier = Modifier.padding(end = 6.dp)
                                    )
                                    IconButton(
                                        onClick = {
                                            textSize = 16f
                                            lineHeightSize = 19f
                                            showZoomIndicator = false
                                        },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.ZoomOutMap,
                                            "Reset zoom",
                                            tint = colorScheme.onSurface.copy(alpha = 0.7f),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    fun clearUndoManager() {
                        undoManager.clear()
                        undoRedoVersion++ // Force recomposition of canUndo/canRedo
                    }

// And update the SwipeableBottomToolbar call:
                    SwipeableBottomToolbar(
                        textFieldValue = textFieldValue,
                        applyFormat = ::applyFormat,
                        canUndo = canUndo,
                        canRedo = canRedo,
                        applyUndo = ::applyUndo,
                        applyRedo = ::applyRedo,
                        colorScheme = colorScheme,
                        onNavigate = { direction ->
                            // ✅ Save: Navigate, clear undo/redo, reset text, exit preview, restore focus
                            onNavigate(direction, textFieldValue.text)
                            clearUndoManager() // ✅ Clear undo/redo history
                            textFieldValue = TextFieldValue(
                                undoManager.getCurrentText(),
                                TextRange(undoManager.getCurrentCursor())
                            )
                            isPreview = false

                            if (direction == NavigationDirection.FORWARD && isWidget && WidgetLaunchPrefs.getInitCamera(
                                    context
                                )
                            ) showCamera = true
                            else if (direction == NavigationDirection.FORWARD) focusRequester.requestFocus()


                        },
                        shouldSave = ::shouldSave,
                        saveButtonText = "save card",
                        modifier = Modifier,
                        onClear = {
                            textFieldValue = TextFieldValue("", TextRange(0))
                            isPreview = false
                            focusRequester.requestFocus()
                        },
                        onCancel = {
                            isPreview = false
                            focusRequester.requestFocus()
                        },
                        textFieldFocusRequester = focusRequester,
                        onDismiss = {
                            onDismiss()
                        },
                        isCameraMode = isWidget
                    )
                }


            }


            val keyboardController = LocalSoftwareKeyboardController.current

            LaunchedEffect(showCamera) {
                if (showCamera) {
                    keyboardController?.hide()
                } else {
                    delay(50)
                    focusRequester.requestFocus() // ✅ Switch BACK to main
                    keyboardController?.show()

                }
            }


        }
    }


}


@Composable
fun FullScreenDialog(
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit,
    bgColor: Color = Color.Black
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        dialogWindow?.setDimAmount(0f)

        // ✅ Keep the camera dialog above everything
        LaunchedEffect(dialogWindow) {
            dialogWindow?.setGravity(Gravity.CENTER)
            dialogWindow?.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN)
            // Force it to the top of the window stack
            dialogWindow?.decorView?.post {
                dialogWindow.decorView.bringToFront()
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(bgColor)
        ) {
            content()
        }
    }
}