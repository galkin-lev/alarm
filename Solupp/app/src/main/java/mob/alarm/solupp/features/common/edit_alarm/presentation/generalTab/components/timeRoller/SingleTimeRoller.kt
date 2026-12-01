package mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.components.timeRoller

import android.util.Log
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlinx.coroutines.delay
import mob.alarm.solupp.core.ui.theme.LocalSurfaceOpacity
import kotlin.math.exp

@Composable
fun SingleRoller(
    pagerState: PagerState,
    infiniteOffset: Int,
    items: List<Int>,
    format: (Int) -> String,
    isScrolling: Boolean,
    snapDistance: Int,
    threshold: Float,
    itemWidth: Dp,
    rollerHeight: Dp,
    modifier: Modifier = Modifier,
    selectedOffsetDp: Dp = 16.dp,
    moveUp: Boolean = true,
    fontSizeIncrease: Float = 8f,
    animationDuration: Int = 800,
    idleDelay: Long = 4000L,
    moveDuration: Int = 600,
    returnDuration: Int = 400,
    maxLetterSpacing: Float = 9f,
    baseFontSize: Int = 69,
//    // ---- Enter animation params ----
//    enterAnimationEnabled: Boolean = true,
//    enterSpinRange: Int = 1,
//    enterSpinDirection: Int = 1,
//    enterAnimationDuration: Int = 1000,
) {


    // --------------------------------
    //  ENTER ANIMATION (spin‑in) - FIXED
    // --------------------------------
//    var enterAnimationDone by remember { mutableStateOf(!enterAnimationEnabled) }
//    val initialPage = remember { pagerState.currentPage }
//    var isFirstFrame by remember { mutableStateOf(true) }

// Detect when first frame is drawn
//    LaunchedEffect(Unit) {
//        snapshotFlow { pagerState.layoutInfo.visiblePagesInfo }
//            .collect { visiblePages ->
//                if (isFirstFrame && visiblePages.isNotEmpty()) {
//                    isFirstFrame = false
//
//                    if (enterAnimationEnabled && !enterAnimationDone) {
//                        delay(50.milliseconds)
//                        val startPage = initialPage + enterSpinRange * enterSpinDirection
//                        pagerState.scrollToPage(startPage, pageOffsetFraction = 0f)
//
//                        pagerState.animateScrollToPage(
//                            page = initialPage,
//                            animationSpec = tween(
//                                durationMillis = enterAnimationDuration,
//                                easing = FastOutSlowInEasing
//                            )
//                        )
//                        enterAnimationDone = true
//                    }
//                }
//            }
//    }



    val surfaceOpacity = LocalSurfaceOpacity.current
    val rollerBgBrushOpacity by remember(surfaceOpacity) {
        mutableStateOf(surfaceOpacity * 0.07f)
    }

    Log.d("Roller", "Recomposition")
    val colorScheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    var containerWidth by remember { mutableIntStateOf(0) }

    val itemWidthPx = with(density) { itemWidth.toPx() }
    val horizontalPadding = if (containerWidth > 0) {
        ((containerWidth - itemWidthPx) / 2).toInt()
    } else 0

    val flingBehavior = PagerDefaults.flingBehavior(
        state = pagerState,
        pagerSnapDistance = PagerSnapDistance.atMost(snapDistance),
        snapPositionalThreshold = threshold
    )

    val selectedOffsetAmountPx = with(density) { selectedOffsetDp.toPx() }
    val directionMultiplier = if (moveUp) -1f else 1f

    // ---- Cache heavy computations ----
    val fadeBrush = remember(rollerBgBrushOpacity, colorScheme.onTertiaryContainer) {
        Brush.horizontalGradient(
            colors = listOf(
                colorScheme.onTertiaryContainer.copy(rollerBgBrushOpacity),
                Color.Transparent,
                Color.Transparent,
                Color.Transparent,
                colorScheme.onTertiaryContainer.copy(rollerBgBrushOpacity),
            )
        )
    }



    val textStyle = MaterialTheme.typography.bodyLarge.copy(
        platformStyle = PlatformTextStyle(includeFontPadding = false),
        lineHeight = 68.sp
    )


    // ---- Pager movement detection ----
    val isPagerMoving = pagerState.isScrollInProgress

    // ---- Idle detection for the selected item lift ----
    var showOffset by remember { mutableStateOf(true) }

    LaunchedEffect(isScrolling, isPagerMoving) {
        if (isScrolling || isPagerMoving) {
            showOffset = false
        } else {
            delay(idleDelay)
            if (!isScrolling && !pagerState.isScrollInProgress) {
                showOffset = true
            }
        }
    }



    Box(
        modifier = modifier
            .height(rollerHeight)
            .onSizeChanged { size -> containerWidth = size.width },
        contentAlignment = Alignment.Center
    ) {
        // Fade edges - using cached brush
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(fadeBrush)
        )

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = with(density) { horizontalPadding.toDp() },
                end = with(density) { horizontalPadding.toDp() }
            ),
            pageSpacing = (-20).dp,
            pageSize = PageSize.Fixed(itemWidth),
            verticalAlignment = Alignment.CenterVertically,
            flingBehavior = flingBehavior,
            beyondViewportPageCount = 9
        ) { page ->
            val value = items[(page - infiniteOffset).mod(items.size)]
            val currentPage = pagerState.currentPage


            val currentPageOffset = pagerState.currentPageOffsetFraction
            val offsetFromCenter = (page - currentPage) + currentPageOffset
            val absOffset = abs(offsetFromCenter)

            // ---- Scale ----
            val maxScale = 1.05f + fontSizeIncrease / baseFontSize
            val scaleTarget =
                1f + (maxScale - 1f) * (1f - absOffset.coerceIn(0f, 1f)).let { it * it }
            val scale by animateFloatAsState(
                targetValue = scaleTarget,
                animationSpec = if (isPagerMoving) tween(0) else tween(
                    durationMillis = animationDuration / 2,
                    easing = FastOutSlowInEasing
                ),
                label = "scale"
            )

            // ---- Alpha ----
            val alphaTarget = 0.8f - 0.7f * absOffset.coerceIn(0f, 1f)
            val alpha by animateFloatAsState(
                targetValue = alphaTarget,
                animationSpec = if (isPagerMoving) tween(0) else tween(
                    durationMillis = animationDuration / 2,
                    easing = LinearEasing
                ),
                label = "alpha"
            )

            // ---- Letter spacing ----
            val letterSpacingTarget =
                (2f * exp(-absOffset * 2.5f) + 7f).coerceAtMost(maxLetterSpacing)
            val letterSpacing by animateFloatAsState(
                targetValue = letterSpacingTarget,
                animationSpec = if (isPagerMoving) tween(0) else tween(
                    durationMillis = animationDuration / 2,
                    easing = FastOutSlowInEasing
                ),
                label = "letterSpacing"
            )

            // ---- Selected item vertical lift ----
            val isCentered = absOffset < 0.01f
            val canApplyOffset = !isPagerMoving && !isScrolling && showOffset
            val targetYOffsetPx by animateFloatAsState(
                targetValue = when {
                    isCentered && canApplyOffset -> directionMultiplier * selectedOffsetAmountPx
                    else -> 0f
                },
                animationSpec = tween(
                    durationMillis = if (isCentered && canApplyOffset) moveDuration else returnDuration,
                    easing = FastOutSlowInEasing
                ),
                label = "yOffset"
            )

            Box(
                modifier = Modifier
                    .width(itemWidth)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationY = targetYOffsetPx
                    }
                ,
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = format(value),
                    fontSize = baseFontSize.sp,
                    fontWeight = FontWeight.Normal,
                    color = colorScheme.onBackground.copy(alpha = alpha),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    letterSpacing = letterSpacing.sp,
                    style = textStyle
                )
            }
        }
    }
}