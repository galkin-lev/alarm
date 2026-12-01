package mob.alarm.solupp.features.card_vault.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import mob.alarm.solupp.features.card_vault.data.Tag
import mob.alarm.solupp.features.common.util.setLongSaver

// Card Retype tag ID
private const val CARD_RETYPE_TAG_ID = 0L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagSelectionDialog(
    title: String = "select tags",
    availableTags: List<Tag>,
    selectedTagIds: Set<Long>,
    onDismiss: () -> Unit,
    onConfirm: (includeTags: Set<Long>) -> Unit,
    onCreateTag: (name: String, color: Int, onSuccess: (Tag) -> Unit) -> Unit,
    onEditTag: (tag: Tag) -> Unit,
    onDeleteTag: (id: Long) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val primaryAlpha = colorScheme.secondary.copy(0.9f)

    var localSelectedTagIds by rememberSaveable(stateSaver = setLongSaver) {
        mutableStateOf(
            selectedTagIds.filter { id -> availableTags.any { it.id == id } }.toSet()
        )
    }

    var showCreateTagDialog by rememberSaveable { mutableStateOf(false) }
    var editingTag by remember { mutableStateOf<Tag?>(null) }

    // Separate custom tags from card retype tag
    val customTags = availableTags.filter { it.id != CARD_RETYPE_TAG_ID }
//    val hasCardRetypeTag = availableTags.any { it.id == CARD_RETYPE_TAG_ID }
    val isCardRetypeSelected = localSelectedTagIds.contains(CARD_RETYPE_TAG_ID)

    // Check if all custom tags are selected
    val allCustomSelected = customTags.isNotEmpty() &&
            customTags.all { localSelectedTagIds.contains(it.id) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(500.dp)
                .padding(horizontal = 19.dp),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(
                containerColor = colorScheme.surfaceContainerLowest
            ),
            elevation = CardDefaults.cardElevation(6.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                // ============================================================
                // TOP ROW: Title + Actions
                // ============================================================
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = colorScheme.onBackground.copy(alpha = 0.8f),
                        modifier = Modifier.fillMaxWidth(0.7f)
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        // Select/Deselect All button - ONLY affects custom tags
                        IconButton(
                            onClick = {
                                val cardRetypeId = if (isCardRetypeSelected) {
                                    setOf(CARD_RETYPE_TAG_ID)
                                } else {
                                    emptySet()
                                }

                                localSelectedTagIds = if (allCustomSelected) {
                                    // Deselect all custom tags, keep card retype if selected
                                    cardRetypeId
                                } else {
                                    // Select all custom tags, keep card retype if selected
                                    val ids = customTags.map { it.id }.toMutableSet()
                                    if (isCardRetypeSelected) {
                                        ids.add(CARD_RETYPE_TAG_ID)
                                    }
                                    ids
                                }
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                if (allCustomSelected) Icons.Default.Deselect else Icons.Default.SelectAll,
                                contentDescription = if (allCustomSelected) "deselect all" else "select all",
                                tint = primaryAlpha,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        // Add New Tag button
                        IconButton(
                            onClick = { showCreateTagDialog = true },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = "add new tag",
                                tint = primaryAlpha,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))

                // ============================================================
                // STANDARD TAGS ROW (All + Card Retype)
                // ============================================================
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape,
                    colors = CardDefaults.cardColors(
                        containerColor = colorScheme.surfaceContainerHigh.copy(alpha = 0.37f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, top = 9.dp, bottom = 9.dp),
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // "All" - DUMMY BUTTON, always selected visually, doesn't affect selection
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(13.dp)
                        ) {
                            RadioButton(
                                modifier = Modifier.size(18.dp),
                                selected = true,
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = primaryAlpha
                                ),
                                enabled = true,
                                onClick = {  },
                            )
                            Text(
                                text = "all",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = primaryAlpha
                            )
                        }

                        Spacer(Modifier.fillMaxWidth(0.25f))

                        // "Card Retype" tag - Normal tag with checkbox
                        Row(
                            modifier = Modifier
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    localSelectedTagIds = if (isCardRetypeSelected) {
                                        localSelectedTagIds - CARD_RETYPE_TAG_ID
                                    } else {
                                        localSelectedTagIds + CARD_RETYPE_TAG_ID
                                    }
                                },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(15.5.dp)
                        ) {
                            Checkbox(
                                checked = isCardRetypeSelected,
                                onCheckedChange = {
                                    localSelectedTagIds = if (isCardRetypeSelected) {
                                        localSelectedTagIds - CARD_RETYPE_TAG_ID
                                    } else {
                                        localSelectedTagIds + CARD_RETYPE_TAG_ID
                                    }
                                },
                                modifier = Modifier.size(18.dp),
                                colors = CheckboxDefaults.colors(
                                    checkedColor = primaryAlpha
                                )
                            )
                            Text(
                                text = "card retype",
                                fontSize = 13.sp,
                                fontWeight = if (isCardRetypeSelected) FontWeight.Medium else FontWeight.Normal,
                                color = if (isCardRetypeSelected) {
                                    primaryAlpha
                                } else {
                                    colorScheme.onSurface.copy(alpha = 0.6f)
                                },
                            )
                        }
                    }
                }

                // Thin horizontal line
                Divider(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 15.dp),
                    thickness = 0.5.dp,
                    color = colorScheme.outlineVariant.copy(alpha = 0.4f)
                )

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .clip(
                            shape = RoundedCornerShape(
                                topStart = 0.dp,
                                topEnd = 0.dp,
                                bottomStart = 12.dp,
                                bottomEnd = 12.dp
                            )
                        )
                ) {
                    item("spacer") { Spacer(Modifier.height(15.dp)) }

                    // ============================================================
                    // CUSTOM TAGS LIST
                    // ============================================================
                    if (customTags.isEmpty()) {
                        if (customTags.isEmpty()) {
                            item("custom_tags") {

                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(vertical = 20.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        Icons.Default.LabelOff,
                                        contentDescription = null,
                                        tint = colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                        modifier = Modifier.size(45.dp)
                                    )
                                    Spacer(modifier = Modifier.width(20.dp))
                                    Text(
                                        text = "no custom tags\npress + to add new",
                                        color = colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                        fontSize = 12.5.sp
                                    )
                                }
                            }

                            }
                    } else {
                        items(
                            items = customTags,
                            key = { it.id }
                        ) { tag ->
                            TagSelectionItem(
                                tag = tag,
                                isSelected = localSelectedTagIds.contains(tag.id),
                                onToggle = {
                                    localSelectedTagIds = if (localSelectedTagIds.contains(tag.id)) {
                                        localSelectedTagIds - tag.id
                                    } else {
                                        localSelectedTagIds + tag.id
                                    }
                                },
                                onLongPress = { editingTag = tag },
                                colorScheme = colorScheme
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // ============================================================
                // BOTTOM: Cancel + Confirm Buttons
                // ============================================================
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        Text(
                            text = "cancel",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }

                    TextButton(
                        onClick = {
                            onConfirm(localSelectedTagIds)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        Text(
                            text = "confirm",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = colorScheme.tertiary
                        )
                    }
                }
            }
        }
    }

    // ============================================================
    // CREATE TAG DIALOG
    // ============================================================
    if (showCreateTagDialog) {
        AddEditTagDialog(
            onDismiss = { showCreateTagDialog = false },
            onConfirm = { name, color ->
                onCreateTag(name, color ){}

                showCreateTagDialog = false
            },

        )
    }

    // ============================================================
    // EDIT TAG DIALOG
    // ============================================================
    if (editingTag != null) {
        AddEditTagDialog(
            initialName = editingTag!!.name,
            initialColor = editingTag!!.color,
            isEditing = true,
            onDismiss = { editingTag = null },
            onConfirm = { name, color ->
                onEditTag(editingTag!!.copy(name = name, color = color))
                editingTag = null
            },
            onDeleteTag = { onDeleteTag(editingTag!!.id) }
        )
    }
}

