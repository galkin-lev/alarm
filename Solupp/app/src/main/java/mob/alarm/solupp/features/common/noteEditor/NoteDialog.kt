package mob.alarm.solupp.features.common.noteEditor

import android.annotation.SuppressLint
import android.os.Build
import android.text.method.Touch
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.InputConnection
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import mob.alarm.solupp.core.ui.theme.model.ThemeMode
import mob.alarm.solupp.features.card_vault.card_vault_textEditor.TextEditorTagChip
import mob.alarm.solupp.features.card_vault.data.Tag
import kotlin.math.abs


fun extractLeadingSpaces(line: String): String {
    val spaces = StringBuilder()
    for (char in line) {
        if (char == ' ') spaces.append(char)
        else break
    }
    return spaces.toString()
}

fun isBulletLine(line: String): Boolean {
    return line.trimStart().startsWith("• ")
}

fun getBulletPrefix(line: String): String? {
    val spaces = extractLeadingSpaces(line)
    val rest = line.substring(spaces.length)
    return if (rest.startsWith("• ")) {
        spaces + "• "
    } else null
}

fun removeBulletPrefix(text: String, cursor: Int): Pair<String, Int>? {
    val lineStart = text.lastIndexOf('\n', cursor - 1) + 1
    val lineEnd = text.indexOf('\n', cursor).let { if (it == -1) text.length else it }
    val currentLine = text.substring(lineStart, lineEnd)

    val bulletPrefix = getBulletPrefix(currentLine)
    if (bulletPrefix != null && cursor >= lineStart + bulletPrefix.length) {
        if (cursor == lineStart + bulletPrefix.length) {
            val newText =
                text.substring(0, lineStart) + text.substring(lineStart + bulletPrefix.length)
            return Pair(newText, lineStart)
        }
    }
    return null
}

fun findWordAtCursor(text: String, cursor: Int): Pair<Int, Int>? {
    if (cursor <= 0 || cursor > text.length) return null
    var start = cursor - 1
    while (start > 0 && !text[start - 1].isWhitespace()) start--
    var end = cursor
    while (end < text.length && !text[end].isWhitespace()) end++
    if (start >= end) return null
    return start to end
}

fun findMarkdownInRange(
    text: String,
    rangeStart: Int,
    rangeEnd: Int,
    open: String,
    close: String
): Pair<Int, Int>? {
    // Safety checks
    if (rangeStart < 0 || rangeEnd > text.length || rangeStart >= rangeEnd) {
        return null
    }

    var start = rangeStart
    var end = rangeEnd

    // Expand to include surrounding whitespace
    while (start > 0 && text[start - 1] == ' ') start--
    while (end < text.length && text[end] == ' ') end++

    val spacePrefix = text.substring(start, rangeStart).takeWhile { it == ' ' }.length
    val spaceSuffix = text.substring(rangeEnd, end).takeWhile { it == ' ' }.length

    val innerStart = start + spacePrefix
    val innerEnd = end - spaceSuffix

    // Safety check for inner bounds
    if (innerStart < 0 || innerEnd > text.length || innerStart >= innerEnd) {
        return null
    }

    val innerText = text.substring(innerStart, innerEnd)

    // Check if the inner text has the tags at the very beginning and end
    if (innerText.startsWith(open) && innerText.endsWith(close)) {
        return Pair(innerStart, innerEnd)
    }

    // Check if the original text contains the tags
    val originalText = text.substring(rangeStart, rangeEnd)
    val openIndex = originalText.indexOf(open)
    val closeIndex = originalText.lastIndexOf(close)

    if (openIndex != -1 && closeIndex != -1 && openIndex < closeIndex) {
        val markStart = rangeStart + openIndex
        val markEnd = rangeStart + closeIndex + close.length
        if (markStart >= 0 && markEnd <= text.length && markStart < markEnd) {
            return Pair(markStart, markEnd)
        }
    }

    return null
}


data class DocumentationInfo(
    val error: String? = null,           // null if no error
    val documentation: String            // Always present (math or card retype doc)
)

@SuppressLint("SuspiciousIndentation")
@Composable
fun NoteDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    initialText: String = "",
    dialogueTopBarText: String = "Card",
    documentationInfo: DocumentationInfo? = null  // null = no preview mode
) {
    val colorScheme = MaterialTheme.colorScheme
    val undoManager = remember {
        WordUndoManager().also {
            if (initialText.isNotEmpty()) it.saveState(initialText)
        }
    }

    var textFieldValue by remember { mutableStateOf(TextFieldValue(initialText)) }
    var isPreview by remember { mutableStateOf(false) }
    val revealedSpoilers = remember { mutableStateListOf<Int>() }
    val scrollState = rememberScrollState()


    var savedScrollPosition by remember { mutableStateOf(0) }
    val focusRequester = remember { FocusRequester() }

    var undoRedoVersion by remember { mutableStateOf(0) }
    val canUndo = remember(undoRedoVersion) { undoManager.canUndo }
    val canRedo = remember(undoRedoVersion) { undoManager.canRedo }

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

    fun handleZoom(zoomChange: Float) {
        val newSize = textSize * zoomChange
        textSize = newSize.coerceIn(minTextSize, maxTextSize)
        lineHeightSize = (textSize * 1.1875f).coerceIn(10f, 57f)
    }

    fun updateUndoRedoState() {
        undoRedoVersion++
    }

    fun togglePreview() {
        savedScrollPosition = scrollState.value
        isPreview = !isPreview
    }

    fun setText(text: String, cursorPos: Int = text.length) {
        textFieldValue = TextFieldValue(text, TextRange(cursorPos))
        updateUndoRedoState()
    }

    fun setTextWithUndo(text: String, cursorPos: Int = text.length) {
        textFieldValue = TextFieldValue(text, TextRange(cursorPos))
        undoManager.saveState(text, cursorPos)
        updateUndoRedoState()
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

    fun applyUndoToNewline() {
        undoManager.saveCurrentStateWithoutTruncating(
            textFieldValue.text,
            textFieldValue.selection.start
        )
        val state = undoManager.undoToLastNewline()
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

    fun onTextChange(newValue: TextFieldValue) {
        val oldText = textFieldValue.text
        val newText = newValue.text
        val cursorPos = newValue.selection.start

        if (newText == oldText) {
            textFieldValue = newValue
            return
        }

        // Check if we should save to undo buffer
        val shouldSaveToUndo = when {
            // If text was deleted (backspace/delete)
            newText.length < oldText.length -> true

            // If text was pasted (large change)
            newText.length > oldText.length + 1 -> true

            // If a space or newline was inserted
            newText.length > oldText.length -> {
                val insertedChar = newText[cursorPos - 1]
                insertedChar == ' ' || insertedChar == '\n'
            }

            // Default - don't save to undo
            else -> false
        }

        // Handle bullet list auto-completion first (before undo save)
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
                        // Save the state with cursor BEFORE the newline for undo
                        undoManager.saveState(oldText, insertionPoint)
                        // Then set the new state with cursor after the newline
                        setTextWithUndo(result, newCursor)
                        return
                    }
                    val correctCursor = insertionPoint + 1
                    // Save the state with cursor BEFORE the newline for undo
                    undoManager.saveState(oldText, insertionPoint)
                    // Then set the new state with cursor after the newline
                    setTextWithUndo(newText, correctCursor)
                    return
                }
                if (insertedChar == ' ' && cursorPos == newText.length) {
                    // Save to undo for space
                    if (shouldSaveToUndo) {
                        setTextWithUndo(newText, cursorPos)
                    } else {
                        setText(newText, cursorPos)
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

            // Check if deleting whole word (with whitespace)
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
                    // Save to undo for whole word deletion
                    setTextWithUndo(newText, cursorPos)
                    return
                }
            }

            // For single character deletion, don't save to undo
            if (!shouldSaveToUndo) {
                setText(newText, cursorPos)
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
                updateUndoRedoState()
                return
            }

            // Save to undo for replacements
            setTextWithUndo(newText, cursorPos)
            return
        }

        // Fallback
        if (shouldSaveToUndo) {
            setTextWithUndo(newText, cursorPos)
        } else {
            setText(newText, cursorPos)
        }
    }

    fun handleBackAction() {
        val selection = textFieldValue.selection
        if (selection.start != selection.end) {
            textFieldValue = textFieldValue.copy(
                selection = TextRange(selection.end)
            )
        } else {
            onDismiss()
        }
    }

    LaunchedEffect(isPreview) {
        delay(50)
        scrollState.scrollTo(savedScrollPosition)
    }
    val keyboardController = LocalSoftwareKeyboardController.current

    var inputConnection: InputConnection? = null
