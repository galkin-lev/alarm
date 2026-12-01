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

// Card Retype tag ID
private const val CARD_RETYPE_TAG_ID = 0L

// Tag filter states
private enum class TagFilterState {
    INCLUDE,  // Tag is included (AND logic)
    EXCLUDE,  // Tag is excluded
    NEUTRAL   // Tag is neither included nor excluded
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagFilterDialog(
    title: String = "filter by tags",
    availableTags: List<Tag>,
    selectedTags: Set<Long>,      // Tags to include (AND logic)
    deselectedTags: Set<Long>,    // Tags to exclude
    onDismiss: () -> Unit,
    onConfirm: (includeTags: Set<Long>, excludeTags: Set<Long>) -> Unit,
    onCreateTag: (name: String, color: Int, onSuccess: (Tag) -> Unit) -> Unit,
    onEditTag: (tag: Tag) -> Unit,
    onDeleteTag: (id: Long) -> Unit,
    radioButtonAlwaysEnabled: Boolean = false
    ) {
    val colorScheme = MaterialTheme.colorScheme
    val primaryAlpha = colorScheme.secondary.copy(0.9f)

    // Local state for tag filter states
    var tagFilterStates by remember {
        mutableStateOf(
            availableTags.associate { tag ->
                tag.id to when {
                    selectedTags.contains(tag.id) -> TagFilterState.INCLUDE
                    deselectedTags.contains(tag.id) -> TagFilterState.EXCLUDE
                    else -> TagFilterState.NEUTRAL
                }
            }
        )
    }

    // Check if ALL tags are neutral (no filters applied)
    val isAll = remember(tagFilterStates) {
        tagFilterStates.values.all { it == TagFilterState.NEUTRAL }
    }

    var showCreateTagDialog by rememberSaveable { mutableStateOf(false) }
    var editingTag by remember { mutableStateOf<Tag?>(null) }

    // Separate custom tags from card retype tag
    val customTags = availableTags.filter { it.id != CARD_RETYPE_TAG_ID }
//    val hasCardRetypeTag = availableTags.any { it.id == CARD_RETYPE_TAG_ID }
    val cardRetypeState = tagFilterStates[CARD_RETYPE_TAG_ID] ?: TagFilterState.NEUTRAL

    // Check if all custom tags are included
    val allCustomIncluded = customTags.isNotEmpty() &&
            customTags.all { tagFilterStates[it.id] == TagFilterState.INCLUDE }

    // Check if all custom tags are excluded
    val allCustomExcluded = customTags.isNotEmpty() &&
            customTags.all { tagFilterStates[it.id] == TagFilterState.EXCLUDE }

    // Check if all custom tags have some state (not neutral)
    val allCustomHaveState = customTags.isNotEmpty() &&
            customTags.all { tagFilterStates[it.id] != TagFilterState.NEUTRAL }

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
                                if (allCustomIncluded || (allCustomHaveState && !allCustomExcluded)) {
                                    // Deselect all custom tags (set to neutral)
                                    tagFilterStates = tagFilterStates.mapValues { (id, state) ->
                                        if (id != CARD_RETYPE_TAG_ID) {
                                            TagFilterState.NEUTRAL
                                        } else {
                                            state // Keep card retype state
                                        }
                                    }
                                } else {
                                    // Select all custom tags (set to include)
                                    tagFilterStates = tagFilterStates.mapValues { (id, state) ->
                                        if (id != CARD_RETYPE_TAG_ID) {
                                            TagFilterState.INCLUDE
                                        } else {
                                            state // Keep card retype state
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                if (allCustomIncluded || (allCustomHaveState && !allCustomExcluded))
                                    Icons.Default.Deselect
                                else
                                    Icons.Default.SelectAll,
                                contentDescription = if (allCustomIncluded || (allCustomHaveState && !allCustomExcluded))
                                    "deselect all"
                                else
                                    "select all",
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

                Spacer(modifier = Modifier.height(2.dp))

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
                        // "All" button - Clicking it clears all selections
                        Row(
                            modifier = Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                // Clear all filters when "All" is clicked
                                tagFilterStates = tagFilterStates.mapValues { TagFilterState.NEUTRAL }
                            },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(13.dp)
                        ) {
                            RadioButton(
                                modifier = Modifier.size(18.dp),
                                selected = if(radioButtonAlwaysEnabled) true else isAll,
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = primaryAlpha,
                                    unselectedColor = colorScheme.onSurface.copy(alpha = 0.4f),
                                    disabledSelectedColor = primaryAlpha,
                                    disabledUnselectedColor = colorScheme.onSurface.copy(alpha = 0.4f)
                                ),
                                enabled = if(radioButtonAlwaysEnabled) false else !isAll,
                                onClick = {
                                    // Clear all filters when radio button is clicked
                                    tagFilterStates = tagFilterStates.mapValues { TagFilterState.NEUTRAL }
                                },
                            )
                            Text(
                                text = "all",
                                fontSize = 13.sp,
                                fontWeight =  if (isAll || radioButtonAlwaysEnabled) FontWeight.Medium else FontWeight.Normal,
                                color = if (isAll || radioButtonAlwaysEnabled) primaryAlpha else colorScheme.onSurface.copy(alpha = 0.4f)
                            )
                        }

                        Spacer(Modifier.fillMaxWidth(0.25f))

                        // "Card Retype" tag with tri-state checkbox
                        Row(
                            modifier = Modifier
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    tagFilterStates = tagFilterStates.toMutableMap().apply {
                                        val currentState = this[CARD_RETYPE_TAG_ID] ?: TagFilterState.NEUTRAL
                                        this[CARD_RETYPE_TAG_ID] = when (currentState) {
                                            TagFilterState.NEUTRAL -> TagFilterState.INCLUDE
                                            TagFilterState.INCLUDE -> TagFilterState.EXCLUDE
                                            TagFilterState.EXCLUDE -> TagFilterState.NEUTRAL
                                        }
                                    }
                                },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(15.5.dp)
                        ) {
                            // Card retype checkbox
                            Box(
                                modifier = Modifier.size(18.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                when (cardRetypeState) {
                                    TagFilterState.INCLUDE -> {
                                        Checkbox(
                                            checked = true,
                                            onCheckedChange = null,
                                            modifier = Modifier.size(18.dp),
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = primaryAlpha
                                            )
                                        )
                                    }
                                    TagFilterState.EXCLUDE -> {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .background(
                                                    colorScheme.onSurface.copy(alpha = 0.2f),
                                                    RoundedCornerShape(4.dp)
                                                )

                                        ) {
                                            Icon(
                                                Icons.Default.Remove,
                                                contentDescription = "excluded",
                                                tint = colorScheme.onSurface.copy(alpha = 0.6f),
                                                modifier = Modifier.size(12.dp).align(Alignment.Center)
                                            )
                                        }
                                    }
                                    TagFilterState.NEUTRAL -> {
                                        Checkbox(
                                            checked = false,
                                            onCheckedChange = null,
                                            modifier = Modifier.size(18.dp),
                                            colors = CheckboxDefaults.colors(
                                                uncheckedColor = colorScheme.onSurface.copy(alpha = 0.5f)
                                            )
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "card retype",
                                fontSize = 13.sp,
                                fontWeight = when (cardRetypeState) {
                                    TagFilterState.INCLUDE -> FontWeight.Medium
                                    TagFilterState.EXCLUDE -> FontWeight.Medium
                                    TagFilterState.NEUTRAL -> FontWeight.Normal
                                },
                                color = when (cardRetypeState) {
                                    TagFilterState.INCLUDE -> primaryAlpha
                                    TagFilterState.EXCLUDE -> colorScheme.onSurface.copy(alpha = 0.4f)
                                    TagFilterState.NEUTRAL -> colorScheme.onSurface.copy(alpha = 0.6f)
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
                        item("custom_tags") {

                                Row(    modifier = Modifier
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
                    } else {
                        items(
                            items = customTags,
                            key = { it.id }
                        ) { tag ->
                            TagFilterItem(
                                tag = tag,
                                state = tagFilterStates[tag.id] ?: TagFilterState.NEUTRAL,
                                onStateChange = { newState ->
                                    tagFilterStates = tagFilterStates.toMutableMap().apply {
                                        this[tag.id] = newState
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
                            val includeIds = tagFilterStates.filter { it.value == TagFilterState.INCLUDE }.keys
                            val excludeIds = tagFilterStates.filter { it.value == TagFilterState.EXCLUDE }.keys
                            onConfirm(includeIds, excludeIds)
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
                onCreateTag(name, color ){ newTag ->
                   tagFilterStates =  tagFilterStates.toMutableMap().apply {
                        put(newTag.id, TagFilterState.NEUTRAL)
                    }
                }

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
// TAG FILTER ITEM
// ============================================================

@Composable
private fun TagFilterItem(
    tag: Tag,
    state: TagFilterState,
    onStateChange: (TagFilterState) -> Unit,
    onLongPress: () -> Unit,
    colorScheme: ColorScheme
) {
    val primaryAlpha = colorScheme.secondary.copy(0.9f)
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    val newState = when (state) {
                        TagFilterState.NEUTRAL -> TagFilterState.INCLUDE
                        TagFilterState.INCLUDE -> TagFilterState.EXCLUDE
                        TagFilterState.EXCLUDE -> TagFilterState.NEUTRAL
                    }
                    onStateChange(newState)
                },
                onLongClick = onLongPress
            )
            .background(
                color = when (state) {
                    TagFilterState.INCLUDE -> colorScheme.onBackground.copy(alpha = 0.05f)
                    TagFilterState.EXCLUDE -> colorScheme.scrim.copy(alpha = 0.2f)
                    TagFilterState.NEUTRAL -> Color.Transparent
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
            color = when (state) {
                TagFilterState.INCLUDE -> colorScheme.onBackground.copy(0.85f)
                TagFilterState.EXCLUDE -> colorScheme.onSurface.copy(alpha = 0.38f)
                TagFilterState.NEUTRAL -> colorScheme.onSurface.copy(0.7f)
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 5.dp)
                .horizontalScroll(rememberScrollState())
        )

        // Tri-state checkbox*
        Box(
            modifier = Modifier.size(22.dp),
            contentAlignment = Alignment.Center
        ) {
            when (state) {
                TagFilterState.INCLUDE -> {
                    Checkbox(
                        checked = true,
                        onCheckedChange = null,
                        modifier = Modifier.size(22.dp),
                        colors = CheckboxDefaults.colors(
                            checkedColor = primaryAlpha,
                        )
                    )
                }
                TagFilterState.EXCLUDE -> {
                    // Dark checkbox with dash/minus for excluded state
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .background(
                                colorScheme.onSurface.copy(alpha = 0.2f),
                                RoundedCornerShape(4.dp)
                            )
                    ) {
                        Icon(
                            Icons.Default.Remove,
                            contentDescription = "excluded",
                            tint = colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier.size(14.dp).align(Alignment.Center)
                        )
                    }
                }
                TagFilterState.NEUTRAL -> {
                    Checkbox(
                        checked = false,
                        onCheckedChange = null,
                        modifier = Modifier.size(22.dp),
                        colors = CheckboxDefaults.colors(
                            uncheckedColor = colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    )
                }
            }
        }
    }
}