// ============================================================
// TAG SELECTION ITEM
// ============================================================

@Composable
private fun TagSelectionItem(
    tag: Tag,
    isSelected: Boolean,
    onToggle: () -> Unit,
    onLongPress: () -> Unit,
    colorScheme: ColorScheme
) {
    val primaryAlpha = colorScheme.secondary.copy(0.9f)
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onToggle
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onToggle,
                onLongClick = onLongPress
            )
            .background(
                color = if (isSelected) {
                    colorScheme.onBackground.copy(alpha = 0.05f)
                } else {
                    Color.Transparent
                },
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Color indicator
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(CircleShape)
                .background(Color(tag.color))
        )

        // Tag name - horizontally scrollable
        Text(
            text = tag.name,
            fontSize = 15.sp,
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Normal,
            color = if (isSelected) {
                colorScheme.onBackground.copy(0.85f)
            } else {
                colorScheme.onSurface.copy(0.66f)
            },
            maxLines = 1,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 5.dp)
                .horizontalScroll(rememberScrollState())
        )


        // Checkbox
        Checkbox(
            checked = isSelected,
            onCheckedChange = { onToggle() },
            modifier = Modifier.size(22.dp),
            colors = CheckboxDefaults.colors(
                checkedColor = primaryAlpha,
            )
        )
    }
}