//    val focusManager = LocalFocusManager.current


    LaunchedEffect(
        textFieldValue,
        containerHeight,
        contentHeight,
        textLayoutResult,
        isPreview
    ) {
        if (isPreview || selectionActive) {
            return@LaunchedEffect
        }

        val layout = textLayoutResult ?: return@LaunchedEffect
        val containerH = containerHeight.toFloat()
        if (containerH <= 0f) return@LaunchedEffect

        scrollUpdateJob?.cancel()
        scrollUpdateJob = coroutineScope.launch {
            delay(20)

            try {
                val maxOffset = layout.layoutInput.text.length
                val cursorOffset = textFieldValue.selection.end.coerceIn(0, maxOffset)
                val cursorRect = layout.getCursorRect(cursorOffset)

                val maxScroll = (contentHeight - containerHeight).coerceAtLeast(0).toFloat()
                if (maxScroll <= 0f) return@launch

                val margin = containerH * 0.15f
                val scrollY = scrollState.value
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
                                easing = CubicBezierEasing(
                                    0.25f,
                                    0.1f,
                                    0.25f,
                                    1.0f
                                )
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                // Silent catch
            }
        }
    }


    Dialog(
        onDismissRequest = onDismiss,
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
                    onClick = onDismiss
                )
                .imePadding()
        ) {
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
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { handleBackAction() },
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
                                text = dialogueTopBarText,
                                style = MaterialTheme.typography.displayMedium,
                                fontSize = 16.sp,
                                color = colorScheme.onBackground.copy(alpha = 0.73f)
                            )

                            Spacer(Modifier.weight(1f))

                            TextButton(
                                onClick = {
                                    onSave(textFieldValue.text)

                                    onDismiss()
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    "save",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colorScheme.primary
                                )
                            }
                            if (documentationInfo == null) {

                                TextButton(
                                    onClick = { togglePreview() },
                                    contentPadding = PaddingValues(
                                        horizontal = 12.dp,
                                        vertical = 4.dp
                                    )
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

                                                    // Cancel any existing job
                                                    zoomJob?.cancel()

                                                    // Show indicator immediately
                                                    showZoomIndicator = true

                                                    // Create new job with delay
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
                            if (isPreview && documentationInfo == null) {
                                val previewString = buildPreviewAnnotatedString(
                                    text = textFieldValue.text,
                                    revealedSpoilers = revealedSpoilers,
                                    colorScheme = colorScheme,
                                    currentTextSize = textSize
                                )

                                BasicTextField(
                                    value = textFieldValue,
                                    onValueChange = { onTextChange(it) },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(scrollState),
                                    enabled = false,
                                    readOnly = true,
                                    keyboardOptions = KeyboardOptions(
                                        autoCorrect = false,
                                        keyboardType = KeyboardType.Text,
                                        imeAction = ImeAction.Default
                                    ),
                                    textStyle = TextStyle(
                                        fontSize = textSize.sp,
                                        color = Color.Transparent,
                                        fontWeight = FontWeight.W400,
                                        lineHeight = lineHeightSize.sp
                                    ),
                                    cursorBrush = SolidColor(Color.Transparent),
                                    decorationBox = { innerTextField ->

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
                                                    .getStringAnnotations(
                                                        "spoiler",
                                                        offset,
                                                        offset
                                                    )
                                                    .firstOrNull()?.let { annotation ->
                                                        val index =
                                                            annotation.item.toIntOrNull()
                                                                ?: return@let
                                                        if (index in revealedSpoilers)
                                                            revealedSpoilers.remove(index)
                                                        else
                                                            revealedSpoilers.add(index)
                                                    }
                                            }
                                        )


                                    })

                            } else {
                                // EDIT MODE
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

                                            if (documentationInfo == null) {
                                                Divider(
                                                    color = colorScheme.onSurfaceVariant.copy(0.4f),
                                                    thickness = 1.dp,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(vertical = 4.dp)
                                                )
                                            } else {
                                                // Error block
                                                if (documentationInfo.error != null) {

                                                    Text(
                                                        text = "\n\n${documentationInfo.error}",
                                                        color = colorScheme.error.copy(0.6f),
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        modifier = Modifier.padding(bottom = 4.dp)
                                                    )

                                                }

                                                Text(
                                                    text = documentationInfo.documentation,
                                                    color = colorScheme.onSurface.copy(0.6f),
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    modifier = Modifier.padding(bottom = 4.dp)
                                                )
                                            }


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


                    NoteEditorBottomToolbar(
                        textFieldValue = textFieldValue,
                        applyFormat = ::applyFormat,
                        canUndo = canUndo,
                        canRedo = canRedo,
                        applyUndo = ::applyUndo,
                        applyRedo = ::applyRedo,
                        colorScheme = colorScheme,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 9.dp, end = 9.dp, top = 4.dp, bottom = 4.dp)
                    )

