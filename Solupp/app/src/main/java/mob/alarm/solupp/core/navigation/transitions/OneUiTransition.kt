package mob.alarm.solupp.core.navigation.transitions

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch


import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.IntOffset


// core/ui/OneUIAppDrawer.kt

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.platform.LocalContext

import kotlin.math.abs
import kotlin.math.ln


private val OneUIEasing by lazy {
    val lookupTableSize = 256
    val lookupTable = FloatArray(lookupTableSize + 1) { i ->
        val x = i.toFloat() / lookupTableSize
        when {
            x <= 0f -> 0f
            x >= 1f -> 1f
            else -> {
                val fastStartPhase = 0.4f
                if (x <= fastStartPhase) {
                    val t = (x / fastStartPhase).coerceIn(0f, 1f)
                    (t * t * t) * 0.6f
                } else {
                    val remainingProgress = (x - fastStartPhase) / (1f - fastStartPhase)
                    val logValue = ln(1 + remainingProgress * 8) / ln(9.0)
                    0.6f + (logValue.toFloat() * 0.4f)
                }
            }
        }
    }

    Easing { x ->
        if (x <= 0f) return@Easing 0f
        if (x >= 1f) return@Easing 1f
        val index = (x * lookupTableSize).toInt().coerceIn(0, lookupTableSize - 1)
        val fraction = (x * lookupTableSize) - index
        lookupTable[index] + (lookupTable[index + 1] - lookupTable[index]) * fraction
    }
}


val EaseOutCubic = Easing { x ->
    1 - (1 - x).let { it * it * it }
}

//val EaseOutQuint = Easing { x ->
//    1 - (1 - x).let { it * it * it * it * it }
//}

val EaseOutQuart = Easing { x ->
    1 - (1 - x).let { it * it * it * it }
}
interface DrawerController {
    fun open()
    fun close()
}


