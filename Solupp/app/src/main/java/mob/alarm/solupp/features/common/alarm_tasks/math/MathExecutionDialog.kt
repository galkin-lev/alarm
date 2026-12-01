// MathExecutionDialog.kt - FIXED with subtle colors and longer linger
package mob.alarm.solupp.features.common.alarm_tasks.math

import android.annotation.SuppressLint
import android.os.Build
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import mob.alarm.solupp.features.common.util.listFloatSaver
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import mob.alarm.solupp.features.common.alarm_tasks.MathExecutionUiState
import mob.alarm.solupp.features.common.alarm_tasks.TaskManagementEvent
import kotlin.math.abs

import com.davidmiguel.numberkeyboard.NumberKeyboard
import com.davidmiguel.numberkeyboard.data.NumberKeyboardData
import com.davidmiguel.numberkeyboard.listener.NumberKeyboardListener
import mob.alarm.solupp.core.ui.theme.LocalIsDark
import mob.alarm.solupp.core.ui.theme.utils.interceptStatusBarColorsChange
import mob.alarm.solupp.core.ui.theme.utils.noRippleClickable

@SuppressLint("UnusedContentLambdaTargetStateParameter")
@OptIn(ExperimentalMaterial3Api::class, ExperimentalAnimationApi::class)
@Composable
fun MathExecutionDialog(
    state: MathExecutionUiState,
    onDismiss: () -> Unit,
    onEvent: (TaskManagementEvent) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val coroutineScope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }

    var userAnswer by rememberSaveable { mutableStateOf("") }
    var showComplete by rememberSaveable { mutableStateOf(false) }
    var isDismissing by rememberSaveable { mutableStateOf(false) }
    var answerFadeOut by rememberSaveable { mutableStateOf(false) }
    var answerText by rememberSaveable { mutableStateOf("") }
    var hasStarted by rememberSaveable { mutableStateOf(false) }
    var isCheckingAnswer by rememberSaveable { mutableStateOf(false) }
    var answerAlpha by rememberSaveable { mutableFloatStateOf(1f) }
    var containerAlpha by rememberSaveable { mutableFloatStateOf(0f) }
    var isAnswerHighlighted by rememberSaveable { mutableStateOf(false) }

    // Cursor state
    var cursorPosition by rememberSaveable { mutableIntStateOf(0) }
    var charWidths by rememberSaveable(stateSaver = listFloatSaver) { mutableStateOf(listOf<Float>()) }
    var inputBoxWidth by rememberSaveable { mutableFloatStateOf(0f) }

    val totalProblems = state.problemsForCompletion
    val isCompleted = state.problemsCompleted >= totalProblems && totalProblems > 0