//                    Card(
//                        modifier = Modifier
//                            .fillMaxWidth()
//                            .padding(start = 9.dp, end = 9.dp, top = 4.dp, bottom = 4.dp),
//                        shape = CircleShape,
//                        colors = CardDefaults.cardColors(containerColor = colorScheme.surfaceDim)
//                    ) {
//
//                        Row(
//                            modifier = Modifier
//                                .fillMaxWidth()
//                                .padding(
//                                    start = 8.5.dp,
//                                    end = 18.6.dp,
//                                    top = 4.dp,
//                                    bottom = 4.dp
//                                ),
//                            verticalAlignment = Alignment.CenterVertically,
//                            horizontalArrangement = Arrangement.SpaceBetween
//                        ) {
//                            Box(
//                                modifier = Modifier
//                                    .clip(CircleShape)
//                                    .border(1.dp, colorScheme.outlineVariant, CircleShape)
//                                    .padding(4.dp)
//                            ) {
//                                Row(
//                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
//                                    verticalAlignment = Alignment.CenterVertically
//                                ) {
//                                    // Bold Button
//                                    IconButton(
//                                        onClick = {
//                                            toggleMarkdown(textFieldValue) { newValue ->
//                                                applyFormat(newValue.text, newValue.selection.start)
//                                            }
//                                        },
//                                        modifier = Modifier.size(36.dp)
//                                    ) {
//                                        Icon(
//                                            Icons.Default.FormatBold, "Bold",
//                                            tint = colorScheme.onSurfaceVariant,
//                                            modifier = Modifier.size(20.dp)
//                                        )
//                                    }
//
//                                    Box(
//                                        modifier = Modifier
//                                            .width(1.dp)
//                                            .height(24.dp)
//                                            .background(colorScheme.outlineVariant)
//                                    )
//
//                                    // Decoration Apply Button (Underline/Strikethrough)
//                                    val items = listOf(0, 1) // 0=underline, 1=strikethrough
//                                    var currentIndex by remember { mutableStateOf(0) }
//                                    var dragOffset by remember { mutableFloatStateOf(0f) }
//                                    val colorScheme = MaterialTheme.colorScheme
//                                    val density = LocalDensity.current
//                                    val iconSizePx = with(density) { 36.dp.toPx() }
//
//                                    IconButton(
//                                        onClick = {
//                                            val currentMode = items[currentIndex]
//                                            when (currentMode) {
//                                                0 -> toggleUnderline(textFieldValue) { newValue ->
//                                                    applyFormat(
//                                                        newValue.text,
//                                                        newValue.selection.start
//                                                    )
//                                                }
//
//                                                1 -> toggleStrikethrough(textFieldValue) { newValue ->
//                                                    applyFormat(
//                                                        newValue.text,
//                                                        newValue.selection.start
//                                                    )
//                                                }
//                                            }
//                                        },
//                                        modifier = Modifier.size(36.dp)
//                                    ) {
//                                        Box(
//                                            modifier = Modifier
//                                                .fillMaxSize()
//                                                .clipToBounds()
//                                                .pointerInput(Unit) {
//                                                    detectDragGestures(
//                                                        onDragStart = { dragOffset = 0f },
//                                                        onDrag = { change, dragAmount ->
//                                                            change.consume()
//                                                            // Only track vertical movement
//                                                            dragOffset =
//                                                                (dragOffset + dragAmount.y).coerceIn(
//                                                                    -iconSizePx,
//                                                                    iconSizePx
//                                                                )
//                                                        },
//                                                        onDragEnd = {
//                                                            if (dragOffset > iconSizePx * 0.3f) {
//                                                                currentIndex =
//                                                                    (currentIndex + 1).mod(
//                                                                        items.size
//                                                                    )
//                                                            } else if (dragOffset < -iconSizePx * 0.3f) {
//                                                                currentIndex =
//                                                                    (currentIndex - 1).mod(
//                                                                        items.size
//                                                                    )
//                                                            }
//                                                            dragOffset = 0f
//                                                        },
//                                                        onDragCancel = { dragOffset = 0f }
//                                                    )
//                                                }
//                                        ) {
//                                            // Previous icon (from top)
//                                            val prevIndex =
//                                                (currentIndex - 1).mod(items.size)
//                                            Icon(
//                                                if (items[prevIndex] == 0) Icons.Default.FormatUnderlined
//                                                else Icons.Default.FormatStrikethrough,
//                                                if (items[prevIndex] == 0) "Apply Underline" else "Apply Strikethrough",
//                                                tint = colorScheme.onSurfaceVariant.copy(
//                                                    alpha = 0.5f
//                                                ),
//                                                modifier = Modifier
//                                                    .size(20.dp)
//                                                    .offset {
//                                                        IntOffset(
//                                                            0,
//                                                            (dragOffset - iconSizePx).toInt()
//                                                        )
//                                                    }
//                                                    .align(Alignment.Center)
//                                            )
//
//                                            // Current icon
//                                            Icon(
//                                                if (items[currentIndex] == 0) Icons.Default.FormatUnderlined
//                                                else Icons.Default.FormatStrikethrough,
//                                                if (items[currentIndex] == 0) "Apply Underline" else "Apply Strikethrough",
//                                                tint = colorScheme.onSurfaceVariant,
//                                                modifier = Modifier
//                                                    .size(20.dp)
//                                                    .offset {
//                                                        IntOffset(
//                                                            0,
//                                                            dragOffset.toInt()
//                                                        )
//                                                    }
//                                                    .align(Alignment.Center)
//                                            )
//
//                                            // Next icon (from bottom)
//                                            val nextIndex =
//                                                (currentIndex + 1).mod(items.size)
//                                            Icon(
//                                                if (items[nextIndex] == 0) Icons.Default.FormatUnderlined
//                                                else Icons.Default.FormatStrikethrough,
//                                                if (items[nextIndex] == 0) "Apply Underline" else "Apply Strikethrough",
//                                                tint = colorScheme.onSurfaceVariant.copy(
//                                                    alpha = 0.5f
//                                                ),
//                                                modifier = Modifier
//                                                    .size(20.dp)
//                                                    .offset {
//                                                        IntOffset(
//                                                            0,
//                                                            (dragOffset + iconSizePx).toInt()
//                                                        )
//                                                    }
//                                                    .align(Alignment.Center)
//                                            )
//                                        }
//                                    }
//
//                                    Box(
//                                        modifier = Modifier
//                                            .width(1.dp)
//                                            .height(24.dp)
//                                            .background(colorScheme.outlineVariant)
//                                    )
//
//                                    // Big Button
//                                    IconButton(
//                                        onClick = {
//                                            toggleBig(textFieldValue) { newValue ->
//                                                applyFormat(newValue.text, newValue.selection.start)
//                                            }
//                                        },
//                                        modifier = Modifier.size(36.dp)
//                                    ) {
//                                        Icon(
//                                            Icons.Default.TextIncrease, "Big",
//                                            tint = colorScheme.onSurfaceVariant,
//                                            modifier = Modifier.size(20.dp)
//                                        )
//                                    }
//
//                                    Box(
//                                        modifier = Modifier
//                                            .width(1.dp)
//                                            .height(24.dp)
//                                            .background(colorScheme.outlineVariant)
//                                    )
//
//                                    // Small Button
//                                    IconButton(
//                                        onClick = {
//                                            toggleSmall(textFieldValue) { newValue ->
//                                                applyFormat(newValue.text, newValue.selection.start)
//                                            }
//                                        },
//                                        modifier = Modifier.size(36.dp)
//                                    ) {
//                                        Icon(
//                                            Icons.Default.TextDecrease, "Small",
//                                            tint = colorScheme.onSurfaceVariant,
//                                            modifier = Modifier.size(20.dp)
//                                        )
//                                    }
//
//                                    Box(
//                                        modifier = Modifier
//                                            .width(1.dp)
//                                            .height(24.dp)
//                                            .background(colorScheme.outlineVariant)
//                                    )
//
//                                    // Spoiler Button
//                                    IconButton(
//                                        onClick = {
//                                            toggleSpoiler(textFieldValue) { newValue ->
//                                                applyFormat(newValue.text, newValue.selection.start)
//                                            }
//                                        },
//                                        modifier = Modifier.size(36.dp)
//                                    ) {
//                                        Icon(
//                                            Icons.Default.VisibilityOff, "Spoiler",
//                                            tint = colorScheme.onSurfaceVariant,
//                                            modifier = Modifier.size(20.dp)
//                                        )
//                                    }
//                                }
//                            }
//
//                            Spacer(modifier = Modifier.width(8.dp))
//
//                            // Bullet Button
//                            Box(
//                                modifier = Modifier.size(36.dp).clip(CircleShape).clickable(){
//                                    val text = textFieldValue.text
//                                    val cursor = textFieldValue.selection.start
//                                    val atLineStart =
//                                        cursor == 0 || (cursor > 0 && text[cursor - 1] == '\n')
//                                    val prefix = if (atLineStart) "" else "\n"
//                                    val newText =
//                                        text.substring(
//                                            0,
//                                            cursor
//                                        ) + prefix + "• " + text.substring(
//                                            cursor
//                                        )
//                                    val newCursor = cursor + prefix.length + 2
//                                    applyFormat(newText, newCursor)
//                                },
//                                contentAlignment = Alignment.Center,
//
//                                ) {
//                                Icon(
//                                    Icons.Default.FormatListBulleted,
//                                    "Bullet",
//                                    tint = colorScheme.onSurfaceVariant,
//                                    modifier = Modifier.size(20.dp)
//                                )
//                            }
//
//                            Spacer(modifier = Modifier.weight(1f))
//
//                            Row(
//                                horizontalArrangement = Arrangement.End,
//                                verticalAlignment = Alignment.CenterVertically
//                            ) {
//                                // Undo Button with combined click and hold
//                                var undoHoldJob by remember { mutableStateOf<Job?>(null) }
//                                var isUndoHolding by remember { mutableStateOf(false) }
//                                var isPressed by remember { mutableStateOf(false) }
//
//                                Box(
//                                    modifier = Modifier
//                                        .size(35.dp)
//                                        .pointerInput(Unit) {
//                                            detectTapGestures(
//                                                onPress = { offset ->
//                                                    isPressed = true
//                                                    isUndoHolding = false
//
//                                                    // Start hold timer
//                                                    val holdJob = coroutineScope.launch {
//                                                        delay(340) // Long press delay
//                                                        if (isActive) {
//                                                            isUndoHolding = true
//                                                            // Start auto-undo loop while holding
//                                                            while (isActive && canUndo) {
//                                                                applyUndo()
//                                                                delay(125)
//                                                            }
//                                                        }
//                                                    }
//
//                                                    // Wait for finger release
//                                                    try {
//                                                        awaitRelease()
//                                                    } finally {
//                                                        // Cancel everything on release
//                                                        holdJob.cancel()
//                                                        undoHoldJob?.cancel()
//                                                        undoHoldJob = null
//                                                        isPressed = false
//
//                                                        // Only trigger click if not holding
//                                                        if (!isUndoHolding && canUndo) {
//                                                            applyUndo()
//                                                        }
//
//                                                        isUndoHolding = false
//                                                    }
//                                                }
//                                            )
//                                        }
//                                ) {
//                                    Icon(
//                                        Icons.Default.Undo,
//                                        if (isUndoHolding) "Holding - Auto Undo" else "Undo (hold for auto)",
//                                        tint = if (canUndo) colorScheme.onSurfaceVariant
//                                        else colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
//                                        modifier = Modifier
//                                            .size(20.4.dp)
//                                            .align(Alignment.Center)
//                                    )
//                                }
//
//                                // Redo Button with combined click and hold
//                                var redoHoldJob by remember { mutableStateOf<Job?>(null) }
//                                var isRedoHolding by remember { mutableStateOf(false) }
//                                var isRedoPressed by remember { mutableStateOf(false) }
//
//                                Box(
//                                    modifier = Modifier
//                                        .size(35.dp)
//                                        .pointerInput(Unit) {
//                                            detectTapGestures(
//                                                onPress = { offset ->
//                                                    isRedoPressed = true
//                                                    isRedoHolding = false
//
//                                                    // Start hold timer
//                                                    val holdJob = coroutineScope.launch {
//                                                        delay(340) // Long press delay
//                                                        if (isActive) {
//                                                            isRedoHolding = true
//                                                            // Start auto-redo loop while holding
//                                                            while (isActive && canRedo) {
//                                                                applyRedo()
//                                                                delay(125)
//                                                            }
//                                                        }
//                                                    }
//
//                                                    // Wait for finger release
//                                                    try {
//                                                        awaitRelease()
//                                                    } finally {
//                                                        // Cancel everything on release
//                                                        holdJob.cancel()
//                                                        redoHoldJob?.cancel()
//                                                        redoHoldJob = null
//                                                        isRedoPressed = false
//
//                                                        // Only trigger click if not holding
//                                                        if (!isRedoHolding && canRedo) {
//                                                            applyRedo()
//                                                        }
//
//                                                        isRedoHolding = false
//                                                    }
//                                                }
//                                            )
//                                        }
//                                ) {
//                                    Icon(
//                                        Icons.Default.Redo,
//                                        if (isRedoHolding) "Holding - Auto Redo" else "Redo (hold for auto)",
//                                        tint = if (canRedo) colorScheme.onSurfaceVariant
//                                        else colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
//                                        modifier = Modifier
//                                            .size(20.4.dp)
//                                            .align(Alignment.Center)
//                                    )
//                                }
//                            }
//
//
//                        }
//                    }



                }
            }
        }
    }
}


