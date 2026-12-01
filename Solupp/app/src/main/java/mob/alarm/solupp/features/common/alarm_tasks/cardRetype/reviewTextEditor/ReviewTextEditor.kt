package mob.alarm.solupp.features.common.alarm_tasks.cardRetype.reviewTextEditor

import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import mob.alarm.solupp.core.ui.theme.utils.noRippleClickable
import mob.alarm.solupp.features.card_vault.data.CardRetypeSentence
import mob.alarm.solupp.features.common.noteEditor.*
import mob.alarm.solupp.features.common.alarm_tasks.cardRetype.reviewTextEditor.components.TagsRow
import mob.alarm.solupp.features.card_vault.data.Tag
import mob.alarm.solupp.features.common.alarm_tasks.NO_MATCHING_CARDS
import kotlin.math.abs

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun ReviewCardTextEditor(
    showTaskCompleted: Boolean,
    undoManager: WordUndoManager,
    card: CardRetypeSentence?,
    selectedTags: List<Tag>,
    targetChars: Int,
    cardsCompleted: Int,
    cardsForCompletion: Int,
    onDismiss: () -> Unit,
    onOpenTagManagementDialog: () -> Unit,
    onNavigate: (NavigationDirection, String) -> Unit,
    onEditSentence: () -> Unit = {},
    onEditCard: (CardRetypeSentence) -> Unit,
    onSuspend: () -> Unit,
    onDelete: () -> Unit,
    isComplete: Boolean = false,
    onProceedWithFallback: () -> Unit,
    onEditTagFilter: () -> Unit,
    onReroll: () -> Unit,
    onSkip: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val coroutineScope = rememberCoroutineScope()

    val textColor = remember { colorScheme.onBackground.copy(alpha = 0.8f) }

    var isSuspended by remember(card?.suspended) { mutableStateOf(card?.suspended ?: false) }
    var showAbout by rememberSaveable { mutableStateOf(false) }

    var isCardLoaded by remember(card) {
        mutableStateOf(card != null && card != NO_MATCHING_CARDS)
    }
    val isNoMatchingCards = card?.id == -1L
    val isNoCardsAvailable = card == null

    var showZoomIndicatorLocal by remember { mutableStateOf(false) }

    // Initial text from undo manager
    var textFieldValue by remember {
        mutableStateOf(
            TextFieldValue(
                undoManager.getCurrentText(),
                TextRange(undoManager.getCurrentCursor())
            )
        )
    }

    var undoRedoVersion by remember { mutableStateOf(0) }
    val canUndo = remember(undoRedoVersion) { undoManager.canUndo }
    val canRedo = remember(undoRedoVersion) { undoManager.canRedo }

    fun updateUndoRedoState() {
        undoRedoVersion++
    }

    // UI State
    var isPreview by remember { mutableStateOf(false) }
    val revealedSpoilers = remember { mutableStateListOf<Int>() }
    var showMoreHoriz by remember { mutableStateOf(false) }

    // Zoom ONLY for content preview
    var contentTextSize by remember { mutableStateOf(16f) }
    var contentLineHeight by remember { mutableStateOf(19f) }
    val minTextSize = 8f
    val maxTextSize = 48f

    val focusRequester = remember { FocusRequester() }

    // Character progress
    val currentChars = textFieldValue.text.length
    val charProgress = if (targetChars > 0)
        (currentChars.toFloat() / targetChars).coerceIn(0f, 1f)
    else 0f

    // Card preview
    val previewContent = buildPreviewAnnotatedString(
        text = card?.content ?: "",
        revealedSpoilers = revealedSpoilers,
        colorScheme = colorScheme,
        currentTextSize = contentTextSize
    )

    // Custom cursor tracking states
    val decorScrollState = rememberScrollState()
    var containerHeight by remember { mutableStateOf(0) }
    var contentHeight by remember { mutableStateOf(0) }
    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    var scrollUpdateJob by remember { mutableStateOf<Job?>(null) }

    // Request focus when state changes
    LaunchedEffect(isNoMatchingCards, isNoCardsAvailable, card) {
        delay(100)
        focusRequester.requestFocus()
    }

    DisposableEffect(Unit) {
        onDispose {
            val currentText = textFieldValue.text
            val currentCursor = textFieldValue.selection.start
            if (currentText != undoManager.getCurrentText()) {
                undoManager.saveState(currentText, currentCursor)
            }
        }
    }

    // ============ HELPERS ============

    fun isBulletLine(line: String): Boolean {
        val trimmed = line.trimStart()
        return trimmed.startsWith("• ") || trimmed.startsWith("- ") || trimmed.startsWith("* ")
    }

    fun extractLeadingSpaces(line: String): String = line.takeWhile { it == ' ' }

    fun removeBulletPrefix(text: String, cursorPos: Int): Pair<String, Int>? {
        val searchStart = maxOf(0, cursorPos - 50)
        val searchText = text.substring(searchStart, cursorPos)
        val lines = searchText.split("\n")
        if (lines.isEmpty()) return null
        val lastLine = lines.last()
        val lastLineStart = searchStart + searchText.length - lastLine.length
        val bulletPattern = Regex("^[ \\t]*(•|-|\\*) ")
        val match = bulletPattern.find(lastLine)
        if (match != null) {
            val bulletStart = lastLineStart + match.range.first
            val bulletEnd = lastLineStart + match.range.last + 1
            val newText = text.substring(0, bulletStart) + text.substring(bulletEnd)
            return Pair(newText, bulletStart)
        }
        return null
    }

    fun handleContentZoom(zoomChange: Float) {
        val newSize = contentTextSize * zoomChange
        contentTextSize = newSize.coerceIn(minTextSize, maxTextSize)
        contentLineHeight = (contentTextSize * 1.1875f).coerceIn(10f, 57f)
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

        if (shouldSaveToUndo) {
            setTextWithUndo(newText, cursorPos)
        } else {
            textFieldValue = newValue
        }
    }

    fun applyFormat(text: String, cursorPos: Int) {
        val currentText = textFieldValue.text
        val selectionStart = textFieldValue.selection.start
        val selectionEnd = textFieldValue.selection.end

        if (text != currentText) {
            val endPosition = if (selectionStart == selectionEnd) {
                var end = selectionStart
                while (end < currentText.length && currentText[end].isLetterOrDigit()) end++
                end
            } else selectionEnd

            undoManager.saveState(currentText, endPosition)
            undoManager.saveState(text, cursorPos)

            textFieldValue = TextFieldValue(text, TextRange(cursorPos))
            updateUndoRedoState()
        }
    }

    fun clearUndoManager() {
        undoManager.states.clear()
        undoManager.states.add(TextState("", 0))
        undoManager.currentIndex = 0
        textFieldValue = TextFieldValue("", TextRange(0))
        updateUndoRedoState()
    }

    fun shouldSave(): ShouldSaveResult {
        isPreview = true
        val currentText = textFieldValue.text
        return when {
            currentText.isBlank() -> ShouldSaveResult.NO_ACTION
            currentText.length < targetChars -> ShouldSaveResult.SAVE_DISABLED
            else -> ShouldSaveResult.SAVE
        }
    }

    val selectionActive = textFieldValue.selection.start != textFieldValue.selection.end
    var isPreviewLast = false

    var previewJustExited by remember { mutableStateOf(false) }



    // Hoist at composable scope — computed once, not per keystroke
    val density = LocalDensity.current
    val containerHPx = remember(containerHeight, density) {
        containerHeight.toFloat()
    }
    val marginPx = remember(containerHPx) {
        containerHPx * 0.15f
    }
    val paddingPx = with(LocalDensity.current) { 24.dp.toPx() }   // 12 top + 12 bottom
    val paddingTopPx = paddingPx / 2f

    LaunchedEffect(
        textFieldValue,
        containerHeight,
        contentHeight,
        textLayoutResult,
        isPreview
    ) {
        if (selectionActive) return@LaunchedEffect

        val layout = textLayoutResult ?: return@LaunchedEffect
        val containerH = containerHeight.toFloat()
        if (containerH <= 0f) return@LaunchedEffect

        scrollUpdateJob?.cancel()
        scrollUpdateJob = coroutineScope.launch {
//            delay(20)
            try {
                val maxOffset = layout.layoutInput.text.length
                val cursorOffset = textFieldValue.selection.end.coerceIn(0, maxOffset)
                val cursorRect = layout.getCursorRect(cursorOffset)

                val cursorTopInContent = cursorRect.top + paddingTopPx
                val cursorBottomInContent = cursorRect.bottom + paddingTopPx

                // Total scroll content height and max scroll.
                val contentTotal = contentHeight.toFloat() + paddingPx
                val maxScroll = (contentTotal - containerH).coerceAtLeast(0f)

                // Visible window in scroll-content space.
                val visibleTop = decorScrollState.value.toFloat()
                val visibleBottom = visibleTop + containerH

                val triggerBottom = cursorBottomInContent > visibleBottom
                val triggerTop = cursorTopInContent < visibleTop


                if (maxScroll <= 0f) {
                    return@launch
                }

                // Only scroll when the cursor is fully outside the visible window.
                val targetScroll = when {
                    triggerBottom ->
                        (cursorBottomInContent - containerH)
                            .coerceIn(0f, maxScroll)
                            .toInt()
                    triggerTop ->
                        cursorTopInContent
                            .coerceIn(0f, maxScroll)
                            .toInt()
                    else -> null
                }


                if (targetScroll == null) {
                    return@launch
                }

                val distance = abs(decorScrollState.value - targetScroll)

                if (distance <= 1) {
                    return@launch
                }

                decorScrollState.scrollTo(targetScroll)
            } catch (e: Exception) {
            }
        }
    }

    //===================================================
    //                         DIALOG
    // ============================================================
    Dialog(
        onDismissRequest = { onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        val density = LocalDensity.current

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
                .background(colorScheme.scrim.copy(alpha = 0.04f))
                .imePadding()
                .pointerInput(Unit) {
                    var zoomJob: Job? = null
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val pressedChanges = event.changes.filter { it.pressed }
                            if (pressedChanges.size >= 2) {
                                val zoom = event.calculateZoom()
                                if (zoom != 1f) {
                                    handleContentZoom(zoom)
                                    zoomJob?.cancel()
                                    showZoomIndicatorLocal = true
                                    zoomJob = coroutineScope.launch {
                                        delay(4500)
                                        showZoomIndicatorLocal = false
                                    }
                                }
                            }
                        }
                    }
                }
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
                    // ========== TOP BAR ==========
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, end = 11.dp, top = 4.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = { onDismiss() },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                Icons.Default.ArrowBackIosNew,
                                "Back",
                                tint = colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                        }

                        Spacer(Modifier.width(1.5.dp))
                        Text(
                            text = "$cardsCompleted/$cardsForCompletion",
                            style = MaterialTheme.typography.labelMedium,
                            fontSize = 13.2.sp,
                            color = colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .noRippleClickable(onDismiss)
                                .offset(y = (-4.15).dp),
                        )

                        if (isCardLoaded) {
                            val notComplete = remember { colorScheme.secondary.copy(0.3f) }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 6.dp, end = 2.dp)
                                    .offset(y = (-6.83).dp)
                            ) {
                                Text(
                                    text = "$currentChars/$targetChars",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    fontSize = 9.sp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .offset(y = (-1).dp),
                                    textAlign = TextAlign.End
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(2.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(colorScheme.surfaceVariant)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(charProgress)
                                            .fillMaxHeight()
                                            .background(
                                                when {
                                                    charProgress >= 1f -> colorScheme.secondary
                                                    else -> notComplete
                                                }
                                            )
                                    )
                                }
                            }
                        } else {
                            Spacer(Modifier.weight(1f))
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = {
                                    onReroll()
                                    textFieldValue = TextFieldValue("", TextRange(0))
                                },
                                modifier = Modifier.size(32.dp),
                                enabled = isCardLoaded
                            ) {
                                Icon(
                                    Icons.Default.Refresh,
                                    contentDescription = "Reroll",
                                    tint = colorScheme.onSurfaceVariant.copy(
                                        alpha = if (!isCardLoaded) 0.4f else 0.85f
                                    ),
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            if (!isComplete) {
                                IconButton(
                                    onClick = {
                                        onSkip()
                                        textFieldValue = TextFieldValue("", TextRange(0))
                                    },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        Icons.Default.SkipNext,
                                        contentDescription = "Skip",
                                        tint = colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Spacer(Modifier.width(1.5.dp))
                        }

                        if (isCardLoaded) {
                            Box {
                                IconButton(
                                    onClick = { showMoreHoriz = !showMoreHoriz },
                                    modifier = Modifier.padding(end = 6.dp).size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Default.MoreHoriz,
                                        contentDescription = "More options",
                                        tint = colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                if (showMoreHoriz) {
                                    val popupOffset = remember(density) {
                                        IntOffset(
                                            x = with(density) { 0.dp.toPx() }.toInt(),
                                            y = with(density) { 40.dp.toPx() }.toInt()
                                        )
                                    }
                                    Popup(
                                        alignment = Alignment.TopEnd,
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
                                                .background(colorScheme.surfaceContainerLowest),
                                            colors = CardDefaults.cardColors(
                                                containerColor = Color.Transparent
                                            )
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .wrapContentWidth()
                                                    .background(
                                                        color = colorScheme.surfaceVariant.copy(
                                                            alpha = 0.5f
                                                        ),
                                                    )
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable(
                                                            interactionSource = remember { MutableInteractionSource() },
                                                            indication = null
                                                        ) {
                                                            showMoreHoriz = false
                                                            onEditSentence()
                                                        }
                                                        .padding(
                                                            horizontal = 14.dp,
                                                            vertical = 8.dp
                                                        ),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Text(
                                                        text = "edit",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = textColor.copy(alpha = 0.7f)
                                                    )
                                                    Spacer(modifier = Modifier.weight(1f))
                                                    Icon(
                                                        Icons.Default.Edit,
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
                                                            showMoreHoriz = false
                                                            showAbout = true
                                                        }
                                                        .padding(
                                                            horizontal = 14.dp,
                                                            vertical = 8.dp
                                                        ),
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
                                                            showMoreHoriz = false
                                                        }
                                                        .background(
                                                            color = if (!isSuspended)
                                                                colorScheme.primaryContainer.copy(
                                                                    alpha = 0.3f
                                                                )
                                                            else Color.Transparent
                                                        )
                                                        .padding(
                                                            horizontal = 14.dp,
                                                            vertical = 8.dp
                                                        ),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Text(
                                                        text = if (isSuspended) "unsuspend" else "suspend",
                                                        fontSize = 12.sp,
                                                        fontWeight = if (!isSuspended) FontWeight.Medium else FontWeight.Normal,
                                                        color = if (!isSuspended)
                                                            colorScheme.primary
                                                        else textColor.copy(alpha = 0.7f)
                                                    )
                                                    Spacer(modifier = Modifier.weight(1f))
                                                    Icon(
                                                        Icons.Default.History,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(14.dp),
                                                        tint = if (!isSuspended) colorScheme.primary else colorScheme.onSurfaceVariant
                                                    )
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
                                                            color = if (!isSuspended)
                                                                Color.Transparent
                                                            else colorScheme.errorContainer.copy(
                                                                alpha = 0.1f
                                                            )
                                                        )
                                                        .padding(
                                                            horizontal = 14.dp,
                                                            vertical = 8.dp
                                                        ),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Text(
                                                        text = "delete permanently",
                                                        fontSize = 12.sp,
                                                        fontWeight = if (!isSuspended) FontWeight.Medium else FontWeight.Normal,
                                                        color = if (!isSuspended)
                                                            textColor.copy(alpha = 0.7f)
                                                        else colorScheme.onErrorContainer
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

                    // ========== MAIN CONTENT CARD ==========
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 0.5.dp, horizontal = 10.dp)
                            .weight(1f),
                        shape = RoundedCornerShape(28.dp),
                        colors = CardDefaults.cardColors(containerColor = colorScheme.surfaceDim),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(colorScheme.surfaceDim)
                                .clip(RoundedCornerShape(9.dp))
                        ) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                // ===== CARD CONTENT PREVIEW =====
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .clip(RoundedCornerShape(20.dp))
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    when {
                                        isCardLoaded -> {
                                            ClickableText(
                                                text = previewContent,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 14.dp, vertical = 16.dp),
                                                style = TextStyle(
                                                    fontSize = contentTextSize.sp,
                                                    color = colorScheme.onSurface.copy(0.88f),
                                                    fontWeight = FontWeight.W400,
                                                    lineHeight = contentLineHeight.sp
                                                ),
                                                onClick = { offset ->
                                                    previewContent
                                                        .getStringAnnotations("spoiler", offset, offset)
                                                        .firstOrNull()?.let { annotation ->
                                                            val index = annotation.item.toIntOrNull() ?: return@let
                                                            if (index in revealedSpoilers)
                                                                revealedSpoilers.remove(index)
                                                            else
                                                                revealedSpoilers.add(index)
                                                        }
                                                }
                                            )

                                            Spacer(Modifier.weight(1f))

                                            TagsRow(
                                                selectedTags = selectedTags,
                                                tagChipModifier = Modifier
                                                    .wrapContentHeight()
                                                    .border(
                                                        width = 0.6.dp,
                                                        color = colorScheme.onSurfaceVariant.copy(
                                                            alpha = 0.25f
                                                        ),
                                                        shape = RoundedCornerShape(5.5.dp)
                                                    )
                                                    .background(Color.Transparent)
                                                    .padding(horizontal = 9.dp, vertical = 1.8.dp),
                                                tagChipColor = colorScheme.onSurface.copy(0.56f),
                                                textColor = colorScheme.onBackground.copy(alpha = 0.8f),
                                                onOpenTagManagementDialog = onOpenTagManagementDialog,
                                                colorScheme = colorScheme,
                                                modifier = Modifier.padding(
                                                    top = 12.dp,
                                                    bottom = 7.dp,
                                                    start = 6.dp,
                                                    end = 6.dp
                                                )
                                            )
                                        }

                                        card == null -> {
                                            Spacer(Modifier.weight(3f))
                                            NoCardsPlaceholder(
                                                modifier = Modifier.fillMaxSize(),
                                                colorScheme = colorScheme,
                                                title = "no cards available",
                                            )
                                            Spacer(Modifier.weight(2f))

                                            LaunchedEffect(textFieldValue) {
                                                if (textFieldValue.text.isNotEmpty()) {
                                                    textFieldValue = TextFieldValue("", TextRange(0))
                                                    onDismiss()
                                                }
                                            }
                                        }

                                        else -> {
                                            Spacer(Modifier.weight(3f))
                                            NoCardsPlaceholder(
                                                modifier = Modifier.fillMaxSize(),
                                                colorScheme = colorScheme,
                                                title = "no matching cards",
                                            )
                                            Spacer(Modifier.weight(2f))

                                            LaunchedEffect(textFieldValue) {
                                                val input = textFieldValue.text
                                                when {
                                                    input.contains('t') || input.contains(' ') -> {
                                                        textFieldValue = TextFieldValue("", TextRange(0))
                                                        onEditTagFilter()
                                                    }
                                                    input.contains('p') || input.contains('\n') -> {
                                                        textFieldValue = TextFieldValue("", TextRange(0))
                                                        onProceedWithFallback()
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // ===== INPUT / PREVIEW AREA =====
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 5.dp, vertical = 5.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(colorScheme.background.copy(0.04f))
                                        .border(
                                            width = 1.dp,
                                            color = colorScheme.outline.copy(alpha = 0.3f),
                                            shape = RoundedCornerShape(20.dp)
                                        )
                                ) {
                                    if (isPreview) {
                                        val reviewPreviewContent = buildPreviewAnnotatedString(
                                            text = textFieldValue.text,
                                            revealedSpoilers = revealedSpoilers,
                                            colorScheme = colorScheme,
                                            currentTextSize = contentTextSize
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(20.dp))
                                        ) {
                                            ClickableText(
                                                text = reviewPreviewContent,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 69.dp, max = 140.dp)
                                                    .verticalScroll(decorScrollState)
                                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                                style = TextStyle(
                                                    fontSize = 16.sp,
                                                    color = colorScheme.onSurface.copy(0.88f),
                                                    fontWeight = FontWeight.W400,
                                                    lineHeight = 19.sp
                                                ),
                                                onClick = { offset ->
                                                    reviewPreviewContent
                                                        .getStringAnnotations("spoiler", offset, offset)
                                                        .firstOrNull()?.let { annotation ->
                                                            val index = annotation.item.toIntOrNull() ?: return@let
                                                            if (index in revealedSpoilers)
                                                                revealedSpoilers.remove(index)
                                                            else
                                                                revealedSpoilers.add(index)
                                                        }
                                                }
                                            )
                                        }
                                    } else {
                                        if (isNoMatchingCards) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 69.dp, max = 140.dp)
                                                    .padding(horizontal = 15.dp, vertical = 12.dp)
                                                    .horizontalScroll(rememberScrollState()),
                                                contentAlignment = Alignment.TopStart
                                            ) {
                                                Text(
                                                    text = " type space to edit tag filter\nenter to proceed with a random card",
                                                    color = colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                                                    fontSize = 11.sp,
                                                )
                                            }
                                        }

                                        if (isNoCardsAvailable) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 69.dp, max = 140.dp)
                                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                                contentAlignment = Alignment.TopStart
                                            ) {
                                                Text(
                                                    text = " type any key to exit",
                                                    color = colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                                                    fontSize = 13.sp,
                                                )
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 69.dp, max = 140.dp)
                                                .onGloballyPositioned { coordinates ->
                                                    containerHeight = coordinates.size.height.coerceIn(0, 250)
                                                }.pointerInput(Unit) {
                                                    awaitPointerEventScope {
                                                        while (true) {
                                                            val event = awaitPointerEvent()
                                                            if (event.type == PointerEventType.Press) {
                                                                val pos = event.changes.firstOrNull()?.position
                                                                Log.d("TF", "[tap] boxLocalY=${pos?.y} scrollY=${decorScrollState.value}")
                                                            }
                                                        }
                                                    }
                                                }
                                        ) {
                                            BasicTextField(
                                                value = textFieldValue,
                                                onValueChange = { onTextChange(it) },
                                                onTextLayout = { textLayoutResult = it },
                                                keyboardOptions = KeyboardOptions(
                                                    autoCorrect = false,
                                                    keyboardType = KeyboardType.Text,
                                                    imeAction = ImeAction.Default
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .verticalScroll(decorScrollState)
                                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                                                    .focusRequester(focusRequester),
                                                textStyle = TextStyle(
                                                    fontSize = 16.sp,
                                                    color = colorScheme.onSurface.copy(0.88f),
                                                    fontWeight = FontWeight.W400,
                                                    lineHeight = 19.sp
                                                ),
                                                cursorBrush = SolidColor(colorScheme.primary),
                                                decorationBox = { innerTextField ->
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .onGloballyPositioned { coordinates ->
                                                                contentHeight =
                                                                    coordinates.size.height
                                                            }
                                                    ) {
                                                        innerTextField()
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            // Zoom indicator
                            androidx.compose.animation.AnimatedVisibility(
                                modifier = Modifier
                                    .padding(16.dp)
                                    .align(Alignment.TopEnd),
                                visible = showZoomIndicatorLocal,
                                enter = fadeIn(),
                                exit = fadeOut()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .background(
                                            colorScheme.scrim.copy(alpha = 0.25f),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .padding(horizontal = 7.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "${((contentTextSize / 16f) * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurface.copy(alpha = 0.8f),
                                        modifier = Modifier.padding(end = 6.dp)
                                    )
                                    IconButton(
                                        onClick = {
                                            contentTextSize = 16f
                                            contentLineHeight = 19f
                                            showZoomIndicatorLocal = false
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

                            AnimatedContent(
                                modifier = Modifier.fillMaxSize(),
                                targetState = !showTaskCompleted,
                                transitionSpec = {
                                    fadeIn(tween(280)) togetherWith fadeOut(tween(770))
                                },
                                contentKey = { it }
                            ) { showMainContent ->
                                if (showMainContent || isNoCardsAvailable) {
                                    Box(Modifier.fillMaxSize())
                                } else {
                                    Box(
                                        Modifier
                                            .fillMaxSize()
                                            .background(colorScheme.surfaceContainerLow),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            "task completed",
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = colorScheme.secondary.copy(0.8f),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // ========== BOTTOM TOOLBAR ==========
                    if (card != null) {
                        SwipeableBottomToolbar(
                            textFieldValue = textFieldValue,
                            applyFormat = ::applyFormat,
                            canUndo = canUndo,
                            canRedo = canRedo,
                            applyUndo = ::applyUndo,
                            applyRedo = ::applyRedo,
                            colorScheme = colorScheme,
                            onNavigate = { direction ->
                                onNavigate(direction, textFieldValue.text)
                                clearUndoManager()
                                textFieldValue = TextFieldValue(
                                    undoManager.getCurrentText(),
                                    TextRange(undoManager.getCurrentCursor())
                                )
                                isPreview = false
                                coroutineScope.launch { decorScrollState.scrollTo(0) }
                                focusRequester.requestFocus()
                            },
                            shouldSave = ::shouldSave,
                            saveButtonText = "save review",
                            modifier = Modifier,
                            onClear = {
                                textFieldValue = TextFieldValue("", TextRange(0))
                                isPreview = false
                                coroutineScope.launch { decorScrollState.scrollTo(0) }
                                focusRequester.requestFocus()
                            },
                            onCancel = {
                                isPreview = false
                                coroutineScope.launch { decorScrollState.scrollTo(0) }
                                focusRequester.requestFocus()
                            },
                            textFieldFocusRequester = focusRequester,
                            onDismiss = onDismiss,
                        )
                    } else {
                        Spacer(Modifier.height(5.dp))
                    }
                }
            }
        }
    }

    if (showAbout && card != null) {
        AboutBottomSheet(
            card = card,
            onDismiss = { showAbout = false },
            onUpdateReview = { onEditCard(it) }
        )
    }
}

@Composable
fun NoCardsPlaceholder(
    colorScheme: ColorScheme,
    title: String = "no cards available",
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(57.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            colorScheme.tertiaryContainer.copy(0.3f),
                            colorScheme.primary
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Outlined.Layers,
                contentDescription = "cards",
                tint = colorScheme.onSurface.copy(alpha = 0.8f),
                modifier = Modifier.size(30.dp)
            )
        }

        Spacer(modifier = Modifier.height(20.7.dp))

        Text(
            text = title,
            color = colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            fontSize = 16.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}