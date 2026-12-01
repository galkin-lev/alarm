package mob.alarm.solupp.features.card_vault.presentation.components.cardVaultListItem

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import mob.alarm.solupp.features.card_vault.data.SentenceWithTags
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.ranges.random

@Composable
fun CardVaultItem(
    sentenceWithTags: SentenceWithTags,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleSuspended: () -> Unit,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onToggleSelection: () -> Unit,
    shape: RoundedCornerShape,
    cardColor: Color,
    selectedCardColor: Color
) {
    val colorScheme = MaterialTheme.colorScheme
    val isSuspended = sentenceWithTags.sentence.suspended
    val coroutineScope = rememberCoroutineScope()

    // Swipe state using Animatable
    val density = LocalDensity.current

    // ✅ Convert dp to pixels at runtime
    val swipeThreshold = remember(density) {
        with(density) { 66.dp.toPx() }
    }

    val offsetX = remember { Animatable(0f) }

    val textColor by animateColorAsState(
        targetValue = if (isSuspended) {
            colorScheme.onSurface.copy(alpha = 0.4f)
        } else {
            colorScheme.onSurface.copy(alpha = 0.9f)
        },
        animationSpec = tween(
            durationMillis = 400,
            easing = FastOutSlowInEasing
        ),
        label = "textColor" // Important for optimization
    )


    Box(
        modifier = Modifier.fillMaxWidth()
    ) {
        // Background action indicators
        Row(
            modifier = Modifier
                .matchParentSize()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                if (isSuspended) Icons.Default.PlayArrow else Icons.Default.Pause,
                contentDescription = null,
                tint = colorScheme.primary.copy(
                    alpha = ((offsetX.value / swipeThreshold).coerceIn(
                        0f,
                        1f
                    )).pow(2f) * 0.6f
                ),
                modifier = Modifier.size(24.dp)
            )

            Icon(
                Icons.Default.Delete,
                contentDescription = null,
                tint = colorScheme.error.copy(
                    alpha = ((-offsetX.value / swipeThreshold).coerceIn(
                        0f,
                        1f
                    )).pow(2f) * 0.6f
                ),
                modifier = Modifier
                    .size(20.dp)
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) { onDelete() }
            )

        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .clip(shape)
                .pointerInput(isSelectionMode) {
                    if (!isSelectionMode) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                coroutineScope.launch {
                                    if (offsetX.value > swipeThreshold - 30f) {
                                        onToggleSuspended()
                                        val distance = kotlin.math.abs(offsetX.value)
                                        val duration = (400 + distance * 0.8f).toInt().coerceIn(400, 1000)

                                        offsetX.animateTo(
                                            targetValue = 0f,
                                            animationSpec = tween(
                                                durationMillis = duration,
                                                easing = FastOutSlowInEasing
                                            )
                                        )
                                    } else if (offsetX.value < -swipeThreshold + 30f) {
                                        // EMPTY - no delete on swipe
                                    } else {
                                        val distance = kotlin.math.abs(offsetX.value)

                                        val normalizedDistance =
                                            (distance / swipeThreshold).coerceIn(0f, 1f)
                                        val duration =
                                            (150 + normalizedDistance * normalizedDistance * 350).toInt()
                                                .coerceIn(270, 500)
                                        val smallDistanceThreshold = distance / 2

                                        offsetX.animateTo(
                                            targetValue = 0f,
                                            animationSpec = tween(
                                                durationMillis = duration,
                                                easing = Easing { t ->
                                                    if (distance < smallDistanceThreshold) {
                                                        t
                                                    } else {
                                                        val progress =
                                                            (distance - smallDistanceThreshold) / (swipeThreshold - smallDistanceThreshold)
                                                        val easedProgress =
                                                            progress.coerceIn(0f, 1f)

                                                        val linearWeight =
                                                            (1f - easedProgress) * 0.3f
                                                        val cubicWeight = 1f - linearWeight

                                                        val cubicEased = 1f - (1f - t).pow(3f)
                                                        (linearWeight * t) + (cubicWeight * cubicEased)
                                                    }
                                                }
                                            )
                                        )
                                    }
                                }
                            },
                            onHorizontalDrag = { _, dragAmount ->
                                coroutineScope.launch {
                                    offsetX.snapTo(
                                        (offsetX.value + dragAmount).coerceIn(
                                            -swipeThreshold,
                                            swipeThreshold
                                        )
                                    )
                                }
                            }
                        )
                    }                }
                .combinedClickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = {
                        if (isSelectionMode) {
                            onToggleSelection()
                        } else {
                            onEdit()
                        }
                    },
                    onLongClick = { onToggleSelection() }
                ),
            shape = shape,
            colors = CardDefaults.cardColors(
                containerColor = if (isSelected) {
                    selectedCardColor
                } else {
                    cardColor
//                    colorScheme.inverseOnSurface.copy(alpha = 0.25f)
                }
            ),
        ) {
            // Card content remains the same...
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = sentenceWithTags.sentence.content,
                        style = MaterialTheme.typography.bodyLarge,
                        color = textColor,
                        maxLines = 5,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = formatDate(sentenceWithTags.sentence.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                            AnimatedVisibility(
                                visible = isSuspended,
                                enter = fadeIn(
                                    animationSpec = tween(
                                        durationMillis = 400,
                                        easing = FastOutSlowInEasing
                                    )
                                ) + scaleIn(
                                    initialScale = 0.97f,
                                    animationSpec = tween(
                                        durationMillis = 450,
                                        easing = FastOutSlowInEasing
                                    )
                                ),
                                exit = fadeOut(
                                    animationSpec = tween(
                                        durationMillis = 280,
                                        easing = LinearOutSlowInEasing
                                    )
                                ) + scaleOut(
                                    targetScale = 0.97f,
                                    animationSpec = tween(
                                        durationMillis = 430,
                                        easing = LinearOutSlowInEasing
                                    )
                                )
                            ) {
                                Text(
                                    text = "suspended",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.error.copy(alpha = 0.5f)
                                )
                            }
                        }

                        if (sentenceWithTags.tags.isNotEmpty()) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                sentenceWithTags.tags.take(4).forEach { tag ->
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(tag.color))
                                    )
                                }
                                if (sentenceWithTags.tags.size > 4) {
                                    Text(
                                        text = "+${sentenceWithTags.tags.size - 4}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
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

// ============================================================
// HELPER FUNCTIONS
// ============================================================

private fun formatDate(date: Long): String {
//    val timestamp = CardRetypeMetadata.getCreatedAt(metadataJson)
//    val date = Date(timestamp)
    val format = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
    return format.format(date)
}