fun toggleMarkdown(
    currentValue: TextFieldValue,
    onUpdate: (TextFieldValue) -> Unit
) {
    toggleSmartTag(currentValue, "<b>", "</b>", onUpdate)
}

fun toggleSpoiler(
    currentValue: TextFieldValue,
    onUpdate: (TextFieldValue) -> Unit
) {
    toggleSmartTag(currentValue, ">!", "!<", onUpdate)
}

fun toggleSmall(
    currentValue: TextFieldValue,
    onUpdate: (TextFieldValue) -> Unit
) {
    toggleSmartTag(currentValue, "<small>", "</small>", onUpdate)
}

fun toggleUnderline(
    currentValue: TextFieldValue,
    onUpdate: (TextFieldValue) -> Unit
) {
    toggleSmartTag(currentValue, "<u>", "</u>", onUpdate)
}

fun toggleBig(
    currentValue: TextFieldValue,
    onUpdate: (TextFieldValue) -> Unit
) {
    toggleSmartTag(currentValue, "<big>", "</big>", onUpdate)
}

fun toggleStrikethrough(
    currentValue: TextFieldValue,
    onUpdate: (TextFieldValue) -> Unit
) {
    toggleSmartTag(currentValue, "<s>", "</s>", onUpdate)
}

fun toggleSmartTag(
    currentValue: TextFieldValue,
    open: String,
    close: String,
    onUpdate: (TextFieldValue) -> Unit
) {
    val sel = currentValue.selection
    val text = currentValue.text

    if (text.isEmpty()) {
        val newText = open + close
        onUpdate(TextFieldValue(newText, TextRange(open.length)))
        return
    }

    var start = sel.start.coerceIn(0, text.length)
    var end = sel.end.coerceIn(0, text.length)

    if (start == end) {
        val isAtNewLine = start > 0 && text[start - 1] == '\n'
        val isAtEndAfterNewLine =
            start == text.length && text.isNotEmpty() && text.last() == '\n'
        val isAtVeryStart = start == 0 && text.startsWith('\n')

        if (isAtNewLine || isAtEndAfterNewLine || isAtVeryStart) {
            val newText = text.substring(0, start) + open + close + text.substring(start)
            onUpdate(TextFieldValue(newText, TextRange(start + open.length)))
            return
        }

        val lineStart = if (start > 0) text.lastIndexOf('\n', start - 1) + 1 else 0
        val lineEnd = text.indexOf('\n', start).let { if (it == -1) text.length else it }
        val currentLine = text.substring(lineStart, lineEnd)

        if (currentLine.isBlank()) {
            val newText = text.substring(0, start) + open + close + text.substring(start)
            onUpdate(TextFieldValue(newText, TextRange(start + open.length)))
            return
        }

        val wordRange = findWordAtCursor(text, start)
        if (wordRange != null) {
            start = wordRange.first
            end = wordRange.second
        } else {
            val newText = text.substring(0, start) + open + close + text.substring(start)
            onUpdate(TextFieldValue(newText, TextRange(start + open.length)))
            return
        }
    }

    if (start >= end) return

    val textBefore = text.substring(0, start)
    val textAfter = text.substring(end)
    val selectedWord = text.substring(start, end)

    fun countOccurrences(source: String, target: String): Int {
        if (target.isEmpty()) return 0
        var count = 0
        var index = 0
        while (true) {
            index = source.indexOf(target, index)
            if (index == -1) break
            count++
            index += target.length
        }
        return count
    }

    val openCountInSelection = countOccurrences(selectedWord, open)
    val closeCountInSelection = countOccurrences(selectedWord, close)

    val openCountBefore = countOccurrences(textBefore, open)
    val closeCountBefore = countOccurrences(textBefore, close)

    val openCountAfter = countOccurrences(textAfter, open)
    val closeCountAfter = countOccurrences(textAfter, close)

    val hasOrphanCloseBefore = closeCountBefore > openCountBefore
    val hasOrphanOpenAfter = openCountAfter > closeCountAfter

    if (openCountInSelection > 0 && closeCountInSelection == 0) {
        val cleanedSelection = selectedWord.replace(open, "")
        val newSelected = open + cleanedSelection
        val finalText = text.substring(0, start) + newSelected + text.substring(end)
        val newCursor = start + newSelected.length
        onUpdate(TextFieldValue(finalText, TextRange(newCursor)))
        return
    }

    if (closeCountInSelection > 0 && openCountInSelection == 0) {
        val cleanedSelection = selectedWord.replace(close, "")
        val newSelected = cleanedSelection + close
        val finalText = text.substring(0, start) + newSelected + text.substring(end)
        val newCursor = start + newSelected.length
        onUpdate(TextFieldValue(finalText, TextRange(newCursor)))
        return
    }

    if (hasOrphanCloseBefore && openCountInSelection == 0 && closeCountInSelection == 0) {
        val endsWithClose = textBefore.endsWith(close)
        if (endsWithClose) {
            return
        }
    }

    if (hasOrphanOpenAfter && openCountInSelection == 0 && closeCountInSelection == 0) {
        val startsWithOpen = textAfter.startsWith(open)
        if (startsWithOpen) {
            return
        }
    }

    val existingMarkdown = findMarkdownInRange(text, start, end, open, close)

    if (existingMarkdown != null) {
        val (markdownStart, markdownEnd) = existingMarkdown
        if (markdownStart < 0 || markdownEnd > text.length || markdownStart >= markdownEnd) return

        val markedText = text.substring(markdownStart, markdownEnd)
        val cleanedText = markedText
            .removePrefix(open)
            .removeSuffix(close)
            .trim()

        val finalText =
            text.substring(0, markdownStart) + cleanedText + text.substring(markdownEnd)

        val newCursor = markdownStart + cleanedText.length
        onUpdate(TextFieldValue(finalText, TextRange(newCursor)))
    } else {
        val containsOpen = selectedWord.contains(open)
        val containsClose = selectedWord.contains(close)

        if (containsClose && !containsOpen) {
            return
        }

        if (containsOpen && !containsClose) {
            return
        }

        val selected = text.substring(start, end)
        val trimmedSelected = selected.trim()
        val leadingSpaces = selected.length - selected.trimStart().length
        val trailingSpaces = selected.length - selected.trimEnd().length

        val newSelected = selected.substring(0, leadingSpaces) +
                open + trimmedSelected + close +
                selected.substring(selected.length - trailingSpaces)

        val finalText = text.substring(0, start) + newSelected + text.substring(end)

        val newCursor = start + newSelected.length
        onUpdate(TextFieldValue(finalText, TextRange(newCursor)))
    }
}

