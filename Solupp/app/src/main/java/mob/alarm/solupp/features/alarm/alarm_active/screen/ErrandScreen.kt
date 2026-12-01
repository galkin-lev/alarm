package mob.alarm.solupp.features.alarm.alarm_active.screen

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay
import mob.alarm.solupp.core.ui.theme.LocalAlarmBackgroundImage
import mob.alarm.solupp.core.ui.theme.LocalSurfaceOpacity
import java.io.File
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds

// Task States
enum class TaskStatus {
    PENDING,
    IN_PROGRESS,
    COMPLETED
}

data class ErrandTask(
    val id: String,
    val title: String,
    val description: String,
    var status: TaskStatus = TaskStatus.PENDING,
    var isExpanded: Boolean = false
)

@Composable
fun ErrandsScreen(
    onAllTasksCompleted: () -> Unit,
    onInactivityTimeout: () -> Unit
) {
    val context = LocalContext.current
    val alarmBackgroundImageUrl = LocalAlarmBackgroundImage.current
    val surfaceOpacity = LocalSurfaceOpacity.current
    val colorScheme = MaterialTheme.colorScheme

    // ✅ Inactivity timer state
    var lastActivityTime by remember { mutableStateOf(System.currentTimeMillis()) }
    var isPhoneMoving by remember { mutableStateOf(false) }
    val inactivityTimeout = 60_000L

    // Task states with expansion control
    var tasks by remember {
        mutableStateOf(
            listOf(
                ErrandTask(
                    id = "brightness",
                    title = "Brightness Check",
                    description = "Ensure you're fully awake"
                ),
                ErrandTask(
                    id = "math",
                    title = "Math Exercise",
                    description = "Solve a simple math problem"
                ),
                ErrandTask(
                    id = "external",
                    title = "Open AnkiDroid",
                    description = "Review your flashcards"
                )
            )
        )
    }

    // ✅ Accelerometer sensor
    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event?.let {
                    val x = it.values[0]
                    val y = it.values[1]
                    val z = it.values[2]
                    val acceleration = Math.sqrt((x * x + y * y + z * z).toDouble())

                    if (acceleration > 2.0) {
                        isPhoneMoving = true
                        lastActivityTime = System.currentTimeMillis()
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        accelerometer?.let {
            sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_NORMAL)
        }

        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    // ✅ Inactivity timer check
    LaunchedEffect(Unit) {
        while (true) {
            delay(5000.milliseconds)
            val currentTime = System.currentTimeMillis()
            val timeSinceLastActivity = currentTime - lastActivityTime

            if (timeSinceLastActivity > inactivityTimeout && !isPhoneMoving) {
                onInactivityTimeout()
                break
            }

            isPhoneMoving = false
        }
    }

    fun onUserInteraction() {
        lastActivityTime = System.currentTimeMillis()
        isPhoneMoving = true
    }

    val allCompleted = tasks.all { it.status == TaskStatus.COMPLETED }

    LaunchedEffect(allCompleted) {
        if (allCompleted) {
            delay(500.milliseconds)
            onAllTasksCompleted()
        }
    }



    // ✅ Text alpha based on surface opacity (less aggressive)
    val textAlpha = 0.85f

    // Main UI
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable { onUserInteraction() }
    ) {

        val alarmBackgroundImageUrl = LocalAlarmBackgroundImage.current
        if (alarmBackgroundImageUrl.isNotEmpty() && surfaceOpacity<0.95) {
            val file = remember(alarmBackgroundImageUrl) { File(context.filesDir, alarmBackgroundImageUrl) }
            if (file.exists()) {
                AsyncImage(
                    model = Uri.fromFile(file),
                    contentDescription = "Background",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
        }

        // ✅ Dark overlay - using Material Theme colors
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colorScheme.surface.copy(alpha = surfaceOpacity.opacityWithLimit(0.5f)))
        )



        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            // Header - using Material Theme colors
            Text(
                text = "Morning Errands",
                color = colorScheme.onBackground.copy(alpha = textAlpha),
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 40.dp, bottom = 8.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            val completedCount = tasks.count { it.status == TaskStatus.COMPLETED }
            LinearProgressIndicator(
                progress = completedCount.toFloat() / tasks.size,
                modifier = Modifier
                    .fillMaxWidth(0.8f)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = colorScheme.primary,
                trackColor = colorScheme.surfaceVariant
            )

            Text(
                text = "$completedCount / ${tasks.size} tasks completed",
                color = colorScheme.onBackground.copy(alpha = 0.6f),
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            // ✅ Task list with expansion
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                tasks.forEachIndexed { index, task ->
                    TaskCardExpanded(
                        task = task,
                        surfaceOpacity = surfaceOpacity,
                        isExpanded = task.isExpanded,
                        onToggleExpand = {
                            onUserInteraction()
                            tasks = tasks.mapIndexed { idx, t ->
                                if (idx == index) t.copy(isExpanded = !t.isExpanded)
                                else t.copy(isExpanded = false)
                            }
                        },
                        onComplete = {
                            onUserInteraction()
                            tasks = tasks.map {
                                if (it.id == task.id) it.copy(status = TaskStatus.COMPLETED, isExpanded = false)
                                else it
                            }
                        },
                        context = context,
                        onUserInteraction = { onUserInteraction() }
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

// ============================================================
// EXPANDABLE TASK CARD
// ============================================================
@Composable
fun TaskCardExpanded(
    task: ErrandTask,
    surfaceOpacity: Float,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onComplete: () -> Unit,
    context: Context,
    onUserInteraction: () -> Unit
) {
    val isCompleted = task.status == TaskStatus.COMPLETED
    val colorScheme = MaterialTheme.colorScheme
    val textAlpha = 1f - surfaceOpacity * 0.2f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isCompleted && !isExpanded) {
                if (!isCompleted) onToggleExpand()
            },
        colors = CardDefaults.cardColors(
            containerColor = if (isCompleted)
                colorScheme.surfaceVariant.copy(alpha = 0.8f)
            else
                colorScheme.surface.copy(alpha = 0.92f)
        ),
        border = if (isCompleted)
            BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.4f))
        else if (isExpanded)
            BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.6f))
        else
            BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.3f)),
        elevation = CardDefaults.cardElevation(if (isExpanded) 8.dp else 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header Row - always visible
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = task.title,
                        color = if (isCompleted)
                            colorScheme.primary.copy(alpha = textAlpha)
                        else
                            colorScheme.onBackground.copy(alpha = textAlpha),
                        fontSize = 16.sp,
                        fontWeight = if (isCompleted) FontWeight.Medium else FontWeight.Medium
                    )
                    Text(
                        text = if (isCompleted) "Completed" else task.description,
                        color = if (isCompleted)
                            colorScheme.primary.copy(alpha = 0.6f)
                        else
                            colorScheme.onBackground.copy(alpha = 0.6f),
                        fontSize = 12.sp
                    )
                }

                if (isCompleted) {
                    // ✅ Subtle completion indicator
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(50))
                            .background(colorScheme.primary.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Completed",
                            tint = colorScheme.primary.copy(alpha = 0.7f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else {
                    Icon(
                        imageVector = if (isExpanded)
                            Icons.Default.Close
                        else
                            Icons.Default.KeyboardArrowDown,
                        contentDescription = if (isExpanded) "Collapse" else "Expand",
                        tint = colorScheme.onBackground.copy(alpha = 0.4f),
                        modifier = Modifier.clickable {
                            onUserInteraction()
                            onToggleExpand()
                        }
                    )
                }
            }


        }
    }
}

