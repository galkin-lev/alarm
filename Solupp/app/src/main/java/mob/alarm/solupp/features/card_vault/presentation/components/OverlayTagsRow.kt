package mob.alarm.solupp.features.card_vault.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ChipColors
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mob.alarm.solupp.features.card_vault.DEFAULT_TAG_COLOR
import mob.alarm.solupp.features.card_vault.data.Tag

@Composable
fun OverlayTagsRow(
    modifier: Modifier = Modifier,
    selectedTagIds: Set<Long>,
    deselectedTagIds: Set<Long>,
    allTags: List<Tag>,
    onRemoveTagFilter: (Long) -> Unit,
    showCombinedRow: Boolean
) {

    val colorScheme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val textStyle = remember { typography.bodyMedium }
    val enabledChipColor = remember { colorScheme.onSurface.copy(0.55f) }

    val textColor = remember { colorScheme.onBackground.copy(alpha = 0.8f) }

    var showSortDropdown by remember { mutableStateOf(false) }

    val selectedTags = allTags.filter { selectedTagIds.contains(it.id) }
    val deselectedTagList = allTags.filter { deselectedTagIds.contains(it.id) }


    Column(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 22.dp)
            .padding(end = 10.dp, bottom = 3.dp)
    ) {


        // Show tags based on count


        // Single row: Selected + Deselected tags together
        AnimatedVisibility(
            visible = selectedTags.isNotEmpty() || deselectedTagList.isNotEmpty(),
            enter = if (showCombinedRow) {
                fadeIn(animationSpec = tween(1000)) +
                        expandVertically(animationSpec = tween(600))
            } else {
                expandVertically(
                    animationSpec = tween(
                        durationMillis = 600,
                        easing = FastOutSlowInEasing
                    )
                ) +  fadeIn(animationSpec = tween(1000))
            },

        ) {
            if (showCombinedRow) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(Modifier.width(7.dp))

                    // Selected tags first
                    selectedTags.forEach { tag ->
                        AssistChip(
                            enabled = false,
                            border = BorderStroke(
                                width = 0.5.dp,
                                color = enabledChipColor
                            ),
                            onClick = { },
                            label = {
                                Text(
                                    tag.name,
                                    fontSize = 12.sp,
                                    style = textStyle,
                                    color = colorScheme.onSurfaceVariant.copy(alpha = 0.77f),
                                )
                            },
                            leadingIcon = {
                                if (tag.color != DEFAULT_TAG_COLOR) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(tag.color))
                                    )
                                }
                            },
                            trailingIcon = {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Remove filter",
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clickable { onRemoveTagFilter(tag.id) },
                                    tint = colorScheme.secondary.copy(0.6f)
                                )
                            },
                            modifier = Modifier.wrapContentHeight(),
                            colors = AssistChipDefaults.assistChipColors().copy(
                                disabledContainerColor = colorScheme.background
                            )
                        )
                    }


                    // Deselected tags after selected ones
                    deselectedTagList.forEach { tag ->
                        DeselectedTagChip(
                            tag = tag,
                            colorScheme = colorScheme,
                            onRemoveDeselectedTag = { onRemoveTagFilter(tag.id) },
                            textStyle = textStyle,
                            modifier = if (selectedTags.isEmpty()) {
                                Modifier.padding(top = 6.dp)
                            } else Modifier
                        )
                    }
                }
            } else {

                Column(){
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Spacer(Modifier.width(11.dp))

                        selectedTags.forEach { tag ->
                            AssistChip(
                                enabled = false,
                                border = BorderStroke(
                                    width = 0.5.dp,
                                    color = enabledChipColor
                                ),
                                onClick = { },
                                label = {

                                    Text(
                                        text = tag.name,
                                        fontSize = 12.sp,
                                        color = colorScheme.onSurfaceVariant.copy(alpha = 0.77f),
//                                        fontFamily = FontFamily.Default,
                                        style = textStyle
                                    )

                                },
                                leadingIcon = {
                                    if (tag.color != DEFAULT_TAG_COLOR) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(Color(tag.color))
                                        )
                                    }
                                },
                                trailingIcon = {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Remove filter",
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clickable { onRemoveTagFilter(tag.id) },
                                        tint = colorScheme.secondary.copy(0.6f)
                                    )
                                },
                                modifier = Modifier.wrapContentHeight(),
                                colors = AssistChipDefaults.assistChipColors().copy(
                                    disabledContainerColor = colorScheme.background
                                )
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {

                        Spacer(Modifier.width(13.dp))
                        deselectedTagList.forEach { tag ->

                            DeselectedTagChip(
                                tag = tag,
                                colorScheme = colorScheme,
                                onRemoveDeselectedTag = { onRemoveTagFilter(tag.id) },
                                textStyle = textStyle
                            )


                        }
                    }
                }


            }



//            AnimatedVisibility(
//                visible = selectedTags.isNotEmpty(),
//                enter = fadeIn() + expandVertically(),
//                exit = fadeOut() + shrinkVertically(),
//            ) {
//
//            }
//
//            // Second row: Deselected tags with overlay and strikethrough
//            AnimatedVisibility(
//                visible = deselectedTagList.isNotEmpty(),
//                enter = fadeIn() + expandVertically(),
//                exit = fadeOut() + shrinkVertically(),
//            ) {
//
//            }
        }
    }
}