@Composable
fun buildPreviewAnnotatedString(
    text: String,
    revealedSpoilers: List<Int>,
    colorScheme: ColorScheme,
    currentTextSize: Float = 16f
): AnnotatedString {
    return buildAnnotatedString {
        val parser = MarkdownParser(text)
        val nodes = parser.parse()

        fun renderNode(node: MarkdownNode) {
            when (node) {
                is MarkdownNode.Text -> {
                    append(node.content)
                }

                is MarkdownNode.Bold -> {
                    withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold)) {
                        node.children.forEach { renderNode(it) }
                    }
                }

                is MarkdownNode.Underline -> {
                    withStyle(SpanStyle(textDecoration = TextDecoration.Underline)) {
                        node.children.forEach { renderNode(it) }
                    }
                }

                is MarkdownNode.Italic -> {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        node.children.forEach { renderNode(it) }
                    }
                }

                is MarkdownNode.Strikethrough -> {
                    withStyle(
                        SpanStyle(
                            textDecoration = TextDecoration.LineThrough,
                            color = colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    ) {
                        node.children.forEach { renderNode(it) }
                    }
                }

                is MarkdownNode.Big -> {
                    withStyle(SpanStyle(fontSize = (currentTextSize * 1.5f).sp)) {
                        node.children.forEach { renderNode(it) }
                    }
                }

                is MarkdownNode.Small -> {
                    withStyle(SpanStyle(fontSize = (currentTextSize * 0.66f).sp)) {
                        node.children.forEach { renderNode(it) }
                    }
                }

                is MarkdownNode.FontColor -> {
                    val color = parseColor(node.color, colorScheme.onSurface)
                    withStyle(SpanStyle(color = color)) {
                        node.children.forEach { renderNode(it) }
                    }
                }

                is MarkdownNode.StyleTag -> {
                    var spanStyle = SpanStyle()

                    node.styles.forEach { (property, value) ->
                        when (property) {
                            "color" -> {
                                spanStyle =
                                    spanStyle.copy(
                                        color = parseColor(
                                            value,
                                            colorScheme.onSurface
                                        )
                                    )
                            }

                            "background-color" -> {
                                spanStyle = spanStyle.copy(
                                    background = parseColor(
                                        value,
                                        Color.Transparent
                                    )
                                )
                            }

                            "font-size" -> {
                                val size = parseFontSize(value, currentTextSize)
                                spanStyle = spanStyle.copy(fontSize = size)
                            }

                            "font-weight" -> {
                                val weight = when (value.lowercase()) {
                                    "bold", "700" -> FontWeight.Bold
                                    "normal", "400" -> FontWeight.Normal
                                    "lighter", "300" -> FontWeight.Light
                                    "bolder", "900" -> FontWeight.Black
                                    else -> FontWeight.Normal
                                }
                                spanStyle = spanStyle.copy(fontWeight = weight)
                            }

                            "font-style" -> {
                                spanStyle = spanStyle.copy(
                                    fontStyle = when (value.lowercase()) {
                                        "italic" -> FontStyle.Italic
                                        else -> FontStyle.Normal
                                    }
                                )
                            }

                            "text-decoration" -> {
                                spanStyle = spanStyle.copy(
                                    textDecoration = when (value.lowercase()) {
                                        "underline" -> TextDecoration.Underline
                                        "line-through" -> TextDecoration.LineThrough
                                        else -> TextDecoration.None
                                    }
                                )
                            }

                            "letter-spacing" -> {
                                val spacing = parseSpacing(value)
                                spanStyle = spanStyle.copy(letterSpacing = spacing)
                            }
                        }
                    }

                    withStyle(spanStyle) {
                        node.children.forEach { renderNode(it) }
                    }
                }

                is MarkdownNode.Spoiler -> {
                    val revealed = node.index in revealedSpoilers
                    pushStringAnnotation("spoiler", node.index.toString())
                    withStyle(
                        SpanStyle(
                            color = if (revealed) colorScheme.onSurface else Color.LightGray,
                            background = if (revealed) Color.Transparent else Color.LightGray
                        )
                    ) {
                        val content = buildAnnotatedString {
                            node.children.forEach { renderNode(it) }
                        }.text
                        append(if (revealed) content else "█".repeat(content.length))
                    }
                    pop()
                }

                is MarkdownNode.Bullet -> {
                    withStyle(
                        SpanStyle(
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF666666)
                        )
                    ) {
                        append("• ")
                    }
                    node.children.forEach { renderNode(it) }
                }

                is MarkdownNode.Heading -> {
                    val size = when (node.level) {
                        1 -> (currentTextSize * 1.75f).sp
                        2 -> (currentTextSize * 1.5f).sp
                        3 -> (currentTextSize * 1.25f).sp
                        4 -> (currentTextSize * 1.125f).sp
                        5 -> currentTextSize.sp
                        else -> (currentTextSize * 0.875f).sp
                    }
                    withStyle(
                        SpanStyle(
                            fontSize = size,
                            fontWeight = FontWeight.Bold
                        )
                    ) {
                        node.children.forEach { renderNode(it) }
                    }
                    append("\n")
                }

                is MarkdownNode.LineBreak -> {
                    append("\n")
                }

                is MarkdownNode.HorizontalRule -> {
                    append("\n")
                    withStyle(SpanStyle(color = colorScheme.outlineVariant)) {
                        append("─".repeat(20))
                    }
                    append("\n")
                }
            }
        }

        nodes.forEach { renderNode(it) }
    }
}