// ============================================================
// TASK 1: BRIGHTNESS CHECK (Compact)
// ============================================================
@Composable
fun BrightnessTaskContentCompact(
    surfaceOpacity: Float,
    onComplete: () -> Unit,
    onUserInteraction: () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    var brightness by remember { mutableStateOf(0f) }
    var isBrightEnough by remember { mutableStateOf(false) }

    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val lightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event?.let {
                    brightness = it.values[0]
                    isBrightEnough = brightness > 100
                    onUserInteraction()
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        lightSensor?.let {
            sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_NORMAL)
        }

        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {

        Spacer(modifier = Modifier.height(8.dp))

        LinearProgressIndicator(
            progress = (brightness / 2000f).coerceIn(0f, 1f),
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = when {
                brightness > 100 -> colorScheme.primary
                brightness > 50 -> colorScheme.tertiary
                else -> colorScheme.error
            },
            trackColor = colorScheme.surfaceVariant
        )

        Text(
            text = "${brightness.toInt()} lux",
            color = colorScheme.onBackground.copy(alpha = 0.5f),
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 4.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

            // active only when there is enough light
//            SwipeToCancelSlider(
//                onComplete = {
//                    onUserInteraction()
//                    onComplete()
//                },
//                modifier = Modifier.fillMaxWidth()
//            )

    }
}

// ============================================================
// TASK 2: MATH EXERCISE (Compact)
// ============================================================
@Composable
fun MathTaskContentCompact(
    surfaceOpacity: Float,
    onComplete: () -> Unit,
    onUserInteraction: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    var num1 by remember { mutableStateOf(Random.nextInt(10, 99)) }
    var num2 by remember { mutableStateOf(Random.nextInt(1, 99)) }
    var userAnswer by remember { mutableStateOf("") }
    var isCorrect by remember { mutableStateOf(false) }

    val correctAnswer = num1 + num2

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            colors = CardDefaults.cardColors(
                containerColor = colorScheme.surfaceVariant.copy(alpha = 0.5f)
            )
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$num1 + $num2 = ?",
                    color = colorScheme.onBackground,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = userAnswer,
            onValueChange = {
                userAnswer = it
                isCorrect = false
                onUserInteraction()
            },
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = if (isCorrect) colorScheme.primary else colorScheme.primary,
                unfocusedBorderColor = colorScheme.outlineVariant,
                cursorColor = colorScheme.primary,
                focusedTextColor = colorScheme.onBackground,
                unfocusedTextColor = colorScheme.onBackground,
                focusedLabelColor = colorScheme.primary,
                unfocusedLabelColor = colorScheme.onBackground.copy(alpha = 0.5f)
            ),
            label = { Text("Enter answer", color = colorScheme.onBackground.copy(alpha = 0.5f)) },
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
            ),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = {
                onUserInteraction()
                val answer = userAnswer.toIntOrNull()
                if (answer == correctAnswer) {
                    isCorrect = true
                } else {
                    num1 = Random.nextInt(10, 99)
                    num2 = Random.nextInt(1, 99)
                    userAnswer = ""
                }
            },
            enabled = userAnswer.isNotEmpty() && !isCorrect,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isCorrect) colorScheme.primary else colorScheme.primary,
                contentColor = colorScheme.onPrimary
            )
        ) {
            Text(
                text = if (isCorrect) "Correct" else "Check Answer",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }

        if (isCorrect) {
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    onUserInteraction()
                    onComplete()
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary
                )
            ) {
                Text("Complete Task", fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

// ============================================================
// TASK 3: EXTERNAL APP (Compact)
// ============================================================
@Composable
fun ExternalAppTaskContentCompact(
    context: Context,
    surfaceOpacity: Float,
    onComplete: () -> Unit,
    onUserInteraction: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val packageName = "com.ichi2.anki"
    val isInstalled = remember { isAppInstalled(context, packageName) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp),
            colors = CardDefaults.cardColors(
                containerColor = colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ),
            border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.3f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "AnkiDroid",
                    fontSize = 18.sp,
                    color = colorScheme.onBackground,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = if (isInstalled) "Flashcard Review App" else "Not Installed",
                    color = colorScheme.onBackground.copy(alpha = 0.5f),
                    fontSize = 12.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isInstalled) {
                Button(
                    onClick = {
                        openAnkiDroid(context)
                        onUserInteraction()
                        onComplete()
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.primary,
                        contentColor = colorScheme.onPrimary
                    )
                ) {
                    Text("Open App", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            } else {
                Button(
                    onClick = {
                        openPlayStore(context, packageName)
                        onUserInteraction()
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.tertiary,
                        contentColor = colorScheme.onTertiary
                    )
                ) {
                    Text("Install", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

// ============================================================
// HELPER FUNCTIONS
// ============================================================
fun openAnkiDroid(context: Context) {
    val packageName = "com.ichi2.anki"
    try {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
        if (intent != null) {
            context.startActivity(intent)
        }
    } catch (e: Exception) {
        Log.e("ExternalAppTask", "Failed to open AnkiDroid", e)
    }
}

fun openPlayStore(context: Context, packageName: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse("market://details?id=$packageName")
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
        }
        context.startActivity(intent)
    }
}

fun isAppInstalled(context: Context, packageName: String): Boolean {
    return try {
        context.packageManager.getPackageInfo(packageName, 0)
        true
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }
}

fun Float.opacityWithLimit(min: Float = 0.3f): Float {
    return min + (this * this * (1f - min))
}