package mob.alarm.solupp.features.card_vault.presentation.components

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import mob.alarm.solupp.features.card_vault.SortType
import mob.alarm.solupp.features.card_vault.data.Tag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import mob.alarm.solupp.features.card_vault.DEFAULT_TAG_COLOR



    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    fun CardVaultFilterRow(
        modifier: Modifier = Modifier,
        totalFiltered: Int,
        isFiltering: Boolean,
        selectedTagIds: Set<Long>,
        deselectedTagIds: Set<Long>,
        allTags: List<Tag>,
        sortType: SortType,
        sortAscending: Boolean,
        onShowTagsSelectionDialog: () -> Unit,
        onSetSortType: (SortType) -> Unit,
        onToggleSortDirection: () -> Unit,
    ) {
        val colorScheme = MaterialTheme.colorScheme
        val typography = MaterialTheme.typography
        val textColor = remember { colorScheme.onBackground.copy(alpha = 0.8f) }

        var showSortDropdown by remember { mutableStateOf(false) }

        val selectedTags = allTags.filter { selectedTagIds.contains(it.id) }

        // Short names for the button
        val sortTypeShortName = when (sortType) {
            SortType.CREATED_AT -> "date"
            SortType.LAST_REVIEWED -> "recent"
            SortType.REVIEW_COUNT -> "reviews"
            SortType.ALPHABETICAL -> "name"
        }

        Box(
            modifier = modifier
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 16.dp, top = 6.dp, bottom = 8.7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(0.4f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 20.dp)
                                .height(18.dp)
                                .width(0.7.dp)
                                .background(colorScheme.outline.copy(alpha = 0.6f))
                        )

                        Text(
                            text = buildString {
                                append("$totalFiltered card")
                                if (totalFiltered != 1) append("s")
                                if (isFiltering) {
                                    append(" Y")
                                }
                            },
                            color = textColor.copy(alpha = 0.5f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.15.sp,
                            maxLines = 1,
                            style = typography.labelMedium.copy(
                                platformStyle = PlatformTextStyle(
                                    includeFontPadding = false
                                )
                            ),
                            textAlign = TextAlign.Start,
                            modifier = Modifier
                        )
                    }

                    FlowRow(
                        modifier = Modifier.offset(y = 1.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        // Tags Filter Button
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    width = 1.dp,
                                    color = if (selectedTags.isNotEmpty()) {
                                        colorScheme.tertiary.copy(0.7f)
                                    } else {
                                        colorScheme.outline.copy(alpha = 0.3f)
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .background(
                                    color = if (selectedTags.isNotEmpty()) {
                                        colorScheme.primaryContainer.copy(alpha = 0.2f)
                                    } else {
                                        Color.Transparent
                                    }
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { onShowTagsSelectionDialog() }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Default.Label,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = if (selectedTags.isEmpty()) textColor.copy(alpha = 0.4f) else colorScheme.tertiary.copy(
                                    alpha = 0.73f
                                )
                            )
                            Text(
                                text = "tags",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (selectedTags.isEmpty()) {
                                    if (deselectedTagIds.isEmpty()) textColor.copy(alpha = 0.52f) else textColor.copy(
                                        alpha = 0.71f
                                    )
                                } else colorScheme.tertiary.copy(0.9f),
                            )
                        }

                        // Sort Dropdown
                        Box(
                            modifier = Modifier.wrapContentSize()
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) { showSortDropdown = !showSortDropdown }
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    if (sortAscending) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                                    contentDescription = if (sortAscending) "ascending" else "descending",
                                    modifier = Modifier
                                        .size(15.dp)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            onToggleSortDirection()
                                            showSortDropdown = false
                                        },
                                    tint = textColor.copy(alpha = 0.6f)
                                )

                                Text(
                                    text = sortTypeShortName,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = textColor.copy(alpha = 0.6f),
                                    modifier = Modifier.clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) { showSortDropdown = !showSortDropdown }
                                )
                            }

                            // Sort Dropdown Popup
                            if (showSortDropdown) {
                                val density = LocalDensity.current
                                val popupOffset = remember(density) {
                                    IntOffset(
                                        x = with(density) { 0.dp.toPx() }.toInt(),
                                        y = with(density) { 43.dp.toPx() }.toInt()
                                    )
                                }

                                Popup(
                                    alignment = Alignment.TopStart,
                                    offset = popupOffset,
                                    onDismissRequest = { showSortDropdown = false },
                                    properties = PopupProperties(
                                        focusable = true,
                                        dismissOnBackPress = true,
                                        dismissOnClickOutside = true
                                    )
                                ) {
                                    Card(
                                        modifier = Modifier
                                            .padding(start = 4.dp, end = 4.dp)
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
                                            )
                                            .animateContentSize(),
                                        colors = CardDefaults.cardColors(
                                            containerColor = Color.Transparent
                                        ),
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .wrapContentWidth()
                                                .background(
                                                    color = colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                                )
                                        ) {
                                            SortType.entries.forEach { type ->
                                                val isSelected = type == sortType

                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable(
                                                            interactionSource = remember { MutableInteractionSource() },
                                                            indication = null
                                                        ) {
                                                            onSetSortType(type)
                                                            showSortDropdown = false
                                                        }
                                                        .background(
                                                            color = if (isSelected) {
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
                                                        text = when (type) {
                                                            SortType.CREATED_AT -> "date created"
                                                            SortType.LAST_REVIEWED -> "last reviewed"
                                                            SortType.REVIEW_COUNT -> "review count"
                                                            SortType.ALPHABETICAL -> "name"
                                                        },
                                                        fontSize = 12.sp,
                                                        fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                                                        color = if (isSelected) {
                                                            colorScheme.primary
                                                        } else {
                                                            textColor.copy(alpha = 0.7f)
                                                        }
                                                    )
                                                    if (isSelected) {
                                                        Icon(
                                                            Icons.Default.Check,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(14.dp),
                                                            tint = colorScheme.primary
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
                }
            }
        }
    }

    @Composable
    fun DeselectedTagChip(
        modifier: Modifier = Modifier,
        tag: Tag,
        colorScheme: ColorScheme,
        textStyle: TextStyle = TextStyle.Default,
        onRemoveDeselectedTag: () -> Unit
    ) {
        Box(
            modifier = modifier
                .wrapContentHeight()
                .border(
                    width = 0.5.dp,
                    color = colorScheme.outline.copy(alpha = 0.38f),
                    shape = RoundedCornerShape(8.5.dp)
                )
                .padding(vertical = 1.7.dp, horizontal = 0.7.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(
                    color = colorScheme.surfaceContainerLowest
                )
                .padding(horizontal = 9.dp, vertical = 1.5.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (tag.color != DEFAULT_TAG_COLOR) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(tag.color).copy(0.7f))
                    )
                }

                Text(
                    text = tag.name,
                    fontSize = 12.sp,
                    color = colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    style = textStyle,
                    modifier = Modifier.drawBehind {
                        val textWidth = size.width
                        val textHeight = size.height
                        val lineY = textHeight / 2

                        drawLine(
                            color = colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                            start = Offset(0f, lineY),
                            end = Offset(textWidth, lineY),
                            strokeWidth = 2f,
                            cap = StrokeCap.Round
                        )
                    }
                )

                Icon(
                    Icons.Default.Close,
                    contentDescription = "Remove deselected filter",
                    modifier = Modifier
                        .size(12.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .clickable { onRemoveDeselectedTag() },
                    tint = colorScheme.onSurfaceVariant.copy(alpha = 0.44f)
                )
            }
        }
    }