fun parseColor(value: String, default: Color): Color {
    val cleanValue = value.trim()
        .replace("\"", "")
        .replace("'", "")
        .lowercase()

    return when {
        cleanValue.startsWith("#") -> {
            try {
                Color(android.graphics.Color.parseColor(cleanValue))
            } catch (e: Exception) {
                default
            }
        }

        cleanValue in namedColors -> namedColors[cleanValue] ?: default
        cleanValue.startsWith("rgb") -> {
            try {
                parseRgb(cleanValue)
            } catch (e: Exception) {
                default
            }
        }

        else -> default
    }
}

private val namedColors = mapOf(
    "black" to Color.Black,
    "white" to Color.White,
    "red" to Color.Red,
    "green" to Color.Green,
    "blue" to Color.Blue,
    "yellow" to Color.Yellow,
    "cyan" to Color.Cyan,
    "magenta" to Color.Magenta,
    "gray" to Color.Gray,
    "darkgray" to Color.DarkGray,
    "lightgray" to Color.LightGray,
    "transparent" to Color.Transparent
)

fun parseRgb(rgb: String): Color {
    val values = rgb.substringAfter("(").substringBefore(")").split(",").map { it.trim() }
    return if (values.size >= 3) {
        val r = values[0].toIntOrNull() ?: 0
        val g = values[1].toIntOrNull() ?: 0
        val b = values[2].toIntOrNull() ?: 0
        val a = if (values.size >= 4) values[3].toFloatOrNull()?.let { (it * 255).toInt() }
            ?: 255 else 255
        Color(r, g, b, a)
    } else {
        Color.Black
    }
}

fun parseFontSize(value: String, baseSize: Float = 16f): TextUnit {
    val cleanValue = value.trim().lowercase()

    return when {
        cleanValue.endsWith("px") -> {
            val size = cleanValue.replace("px", "").toFloatOrNull() ?: 16f
            size.sp
        }

        cleanValue.endsWith("sp") -> {
            val size = cleanValue.replace("sp", "").toFloatOrNull() ?: 16f
            size.sp
        }

        cleanValue.endsWith("pt") -> {
            val size = cleanValue.replace("pt", "").toFloatOrNull() ?: 16f
            (size * 1.333f).sp
        }

        cleanValue.endsWith("em") -> {
            val size = cleanValue.replace("em", "").toFloatOrNull() ?: 1f
            (size * baseSize).sp
        }

        cleanValue.endsWith("%") -> {
            val size = cleanValue.replace("%", "").toFloatOrNull() ?: 100f
            (size / 100f * baseSize).sp
        }

        cleanValue == "xx-small" -> (baseSize * 0.5625f).sp
        cleanValue == "x-small" -> (baseSize * 0.625f).sp
        cleanValue == "small" -> (baseSize * 0.75f).sp
        cleanValue == "medium" -> baseSize.sp
        cleanValue == "large" -> (baseSize * 1.125f).sp
        cleanValue == "x-large" -> (baseSize * 1.5f).sp
        cleanValue == "xx-large" -> (baseSize * 2f).sp
        else -> {
            val size = cleanValue.toFloatOrNull() ?: baseSize
            size.sp
        }
    }
}

fun parseSpacing(value: String): TextUnit {
    val cleanValue = value.trim().lowercase()
    return when {
        cleanValue.endsWith("px") || cleanValue.endsWith("sp") -> {
            val size = cleanValue.replace(Regex("[a-z]+"), "").toFloatOrNull() ?: 0f
            size.sp
        }

        cleanValue.endsWith("em") -> {
            val size = cleanValue.replace("em", "").toFloatOrNull() ?: 0f
            (size * 16f).sp
        }

        cleanValue == "normal" -> 0.sp
        else -> {
            val size = cleanValue.toFloatOrNull() ?: 0f
            size.sp
        }
    }
}

sealed class MarkdownNode {
    data class Text(val content: String) : MarkdownNode()
    data class Bold(val children: List<MarkdownNode>) : MarkdownNode()
    data class Underline(val children: List<MarkdownNode>) : MarkdownNode()
    data class Italic(val children: List<MarkdownNode>) : MarkdownNode()
    data class Strikethrough(val children: List<MarkdownNode>) : MarkdownNode()
    data class Big(val children: List<MarkdownNode>) : MarkdownNode()
    data class Small(val children: List<MarkdownNode>) : MarkdownNode()
    data class FontColor(val color: String, val children: List<MarkdownNode>) :
        MarkdownNode()

