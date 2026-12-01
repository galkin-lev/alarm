package mob.alarm.solupp.features.card_vault.card_vault_textEditor

import android.annotation.SuppressLint
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import mob.alarm.solupp.features.common.noteEditor.WordUndoManager
import mob.alarm.solupp.features.common.noteEditor.buildPreviewAnnotatedString
import mob.alarm.solupp.features.common.noteEditor.extractLeadingSpaces
import mob.alarm.solupp.features.common.noteEditor.isBulletLine
import mob.alarm.solupp.features.common.noteEditor.removeBulletPrefix
import kotlin.math.abs


import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.getValue

import androidx.compose.runtime.retain.retain
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import mob.alarm.solupp.features.card_vault.data.Tag
import kotlin.ranges.coerceIn

import mob.alarm.solupp.features.card_vault.data.CardRetypeSentence
import mob.alarm.solupp.features.common.noteEditor.AboutBottomSheet
import mob.alarm.solupp.features.common.noteEditor.NoteEditorBottomToolbar

@SuppressLint("SuspiciousIndentation")
@Composable
fun CardVaultTextEditor(
    onDismiss: () -> Unit,
    onSave: (CardRetypeSentence) -> Unit,
    onDelete: () -> Unit,
    onSuspend: () -> Unit,
    onOpenTagManagementDialog: () -> Unit,
    // ✅ SEPARATE PARAMETERS for optimized recomposition
    sentence: CardRetypeSentence,
    selectedTags: List<Tag>,
    showMoreHoriz: Boolean,
    outsideDarkening: Float = 0.4f
) {
    
    var isSuspended by remember { mutableStateOf(sentence.suspended) }


    val colorScheme = MaterialTheme.colorScheme
    val textColor = remember { colorScheme.onBackground.copy(alpha = 0.8f) }

    val titleText = remember { if (sentence.id == -1L) "New Card" else "Card  ${sentence.id}" }

    var showAbout by rememberSaveable { mutableStateOf(false) }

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


    val undoManager = retain(sentence) {
        WordUndoManager().also {
            if (sentence.content.isNotEmpty()) it.saveState(sentence.content)
        }
    }

    var textFieldValue by remember {
        mutableStateOf(TextFieldValue(sentence.content))
    }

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


    fun setText(text: String, cursorPos: Int = text.length) {
        textFieldValue = TextFieldValue(text, TextRange(cursorPos))
        updateUndoRedoState()
    }

    fun setTextWithUndo(text: String, cursorPos: Int = text.length) {
        textFieldValue = TextFieldValue(text, TextRange(cursorPos))
        undoManager.saveState(text, cursorPos)
        updateUndoRedoState()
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

//    fun applyUndoToNewline() {
//        undoManager.saveCurrentStateWithoutTruncating(
//            textFieldValue.text,
//            textFieldValue.selection.start
//        )
//        val state = undoManager.undoToLastNewline()
//        if (state != null) {
//            textFieldValue = TextFieldValue(state.text, TextRange(state.cursorPos))
//            updateUndoRedoState()
//        }
//    }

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
                        setTextWithUndo(result, newCursor)
                        return
                    }
                    val correctCursor = insertionPoint + 1
                    undoManager.saveState(oldText, insertionPoint)
                    setTextWithUndo(newText, correctCursor)
                    return
                }
                if (insertedChar == ' ' && cursorPos == newText.length) {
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
                setText(newText, cursorPos)
                return
            }
            setTextWithUndo(newText, cursorPos)
            return
        }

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
            setTextWithUndo(newText, cursorPos)
            return
        }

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
                .background(colorScheme.scrim.copy(outsideDarkening))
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
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            itemVerticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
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
                                    ) { handleBackAction() },
                                text = titleText,
                                style = MaterialTheme.typography.displayMedium,
                                fontSize = 16.sp,
                                color = colorScheme.onBackground.copy(alpha = 0.73f)
                            )

                            Spacer(Modifier.weight(1f))

                            TextButton(
                                onClick = {
                                    onSave(sentence.copy( content = textFieldValue.text),)
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    "save",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colorScheme.primary
                                )
                            }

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

                            if (showMoreHoriz) {
                                var showMoreHoriz by remember { mutableStateOf(false) }

                                Spacer(Modifier.weight(0.05f))

                                IconButton(
                                    onClick = { showMoreHoriz = !showMoreHoriz },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        Icons.Default.MoreHoriz, "more",
                                        tint = colorScheme.onSurfaceVariant.copy(0.7f),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                if (showMoreHoriz) {
                                    val density = LocalDensity.current
                                    val popupOffset = remember(density) {
                                        IntOffset(
                                            x = with(density) { 0.dp.toPx() }.toInt(),
                                            y = with(density) { 50.dp.toPx() }.toInt()
                                        )
                                    }
                                    Popup(
                                        alignment = Alignment.TopStart,
                                        offset = popupOffset,
                                        onDismissRequest = { showMoreHoriz = false },
                                        properties = PopupProperties(
                                            focusable = true,
                                            dismissOnBackPress = true,
                                            dismissOnClickOutside = true
                                        ),
                                    ) {
                                        Card(
                                            modifier = Modifier
                                                .padding(horizontal = 10.dp)
                                                .wrapContentWidth()
                                                .border(
                                                    width = 0.7.dp,
                                                    color = colorScheme.outline.copy(alpha = 0.25f),
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                .padding(vertical = 3.5.dp, horizontal = 1.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    color = colorScheme.surfaceContainerLowest
                                                ),
//                                            elevation = CardDefaults.cardElevation(defaultElevation = 20.dp),
                                            colors = CardDefaults.cardColors(
                                                containerColor = Color.Transparent
                                            )
                                            ,
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .wrapContentWidth()
                                                    .background(
                                                        color = colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                                    )
                                            ) {


                                                // About option
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable(
                                                            interactionSource = remember { MutableInteractionSource() },
                                                            indication = null
                                                        ) {
                                                            showMoreHoriz = false
                                                            showAbout = true
                                                        }
                                                        .background(Color.Transparent)
                                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Text(
                                                        text = "about",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = textColor.copy(alpha = 0.7f)
                                                    )
                                                    Spacer(modifier = Modifier.weight(1f))
                                                    Icon(
                                                        Icons.Default.Info,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(14.dp),
                                                        tint = colorScheme.onSurfaceVariant
                                                    )
                                                }


                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable(
                                                            interactionSource = remember { MutableInteractionSource() },
                                                            indication = null
                                                        ) {
                                                            onSuspend()
                                                            isSuspended = !isSuspended
                                                            showMoreHoriz = false
                                                        }
                                                        .background(
                                                            color = if (!isSuspended) {
                                                                colorScheme.primaryContainer.copy(alpha = 0.3f)
                                                            } else {
                                                                Color.Transparent
                                                            }
                                                        )
                                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Text(
                                                        text = if (isSuspended) "unsuspend" else "suspend",
                                                        fontSize = 12.sp,
                                                        fontWeight = if (!isSuspended) FontWeight.Medium else FontWeight.Normal,
                                                        color = if (!isSuspended) {
                                                            colorScheme.primary
                                                        } else {
                                                            textColor.copy(alpha = 0.7f)
                                                        }
                                                    )
                                                    if (!isSuspended) {
                                                        Spacer(modifier = Modifier.weight(1f))
                                                        Icon(
                                                            Icons.Default.History,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(14.dp),
                                                            tint = if (!isSuspended) colorScheme.primary else colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }


                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable(
                                                            interactionSource = remember { MutableInteractionSource() },
                                                            indication = null
                                                        ) {
                                                            onDelete()
                                                            showMoreHoriz = false
                                                        }
                                                        .background(
                                                            color = if (!isSuspended) {
                                                                Color.Transparent
                                                            } else {
                                                                colorScheme.errorContainer.copy(alpha = 0.1f)
                                                            }
                                                        )
                                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Text(
                                                        text = "delete permanently",
                                                        fontSize = 12.sp,
                                                        fontWeight = if (!isSuspended) FontWeight.Medium else FontWeight.Normal,
                                                        color = if (!isSuspended) {
                                                            textColor.copy(alpha = 0.7f)
                                                        } else {
                                                            colorScheme.onErrorContainer
                                                        }
                                                    )
                                                    if (isSuspended) {
                                                        Spacer(modifier = Modifier.weight(1f))
                                                        Icon(
                                                            Icons.Default.DeleteForever,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(14.dp),
                                                            tint = colorScheme.onErrorContainer
                                                        )
                                                    }
                                                }



                                            }
                                        }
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
                            if (isPreview) {
                                val previewString = buildPreviewAnnotatedString(
                                    text = textFieldValue.text,
                                    revealedSpoilers = revealedSpoilers,
                                    colorScheme = colorScheme,
                                    currentTextSize = textSize
                                )

                                BasicTextField(
                                    value = textFieldValue,
                                    onValueChange = { onTextChange(it) },
                                    modifier = Modifier.fillMaxSize().verticalScroll(scrollState),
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
                                        Column(
                                            Modifier.fillMaxSize()

                                        ) {
                                            ClickableText(
                                                text = previewString,
                                                modifier = Modifier.fillMaxSize().padding(top = 4.dp),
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
                                            Spacer(Modifier.weight(1f))
                                            Spacer(Modifier.height(14.dp))


                                            FlowRow(
                                                modifier = Modifier.padding(end =  3.dp)
                                                    .fillMaxWidth()
                                                    .wrapContentHeight()
//                                                            .height(IntrinsicSize.Min)
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .background(colorScheme.onSecondary.copy(0.24f))
                                                    .clickable(indication = null,
                                                        interactionSource = remember {MutableInteractionSource()}){ onOpenTagManagementDialog() }
                                                    .padding(8.dp),
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                verticalArrangement = Arrangement.spacedBy(5.dp),
                                                itemVerticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    modifier = Modifier
                                                        .padding(start = 5.dp, end = 2.dp)
                                                        .align(Alignment.CenterVertically),
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        platformStyle = PlatformTextStyle(
                                                            includeFontPadding = false
                                                        ),
                                                        lineHeight = 12.sp
                                                    ),
                                                    text = "tags:",
                                                    fontSize = 12.sp,
                                                    color = textColor
                                                )

                                                // "All" chip
                                                TextEditorTagChip(
                                                    tag = Tag(name = "All"),
                                                    colorScheme = colorScheme,
                                                    modifier = tagChipModifier,
                                                    textColor = tagChipColor

                                                )

                                                selectedTags.forEach { tag ->
                                                    TextEditorTagChip(
                                                        tag = tag,
                                                        colorScheme = colorScheme,
                                                        modifier = tagChipModifier,
                                                        textColor = tagChipColor
                                                    )
                                                }
                                            }
                                        }


                                    }                                )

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
//                                                    .wrapContentHeight(unbounded = true)
                                        ) {
                                            innerTextField()
//                                            Spacer(Modifier.height(2.dp))
                                            Divider(
                                                color = colorScheme.onSurfaceVariant.copy(0.4f),
                                                thickness = 1.dp,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 4.dp)
                                            )
                                            Spacer(Modifier.weight(1f))
                                            Spacer(Modifier.height(5.dp))


                                            FlowRow(
                                                modifier = Modifier.offset(x= (-2).dp)
                                                    .fillMaxWidth()
                                                    .wrapContentHeight()
//                                                            .height(IntrinsicSize.Min)
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .background(colorScheme.onSecondary.copy(0.24f))
                                                    .clickable(indication = null,
                                                        interactionSource = remember {MutableInteractionSource()}){ onOpenTagManagementDialog() }
                                                    .padding(8.dp),
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                verticalArrangement = Arrangement.spacedBy(5.dp),
                                                itemVerticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    modifier = Modifier
                                                        .padding(start = 5.dp, end = 2.dp)
                                                        .align(Alignment.CenterVertically),
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        platformStyle = PlatformTextStyle(
                                                            includeFontPadding = false
                                                        ),
                                                        lineHeight = 12.sp
                                                    ),
                                                    text = "tags:",
                                                    fontSize = 12.sp,
                                                    color = textColor
                                                )

                                                // "All" chip
                                                TextEditorTagChip(
                                                    tag = Tag(name = "All"),
                                                    colorScheme = colorScheme,
                                                    modifier = tagChipModifier,
                                                    textColor = tagChipColor

                                                )

                                                selectedTags.forEach { tag ->
                                                    TextEditorTagChip(
                                                        tag = tag,
                                                        colorScheme = colorScheme,
                                                        modifier = tagChipModifier,
                                                        textColor = tagChipColor
                                                    )
                                                }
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



                    // In CardVaultTextEditor or AddSentenceTextEditor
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







                }
            }
        }


        if(showAbout){
            AboutBottomSheet(
                card = sentence!!,
                onDismiss = { showAbout = false} ,
                onUpdateReview = { onSave(it)},
            )

        }



    }
}
