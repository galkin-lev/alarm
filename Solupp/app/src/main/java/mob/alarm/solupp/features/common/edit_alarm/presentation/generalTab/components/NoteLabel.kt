package mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.components

import android.R.attr.maxWidth
import android.util.Log
import androidx.compose.foundation.background
import mob.alarm.solupp.features.common.noteEditor.NoteDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mob.alarm.solupp.features.common.edit_alarm.presentation.SoundTab.sound_list_item.DeleteOverlaySection
import mob.alarm.solupp.features.common.noteEditor.buildPreviewAnnotatedString


@Composable
fun NoteLabel(
    modifier: Modifier = Modifier,

    note: String = "",
    onSave: (String) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    var showNoteEditor by remember { mutableStateOf(false) }
    val revealedSpoilers = remember { mutableStateListOf<Int>() }
    var showDeleteOverlay by remember { mutableStateOf(false) }

    val previewString = buildPreviewAnnotatedString(
        text = note,
        revealedSpoilers = revealedSpoilers,
        colorScheme = colorScheme
    )

    if (showNoteEditor) {
        NoteDialog(
            onDismiss = { showNoteEditor = false },
            initialText = note,
            onSave = {
                showNoteEditor = false
                onSave(it)
            },
            dialogueTopBarText = "Label/Note"
        )
    }

    Column(
        modifier = modifier
            .padding(horizontal = 13.dp)
            .heightIn(max = 20_000.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = { showNoteEditor = true },
                    onLongClick = {
                        Log.d("NoteLabel", "Long click detected")
                        showDeleteOverlay = true
                    },
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(0.14f)
                    .height(1.dp)
                    .background(colorScheme.onSurface.copy(alpha = 0.12f))
            )

            Text(
                text = "Label/Note",
                style = MaterialTheme.typography.displayMedium,
                fontSize = 15.7.sp,
                color = colorScheme.onBackground.copy(alpha = 0.73f),
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(colorScheme.onSurface.copy(alpha = 0.12f))
            )
        }

        if (note.isEmpty()) {

            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }) {
                        showNoteEditor = true
                    },
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                Spacer(
                    modifier = Modifier
                        .weight(0.13f)
                )

                Text(
                    text = "none added",
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurface.copy(0.7f),
                )

                Spacer(
                    Modifier.weight(1f)
                )


            }

        } else {
            // Note content area – long press triggers delete overlay
            Box(
                modifier = Modifier
                    .fillMaxWidth().padding(horizontal = 10.dp, vertical = 1.dp)
                    .height(IntrinsicSize.Max)
            ) {
                ClickableText(
                    text = previewString,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 19000.dp),
                    style = TextStyle(
                        fontSize = 16.7.sp,
                        color = colorScheme.onSurfaceVariant.copy(0.9f)
                    ),
                    onClick = { offset ->
                        previewString.getStringAnnotations("spoiler", offset, offset)
                            .firstOrNull()?.let { annotation ->
                                val index = annotation.item.toIntOrNull() ?: return@let
                                if (index in revealedSpoilers) {
                                    revealedSpoilers.remove(index)
                                } else {
                                    revealedSpoilers.add(index)
                                }
                            } ?: run {
                            showNoteEditor = true
                        }
                    },
                    overflow = TextOverflow.Ellipsis
                )

                // Delete overlay drawn on top
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .scale(1.05f)

                ) {
                    DeleteOverlaySection(
                        visible = showDeleteOverlay,
                        onRemove = {
                            showDeleteOverlay = false
                            onSave("")
                        },
                        onCancel = { showDeleteOverlay = false },
                        colorScheme = colorScheme,
                    )
                }
            }
        }

        Spacer(Modifier.height(90.dp))
    }
}