    data class StyleTag(val styles: Map<String, String>, val children: List<MarkdownNode>) :
        MarkdownNode()

    data class Spoiler(val index: Int, val children: List<MarkdownNode>) : MarkdownNode()
    data class Bullet(val children: List<MarkdownNode>) : MarkdownNode()
    data class Heading(val level: Int, val children: List<MarkdownNode>) : MarkdownNode()
    object LineBreak : MarkdownNode()
    object HorizontalRule : MarkdownNode()
}

class MarkdownParser(private val text: String) {
    private var pos = 0
    private var spoilerCount = 0

    fun parse(): List<MarkdownNode> {
        val nodes = mutableListOf<MarkdownNode>()
        while (pos < text.length) {
            when {
                text.startsWith("<span", pos) || text.startsWith("<div", pos) -> {
                    val tagEnd = text.indexOf('>', pos)
                    if (tagEnd != -1) {
                        val tagContent = text.substring(pos, tagEnd)
                        val styles = parseStyleAttribute(tagContent)
                        pos = tagEnd + 1
                        val closeTag =
                            if (tagContent.startsWith("<span")) "</span>" else "</div>"
                        val children = parseUntil(closeTag)
                        nodes.add(MarkdownNode.StyleTag(styles, children))
                        pos += closeTag.length
                    } else {
                        nodes.add(MarkdownNode.Text(text[pos].toString()))
                        pos++
                    }
                }

                text.startsWith("<font color=", pos) || text.startsWith(
                    "<font style=",
                    pos
                ) -> {
                    val tagEnd = text.indexOf('>', pos)
                    if (tagEnd != -1) {
                        val tagContent = text.substring(pos, tagEnd)
                        val styles = parseStyleAttribute(tagContent)
                        val color = styles["color"] ?: "black"
                        pos = tagEnd + 1
                        val children = parseUntil("</font>")
                        nodes.add(MarkdownNode.FontColor(color, children))
                        pos += 7
                    } else {
                        nodes.add(MarkdownNode.Text(text[pos].toString()))
                        pos++
                    }
                }

                text.startsWith("<b>", pos) || text.startsWith("<strong>", pos) -> {
                    val closeTag = if (text.startsWith("<b>", pos)) "</b>" else "</strong>"
                    val openLen = if (text.startsWith("<b>", pos)) 3 else 8
                    pos += openLen
                    val children = parseUntil(closeTag)
                    nodes.add(MarkdownNode.Bold(children))
                    pos += closeTag.length
                }

                text.startsWith("<u>", pos) -> {
                    pos += 3
                    val children = parseUntil("</u>")
                    nodes.add(MarkdownNode.Underline(children))
                    pos += 4
                }

                text.startsWith("<i>", pos) || text.startsWith("<em>", pos) -> {
                    val closeTag = if (text.startsWith("<i>", pos)) "</i>" else "</em>"
                    val openLen = if (text.startsWith("<i>", pos)) 3 else 4
                    pos += openLen
                    val children = parseUntil(closeTag)
                    nodes.add(MarkdownNode.Italic(children))
                    pos += closeTag.length
                }

                text.startsWith("<s>", pos) || text.startsWith(
                    "<strike>",
                    pos
                ) || text.startsWith("<del>", pos) -> {
                    val closeTag = when {
                        text.startsWith("<s>", pos) -> "</s>"
                        text.startsWith("<strike>", pos) -> "</strike>"
                        else -> "</del>"
                    }
                    val openLen = when {
                        text.startsWith("<s>", pos) -> 3
                        text.startsWith("<strike>", pos) -> 8
                        else -> 5
                    }
                    pos += openLen
                    val children = parseUntil(closeTag)
                    nodes.add(MarkdownNode.Strikethrough(children))
                    pos += closeTag.length
                }

                text.startsWith("<big>", pos) -> {
                    pos += 5
                    val children = parseUntil("</big>")
                    nodes.add(MarkdownNode.Big(children))
                    pos += 6
                }

                text.startsWith("<small>", pos) -> {
                    pos += 7
                    val children = parseUntil("</small>")
                    nodes.add(MarkdownNode.Small(children))
                    pos += 8
                }

                text.startsWith("<h", pos) && text[pos + 1].isDigit() -> {
                    val level = text[pos + 1].digitToInt()
                    val end = text.indexOf('>', pos)
                    if (end != -1) {
                        pos = end + 1
                        val closeTag = "</h$level>"
                        val children = parseUntil(closeTag)
                        nodes.add(MarkdownNode.Heading(level, children))
                        pos += closeTag.length
                    } else {
                        nodes.add(MarkdownNode.Text(text[pos].toString()))
                        pos++
                    }
                }

                text.startsWith("<br>", pos) || text.startsWith(
                    "<br/>",
                    pos
                ) || text.startsWith("<br />", pos) -> {
                    nodes.add(MarkdownNode.LineBreak)
                    pos = text.indexOf('>', pos) + 1
                }

                text.startsWith("<hr>", pos) || text.startsWith(
                    "<hr/>",
                    pos
                ) || text.startsWith("<hr />", pos) -> {
                    nodes.add(MarkdownNode.HorizontalRule)
                    pos = text.indexOf('>', pos) + 1
                }

                text.startsWith(">!", pos) -> {
                    val startPos = pos
                    pos += 2

                    var depth = 1
                    var searchPos = pos

                    while (searchPos < text.length - 1 && depth > 0) {
                        if (text.startsWith(">!", searchPos)) {
                            depth++
                            searchPos += 2
                        } else if (text.startsWith("!<", searchPos)) {
                            depth--
                            if (depth == 0) {
                                val content = text.substring(pos, searchPos)
                                val parser = MarkdownParser(content)
                                val children = parser.parse()
                                nodes.add(MarkdownNode.Spoiler(spoilerCount++, children))
                                pos = searchPos + 2
                                break
                            }
                            searchPos += 2
                        } else {
                            searchPos++
                        }
                    }

                    if (pos == startPos + 2) {
                        nodes.add(MarkdownNode.Text(">!"))
                        pos = startPos + 2
                    }
                }

                text.startsWith("• ", pos) -> {
                    pos += 2
                    val children = parseUntil("\n")
                    nodes.add(MarkdownNode.Bullet(children))
                }

                else -> {
                    val closingTags = listOf(
                        "</b>", "</strong>", "</u>", "</i>", "</em>",
                        "</s>", "</strike>", "</del>", "</big>", "</small>",
                        "</span>", "</div>", "</font>", "</h1>", "</h2>",
                        "</h3>", "</h4>", "</h5>", "</h6>"
                    )
                    val matchedTag = closingTags.firstOrNull { text.startsWith(it, pos) }
                    if (matchedTag != null) {
                        nodes.add(MarkdownNode.Text(matchedTag))
                        pos += matchedTag.length
                    } else {
                        nodes.add(MarkdownNode.Text(text[pos].toString()))
                        pos++
                    }
                }
            }
        }
        return nodes
    }

