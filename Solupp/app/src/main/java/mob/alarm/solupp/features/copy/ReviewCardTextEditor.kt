//package mob.alarm.solupp.features.copy
//
//import android.util.Log
//import android.view.Gravity
//import android.view.WindowManager
//import androidx.compose.animation.fadeIn
//import androidx.compose.animation.fadeOut
//import androidx.compose.foundation.background
//import androidx.compose.foundation.border
//import androidx.compose.foundation.clickable
//import androidx.compose.foundation.gestures.calculateZoom
//import androidx.compose.foundation.interaction.MutableInteractionSource
//import androidx.compose.foundation.layout.*
//import androidx.compose.foundation.lazy.rememberLazyListState
//import androidx.compose.foundation.rememberScrollState
//import androidx.compose.foundation.shape.RoundedCornerShape
//import androidx.compose.foundation.text.BasicTextField
//import androidx.compose.foundation.text.ClickableText
//import androidx.compose.foundation.text.KeyboardOptions
//import androidx.compose.foundation.verticalScroll
//import androidx.compose.material.icons.Icons
//import androidx.compose.material.icons.filled.*
//import androidx.compose.material3.*
//import androidx.compose.runtime.*
//import androidx.compose.runtime.saveable.rememberSaveable
//import androidx.compose.runtime.setValue
//import androidx.compose.ui.Alignment
//import androidx.compose.ui.Modifier
//import androidx.compose.ui.draw.clip
//import androidx.compose.ui.focus.FocusRequester
//import androidx.compose.ui.focus.focusRequester
//import androidx.compose.ui.graphics.Color
//import androidx.compose.ui.graphics.SolidColor
//import androidx.compose.ui.input.pointer.pointerInput
//import androidx.compose.ui.platform.LocalDensity
//import androidx.compose.ui.platform.LocalView
//import androidx.compose.ui.text.*
//import androidx.compose.ui.text.font.FontWeight
//import androidx.compose.ui.text.input.ImeAction
//import androidx.compose.ui.text.input.KeyboardType
//import androidx.compose.ui.text.input.TextFieldValue
//import androidx.compose.ui.unit.IntOffset
//import androidx.compose.ui.unit.dp
//import androidx.compose.ui.unit.sp
//import androidx.compose.ui.window.Dialog
//import androidx.compose.ui.window.DialogProperties
//import androidx.compose.ui.window.DialogWindowProvider
//import androidx.compose.ui.window.Popup
//import androidx.compose.ui.window.PopupProperties
//import kotlinx.coroutines.Job
//import kotlinx.coroutines.delay
//import kotlinx.coroutines.launch
//import mob.alarm.solupp.core.ui.theme.LocalIsDark
//import mob.alarm.solupp.core.ui.theme.LocalSurfaceOpacity
//import mob.alarm.solupp.features.card_vault.data.CardRetypeSentence
//import mob.alarm.solupp.features.common.noteEditor.*
//import mob.alarm.solupp.features.common.alarm_tasks.cardRetype.reviewTextEditor.components.TagsRow
//import mob.alarm.solupp.features.card_vault.data.Tag
//
//
//@Composable
//fun ReviewCardTextEditor(
//    undoManager: WordUndoManager,
//    card: CardRetypeSentence?,
//    selectedTags: List<Tag>,
//    targetChars: Int,
//    cardsCompleted: Int,
//    cardsForCompletion: Int,
//    onDismiss: () -> Unit,
//    onOpenTagManagementDialog: () -> Unit,
//    onNavigate: (NavigationDirection, String) -> Unit,
//    onEditSentence: () -> Unit = {},  // ✅ Open AddSentence with this content
//    onEditCard: (CardRetypeSentence) -> Unit,
//    onSuspend: () -> Unit,
//    onDelete: () -> Unit
//    ) {
//    val colorScheme = MaterialTheme.colorScheme
//    val coroutineScope = rememberCoroutineScope()
//
//    val textColor = remember { colorScheme.onBackground.copy(alpha = 0.8f) }
//    val isDark = LocalIsDark.current
//    val isPureBlack = remember { colorScheme.background == Color.Black }
//    val opacity = LocalSurfaceOpacity.current
//
//
//    var isSuspended by remember { mutableStateOf(card?.suspended ?: false) }
//    var showAbout by rememberSaveable { mutableStateOf(false) }
//
//
//
//
//
//
//    // ✅ Get initial review text DIRECTLY from undoManager (like AddSentence)
//    var textFieldValue by remember {
//        mutableStateOf(
//            TextFieldValue(
//                undoManager.getCurrentText(),
//                TextRange(undoManager.getCurrentCursor())
//            )
//        )
//    }
//
//    // ✅ UNDO/REDO STATE
//    var undoRedoVersion by remember { mutableStateOf(0) }
//    val canUndo = remember(undoRedoVersion) { undoManager.canUndo }
//    val canRedo = remember(undoRedoVersion) { undoManager.canRedo }
//
//    fun updateUndoRedoState() {
//        undoRedoVersion++
//    }
//
//    // ✅ UI State
//    val scrollState = rememberLazyListState()
//    var isPreview by remember { mutableStateOf(false) }
//    val revealedSpoilers = remember { mutableStateListOf<Int>() }
//    var showMoreHoriz by remember { mutableStateOf(false) }
//
//    // ✅ Zoom ONLY for content
//    var contentTextSize by remember { mutableStateOf(16f) }
//    var contentLineHeight by remember { mutableStateOf(19f) }
//    val minTextSize = 8f
//    val maxTextSize = 48f
//
//    // ✅ Review text size (fixed)
//    val reviewTextSize = 16f
//    val reviewLineHeight = 19f
//
//    var showZoomIndicator by remember { mutableStateOf(false) }
//    val focusRequester = remember { FocusRequester() }
//
//
//
//
//
//    // ✅ Character progress
//    val currentChars = textFieldValue.text.length
//    val charProgress = if (targetChars > 0)
//        (currentChars.toFloat() / targetChars).coerceIn(0f, 1f)
//    else 0f
//
//    // ✅ Build preview content ONCE (sentence content is static)
//    val previewContent =
//        buildPreviewAnnotatedString(
//            text = card?.content ?: "",
//            revealedSpoilers = revealedSpoilers,
//            colorScheme = colorScheme,
//            currentTextSize = contentTextSize
//        )
//
//
//    DisposableEffect(Unit) { // update undo manager before closing
//        onDispose {
//
//
//            val currentText = textFieldValue.text
//            val currentCursor = textFieldValue.selection.start
//
//            Log.d("disposable effect", "current text: ${currentText}, ${currentCursor}")
//
//            if (currentText != undoManager.getCurrentText()) {
//                Log.d("disposable effect", "updating  text:  undo=${undoManager.getCurrentText()} , current = ${currentText}, ${currentCursor}")
//
//                undoManager.saveState(currentText, currentCursor)
//            }
//        }
//    }
//
//    // ============ HELPER FUNCTIONS ============
//
//    fun isBulletLine(line: String): Boolean {
//        val trimmed = line.trimStart()
//        return trimmed.startsWith("• ") || trimmed.startsWith("- ") || trimmed.startsWith("* ")
//    }
//
//    fun extractLeadingSpaces(line: String): String {
//        return line.takeWhile { it == ' ' }
//    }
//
//    fun removeBulletPrefix(text: String, cursorPos: Int): Pair<String, Int>? {
//        val searchStart = maxOf(0, cursorPos - 50)
//        val searchText = text.substring(searchStart, cursorPos)
//
//        val lines = searchText.split("\n")
//        if (lines.isEmpty()) return null
//
//        val lastLine = lines.last()
//        val bulletPattern = Regex("^[ \\t]*(•|-|\\*) ")
//        val match = bulletPattern.find(lastLine)
//
//        if (match != null) {
//            val bulletStart = searchStart + match.range.first
//            val bulletEnd = searchStart + match.range.last + 1
//            val newText = text.substring(0, bulletStart) + text.substring(bulletEnd)
//            val newCursor = bulletStart
//            return Pair(newText, newCursor)
//        }
//
//        return null
//    }
//
//    // ============ TEXT HANDLERS ============
//
//    fun handleContentZoom(zoomChange: Float) {
//        val newSize = contentTextSize * zoomChange
//        contentTextSize = newSize.coerceIn(minTextSize, maxTextSize)
//        contentLineHeight = (contentTextSize * 1.1875f).coerceIn(10f, 57f)
//    }
//
//
//    fun applyUndo() {
//        undoManager.saveCurrentStateWithoutTruncating(
//            textFieldValue.text,
//            textFieldValue.selection.start
//        )
//        val state = undoManager.undo()
//        if (state != null) {
//            textFieldValue = TextFieldValue(state.text, TextRange(state.cursorPos))
//            updateUndoRedoState()
//        }
//    }
//
//    fun applyRedo() {
//        undoManager.saveCurrentStateWithoutTruncating(
//            textFieldValue.text,
//            textFieldValue.selection.start
//        )
//        val state = undoManager.redo()
//        if (state != null) {
//            textFieldValue = TextFieldValue(state.text, TextRange(state.cursorPos))
//            updateUndoRedoState()
//        }
//    }
//
//    fun setTextWithUndo(text: String, cursorPos: Int = text.length) {
//        undoManager.saveState(text, cursorPos)
//        textFieldValue = TextFieldValue(text, TextRange(cursorPos))
//        updateUndoRedoState()
//    }
//
//    fun onTextChange(newValue: TextFieldValue) {
//        val oldText = textFieldValue.text
//        val newText = newValue.text
//        val cursorPos = newValue.selection.start
//
//        if (newText == oldText) {
//            textFieldValue = newValue
//            return
//        }
//
//
//        val shouldSaveToUndo = when {
//            newText.length < oldText.length -> true
//            newText.length > oldText.length + 1 -> true
//            newText.length > oldText.length -> {
//                val insertedChar = newText[cursorPos - 1]
//                insertedChar == ' ' || insertedChar == '\n'
//            }
//            else -> false
//        }
//
//        // Handle bullet list auto-completion
//        if (newText.length > oldText.length) {
//            val diff = newText.length - oldText.length
//            if (diff == 1 && cursorPos > 0) {
//                val insertedChar = newText[cursorPos - 1]
//                if (insertedChar == '\n') {
//                    val insertionPoint = cursorPos - 1
//                    val lineStart = if (insertionPoint > 0) {
//                        oldText.lastIndexOf('\n', insertionPoint - 1) + 1
//                    } else 0
//                    val previousLine = oldText.substring(lineStart, insertionPoint)
//                    if (mob.alarm.solupp.features.common.noteEditor.isBulletLine(previousLine)) {
//                        val spaces =
//                            mob.alarm.solupp.features.common.noteEditor.extractLeadingSpaces(
//                                previousLine
//                            )
//                        val bulletPrefix = "$spaces• "
//                        val beforeNewline = oldText.substring(0, insertionPoint)
//                        val afterNewline = oldText.substring(insertionPoint)
//                        val result = "$beforeNewline\n$bulletPrefix$afterNewline"
//                        val newCursor = insertionPoint + 1 + bulletPrefix.length
//                        undoManager.saveState(oldText, insertionPoint)
//                        textFieldValue = TextFieldValue(result, TextRange(newCursor))
//                        updateUndoRedoState()
//                        return
//                    }
//                    val correctCursor = insertionPoint + 1
//                    undoManager.saveState(oldText, insertionPoint)
//                    textFieldValue = TextFieldValue(newText, TextRange(correctCursor))
//                    updateUndoRedoState()
//                    return
//                }
//                if (insertedChar == ' ' && cursorPos == newText.length) {
//                    if (shouldSaveToUndo) {
//                        setTextWithUndo(newText, cursorPos)
//                    } else {
//                        textFieldValue = newValue
//                    }
//                    return
//                }
//            }
//        }
//
//        // Handle bullet removal
//        if (newText.length < oldText.length) {
//            val bulletRemoval = mob.alarm.solupp.features.common.noteEditor.removeBulletPrefix(
//                oldText,
//                cursorPos + 1
//            )
//            if (bulletRemoval != null) {
//                setTextWithUndo(bulletRemoval.first, bulletRemoval.second)
//                return
//            }
//
//            val commonPrefix = oldText.commonPrefixWith(newText).length
//            val commonSuffix = oldText.commonSuffixWith(newText).length
//            val start = commonPrefix
//            val endOld = oldText.length - commonSuffix
//            if (endOld > start) {
//                val deleted = oldText.substring(start, endOld)
//                val containsWhitespace = ' ' in deleted || '\n' in deleted
//                val isWholeWord = !containsWhitespace && run {
//                    val before = if (start > 0) oldText[start - 1] else ' '
//                    val after = if (endOld < oldText.length) oldText[endOld] else ' '
//                    before.isWhitespace() && after.isWhitespace()
//                }
//                if (containsWhitespace || isWholeWord) {
//                    setTextWithUndo(newText, cursorPos)
//                    return
//                }
//            }
//
//            if (!shouldSaveToUndo) {
//                textFieldValue = newValue
//                return
//            }
//            setTextWithUndo(newText, cursorPos)
//            return
//        }
//
//        // Handle replacement (same length but different content)
//        if (newText.length == oldText.length) {
//            var shouldBlock = false
//            for (i in oldText.indices) {
//                if (oldText[i] != newText[i]) {
//                    val oldChar = oldText[i]
//                    val newChar = newText[i]
//                    if (oldChar == '\n' && newChar.isLetter()) {
//                        val charBefore = if (i > 0) oldText[i - 1] else ' '
//                        val charAfter = if (i < oldText.length - 1) oldText[i + 1] else ' '
//                        if (newChar == charBefore || newChar == charAfter) {
//                            shouldBlock = true
//                            break
//                        }
//                    }
//                }
//            }
//            if (shouldBlock) {
//                val safeCursor = cursorPos.coerceIn(0, oldText.length)
//                textFieldValue = TextFieldValue(oldText, TextRange(safeCursor))
//                return
//            }
//            setTextWithUndo(newText, cursorPos)
//            return
//        }
//
//        // Fallback
//        if (shouldSaveToUndo) {
//            setTextWithUndo(newText, cursorPos)
//        } else {
//            textFieldValue = newValue
//        }
//    }
//
//    fun applyFormat(text: String, cursorPos: Int) {
//        val currentText = textFieldValue.text
//        val selectionStart = textFieldValue.selection.start
//        val selectionEnd = textFieldValue.selection.end
//
//        if (text != currentText) {
//            val endPosition = if (selectionStart == selectionEnd) {
//                var end = selectionStart
//                while (end < currentText.length && currentText[end].isLetterOrDigit()) {
//                    end++
//                }
//                end
//            } else {
//                selectionEnd
//            }
//
//            // UNDO: cursor at the end of the word/selection (no tags)
//            undoManager.saveState(currentText, endPosition)
//
//            // REDO: cursor at the position after the closing tag (already calculated by toggle function)
//            undoManager.saveState(text, cursorPos)
//
//            textFieldValue = TextFieldValue(text, TextRange(cursorPos))
//            updateUndoRedoState()
//        }
//    }
//
//    fun clearUndoManager() {
//        undoManager.states.clear()
//        undoManager.states.add(TextState("", 0))
//        undoManager.currentIndex = 0
//        textFieldValue = TextFieldValue("", TextRange(0))
//        updateUndoRedoState()
//    }
//
//    fun shouldSave(): ShouldSaveResult {
//        isPreview = true
//        val currentText = textFieldValue.text
//        return when {
//            currentText.isBlank() -> ShouldSaveResult.NO_ACTION
//            currentText.length < targetChars -> ShouldSaveResult.SAVE_DISABLED
//            else -> ShouldSaveResult.SAVE
//        }
//    }
//
//    Dialog(
//        onDismissRequest = { onDismiss() },
//        properties = DialogProperties(
//            usePlatformDefaultWidth = false,
//            dismissOnBackPress = true,
//            dismissOnClickOutside = false
//        )
//    ) {
//        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
//        val density = LocalDensity.current
//
//        LaunchedEffect(window) {
//            window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
//            window?.setGravity(Gravity.BOTTOM)
//            window?.setLayout(
//                WindowManager.LayoutParams.MATCH_PARENT,
//                WindowManager.LayoutParams.MATCH_PARENT
//            )
//        }
//
//        Box(
//            modifier = Modifier
//                .fillMaxSize()
//                .background(colorScheme.scrim.copy(alpha = 0.04f))
//                .imePadding()
//        ) {
//            Column(modifier = Modifier.fillMaxSize()) {
//                Column(
//                    modifier = Modifier
//                        .fillMaxWidth()
//                        .wrapContentHeight()
//                        .clickable(
//                            interactionSource = remember { MutableInteractionSource() },
//                            indication = null,
//                            onClick = {}
//                        )
//                ) {
//                    Row(
//                        modifier = Modifier
//                            .fillMaxWidth()
//                            .padding(horizontal = 8.dp, vertical = 6.dp),
//                        verticalAlignment = Alignment.CenterVertically,
//                        horizontalArrangement = Arrangement.spacedBy(6.dp)
//                    ) {
//                        IconButton(
//                            onClick = { onDismiss() },
//                            modifier = Modifier.size(28.dp)
//                        ) {
//                            Icon(
//                                Icons.Default.ArrowBackIosNew,
//                                "Back",
//                                tint = colorScheme.onSurfaceVariant,
//                                modifier = Modifier.size(16.dp)
//                            )
//                        }
//
//                        Text(
//                            text = "$cardsCompleted/$cardsForCompletion",
//                            style = MaterialTheme.typography.labelMedium,
//                            color = colorScheme.onSurfaceVariant,
//                            fontWeight = FontWeight.Medium
//                        )
//
//                        Box(
//                            modifier = Modifier
//                                .width(1.dp)
//                                .height(14.dp)
//                                .background(colorScheme.onSurfaceVariant.copy(alpha = 0.3f))
//                        )
//
//                        Column(
//                            modifier = Modifier.weight(1f)
//                        ) {
//                            Box(
//                                modifier = Modifier
//                                    .fillMaxWidth()
//                                    .height(2.dp)
//                                    .clip(RoundedCornerShape(2.dp))
//                                    .background(colorScheme.surfaceVariant)
//                            ) {
//                                Box(
//                                    modifier = Modifier
//                                        .fillMaxWidth(charProgress)
//                                        .fillMaxHeight()
//                                        .background(
//                                            when {
//                                                charProgress >= 1f -> colorScheme.primary
//                                                charProgress >= 0.7f -> colorScheme.tertiary
//                                                else -> colorScheme.secondary
//                                            }
//                                        )
//                                )
//                            }
//
//                            Text(
//                                text = "$currentChars/$targetChars",
//                                style = MaterialTheme.typography.labelSmall,
//                                color = colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
//                                fontSize = 9.sp,
//                                modifier = Modifier.padding(top = 1.dp)
//                            )
//                        }
//
//
//
//                        // ✅ THREE DOTS - HORIZONTAL with popup
//                        Box {
//                            Row(
//                                horizontalArrangement = Arrangement.spacedBy(2.dp),
//                                verticalAlignment = Alignment.CenterVertically,
//                                modifier = Modifier
//                                    .clickable(
//                                        interactionSource = remember { MutableInteractionSource() },
//                                        indication = null,
//                                        onClick = { showMoreHoriz = !showMoreHoriz }
//                                    )
//                                    .padding(4.dp)
//                            ) {
//                                repeat(3) {
//                                    Box(
//                                        modifier = Modifier
//                                            .size(3.dp)
//                                            .clip(RoundedCornerShape(50))
//                                            .background(colorScheme.onSurfaceVariant)
//                                    )
//                                }
//                            }
//
//                            // ✅ Popup with Edit and About (like CardVaultTextEditor)
//                            if (showMoreHoriz) {
//                                val popupOffset = remember(density) {
//                                    IntOffset(
//                                        x = with(density) { 0.dp.toPx() }.toInt(),
//                                        y = with(density) { 40.dp.toPx() }.toInt()
//                                    )
//                                }
//                                Popup(
//                                    alignment = Alignment.TopEnd,
//                                    offset = popupOffset,
//                                    onDismissRequest = { showMoreHoriz = false },
//                                    properties = PopupProperties(
//                                        focusable = true,
//                                        dismissOnBackPress = true,
//                                        dismissOnClickOutside = true
//                                    ),
//                                ) {
//                                    Card(
//                                        modifier = Modifier
//                                            .padding(horizontal = 10.dp)
//                                            .wrapContentWidth()
//                                            .border(
//                                                width = 0.7.dp,
//                                                color = colorScheme.outline.copy(alpha = 0.25f),
//                                                shape = RoundedCornerShape(12.dp)
//                                            )
//                                            .padding(vertical = 3.5.dp, horizontal = 1.dp)
//                                            .clip(RoundedCornerShape(12.dp))
//                                            .background(
//                                                color = colorScheme.surfaceContainerLowest
//                                            ),
//                                        colors = CardDefaults.cardColors(
//                                            containerColor = Color.Transparent
//                                        )
//                                    ) {
//                                        Column(
//                                            modifier = Modifier
//                                                .wrapContentWidth()
//                                                .background(
//                                                    color = colorScheme.surfaceVariant.copy(alpha = 0.5f),
//                                                )
//                                        ) {
//                                            // Edit option
//                                            Row(
//                                                modifier = Modifier
//                                                    .fillMaxWidth()
//                                                    .clickable(
//                                                        interactionSource = remember { MutableInteractionSource() },
//                                                        indication = null
//                                                    ) {
//                                                        showMoreHoriz = false
//                                                        onEditSentence() // Open AddSentence with content
//                                                    }
//                                                    .background(Color.Transparent)
//                                                    .padding(horizontal = 14.dp, vertical = 8.dp),
//                                                verticalAlignment = Alignment.CenterVertically,
//                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
//                                            ) {
//                                                Text(
//                                                    text = "edit",
//                                                    fontSize = 12.sp,
//                                                    fontWeight = FontWeight.Medium,
//                                                    color = textColor.copy(alpha = 0.7f)
//                                                )
//                                                Spacer(modifier = Modifier.weight(1f))
//                                                Icon(
//                                                    Icons.Default.Edit,
//                                                    contentDescription = null,
//                                                    modifier = Modifier.size(14.dp),
//                                                    tint = colorScheme.onSurfaceVariant
//                                                )
//                                            }
//
//                                            // About option
//                                            Row(
//                                                modifier = Modifier
//                                                    .fillMaxWidth()
//                                                    .clickable(
//                                                        interactionSource = remember { MutableInteractionSource() },
//                                                        indication = null
//                                                    ) {
//                                                        showMoreHoriz = false
//                                                        showAbout = true
//                                                        }
//                                                    .background(Color.Transparent)
//                                                    .padding(horizontal = 14.dp, vertical = 8.dp),
//                                                verticalAlignment = Alignment.CenterVertically,
//                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
//                                            ) {
//                                                Text(
//                                                    text = "about",
//                                                    fontSize = 12.sp,
//                                                    fontWeight = FontWeight.Medium,
//                                                    color = textColor.copy(alpha = 0.7f)
//                                                )
//                                                Spacer(modifier = Modifier.weight(1f))
//                                                Icon(
//                                                    Icons.Default.Info,
//                                                    contentDescription = null,
//                                                    modifier = Modifier.size(14.dp),
//                                                    tint = colorScheme.onSurfaceVariant
//                                                )
//                                            }
//
//                                            Row(
//                                                modifier = Modifier
//                                                    .fillMaxWidth()
//                                                    .clickable(
//                                                        interactionSource = remember { MutableInteractionSource() },
//                                                        indication = null
//                                                    ) {
//                                                        onSuspend()
//                                                        isSuspended = !isSuspended
//                                                        showMoreHoriz = false
//                                                    }
//                                                    .background(
//                                                        color = if (!isSuspended) {
//                                                            colorScheme.primaryContainer.copy(alpha = 0.3f)
//                                                        } else {
//                                                            Color.Transparent
//                                                        }
//                                                    )
//                                                    .padding(horizontal = 14.dp, vertical = 8.dp),
//                                                verticalAlignment = Alignment.CenterVertically,
//                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
//                                            ) {
//                                                Text(
//                                                    text = if (isSuspended) "unsuspend" else "suspend",
//                                                    fontSize = 12.sp,
//                                                    fontWeight = if (!isSuspended) FontWeight.Medium else FontWeight.Normal,
//                                                    color = if (!isSuspended) {
//                                                        colorScheme.primary
//                                                    } else {
//                                                        textColor.copy(alpha = 0.7f)
//                                                    }
//                                                )
//
//                                                    Spacer(modifier = Modifier.weight(1f))
//                                                    Icon(
//                                                        Icons.Default.History,
//                                                        contentDescription = null,
//                                                        modifier = Modifier.size(14.dp),
//                                                        tint = if (!isSuspended) colorScheme.primary else colorScheme.onSurfaceVariant
//                                                    )
//
//                                                }
//
//
//
//                                            Row(
//                                                modifier = Modifier
//                                                    .fillMaxWidth()
//                                                    .clickable(
//                                                        interactionSource = remember { MutableInteractionSource() },
//                                                        indication = null
//                                                    ) {
//                                                        onDelete()
//                                                        showMoreHoriz = false
//                                                    }
//                                                    .background(
//                                                        color = if (!isSuspended) {
//                                                            Color.Transparent
//                                                        } else {
//                                                            colorScheme.errorContainer.copy(alpha = 0.1f)
//                                                        }
//                                                    )
//                                                    .padding(horizontal = 14.dp, vertical = 8.dp),
//                                                verticalAlignment = Alignment.CenterVertically,
//                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
//                                            ) {
//                                                Text(
//                                                    text = "delete permanently",
//                                                    fontSize = 12.sp,
//                                                    fontWeight = if (!isSuspended) FontWeight.Medium else FontWeight.Normal,
//                                                    color = if (!isSuspended) {
//                                                        textColor.copy(alpha = 0.7f)
//                                                    } else {
//                                                        colorScheme.onErrorContainer
//                                                    }
//                                                )
//                                                if (isSuspended) {
//                                                    Spacer(modifier = Modifier.weight(1f))
//                                                    Icon(
//                                                        Icons.Default.DeleteForever,
//                                                        contentDescription = null,
//                                                        modifier = Modifier.size(14.dp),
//                                                        tint = colorScheme.onErrorContainer
//                                                    )
//                                                }
//                                            }
//
//
//
//
//
//                                        }
//                                    }
//                                }
//                            }
//                        }
//                    }
//
//                    Card(
//                        modifier = Modifier
//                            .fillMaxWidth()
//                            .padding(vertical = 0.5.dp, horizontal = 10.dp)
//                            .weight(1f),
//                        shape = RoundedCornerShape(
//                            28.dp
////                            topStart = 28.dp,
////                            topEnd = 28.dp,
////                            bottomStart = 26.dp,
////                            bottomEnd = 26.dp
//                        ),
//                        colors = CardDefaults.cardColors(containerColor = colorScheme.surfaceDim),
//                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
//                    ) {
//                        var showZoomIndicatorLocal by remember { mutableStateOf(false) }
//
//                        Box(
//                            modifier = Modifier
//                                .fillMaxSize()
//                                .background(colorScheme.surfaceDim)
//                                .clip(RoundedCornerShape(9.dp))
//                                .pointerInput(Unit) {
//                                    var zoomJob: Job? = null
//                                    awaitPointerEventScope {
//                                        while (true) {
//                                            val event = awaitPointerEvent()
//                                            val pressedChanges = event.changes.filter { it.pressed }
//
//                                            if (pressedChanges.size >= 2) {
//                                                val zoom = event.calculateZoom()
//                                                if (zoom != 1f) {
//                                                    handleContentZoom(zoom)
//                                                    zoomJob?.cancel()
//                                                    showZoomIndicatorLocal = true
//                                                    zoomJob = coroutineScope.launch {
//                                                        delay(4500)
//                                                        showZoomIndicatorLocal = false
//                                                    }
//                                                }
//                                            }
//                                        }
//                                    }
//                                }
//                        ) {
//                            Column(modifier = Modifier.fillMaxSize()) {
//                                // Main content area with proper bottom spacing
//
//                                    Column(
//                                        modifier = Modifier
//                                            .fillMaxWidth()
//                                            .weight(1f)
//                                            .clip(shape = RoundedCornerShape(20.dp)).verticalScroll(rememberScrollState())
//                                    ) {
//                                            ClickableText(
//                                                text = previewContent,
//                                                modifier = Modifier
//                                                    .fillMaxWidth()
//                                                    .padding(horizontal = 14.dp, vertical = 16.dp),
//                                                style = TextStyle(
//                                                    fontSize = contentTextSize.sp,
//                                                    color = colorScheme.onSurface.copy(0.88f),
//                                                    fontWeight = FontWeight.W400,
//                                                    lineHeight = contentLineHeight.sp
//                                                ),
//                                                onClick = { offset ->
//                                                    previewContent
//                                                        .getStringAnnotations(
//                                                            "spoiler",
//                                                            offset,
//                                                            offset
//                                                        )
//                                                        .firstOrNull()?.let { annotation ->
//                                                            val index =
//                                                                annotation.item.toIntOrNull()
//                                                                    ?: return@let
//                                                            if (index in revealedSpoilers)
//                                                                revealedSpoilers.remove(index)
//                                                            else
//                                                                revealedSpoilers.add(index)
//                                                        }
//                                                }
//                                            )
//
//
//                                            Spacer(Modifier.weight(1f))
//
//
//                                            TagsRow(
//                                                selectedTags = selectedTags,
//                                                tagChipModifier = Modifier
//                                                    .wrapContentHeight()
//                                                    .border(
//                                                        width = 0.6.dp,
//                                                        color = colorScheme.onSurfaceVariant.copy(
//                                                            alpha = 0.25f
//                                                        ),
//                                                        shape = RoundedCornerShape(5.5.dp)
//                                                    )
//                                                    .background(Color.Transparent)
//                                                    .padding(horizontal = 9.dp, vertical = 1.8.dp),
//                                                tagChipColor = colorScheme.onSurface.copy(0.56f),
//                                                textColor = colorScheme.onBackground.copy(alpha = 0.8f),
//                                                onOpenTagManagementDialog = onOpenTagManagementDialog,
//                                                colorScheme = colorScheme,
//                                                modifier = Modifier.padding(
//                                                    top = 12.dp,
//                                                    bottom = 7.dp,
//                                                    start = 6.dp,
//                                                    end = 6.dp
//                                                )
//                                            )
//
//
//
//                                        // Extra bottom padding for scroll comfort
//
//                                    }
//
//
//
//
//                                    // Clean review input area
//                                    Box(
//                                        modifier = Modifier
//                                            .fillMaxWidth().padding(horizontal = 5.dp, vertical = 5.dp)
//                                            .clip(RoundedCornerShape(20.dp))
//                                            .background(colorScheme.background.copy(0.04f))
//                                            .border(
//                                                width = 1.dp,
//                                                color = colorScheme.outline.copy(alpha = 0.3f),
//                                                shape = RoundedCornerShape(20.dp)
//                                            )
//
//                                    ) {
//                                        if (isPreview) {
//
//                                            val reviewPreviewContent =
//                                                buildPreviewAnnotatedString(
//                                                    text = textFieldValue.text,
//                                                    revealedSpoilers = revealedSpoilers,
//                                                    colorScheme = colorScheme,
//                                                    currentTextSize = contentTextSize
//                                                )
//
//                                            Box(
//                                                Modifier
//
//                                                    .clip(RoundedCornerShape(20.dp)).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp)
//                                            ) {
//
//                                                ClickableText(
//                                                    text = reviewPreviewContent,
//                                                    modifier = Modifier
//                                                        .fillMaxWidth() .heightIn(min = 45.dp, max = 140.dp)
//                                                       ,
//                                                    style = TextStyle(
//                                                        fontSize = contentTextSize.sp,
//                                                        color = colorScheme.onSurface.copy(0.88f),
//                                                        fontWeight = FontWeight.W400,
//                                                        lineHeight = contentLineHeight.sp
//                                                    ),
//                                                    onClick = { offset ->
//                                                        reviewPreviewContent
//                                                            .getStringAnnotations(
//                                                                "spoiler",
//                                                                offset,
//                                                                offset
//                                                            )
//                                                            .firstOrNull()?.let { annotation ->
//                                                                val index =
//                                                                    annotation.item.toIntOrNull()
//                                                                        ?: return@let
//                                                                if (index in revealedSpoilers)
//                                                                    revealedSpoilers.remove(index)
//                                                                else
//                                                                    revealedSpoilers.add(index)
//                                                            }
//                                                    }
//                                                )
//                                            }
//
//
//                                        } else {
//
//
//
//                                            BasicTextField(
//                                                value = textFieldValue,
//                                                onValueChange = { onTextChange(it) },
//                                                keyboardOptions = KeyboardOptions(
//                                                    autoCorrect = false,
//                                                    keyboardType = KeyboardType.Text,
//                                                    imeAction = ImeAction.Default
//                                                ),
//                                                modifier = Modifier
//                                                    .fillMaxWidth()
//                                                    .padding(horizontal = 16.dp, vertical = 12.dp)
//                                                    .heightIn(min = 45.dp, max = 140.dp)
//                                                    .focusRequester(focusRequester),
//                                                textStyle = TextStyle(
//                                                    fontSize = reviewTextSize.sp,
//                                                    color = colorScheme.onSurface.copy(0.88f),
//                                                    fontWeight = FontWeight.W400,
//                                                    lineHeight = reviewLineHeight.sp
//                                                ),
//                                                cursorBrush = SolidColor(colorScheme.primary),
//                                                decorationBox = { innerTextField ->
//
//                                                    innerTextField()
//                                                }
//
//                                            )
//                                        }
//                                    }
//
//                            }
//
//                            // Zoom indicator - unchanged
//                            androidx.compose.animation.AnimatedVisibility(
//                                visible = showZoomIndicatorLocal,
//                                modifier = Modifier.align(Alignment.TopEnd),
//                                enter = fadeIn(),
//                                exit = fadeOut()
//                            ) {
//                                Row(
//                                    verticalAlignment = Alignment.CenterVertically,
//                                    modifier = Modifier
//                                        .padding(horizontal = 17.dp, vertical = 15.dp)
//                                        .background(
//                                            colorScheme.scrim.copy(alpha = 0.25f),
//                                            RoundedCornerShape(8.dp)
//                                        )
//                                        .padding(horizontal = 7.dp, vertical = 4.dp)
//                                ) {
//                                    Text(
//                                        text = "${((contentTextSize / 16f) * 100).toInt()}%",
//                                        style = MaterialTheme.typography.labelSmall,
//                                        color = colorScheme.onSurface.copy(alpha = 0.8f),
//                                        modifier = Modifier.padding(end = 6.dp)
//                                    )
//                                    IconButton(
//                                        onClick = {
//                                            contentTextSize = 16f
//                                            contentLineHeight = 19f
//                                            showZoomIndicatorLocal = false
//                                        },
//                                        modifier = Modifier.size(24.dp)
//                                    ) {
//                                        Icon(
//                                            Icons.Default.ZoomOutMap,
//                                            "Reset zoom",
//                                            tint = colorScheme.onSurface.copy(alpha = 0.7f),
//                                            modifier = Modifier.size(14.dp)
//                                        )
//                                    }
//                                }
//                            }
//                        }
//                    }
//
//                    SwipeableBottomToolbar(
//                        textFieldValue = textFieldValue,
//                        applyFormat = ::applyFormat,
//                        canUndo = canUndo,
//                        canRedo = canRedo,
//                        applyUndo = ::applyUndo,
//                        applyRedo = ::applyRedo,
//                        colorScheme = colorScheme,
//                        onNavigate = { direction ->
//                            // ✅ Save: Navigate, clear undo/redo, reset text, exit preview, restore focus
//                            onNavigate(direction, textFieldValue.text)
//                            clearUndoManager()
//                            textFieldValue = TextFieldValue(
//                                undoManager.getCurrentText(),
//                                TextRange(undoManager.getCurrentCursor())
//                            )
//                            isPreview = false
//                            focusRequester.requestFocus()
//                        },
//                        shouldSave = ::shouldSave,
//                        saveButtonText = "save review",
//                        modifier = Modifier,
//                        onClear = {
//                            textFieldValue = TextFieldValue("", TextRange(0))
//                            isPreview = false
//                            focusRequester.requestFocus()
//                        },
//                        onCancel = {
//                            isPreview = false
//                            focusRequester.requestFocus()
//                        },
//                        textFieldFocusRequester = focusRequester
//                            ,
//                        onDismiss = {
//                            onDismiss()
//                        }
//
//                    )
//                }
//            }
//        }
//    }
//
//
//    if(showAbout){
//        AboutBottomSheet(
//            card = card!!,
//            onDismiss = { showAbout = false} ,
//            onUpdateReview = { onEditCard(it)},
//        )
//
//    }
//
//
//}