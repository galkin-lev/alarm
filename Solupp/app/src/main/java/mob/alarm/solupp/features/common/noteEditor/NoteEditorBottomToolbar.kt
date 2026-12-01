package mob.alarm.solupp.features.common.noteEditor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Composable
fun NoteEditorBottomToolbar(
    textFieldValue: TextFieldValue,
    applyFormat: (String, Int) -> Unit,
    canUndo: Boolean,
    canRedo: Boolean,
    applyUndo: () -> Unit,
    applyRedo: () -> Unit,
    colorScheme: ColorScheme,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()

    Card(
        modifier = modifier,
        shape = CircleShape,
        colors = CardDefaults.cardColors(containerColor = colorScheme.surfaceDim),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 8.5.dp,
                    end = 18.6.dp,
                    top = 4.dp,
                    bottom = 4.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Formatting buttons group
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .border(1.dp, colorScheme.outlineVariant, CircleShape)
                    .padding(4.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Bold Button
                    IconButton(
                        onClick = {
                            toggleMarkdown(textFieldValue) { newValue ->
                                applyFormat(newValue.text, newValue.selection.start)
                            }
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Default.FormatBold, "Bold",
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(24.dp)
                            .background(colorScheme.outlineVariant)
                    )

                    // Decoration Apply Button (Underline/Strikethrough)
                    val items = listOf(0, 1) // 0=underline, 1=strikethrough
                    var currentIndex by remember { mutableStateOf(0) }
                    var dragOffset by remember { mutableFloatStateOf(0f) }
                    val density = LocalDensity.current
                    val iconSizePx = with(density) { 36.dp.toPx() }

                    IconButton(
                        onClick = {
                            val currentMode = items[currentIndex]
                            when (currentMode) {
                                0 -> toggleUnderline(textFieldValue) { newValue ->
                                    applyFormat(
                                        newValue.text,
                                        newValue.selection.start
                                    )
                                }

                                1 -> toggleStrikethrough(textFieldValue) { newValue ->
                                    applyFormat(
                                        newValue.text,
                                        newValue.selection.start
                                    )
                                }
                            }
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clipToBounds()
                                .pointerInput(Unit) {
                                    detectDragGestures(
                                        onDragStart = { dragOffset = 0f },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            dragOffset =
                                                (dragOffset + dragAmount.y).coerceIn(
                                                    -iconSizePx,
                                                    iconSizePx
                                                )
                                        },
                                        onDragEnd = {
                                            if (dragOffset > iconSizePx * 0.3f) {
                                                currentIndex =
                                                    (currentIndex + 1).mod(
                                                        items.size
                                                    )
                                            } else if (dragOffset < -iconSizePx * 0.3f) {
                                                currentIndex =
                                                    (currentIndex - 1).mod(
                                                        items.size
                                                    )
                                            }
                                            dragOffset = 0f
                                        },
                                        onDragCancel = { dragOffset = 0f }
                                    )
                                }
                        ) {
                            // Previous icon (from top)
                            val prevIndex =
                                (currentIndex - 1).mod(items.size)
                            Icon(
                                if (items[prevIndex] == 0) Icons.Default.FormatUnderlined
                                else Icons.Default.FormatStrikethrough,
                                if (items[prevIndex] == 0) "Apply Underline" else "Apply Strikethrough",
                                tint = colorScheme.onSurfaceVariant.copy(
                                    alpha = 0.5f
                                ),
                                modifier = Modifier
                                    .size(20.dp)
                                    .offset {
                                        IntOffset(
                                            0,
                                            (dragOffset - iconSizePx).toInt()
                                        )
                                    }
                                    .align(Alignment.Center)
                            )

                            // Current icon
                            Icon(
                                if (items[currentIndex] == 0) Icons.Default.FormatUnderlined
                                else Icons.Default.FormatStrikethrough,
                                if (items[currentIndex] == 0) "Apply Underline" else "Apply Strikethrough",
                                tint = colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(20.dp)
                                    .offset {
                                        IntOffset(
                                            0,
                                            dragOffset.toInt()
                                        )
                                    }
                                    .align(Alignment.Center)
                            )

                            // Next icon (from bottom)
                            val nextIndex =
                                (currentIndex + 1).mod(items.size)
                            Icon(
                                if (items[nextIndex] == 0) Icons.Default.FormatUnderlined
                                else Icons.Default.FormatStrikethrough,
                                if (items[nextIndex] == 0) "Apply Underline" else "Apply Strikethrough",
                                tint = colorScheme.onSurfaceVariant.copy(
                                    alpha = 0.5f
                                ),
                                modifier = Modifier
                                    .size(20.dp)
                                    .offset {
                                        IntOffset(
                                            0,
                                            (dragOffset + iconSizePx).toInt()
                                        )
                                    }
                                    .align(Alignment.Center)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(24.dp)
                            .background(colorScheme.outlineVariant)
                    )

                    // Big Button
                    IconButton(
                        onClick = {
                            toggleBig(textFieldValue) { newValue ->
                                applyFormat(newValue.text, newValue.selection.start)
                            }
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Default.TextIncrease, "Big",
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(24.dp)
                            .background(colorScheme.outlineVariant)
                    )

                    // Small Button
                    IconButton(
                        onClick = {
                            toggleSmall(textFieldValue) { newValue ->
                                applyFormat(newValue.text, newValue.selection.start)
                            }
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Default.TextDecrease, "Small",
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(24.dp)
                            .background(colorScheme.outlineVariant)
                    )

                    // Spoiler Button
                    IconButton(
                        onClick = {
                            toggleSpoiler(textFieldValue) { newValue ->
                                applyFormat(newValue.text, newValue.selection.start)
                            }
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Default.VisibilityOff, "Spoiler",
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Bullet Button
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable {
                        val text = textFieldValue.text
                        val cursor = textFieldValue.selection.start
                        val atLineStart =
                            cursor == 0 || (cursor > 0 && text[cursor - 1] == '\n')
                        val prefix = if (atLineStart) "" else "\n"
                        val newText =
                            text.substring(
                                0,
                                cursor
                            ) + prefix + "• " + text.substring(
                                cursor
                            )
                        val newCursor = cursor + prefix.length + 2
                        applyFormat(newText, newCursor)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.FormatListBulleted,
                    "Bullet",
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            Row(
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Undo Button with combined click and hold
                var undoHoldJob by remember { mutableStateOf<Job?>(null) }
                var isUndoHolding by remember { mutableStateOf(false) }
                var isPressed by remember { mutableStateOf(false) }

                Box(
                    modifier = Modifier
                        .size(35.dp)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = { offset ->
                                    isPressed = true
                                    isUndoHolding = false

                                    val holdJob = coroutineScope.launch {
                                        delay(340)
                                        if (isActive) {
                                            isUndoHolding = true
                                            while (isActive && canUndo) {
                                                applyUndo()
                                                delay(125)
                                            }
                                        }
                                    }

                                    try {
                                        awaitRelease()
                                    } finally {
                                        holdJob.cancel()
                                        undoHoldJob?.cancel()
                                        undoHoldJob = null
                                        isPressed = false

                                        if (!isUndoHolding && canUndo) {
                                            applyUndo()
                                        }

                                        isUndoHolding = false
                                    }
                                }
                            )
                        }
                ) {
                    Icon(
                        Icons.Default.Undo,
                        if (isUndoHolding) "Holding - Auto Undo" else "Undo (hold for auto)",
                        tint = if (canUndo) colorScheme.onSurfaceVariant
                        else colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                        modifier = Modifier
                            .size(20.4.dp)
                            .align(Alignment.Center)
                    )
                }

                // Redo Button with combined click and hold
                var redoHoldJob by remember { mutableStateOf<Job?>(null) }
                var isRedoHolding by remember { mutableStateOf(false) }
                var isRedoPressed by remember { mutableStateOf(false) }

                Box(
                    modifier = Modifier
                        .size(35.dp)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = { offset ->
                                    isRedoPressed = true
                                    isRedoHolding = false

                                    val holdJob = coroutineScope.launch {
                                        delay(340)
                                        if (isActive) {
                                            isRedoHolding = true
                                            while (isActive && canRedo) {
                                                applyRedo()
                                                delay(125)
                                            }
                                        }
                                    }

                                    try {
                                        awaitRelease()
                                    } finally {
                                        holdJob.cancel()
                                        redoHoldJob?.cancel()
                                        redoHoldJob = null
                                        isRedoPressed = false

                                        if (!isRedoHolding && canRedo) {
                                            applyRedo()
                                        }

                                        isRedoHolding = false
                                    }
                                }
                            )
                        }
                ) {
                    Icon(
                        Icons.Default.Redo,
                        if (isRedoHolding) "Holding - Auto Redo" else "Redo (hold for auto)",
                        tint = if (canRedo) colorScheme.onSurfaceVariant
                        else colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                        modifier = Modifier
                            .size(20.4.dp)
                            .align(Alignment.Center)
                    )
                }
            }
        }
    }
}