    fun parseUntil(closeTag: String): List<MarkdownNode> {
        val nodes = mutableListOf<MarkdownNode>()
        while (pos < text.length && !text.startsWith(closeTag, pos)) {
            when {
                text.startsWith("<span", pos) || text.startsWith("<div", pos) -> {
                    val tagEnd = text.indexOf('>', pos)
                    if (tagEnd != -1) {
                        val tagContent = text.substring(pos, tagEnd)
                        val styles = parseStyleAttribute(tagContent)
                        pos = tagEnd + 1
                        val closeTagInner =
                            if (tagContent.startsWith("<span")) "</span>" else "</div>"
                        val children = parseUntil(closeTagInner)
                        nodes.add(MarkdownNode.StyleTag(styles, children))
                        pos += closeTagInner.length
                    } else {
                        nodes.add(MarkdownNode.Text(text[pos].toString()))
                        pos++
                    }
                }

                text.startsWith("<font color=", pos) || text.startsWith(
                    "<font style=",
                    pos
                ) -> {
                    val tagEnd = text.indexOf('>', pos)
                    if (tagEnd != -1) {
                        val tagContent = text.substring(pos, tagEnd)
                        val styles = parseStyleAttribute(tagContent)
                        val color = styles["color"] ?: "black"
                        pos = tagEnd + 1
                        val children = parseUntil("</font>")
                        nodes.add(MarkdownNode.FontColor(color, children))
                        pos += 7
                    } else {
                        nodes.add(MarkdownNode.Text(text[pos].toString()))
                        pos++
                    }
                }

                text.startsWith("<b>", pos) || text.startsWith("<strong>", pos) -> {
                    val closeTagInner =
                        if (text.startsWith("<b>", pos)) "</b>" else "</strong>"
                    val openLen = if (text.startsWith("<b>", pos)) 3 else 8
                    pos += openLen
                    val children = parseUntil(closeTagInner)
                    nodes.add(MarkdownNode.Bold(children))
                    pos += closeTagInner.length
                }

                text.startsWith("<u>", pos) -> {
                    pos += 3
                    val children = parseUntil("</u>")
                    nodes.add(MarkdownNode.Underline(children))
                    pos += 4
                }

                text.startsWith("<i>", pos) || text.startsWith("<em>", pos) -> {
                    val closeTagInner = if (text.startsWith("<i>", pos)) "</i>" else "</em>"
                    val openLen = if (text.startsWith("<i>", pos)) 3 else 4
                    pos += openLen
                    val children = parseUntil(closeTagInner)
                    nodes.add(MarkdownNode.Italic(children))
                    pos += closeTagInner.length
                }

                text.startsWith("<s>", pos) || text.startsWith(
                    "<strike>",
                    pos
                ) || text.startsWith("<del>", pos) -> {
                    val closeTagInner = when {
                        text.startsWith("<s>", pos) -> "</s>"
                        text.startsWith("<strike>", pos) -> "</strike>"
                        else -> "</del>"
                    }
                    val openLen = when {
                        text.startsWith("<s>", pos) -> 3
                        text.startsWith("<strike>", pos) -> 8
                        else -> 5
                    }
                    pos += openLen
                    val children = parseUntil(closeTagInner)
                    nodes.add(MarkdownNode.Strikethrough(children))
                    pos += closeTagInner.length
                }

                text.startsWith("<big>", pos) -> {
                    pos += 5
                    val children = parseUntil("</big>")
                    nodes.add(MarkdownNode.Big(children))
                    pos += 6
                }

                text.startsWith("<small>", pos) -> {
                    pos += 7
                    val children = parseUntil("</small>")
                    nodes.add(MarkdownNode.Small(children))
                    pos += 8
                }

                text.startsWith(
                    "<h",
                    pos
                ) && pos + 1 < text.length && text[pos + 1].isDigit() -> {
                    val level = text[pos + 1].digitToInt()
                    val end = text.indexOf('>', pos)
                    if (end != -1) {
                        pos = end + 1
                        val closeTagInner = "</h$level>"
                        val children = parseUntil(closeTagInner)
                        nodes.add(MarkdownNode.Heading(level, children))
                        pos += closeTagInner.length
                    } else {
                        nodes.add(MarkdownNode.Text(text[pos].toString()))
                        pos++
                    }
                }

                text.startsWith("<br>", pos) || text.startsWith(
                    "<br/>",
                    pos
                ) || text.startsWith("<br />", pos) -> {
                    nodes.add(MarkdownNode.LineBreak)
                    pos = text.indexOf('>', pos) + 1
                }

                text.startsWith("<hr>", pos) || text.startsWith(
                    "<hr/>",
                    pos
                ) || text.startsWith("<hr />", pos) -> {
                    nodes.add(MarkdownNode.HorizontalRule)
                    pos = text.indexOf('>', pos) + 1
                }

                text.startsWith(">!", pos) -> {
                    val startPos = pos
                    pos += 2

                    var depth = 1
                    var searchPos = pos

                    while (searchPos < text.length - 1 && depth > 0) {
                        if (text.startsWith(">!", searchPos)) {
                            depth++
                            searchPos += 2
                        } else if (text.startsWith("!<", searchPos)) {
                            depth--
                            if (depth == 0) {
                                val content = text.substring(pos, searchPos)
                                val parser = MarkdownParser(content)
                                val children = parser.parse()
                                nodes.add(MarkdownNode.Spoiler(spoilerCount++, children))
                                pos = searchPos + 2
                                break
                            }
                            searchPos += 2
                        } else {
                            searchPos++
                        }
                    }

                    if (pos == startPos + 2) {
                        nodes.add(MarkdownNode.Text(">!"))
                        pos = startPos + 2
                    }
                }

                text.startsWith("• ", pos) -> {
                    pos += 2
                    val children = parseUntil("\n")
                    nodes.add(MarkdownNode.Bullet(children))
                }

                else -> {
                    val closingTags = listOf(
                        "</b>", "</strong>", "</u>", "</i>", "</em>",
                        "</s>", "</strike>", "</del>", "</big>", "</small>",
                        "</span>", "</div>", "</font>", "</h1>", "</h2>",
                        "</h3>", "</h4>", "</h5>", "</h6>"
                    )
                    val matchedTag = closingTags.firstOrNull { text.startsWith(it, pos) }
                    if (matchedTag != null) {
                        nodes.add(MarkdownNode.Text(matchedTag))
                        pos += matchedTag.length
                    } else {
                        nodes.add(MarkdownNode.Text(text[pos].toString()))
                        pos++
                    }
                }
            }
        }
        return nodes
    }

    fun parseStyleAttribute(tagContent: String): Map<String, String> {
        val styles = mutableMapOf<String, String>()
        val styleMatch = Regex("""style\s*=\s*["']([^"']*)["']""").find(tagContent)
        if (styleMatch != null) {
            val styleString = styleMatch.groupValues[1]
            styleString.split(";").forEach { declaration ->
                val parts = declaration.split(":").map { it.trim() }
                if (parts.size == 2) {
                    styles[parts[0]] = parts[1]
                }
            }
        }
        return styles
    }
}

enum class TagType(val openTag: String, val closeTag: String) {
    BOLD("<b>", "</b>"),
    UNDERLINE("<u>", "</u>"),
    ITALIC("<i>", "</i>"),
    BIG("<big>", "</big>"),
    SMALL("<small>", "</small>"),
    STRIKETHROUGH("<s>", "</s>"),
    FONT("<font", "</font>")
}

data class TagInfo(
    val name: String,
    val start: Int,
    val end: Int,
    val extra: String? = null
)