// ==================== MAIN COMPOSABLE WITH MOVED PARAMETERS ====================
@Composable
fun OneUIAppDrawer(
    homeScreen: @Composable () -> Unit,
    drawerContent: @Composable (onClose: () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
    // Animation parameters
    closeAnimationDuration: Int = 600,
//    openAnimationDuration: Int = 400,
    customEasing: Easing = EaseOutQuart,
    // Visual parameters
    moveDistancePercent: Float = 0.14f,
    backgroundBlurMax: Int = 12,
    homeScreenOffsetMax: Int = 30,
    homeScreenScaleMax: Float = 0.03f,
    drawerScaleStart: Float = 1.2f,
    drawerScaleEnd: Float = 0.2f,
    iconAlphaThreshold: Float = 0.7f,
    iconAlphaTransitionRange: Float = 0.3f,
    drawerAlphaThreshold: Float = 0.99f,
    // Drag behavior parameters
    dragSensitivity: Float = 0.24f,
    fastSwipeVelocityThreshold: Float = 800f,
    openThresholdPercent: Float = 0.4f,
    screenVisibilityThreshold: Float = 0.001f,
    onControllerReady: ((DrawerController) -> Unit)? = null
) {





    var isSecondScreenOpened by remember { mutableStateOf(false) }



    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val scope = rememberCoroutineScope()

    // Cache screen dimensions - computed once
    val screenMetrics = remember(configuration, density, moveDistancePercent) {
        val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }
        val moveDistance = screenHeightPx * moveDistancePercent
        ScreenMetrics(screenHeightPx, moveDistance, moveDistance)
    }

    // Pre-create animation specs
    val closeAnimSpec = remember(closeAnimationDuration, customEasing) {
        tween<Float>(durationMillis = closeAnimationDuration + 125, easing = OneUIEasing)
    }
//    val openAnimSpec = remember(openAnimationDuration, customEasing) {
//        tween<Float>(durationMillis = openAnimationDuration, easing = customEasing)
//    }

    // Use derivedStateOf for calculations that depend on animation
    var drawerOffset by remember { mutableStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
//    var lastDragTime by remember { mutableStateOf(0L) }

    var dragDirection by remember { mutableStateOf(true) } // true - down , false - upward

    val maxOffset = remember(screenMetrics) { screenMetrics.maxOffset }

    // Pre-compute animation progress values with derivedStateOf
    val animationProgress by remember {
        derivedStateOf {
            val rawProgress = (drawerOffset / maxOffset).coerceIn(0f, 1f)
            val easedProgress = when {
                rawProgress < 0.5f -> {
                    val t = rawProgress * 2
                    (t * t * 0.5f)
                }
                else -> {
                    val t = (rawProgress - 0.5f) * 2
                    0.5f + (t * (2 - t) * 0.5f)
                }
            }
            AnimationProgress(rawProgress, easedProgress)
        }
    }



    val uiValues = remember(
        animationProgress.rawProgress,
        backgroundBlurMax, homeScreenOffsetMax, homeScreenScaleMax,
        drawerScaleStart, drawerScaleEnd, iconAlphaThreshold,
        iconAlphaTransitionRange, drawerAlphaThreshold
    ) {
        // Calculate once per progress change, not per frame
        val rawProgress = animationProgress.rawProgress
        val easedProgress = animationProgress.easedProgress

        UiValues(
//            backgroundBlur = (rawProgress * backgroundBlurMax).dp,
            homeScreenOffset = (-easedProgress * homeScreenOffsetMax).dp,
            homeScreenScale = 1f - easedProgress * homeScreenScaleMax,
            homeScreenAlpha = 1f - easedProgress,
            iconAlpha = if (rawProgress > iconAlphaThreshold) {
                val alpha = ((rawProgress - iconAlphaThreshold) / iconAlphaTransitionRange).coerceIn(0f, 1f)
                alpha * alpha
            } else 0f,
            drawerScale = drawerScaleStart - easedProgress * drawerScaleEnd,
            drawerAlpha = if (rawProgress > drawerAlphaThreshold) 1f else rawProgress
        )
    }

    val closeDrawer = remember(scope, closeAnimSpec) {
        {
            scope.launch {
                animate(
                    initialValue = drawerOffset,
                    targetValue = 0f,
                    animationSpec = closeAnimSpec
                ) { value, _ ->
                    drawerOffset = value
                }
                // Update state after animation completes
                isSecondScreenOpened = false
//                println("Drawer closed via closeDrawer()")
            }
        }
    }
//    val cachedSettingsScreen = @Composable {
//        SettingsScreen(onNavigateBack = { closeDrawer() } )
//    }
    val drawerController = remember {
        object : DrawerController {
            override fun open() {
                if (!isSecondScreenOpened) {
                    scope.launch {
                        animate(
                            initialValue = drawerOffset,
                            targetValue = maxOffset,
                            animationSpec = tween(
                                durationMillis = 425,
                                easing = EaseOutCubic
                            )
                        ) { value, _ ->
                            drawerOffset = value
                        }
                        isSecondScreenOpened = true
                    }
                }
            }

            override fun close() {
                if (isSecondScreenOpened) {
                    scope.launch {
                        animate(
                            initialValue = drawerOffset,
                            targetValue = 0f,
                            animationSpec = closeAnimSpec
                        ) { value, _ ->
                            drawerOffset = value
                        }
                        isSecondScreenOpened = false
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        onControllerReady?.invoke(drawerController)

//        for (i in 0..100) {
//            val x = i / 100f
//            OneUIEasing.transform(x)
//            EaseOutCubic.transform(x)
//            EaseOutQuint.transform(x)
//            EaseOutQuart.transform(x)
//        }


    }





    BackHandler(enabled = isSecondScreenOpened) {  // Use isSecondScreenOpened, not drawerOffset > 0f
        scope.launch {
            animate(
                initialValue = drawerOffset,
                targetValue = 0f,
                animationSpec = closeAnimSpec
            ) { value, _ ->
                drawerOffset = value
            }
            // ✅ Update state after animation completes
            isSecondScreenOpened = false
        }
    }



    val context = LocalContext.current
    Box(
        modifier = modifier
            .fillMaxSize()
//            .background(MaterialTheme.colorScheme.background)
            .background(Color.Transparent)
            .systemGestureExclusion()  // 👈 Add this line
            .pointerInput(
                maxOffset,
                dragSensitivity,
                fastSwipeVelocityThreshold,
                openThresholdPercent
            ) {
                var velocityTracker = VelocityTracker()
                detectDragGestures(
                    onDragStart = { offset ->
                        // ONLY allow drag when screen is CLOSED

                        val screenHeight = size.height
                        val isInGestureArea = offset.y > screenHeight - 100.dp.toPx()

                        if (!isInGestureArea && !isSecondScreenOpened) {
                            if (!isSecondScreenOpened) {
                                isDragging = true
//                                velocityTracker = VelocityTracker()
//                                lastDragTime = System.currentTimeMillis()
//                                lastDragTime = System.currentTimeMillis()
//                                println("Drag started - screen is CLOSED, drag allowed")
                            }
//                            else {
////                                println("Drag blocked - screen is OPEN")
//                            }
                        }
                    },
                    //onDragonDrag
                    onDrag = { change, dragAmount ->
                        change.consume()

                        velocityTracker.addPosition(change.uptimeMillis, change.position)

                        if (!isDragging) {
                            // First frame, just track
                        } else if (velocityTracker.calculateVelocity().y == 0f && change.pressed) {
                            // Still no velocity, add the change
                            velocityTracker.addPointerInputChange(change)
                        }


                        if (drawerOffset == 0f) { dragDirection = dragAmount.y > 0 }

                        if (!isSecondScreenOpened && isDragging) {
                            val now = System.currentTimeMillis()
//                            val timeDelta = (now - lastDragTime).coerceIn(1L, 100L)
                            val deltaY = dragAmount.y


                            // ✅ CORRECT


//                            lastDragTime = now
                            if (dragDirection) {
                                val newOffset = (drawerOffset + deltaY * dragSensitivity).coerceIn(0f, maxOffset)
                                drawerOffset = newOffset
                            } else {
                                val newOffset = (drawerOffset - deltaY * dragSensitivity).coerceIn(0f, maxOffset)
                                drawerOffset = newOffset
                            }
                        }
                    },







                    onDragEnd = {



                        if (!isSecondScreenOpened && isDragging) {
                            isDragging = false
                            val finalVelocity = velocityTracker.calculateVelocity().y
//                            println("Final velocity: $finalVelocity")

                            val isCanceling = dragDirection == ( finalVelocity < 0 )


                            val shouldOpen = when {
                                isCanceling -> false
                                // true - down
//                                (dragDirection == (finalVelocity < 0)) -> false
                                abs(finalVelocity) > fastSwipeVelocityThreshold -> true

                                else -> drawerOffset > maxOffset * openThresholdPercent
                            }

                            val targetY = if (shouldOpen) maxOffset else 0f

                            scope.launch {
                                // Calculate duration based on distance and velocity
                                val distance = abs(targetY - drawerOffset)
                                val velocityAbs = abs(finalVelocity)

                                val duration = when {
                                    isCanceling -> 800
                                    velocityAbs > fastSwipeVelocityThreshold -> ((distance / velocityAbs) * 5000).toInt().coerceIn(200, 500)
                                    else -> if (shouldOpen) 750 else 1000
                                }

//                                    if (velocityAbs > 0) {
//                                    // Duration inversely proportional to velocity
//                                    ((distance / velocityAbs) * 5000).toInt().coerceIn(200, 500)
//                                } else {
//                                    if (shouldOpen) 400 else 500 // Default durations
//                                }

                                // Use custom easing (no spring bounce!)
                                animate(
                                    initialValue = drawerOffset,
                                    targetValue = targetY,
                                    initialVelocity = finalVelocity,
                                    animationSpec = tween(
                                        durationMillis = duration,
                                        easing = EaseOutCubic // Smooth deceleration
                                    )
                                ) { value, _ ->
                                    drawerOffset = value
                                }
                                isSecondScreenOpened = shouldOpen
                            }
                        }
                        isDragging = false
                    }
                )
            }

    ) {


            // LAYER 1: HOME SCREEN
            HomeScreenLayer(
                homeScreen = homeScreen,
                homeScreenOffset = uiValues.homeScreenOffset,
                homeScreenScale = uiValues.homeScreenScale,
                homeScreenAlpha = uiValues.homeScreenAlpha,
//                backgroundBlur = uiValues.backgroundBlur,
                isFullyClosed = animationProgress.rawProgress == 0f
            )

        // LAYER 2: APP DRAWER (conditional rendering with parameterized threshold)

        DrawerLayer(
//            drawerScale = uiValues.drawerScale,
//            drawerAlpha = uiValues.drawerAlpha,
//            iconAlpha = uiValues.iconAlpha,
            drawerContent = drawerContent,
            closeDrawer = { closeDrawer() },
            modifier = Modifier.graphicsLayer {
                scaleX = uiValues.drawerScale
                scaleY = uiValues.drawerScale
                alpha = uiValues.iconAlpha

                translationY = if(animationProgress.rawProgress > screenVisibilityThreshold)
                    (screenMetrics.moveDistance - drawerOffset).toFloat() else 3000f

            }
        )



        }

//    }
}

// ==================== EXTRACTED COMPOSABLES ====================
@Composable
private fun HomeScreenLayer(
    homeScreen: @Composable () -> Unit,
    homeScreenOffset: Dp,
    homeScreenScale: Float,
    homeScreenAlpha: Float,
//    backgroundBlur: Dp,
    isFullyClosed: Boolean
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .offset { IntOffset(0, homeScreenOffset.value.toInt()) }
            .graphicsLayer {
                scaleX = homeScreenScale
                scaleY = homeScreenScale
                alpha = homeScreenAlpha
            }
//            .blur(radiusX = backgroundBlur, radiusY = backgroundBlur)
            .clickable(
                enabled = isFullyClosed,
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { }
    ) {
        homeScreen()
    }
}

@Composable
private fun DrawerLayer(
//    drawerOffset: Float,
//    moveDistance: Float,
//    drawerScale: Float,
//    drawerAlpha: Float,
//    iconAlpha: Float,
    drawerContent: @Composable (onClose: () -> Unit) -> Unit,
    closeDrawer: () -> Unit,
    modifier: Modifier
) {




    // Pre-calculate offset to avoid recomputation on every frame
//    val offsetY = remember(drawerOffset, moveDistance) {
//        (moveDistance - drawerOffset).toInt()
//    }

    Box(
        modifier = modifier
            .fillMaxSize()
//            .offset {
//                if(animationProgress.rawProgress > screenVisibilityThreshold) {
//                    IntOffset(0, offsetY)
//                } else {}
//
//            }

    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
//                .graphicsLayer {
//                    alpha = iconAlpha // Direct Float value, no lambda call
//                }
        ) {
            drawerContent { closeDrawer() }
        }
    }
}

// ==================== DATA CLASSES ====================
private data class ScreenMetrics(
    val screenHeightPx: Float,
    val moveDistance: Float,
    val maxOffset: Float
)

private data class AnimationProgress(
    val rawProgress: Float,
    val easedProgress: Float
)

data class UiValues(
//    val backgroundBlur: Dp,
    val homeScreenOffset: Dp,
    val homeScreenScale: Float,
    val homeScreenAlpha: Float,
    val iconAlpha: Float, // Changed from () -> Float to Float
    val drawerScale: Float,
    val drawerAlpha: Float
)