//    val isDark = LocalIsDark.current // true = dark theme, false = light theme
//
//    fun resetStatusBar(activity: ComponentActivity, colorScheme: ColorScheme) {
//        activity.window.apply {
//            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
//                clearFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
//                statusBarColor = colorScheme.background.toArgb()
//
//                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
//                    val flags = decorView.systemUiVisibility
//                    decorView.systemUiVisibility = if (isDark) {
//                        // DARK theme = light status bar icons (white)
//                        // Remove LIGHT_STATUS_BAR flag
//                        flags and View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR.inv()
//                    } else {
//                        // LIGHT theme = dark status bar icons (black)
//                        // Add LIGHT_STATUS_BAR flag
//                        flags or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
//                    }
//                }
//            }
//        }
//    }

    fun getProblemFontSize(problemText: String): Float {
        return when {
            problemText.length <= 14 -> 34f  // Short problems - big
            problemText.length <= 16 -> 33f  // Medium problems - medium
            problemText.length <= 18 -> 31f  // Medium problems - medium
            problemText.length <= 20 -> 29.5f  // Medium problems - medium
//            problemText.length <= 22 -> 27f  // Medium problems - medium
//            problemText.length <= 23 -> 25f  // Medium problems - medium
            else -> 27f                      // Long problems - small
        }
    }

    // Update cursor from touch position
    fun updateCursorFromTouch(touchX: Float) {
        if (inputBoxWidth == 0f || userAnswer.isEmpty()) {
            cursorPosition = 0
            return
        }

        val textWidth = if (charWidths.isEmpty()) userAnswer.length * 20f else charWidths.sum()
        val centerOffset = (inputBoxWidth - textWidth) / 2

        var accumulated = centerOffset
        var bestPos = 0
        var bestDist = Float.MAX_VALUE

        for (i in 0..userAnswer.length) {
            val dist = abs(touchX - accumulated)
            if (dist < bestDist) {
                bestDist = dist
                bestPos = i
            }
            if (i < userAnswer.length) {
                accumulated += charWidths.getOrElse(i) { textWidth / userAnswer.length }
            }
        }

        cursorPosition = bestPos.coerceIn(0, userAnswer.length)
    }

    fun checkAnswer() {
        if (isCheckingAnswer || userAnswer.isBlank() || isCompleted || showComplete) return

        val answer = userAnswer.trim().toFloatOrNull() ?: return
        val correct = abs(answer - state.currentProblemAnswer) < 0.001f

        if (correct) {
            isCheckingAnswer = true
            answerText = userAnswer
            answerFadeOut = true
            isAnswerHighlighted = true

            // Start with full opacity
            answerAlpha = 1f
            containerAlpha = 1f

            onEvent(TaskManagementEvent.CheckMathAnswer(answer))

            coroutineScope.launch {
                // Start at full opacity
                answerAlpha = 1f
                containerAlpha = 1f

                // Linger - increased from 800ms to 1200ms
                delay(1200)

                // Smooth fade out
                val fadeDuration = 400
                val steps = 30
                for (i in steps downTo 1) {
                    answerAlpha = i / steps.toFloat()
                    containerAlpha = i / steps.toFloat()
                    delay((fadeDuration / steps).toLong())
                }

                delay(16)

                userAnswer = ""
                answerFadeOut = false
                answerText = ""
                answerAlpha = 1f
                containerAlpha = 0f
                isCheckingAnswer = false
                isAnswerHighlighted = false
                cursorPosition = 0
                charWidths = emptyList()
                delay(50)
                focusRequester.requestFocus()
            }
        }
    }

    fun handleNumberInput(number: Int) {
        if (isCheckingAnswer || isCompleted || showComplete) return
        if (userAnswer.length >= 8) return

        val pos = cursorPosition.coerceIn(0, userAnswer.length)
        val newText = StringBuilder(userAnswer).insert(pos, number.toString()).toString()
        userAnswer = newText
        cursorPosition = pos + 1
        checkAnswer()
    }

    fun handleDecimalInput() {
        if (isCheckingAnswer || isCompleted || showComplete) return
        if (userAnswer.contains(".")) return
        if (userAnswer.length >= 8) return

        val pos = cursorPosition.coerceIn(0, userAnswer.length)
        val insertText = if (pos == 0 && userAnswer.isEmpty()) "0." else "."
        val newText = StringBuilder(userAnswer).insert(pos, insertText).toString()
        userAnswer = newText
        cursorPosition = pos + insertText.length
        checkAnswer()
    }

    fun handleDelete() {
        if (isCheckingAnswer || isCompleted || showComplete || userAnswer.isEmpty()) return

        val pos = cursorPosition.coerceIn(0, userAnswer.length)
        if (pos > 0) {
            val newText = StringBuilder(userAnswer).deleteCharAt(pos - 1).toString()
            userAnswer = newText
            cursorPosition = (pos - 1).coerceIn(0, newText.length)
        }
    }

    fun toggleMinus() {
        if (isCheckingAnswer || isCompleted || showComplete) return

        val hadMinus = userAnswer.startsWith("-")
        val newText = if (hadMinus) {
            userAnswer.drop(1)
        } else {
            if (userAnswer.isEmpty()) {
                "-"
            } else {
                "-$userAnswer"
            }
        }
        userAnswer = newText

        cursorPosition = if (hadMinus) {
            (cursorPosition - 1).coerceIn(0, newText.length)
        } else {
            (cursorPosition + 1).coerceIn(0, newText.length)
        }
        checkAnswer()
    }

    BackHandler {
        if (!isCompleted && !isCheckingAnswer) {
            onDismiss()
        }
    }

    LaunchedEffect(Unit) {
        if (!hasStarted && state.currentProblem == null && !isCompleted) {
            Log.d("MathDialog", "Starting math...")
            onEvent(TaskManagementEvent.StartMath)
            hasStarted = true
        }
        delay(300)
        focusRequester.requestFocus()
    }

    LaunchedEffect(state.currentProblem) {
        if (!isDismissing && state.currentProblem != null) {
            delay(100)
            focusRequester.requestFocus()
        }
    }

    LaunchedEffect(isCompleted) {
        if (isCompleted) {
            Log.d("MathDialog", "Math completed!")
            showComplete = true
            delay(100)
//            focusRequester.requestFocus()
            delay(1280)
            isDismissing = true
            delay(235)
            onDismiss()
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "cursor_blink")
    val cursorAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(500),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cursorAlpha"
    )


    Dialog(
        onDismissRequest = {
            if (!isCompleted && !isCheckingAnswer) {
                onDismiss()
            }
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {



        Surface(
            modifier = Modifier
                .fillMaxSize().navigationBarsPadding()
//                .systemBarsPadding()
            ,
            color = colorScheme.surfaceContainerLowest
        ) {

            AnimatedVisibility(
                visible = !isDismissing,
                enter = fadeIn(tween(300)) + scaleIn(
                    initialScale = 0.95f,
                    animationSpec = tween(300)
                ),
                exit = fadeOut(tween(300))
//                    + scaleOut(targetScale = 0.95f, animationSpec = tween(600))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp)
                        .padding(top = 48.dp, bottom = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Top Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                Icons.Default.ArrowBackIosNew,
                                contentDescription = "Back",
                                tint = colorScheme.onBackground.copy(alpha = 0.45f),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(7.dp))

                        Text(
                            text = "${state.problemsCompleted}/$totalProblems solved",
                            color = colorScheme.onBackground.copy(alpha = 0.7f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.noRippleClickable(onDismiss)
                        )

                        Spacer(modifier = Modifier.weight(1f))

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = {
                                    if (!isCompleted && state.currentProblem != null) {
                                        onEvent(TaskManagementEvent.MathReroll)
                                        userAnswer = ""
                                        cursorPosition = 0
                                        charWidths = emptyList()
                                        answerFadeOut = false
                                        answerText = ""
                                        answerAlpha = 1f
                                        containerAlpha = 0f
                                        isAnswerHighlighted = false
                                    }
                                },
                                modifier = Modifier.size(36.dp),
                                enabled = !isCompleted && !isCheckingAnswer
                            ) {
                                Icon(
                                    Icons.Default.Refresh,
                                    contentDescription = "Reroll",
                                    tint = colorScheme.onBackground.copy(alpha = 0.5f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            IconButton(
                                onClick = {
                                    if (!isCompleted && state.currentProblem != null) {
                                        onEvent(TaskManagementEvent.MathSkip)
                                        userAnswer = ""
                                        cursorPosition = 0
                                        charWidths = emptyList()
                                        answerFadeOut = false
                                        answerText = ""
                                        answerAlpha = 1f
                                        containerAlpha = 0f
                                        isAnswerHighlighted = false
                                    }
                                },
                                modifier = Modifier.size(36.dp),
                                enabled = !isCompleted && !isCheckingAnswer
                            ) {
                                Icon(
                                    Icons.Default.SkipNext,
                                    contentDescription = "Skip",
                                    tint = colorScheme.onBackground.copy(alpha = 0.5f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Problem Display
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            showComplete -> {
                                Text(
                                    "task completed",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colorScheme.secondary.copy(0.8f)
                                )

                            }

                            state.currentProblem == null -> {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(32.dp),
                                    color = colorScheme.primary.copy(alpha = 0.5f)
                                )
                            }

                            else -> {
                                AnimatedContent(
                                    targetState = state.currentProblem,
                                    transitionSpec = {
                                        fadeIn(tween(300)) + slideInVertically(
                                            initialOffsetY = { it / 4 },
                                            animationSpec = tween(300)
                                        ) togetherWith fadeOut(tween(200)) + slideOutVertically(
                                            targetOffsetY = { -it / 4 },
                                            animationSpec = tween(200)
                                        )
                                    }
                                ) { problem ->
                                    Text(
                                        text = problem ?: "",
                                        fontSize = getProblemFontSize(
                                            problem ?: ""
                                        ).sp,  // Slightly increased from 28.sp
                                        fontWeight = FontWeight.Light,  // Changed from Normal to Light
                                        color = colorScheme.onBackground.copy(alpha = 0.9f),
                                        textAlign = TextAlign.Center,
                                        lineHeight = 42.sp,  // Adjusted to match
                                        letterSpacing = 1.sp,  // Massively reduced spacing
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 3.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // INPUT DISPLAY WITH SMOOTH ANIMATION - UPDATED COLORS
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                            .fillMaxWidth()
                            .height(65.dp)
                            .background(
                                color =
                                    colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .background(
                                if (isAnswerHighlighted) {
                                    // Much more subtle background - using secondaryContainer with very low alpha
                                    colorScheme.secondary.copy(
                                        alpha = 0.46f * containerAlpha
                                    )
                                } else Color.Transparent,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .onGloballyPositioned { coords ->
                                inputBoxWidth = coords.size.width.toFloat()
                            }
                            .pointerInput(userAnswer, charWidths) {
                                detectTapGestures(
                                    onTap = { offset ->
                                        updateCursorFromTouch(offset.x)
                                    }
                                )
                            }
                            .pointerInput(userAnswer, charWidths) {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        updateCursorFromTouch(offset.x)
                                    },
                                    onDrag = { change, _ ->
                                        updateCursorFromTouch(change.position.x)
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            if (answerFadeOut) {
                                Text(
                                    text = answerText,
                                    fontSize = 35.sp,
                                    fontWeight = FontWeight.W900,
                                    color = colorScheme.onBackground.copy(
                                        // Much more subtle text - lower opacity range
                                        alpha = 0.96f * answerAlpha
                                    ),
                                    textAlign = TextAlign.Start,
                                    letterSpacing = 2.sp,
                                )
                            } else {
                                Box(
                                    modifier = Modifier.wrapContentWidth(),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Text(
                                        text = userAnswer.ifEmpty { " " },
                                        fontSize = 35.sp,
                                        fontWeight = FontWeight.W800,
                                        color = if (userAnswer.isEmpty()) Color.Transparent else colorScheme.onBackground,
                                        textAlign = TextAlign.Start,
                                        letterSpacing = 2.sp,
                                        modifier = Modifier
                                            .wrapContentWidth()
                                            .onGloballyPositioned { coords ->
                                                val textWidth = coords.size.width.toFloat()
                                                if (userAnswer.isNotEmpty()) {
                                                    val avgCharWidth = textWidth / userAnswer.length
                                                    if (charWidths.size != userAnswer.length ||
                                                        charWidths.isEmpty() ||
                                                        abs(charWidths.sum() - textWidth) > 1f
                                                    ) {
                                                        charWidths =
                                                            List(userAnswer.length) { avgCharWidth }
                                                    }
                                                } else {
                                                    charWidths = emptyList()
                                                }
                                            }
                                    )

                                    if (!answerFadeOut) {
                                        val cursorOffset = if (userAnswer.isEmpty()) {
                                            0f
                                        } else {
                                            var widthBefore = 0f
                                            val safePos =
                                                cursorPosition.coerceIn(0, userAnswer.length)
                                            val avgCharWidth =
                                                if (charWidths.isEmpty()) 20f else charWidths.first()
                                            for (i in 0 until safePos) {
                                                widthBefore += charWidths.getOrElse(i) { avgCharWidth }
                                            }
                                            widthBefore
                                        }

                                        if (cursorOffset != 0f) {
                                            Box(
                                                modifier = Modifier
                                                    .offset(x = with(LocalDensity.current) { cursorOffset.toDp() })
                                                    .width(1.6.dp)
                                                    .height(34.dp)
                                                    .background(colorScheme.primary.copy(alpha = 0.4f))
                                                    .graphicsLayer { alpha = cursorAlpha }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Horizontal divider between textfield and keyboard
                    HorizontalDivider(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 40.dp),
                        thickness = 1.dp,
                        color = colorScheme.outlineVariant.copy(alpha = 0.3f)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // NumberKeyboard
                    NumberKeyboard(
                        amount = userAnswer,
                        maxAllowedDecimals = 2,
                        listener = object : NumberKeyboardListener {
                            override fun onUpdated(data: NumberKeyboardData) {
                                if (!isCheckingAnswer && !isCompleted && !showComplete) {
                                    userAnswer = data.rawAmount
                                    checkAnswer()
                                }
                            }
                        },
                        maxAllowedAmount = 999999.99,
                        currencySymbol = "",
                        roundUpToMax = false,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        button = { number, _ ->
                            Button(
                                onClick = {
                                    if (!isCompleted && !showComplete && !isCheckingAnswer) {
                                        handleNumberInput(number)
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(64.dp),
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colorScheme.surfaceContainer.copy(alpha = 0.3f),
                                    contentColor = colorScheme.onSurface.copy(alpha = 0.73f)
                                ),
                                elevation = ButtonDefaults.buttonElevation(
                                    defaultElevation = 0.dp,
                                    pressedElevation = 0.dp
                                ),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = colorScheme.outlineVariant.copy(alpha = 0.23f)
                                )
                            ) {
                                Text(
                                    number.toString(),
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.Light,
                                )
                            }
                        },
                        leftAuxButton = { _ ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Button(
                                    onClick = {
                                        if (!isCompleted && !showComplete && !isCheckingAnswer) {
                                            toggleMinus()
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(64.dp),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colorScheme.secondaryContainer.copy(alpha = 0.47f),
                                        contentColor = colorScheme.onSecondaryContainer.copy(alpha = 0.78f)
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(
                                        defaultElevation = 0.dp,
                                        pressedElevation = 0.dp
                                    ),
                                    contentPadding = PaddingValues(0.dp),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = colorScheme.secondary.copy(alpha = 0.13f)
                                    )
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            "±",
                                            fontSize = 25.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        if (!isCompleted && !showComplete && !isCheckingAnswer) {
                                            handleDecimalInput()
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(64.dp),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colorScheme.tertiaryContainer.copy(alpha = 0.35f),
                                        contentColor = colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(
                                        defaultElevation = 0.dp,
                                        pressedElevation = 0.dp
                                    ),
                                    contentPadding = PaddingValues(0.dp),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = colorScheme.tertiary.copy(alpha = 0.13f)
                                    )
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            ".",
                                            fontSize = 25.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        },
                        rightAuxButton = { _ ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Button(
                                    onClick = {
                                        if (!isCompleted && !showComplete && !isCheckingAnswer) {
                                            handleDelete()
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(64.dp),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colorScheme.surfaceVariant.copy(alpha = 0.28f),
                                        contentColor = colorScheme.onSurfaceVariant.copy(alpha = 0.77f)
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(
                                        defaultElevation = 0.dp,
                                        pressedElevation = 0.dp
                                    ),
                                    contentPadding = PaddingValues(0.dp),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = colorScheme.outlineVariant.copy(alpha = 0.17f)
                                    )
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.Backspace,
                                            contentDescription = "Delete",
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }
                        },
                        decimalSeparator = '.',
                        groupingSeparator = ','
                    )
                }
            }
        }
    }
}