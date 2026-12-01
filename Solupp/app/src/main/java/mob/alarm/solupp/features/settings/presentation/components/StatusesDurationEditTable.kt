package mob.alarm.solupp.features.settings.presentation.components//package mob.alarm.solupp.features.settings.presentation.components
//
//
//import android.R.attr.scaleY
//import androidx.compose.animation.AnimatedContent
//import androidx.compose.animation.core.spring
//import androidx.compose.animation.fadeIn
//import androidx.compose.animation.fadeOut
//import androidx.compose.animation.togetherWith
//import androidx.compose.foundation.background
//import androidx.compose.foundation.clickable
//import androidx.compose.foundation.layout.*
//import androidx.compose.material.icons.outlined.Build
//import androidx.compose.material.icons.outlined.DateRange
//
//import androidx.compose.material.icons.rounded.Add
//import androidx.compose.material.icons.rounded.Check
//
//import androidx.compose.material3.*
//import androidx.compose.runtime.*
//import androidx.compose.ui.draw.clip
//import androidx.compose.ui.graphics.vector.ImageVector
//import androidx.compose.ui.unit.dp
//import androidx.compose.ui.unit.sp
//
//// features/settings/presentation/components/StatusesDurationTable.kt
//import androidx.compose.animation.AnimatedContent
//import androidx.compose.animation.animateContentSize
//import androidx.compose.animation.core.Spring
//import androidx.compose.animation.core.spring
//import androidx.compose.animation.fadeIn
//import androidx.compose.animation.fadeOut
//import androidx.compose.animation.togetherWith
//import androidx.compose.foundation.background
//import androidx.compose.foundation.clickable
//import androidx.compose.foundation.layout.*
//import androidx.compose.material.icons.filled.Add
//import androidx.compose.material.icons.filled.Check
//import androidx.compose.material.icons.filled.ChevronRight
//import androidx.compose.material.icons.filled.Remove
//import androidx.compose.material.icons.outlined.FreeBreakfast
//import androidx.compose.material.icons.outlined.Timer
//import androidx.compose.material.icons.outlined.Work
//import androidx.compose.material3.*
//import androidx.compose.runtime.*
//import androidx.compose.ui.draw.clip
//import androidx.compose.ui.unit.dp
//import mob.alarm.solupp.features.ttbas.data.model.TeiltStatus
//import androidx.compose.animation.core.*
//import androidx.compose.foundation.background
//import androidx.compose.foundation.layout.*
//import androidx.compose.material.icons.filled.SwapHoriz
////import androidx.compose.material.icons.outlined.FreeBreakfast
////import androidx.compose.material.icons.outlined.Timer
////import androidx.compose.material3.*
////import androidx.compose.runtime.*
////import androidx.compose.ui.draw.blur
////import androidx.compose.ui.draw.clip
////import androidx.compose.ui.graphics.graphicsLayer
////import androidx.compose.ui.platform.LocalConfiguration
////import androidx.compose.ui.unit.Dp
////import androidx.compose.ui.unit.dp
////import androidx.compose.ui.unit.sp
////import androidx.compose.ui.unit.times
////import kotlinx.coroutines.delay
////import kotlin.math.abs
////import kotlin.math.roundToInt
////
////import androidx.compose.foundation.gestures.detectHorizontalDragGestures
////import androidx.compose.foundation.layout.*
////import androidx.compose.foundation.lazy.LazyRow
////import androidx.compose.foundation.lazy.items
////import androidx.compose.foundation.lazy.rememberLazyListState
////import androidx.compose.material.icons.filled.KeyboardArrowDown
////import androidx.compose.material.icons.filled.KeyboardArrowUp
////import androidx.compose.material.icons.outlined.FreeBreakfast
////import androidx.compose.material.icons.outlined.Timer
////import androidx.compose.material3.*
////import androidx.compose.runtime.*
////import androidx.compose.ui.draw.alpha
////import androidx.compose.ui.graphics.graphicsLayer
////import androidx.compose.ui.input.pointer.pointerInput
////import androidx.compose.ui.platform.LocalConfiguration
////import androidx.compose.ui.unit.dp
////import androidx.compose.ui.unit.sp
////import kotlin.math.abs
////import kotlin.math.roundToInt
////import androidx.compose.animation.core.*
////import androidx.compose.foundation.background
////import androidx.compose.foundation.gestures.detectDragGestures
////import androidx.compose.foundation.gestures.detectHorizontalDragGestures
////import androidx.compose.foundation.layout.*
////import androidx.compose.foundation.shape.RoundedCornerShape
////import androidx.compose.material.icons.Icons
////import androidx.compose.material.icons.outlined.FreeBreakfast
////import androidx.compose.material.icons.outlined.Timer
////import androidx.compose.material3.*
////import androidx.compose.runtime.*
////import androidx.compose.ui.Alignment
////import androidx.compose.ui.Modifier
////import androidx.compose.ui.draw.alpha
////import androidx.compose.ui.draw.clip
////import androidx.compose.ui.geometry.Offset
////import androidx.compose.ui.graphics.Brush
////import androidx.compose.ui.graphics.Color
////import androidx.compose.ui.graphics.graphicsLayer
////import androidx.compose.ui.input.pointer.pointerInput
////import androidx.compose.ui.platform.LocalConfiguration
////import androidx.compose.ui.text.font.FontWeight
////import androidx.compose.ui.unit.dp
////import androidx.compose.ui.unit.sp
////import kotlin.math.abs
////import kotlin.math.roundToInt
////
//
//
//import androidx.compose.animation.core.*
//import androidx.compose.foundation.BorderStroke
//import androidx.compose.foundation.background
//import androidx.compose.foundation.gestures.detectDragGestures
//import androidx.compose.foundation.gestures.detectHorizontalDragGestures
//import androidx.compose.foundation.layout.*
//import androidx.compose.foundation.shape.RoundedCornerShape
//import androidx.compose.material.icons.Icons
//import androidx.compose.material.icons.outlined.FreeBreakfast
//import androidx.compose.material.icons.outlined.Lock
//import androidx.compose.material.icons.outlined.LockOpen
//import androidx.compose.material.icons.outlined.Timer
//import androidx.compose.material.icons.outlined.Whatshot
//import androidx.compose.material3.*
//import androidx.compose.runtime.*
//import androidx.compose.ui.Alignment
//import androidx.compose.ui.Modifier
//import androidx.compose.ui.draw.clip
//import androidx.compose.ui.graphics.Brush
//import androidx.compose.ui.graphics.Color
//import androidx.compose.ui.graphics.graphicsLayer
//import androidx.compose.ui.input.pointer.pointerInput
//import androidx.compose.ui.text.font.FontFamily
//import androidx.compose.ui.text.font.FontWeight
//import androidx.compose.ui.unit.dp
//import androidx.compose.ui.unit.sp
//import kotlin.math.roundToInt
//
//@OptIn(ExperimentalMaterial3Api::class)
//@Composable
//fun StatusesDurationEditTable(
//    statuses: List<TeiltStatus>,
//    onDurationChange: (status: TeiltStatus, newDuration: Int) -> Unit,
//    modifier: Modifier = Modifier
//) {
//    var isEditMode by remember { mutableStateOf(false) }
//
//
//
//    Card(
//        modifier = modifier
//            .fillMaxWidth()
//            .padding(horizontal = 6.dp, vertical = 4.dp).clip(RoundedCornerShape(16.dp))
//            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
//        shape = RoundedCornerShape(16.dp),
//        colors = CardDefaults.cardColors(
//            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
//        ),
//        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
//
//        ,
//        elevation = CardDefaults.cardElevation(0.dp)
//    ) {
//        Column(
//            modifier = Modifier
//                .fillMaxWidth()
//                .padding(12.dp)
//        ) {
//            Row(
//                modifier = Modifier.fillMaxWidth(),
//                horizontalArrangement = Arrangement.SpaceBetween,
//                verticalAlignment = Alignment.CenterVertically
//            ) {
//                Row(
//                    horizontalArrangement = Arrangement.spacedBy(6.dp),
//                    verticalAlignment = Alignment.CenterVertically
//                ) {
//                    Icon(
//                        imageVector = Icons.Outlined.Timer,
//                        contentDescription = null,
//                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
//                        modifier = Modifier.size(18.dp)
//                    )
//                    Text(
//                        text = "statuses",
//                        style = MaterialTheme.typography.bodyMedium,
//                        fontSize = 18.sp,
////                        letterSpacing = 0.8.sp,
//                        color = MaterialTheme.colorScheme.onBackground
//                    )
//                }
//
//
//                IconButton(
//                    onClick = { isEditMode = !isEditMode },
//                    modifier = Modifier
//
//                        .size(15.dp)
//                        .clip(RoundedCornerShape(3.dp))
////                        .background(MaterialTheme.colorScheme.surfaceVariant)
//
//                ) {
//                    Icon(
//                        imageVector = if (isEditMode) Icons.Outlined.LockOpen else Icons.Outlined.Lock,
//                        contentDescription = if (isEditMode) "Edit mode" else "Locked",
//                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
//                        modifier = Modifier.size(15.dp)
//
//
//                    )
//                }
//            }
//
//            Spacer(modifier = Modifier.height(7.dp))
//            Divider(
//                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
//                thickness = 1.dp
//            )
//            Spacer(modifier = Modifier.height(7.dp))
//
//            statuses.forEachIndexed { index, status ->
//                SwipeableDurationRow(
//                    status = status,
//                    isEditMode = isEditMode,
//                    onDurationChange = { onDurationChange(status, it) }
//                )
//                if (index < statuses.size - 1) {
//                    Spacer(modifier = Modifier.height(8.dp))
//                    HorizontalDivider(
//                        modifier = Modifier.padding(horizontal = 4.dp),
//                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
//                    )
//                    Spacer(modifier = Modifier.height(8.dp))
//                }
//            }
//
//            Spacer(modifier = Modifier.height(7.dp))
//            Divider(
//                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
//                thickness = 1.dp
//            )
//        }
//    }
//}
//
//@Composable
//fun SwipeableDurationRow(
//    status: TeiltStatus,
//    isEditMode: Boolean,
//    onDurationChange: (Int) -> Unit
//) {
//    var duration by remember { mutableStateOf(status.duration) }
//    var dragOffset by remember { mutableStateOf(0f) }
//    var isDragging by remember { mutableStateOf(false) }
//    val isTask = status.name.equals("TASK", ignoreCase = true)
//
//    val animatedScale by animateFloatAsState(
//        targetValue = if (isDragging) 1.01f else 1f,
//        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy)
//    )
//
//    Row(
//        modifier = Modifier.fillMaxWidth(),
//        horizontalArrangement = Arrangement.spacedBy(12.dp),
//        verticalAlignment = Alignment.CenterVertically
//    ) {
//        Box(
//            modifier = Modifier
//                .size(33.dp)
//                .clip(RoundedCornerShape(8.dp))
//                .background(
//                    Brush.verticalGradient(
//                        colors = listOf(
//                            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.4f),
//                            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.1f)
//                        )
//                    )
//                ),
//            contentAlignment = Alignment.Center
//        ) {
//            Icon(
//                imageVector = if (isTask) Icons.Outlined.Whatshot else Icons.Outlined.FreeBreakfast,
//                contentDescription = status.name,
//                tint = MaterialTheme.colorScheme.primary,
//                modifier = Modifier.size(16.dp)
//            )
//        }
//
//        Text(
//            text = status.name.lowercase(),
//            style = MaterialTheme.typography.bodySmall,
//            fontSize = 14.sp,
//            fontWeight = FontWeight.Normal,
//            color = MaterialTheme.colorScheme.onSurface,
//            modifier = Modifier.width(60.dp),
//            maxLines = 1,
//            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
//        )
//
//        Box(
//            modifier = Modifier
//                .padding(horizontal = 20.dp)
//                .weight(1f)
//                .height(31.dp)
//                .clip(RoundedCornerShape(13.dp))
//                .background(
//                    if (isEditMode)
//                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
//                    else
//                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.44f)
//                )
//                .graphicsLayer {
//                    scaleX = animatedScale
//                    scaleY = animatedScale
//                }
//                .pointerInput(isEditMode) {
//                    if (isEditMode) {
//                        detectDragGestures(
//                            onDragStart = { isDragging = true },
//                            onDrag = { change, dragAmount ->
//                                change.consume()
//                                dragOffset += dragAmount.x
//
//                                val deltaMinutes = (dragOffset / 6f).roundToInt()
//                                if (deltaMinutes != 0) {
//                                    val newDuration = (duration + deltaMinutes).coerceIn(1, 540)
//                                    if (newDuration != duration) {
//                                        duration = newDuration
//
//                                        dragOffset -= deltaMinutes * 6f
//                                    }
//                                }
//                            },
//                            onDragEnd = { isDragging = false; dragOffset = 0f
//                                onDurationChange(duration)
//                            }
//                        )
//                    }
//                }
//        ) {
//            Row(
//                modifier = Modifier
//                    .fillMaxSize()
//                    .padding(horizontal = 12.dp),
//                horizontalArrangement = Arrangement.SpaceBetween,
//                verticalAlignment = Alignment.CenterVertically
//            ) {
//                if (isEditMode) {
//                    Icon(
//                        imageVector = Icons.Default.SwapHoriz,
//                        contentDescription = null,
//                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
//                        modifier = Modifier.size(12.dp)
//                    )
//                } else {
//                    Spacer(modifier = Modifier.width(12.dp))
//                }
//
//                Text(
//                    text = formatDuration(duration),
//                    fontSize = 14.sp,
//                    fontWeight = if (isEditMode) FontWeight.Medium else FontWeight.Normal,
//                    fontFamily = FontFamily.Monospace,
//                    color =                         MaterialTheme.colorScheme.onSurface,
//                    letterSpacing = 0.3.sp
//                )
//
//                Spacer(modifier = Modifier.width(12.dp))
//            }
//        }
//    }
//}
//
//private fun formatDuration(minutes: Int): String {
//    val hours = minutes / 60
//    val mins = minutes % 60
//    return when {
//        hours > 0 && mins > 0 -> "${hours}h ${mins}m"
//        hours > 0 -> "${hours}h"
//        else -> "${mins}m"
//    }
//}
//
//
//
//
//
//
//
//
//
//
//
//
//
//
//
//
//
//
//
//
//
//
//
//
//
//
//
//
//
//
//
//
//
//
////@OptIn(ExperimentalMaterial3Api::class)
////@Composable
////fun StatusesDurationEditTable(
////    statuses: List<TeiltStatus>,
////    onDurationChange: (status: TeiltStatus, newDuration: Int) -> Unit,
////    modifier: Modifier = Modifier
////) {
////    Card(
////        modifier = modifier
////            .fillMaxWidth()
////            .padding(horizontal = 12.dp, vertical = 6.dp),
////        shape = RoundedCornerShape(16.dp),
////        colors = CardDefaults.cardColors(
////            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
////        ),
////        elevation = CardDefaults.cardElevation(0.dp)
////    ) {
////        Column(
////            modifier = Modifier
////                .fillMaxWidth()
////                .padding(12.dp)
////        ) {
////            // Header
////            Row(
////                modifier = Modifier.fillMaxWidth(),
////                horizontalArrangement = Arrangement.spacedBy(6.dp),
////                verticalAlignment = Alignment.CenterVertically
////            ) {
////                Icon(
////                    imageVector = Icons.Outlined.Timer,
////                    contentDescription = null,
////                    tint = MaterialTheme.colorScheme.primary,
////                    modifier = Modifier.size(12.dp)
////                )
////                Text(
////                    text = "STATUSES",
////                    style = MaterialTheme.typography.labelSmall,
////                    fontSize = 9.sp,
////                    letterSpacing = 1.sp,
////                    color = MaterialTheme.colorScheme.primary
////                )
////            }
////
////            Spacer(modifier = Modifier.height(8.dp))
////
////            statuses.forEachIndexed { index, status ->
////                SwipeableDurationRow(
////                    status = status,
////                    index = index,
////                    onDurationChange = { onDurationChange(status, it) }
////                )
////                if (index < statuses.size - 1) {
////                    Spacer(modifier = Modifier.height(6.dp))
////                    HorizontalDivider(
////                        modifier = Modifier.padding(horizontal = 4.dp),
////                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
////                    )
////                    Spacer(modifier = Modifier.height(6.dp))
////                }
////            }
////        }
////    }
////}
////
////@Composable
////fun SwipeableDurationRow(
////    status: TeiltStatus,
////    index: Int,
////    onDurationChange: (Int) -> Unit
////) {
////    var duration by remember { mutableStateOf(status.duration) }
////    var dragOffset by remember { mutableStateOf(0f) }
////    var isDragging by remember { mutableStateOf(false) }
////    val isTask = status.name.uppercase() == "TASK"
////
////    val animatedScale by animateFloatAsState(
////        targetValue = if (isDragging) 1.02f else 1f,
////        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy)
////    )
////
////    val animatedAlpha by animateFloatAsState(
////        targetValue = if (isDragging) 0.8f else 1f,
////        animationSpec = tween(durationMillis = 150)
////    )
////
////    Row(
////        modifier = Modifier.fillMaxWidth(),
////        horizontalArrangement = Arrangement.spacedBy(10.dp),
////        verticalAlignment = Alignment.CenterVertically
////    ) {
////        // Icon in darkened container
////        Box(
////            modifier = Modifier
////                .size(32.dp)
////                .clip(RoundedCornerShape(10.dp))
////                .background(
////                    Brush.verticalGradient(
////                        colors = listOf(
////                            MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
////                            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
////                        )
////                    )
////                ),
////            contentAlignment = Alignment.Center
////        ) {
////            Icon(
////                imageVector = if (isTask) Icons.Outlined.Timer else Icons.Outlined.FreeBreakfast,
////                contentDescription = status.name,
////                tint = MaterialTheme.colorScheme.primary,
////                modifier = Modifier.size(16.dp)
////            )
////        }
////
////        // Status name
////        Text(
////            text = status.name,
////            style = MaterialTheme.typography.bodySmall,
////            fontSize = 13.sp,
////            fontWeight = FontWeight.Medium,
////            color = MaterialTheme.colorScheme.onSurface,
////            modifier = Modifier.width(42.dp)
////        )
////
////        // Swipeable duration display
////        Box(
////            modifier = Modifier
////                .weight(1f)
////                .clip(RoundedCornerShape(12.dp))
////                .background(
////                    Brush.horizontalGradient(
////                        colors = listOf(
////                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f),
////                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.1f)
////                        )
////                    )
////                )
////                .graphicsLayer {
////                    scaleX = animatedScale
////                    scaleY = animatedScale
////                    alpha = animatedAlpha
////                }
////                .pointerInput(Unit) {
////                    detectDragGestures(
////                        onDragStart = {
////                            isDragging = true
////                            dragOffset = 0f
////                        },
////                        onDrag = { change, dragAmount ->
////                            change.consume()
////                            dragOffset += dragAmount.x
////
////                            // Convert drag distance to duration change (every 10px = 1 minute)
////                            val deltaMinutes = (dragOffset / 8f).roundToInt()
////                            if (deltaMinutes != 0) {
////                                val newDuration = (duration + deltaMinutes).coerceIn(5, 100)
////                                if (newDuration != duration) {
////                                    duration = newDuration
////                                    onDurationChange(duration)
////                                    dragOffset -= deltaMinutes * 8f
////                                }
////                            }
////                        },
////                        onDragEnd = {
////                            isDragging = false
////                            dragOffset = 0f
////                        }
////                    )
////                }
////        ) {
////            Row(
////                modifier = Modifier
////                    .fillMaxSize()
////                    .padding(horizontal = 12.dp),
////                horizontalArrangement = Arrangement.SpaceBetween,
////                verticalAlignment = Alignment.CenterVertically
////            ) {
////                // Drag hint arrow (subtle)
////                Icon(
////                    imageVector = Icons.Default.SwapHoriz,
////                    contentDescription = null,
////                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
////                    modifier = Modifier.size(14.dp)
////                )
////
////                // Duration text with glow effect
////                Text(
////                    text = formatDuration(duration),
////                    fontSize = 15.sp,
////                    fontWeight = FontWeight.Medium,
////                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
////                    color = if (isTask) Color(0xFF4CAF50) else Color(0xFFFF9800),
////                    letterSpacing = 0.5.sp,
////                    modifier = Modifier.graphicsLayer {
////                        shadowElevation = if (isDragging) 4f else 0f
////                    }
////                )
////
////                // Placeholder for symmetry
////                Box(modifier = Modifier.size(14.dp))
////            }
////        }
////    }
////}
////
////private fun formatDuration(minutes: Int): String {
////    val hours = minutes / 60
////    val mins = minutes % 60
////    return when {
////        hours > 0 && mins > 0 -> "${hours}h ${mins}m"
////        hours > 0 -> "${hours}h"
////        else -> "${mins}m"
////    }
////}