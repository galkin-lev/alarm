//package mob.alarm.solupp.features.alarm.alarm_active.screen.components
//
//import androidx.compose.foundation.background
//import androidx.compose.foundation.clickable
//import androidx.compose.foundation.gestures.detectVerticalDragGestures
//import androidx.compose.foundation.interaction.MutableInteractionSource
//import androidx.compose.foundation.layout.Box
//import androidx.compose.foundation.layout.fillMaxWidth
//import androidx.compose.foundation.layout.height
//import androidx.compose.foundation.layout.padding
//import androidx.compose.foundation.shape.CircleShape
//import androidx.compose.runtime.Composable
//import androidx.compose.runtime.getValue
//import androidx.compose.runtime.mutableStateOf
//import androidx.compose.runtime.remember
//import androidx.compose.runtime.rememberCoroutineScope
//import androidx.compose.runtime.setValue
//import androidx.compose.ui.Modifier
//import androidx.compose.ui.draw.clip
//import androidx.compose.ui.geometry.Offset
//import androidx.compose.ui.graphics.Brush
//import androidx.compose.ui.graphics.Color
//import androidx.compose.ui.input.pointer.pointerInput
//import androidx.compose.ui.platform.LocalDensity
//import androidx.compose.ui.unit.dp
//import androidx.compose.ui.unit.sp
//import kotlinx.coroutines.delay
//import kotlinx.coroutines.launch
//
//// For Material 3 - adjust based on your version
//import androidx.compose.material3.ripple
//// OR if using Material 2:
//// import androidx.compose.material.ripple
//// import androidx.compose.material.rippleColor
//
//// For animateContentSize if using:
//import androidx.compose.animation.animateContentSize
//import androidx.compose.animation.core.animateFloatAsState
//import androidx.compose.animation.core.tween
//import androidx.compose.material3.ColorScheme
//import androidx.compose.material3.MaterialTheme
//
//import androidx.compose.ui.Alignment
//import androidx.compose.ui.input.pointer.PointerEventType
//import mob.alarm.solupp.core.ui.theme.utils.noRippleClickable
//
//@Composable
//fun MyExpandableBar(
//    expandAll: Boolean,
//    onExpandChange: (Boolean) -> Unit,
////    colorScheme: ColorScheme,
//    modifier: Modifier
//) {
////    val coroutineScope = rememberCoroutineScope()
////    val density = LocalDensity.current
//
//    val colorScheme = MaterialTheme.colorScheme
//    var isDragging by remember { mutableStateOf(false) }
//    val colorOne = colorScheme.inverseSurface
//
//    // Animate just the alpha
//    val animatedAlpha by animateFloatAsState(
//        targetValue = when {
//            isDragging -> 0.17f  // Bright when dragging
//            else -> 0.1f       // Default
//        },
//        animationSpec = tween(durationMillis = 300),
//        label = "alpha"
//    )
//
////    Box(
////        modifier = modifier.pointerInput(Unit) {
////            awaitPointerEventScope {
////                while (true) {
////                    val event = awaitPointerEvent()
////                    when (event.type) {
////                        PointerEventType.Press -> {
////                            isDragging = true
////                        }
////                        PointerEventType.Release , PointerEventType.Exit-> {
////                            isDragging = false
////                        }
////                        else -> { /* ignore */ }
////                    }
////                }
////            }
////        }
////            // Swipe detection - NO isDragging changes here
////            .pointerInput(Unit) {
////                detectVerticalDragGestures(
////                    onVerticalDrag = { change, dragAmount ->
////                        change.consume()
////                        // ✅ This triggers on EVERY drag movement, even small ones
////                        // Check if we've passed the threshold
////                        if (dragAmount < -10f) {
////                            onExpandChange(false)
////                            // Keep isDragging true - visual feedback stays
////                        } else if (dragAmount > 10f) {
////                            onExpandChange(true)
////                            // Keep isDragging true - visual feedback stays
////                        }
////                    },
////                    onDragEnd = {
////                        isDragging = false
////                    },
////                    onDragCancel = {
////                        isDragging = false
////                    }
////                )
////            },
//////        contentAlignment = Alignment.TopCenter
////    ) {
//        // Child bar with ripple
////        Box(
////            modifier = Modifier
////                .fillMaxWidth().padding(top = 3.dp).height(21.dp)
////                .background(
////                    brush = Brush.horizontalGradient(
////                        colors = listOf(
////                            Color.Transparent,
////                            colorScheme.surfaceContainerLowest.copy(alpha = 0.73f),
////                            Color.Transparent
////                        )
////                    )
////                ),
////            contentAlignment = Alignment.Center
////        ){
////            Box(
////                modifier = Modifier
////                    .fillMaxWidth(0.24f)
////                    .height(4.dp)
////                    .background(
////                        color = colorOne.copy(alpha = animatedAlpha),
////                        shape = CircleShape
////                    )
////
////            )
////        }
//    }
//}