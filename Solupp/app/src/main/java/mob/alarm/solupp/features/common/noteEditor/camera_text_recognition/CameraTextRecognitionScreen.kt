package mob.alarm.solupp.features.common.noteEditor.camera_text_recognition

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.Rect
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import mob.alarm.solupp.core.ui.theme.utils.noRippleClickable
import mob.alarm.solupp.features.common.edit_alarm.presentation.taskManagement.components.config.AppPickerBottomSheet
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.max

// ---------- Data ----------
data class RecognizedLine(
    val id: Int,
    val text: String,
    val boundingBox: Rect,
)

// ---------- Camera Screen ----------
@androidx.annotation.OptIn(ExperimentalGetImage::class)
@Composable
fun CameraTextRecognitionScreen(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()

    // ---- Permission ----
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
                    == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { hasPermission = it }

    LaunchedEffect(Unit) {
        if (!hasPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    // ---- Camera ----
    val previewView = remember {
        PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER }
    }
    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }

    // ---- Camera state ----
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var zoomRatio by remember { mutableFloatStateOf(1f) }
    var minZoom by remember { mutableFloatStateOf(1f) }
    var maxZoom by remember { mutableFloatStateOf(1f) }
    var focusRingPos by remember { mutableStateOf<Offset?>(null) }
    var torchOn by remember { mutableStateOf(false) }
    var exposureIndex by rememberSaveable { mutableIntStateOf(WidgetLaunchPrefs.getExposure(context)) }
    var exposureMin by remember { mutableIntStateOf(0) }
    var exposureMax by remember { mutableIntStateOf(0) }

    // ---- Screen state ----
    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isRecognizing by remember { mutableStateOf(false) }
    var lines by remember { mutableStateOf<List<RecognizedLine>>(emptyList()) }
    var selectedIds by remember { mutableStateOf<List<Int>>(emptyList()) }

    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    var accumulatedChunks by remember { mutableStateOf<List<String>>(emptyList()) }

    // ---- App picker ----
    var showAppPicker by remember { mutableStateOf(false) }

    // ---- Helper ----
    fun currentSelectionText(): String {
        return if (selectedIds.isEmpty()) {
            lines.joinToString("\n") { it.text }
        } else {
            val byId = lines.associateBy { it.id }
            selectedIds.mapNotNull { byId[it]?.text }.joinToString("\n")
        }
    }

    // ---- Back handling ----
    BackHandler(enabled = true) {
        if (capturedBitmap != null) {
            capturedBitmap = null
            lines = emptyList()
            selectedIds = emptyList()
            boundCamera?.cameraControl?.enableTorch(torchOn)
        } else {
            accumulatedChunks = emptyList()
            onDismiss()
        }
    }

    // ---- CameraX bind ----
    DisposableEffect(Unit, hasPermission) {
        if (!hasPermission) return@DisposableEffect onDispose { }

        val future = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null
        future.addListener({
            provider = future.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }
            try {
                provider?.unbindAll()
                val cam = provider?.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageCapture
                )
                boundCamera = cam
                cam?.cameraInfo?.zoomState?.value?.let { zs ->
                    minZoom = zs.minZoomRatio
                    maxZoom = zs.maxZoomRatio
                    zoomRatio = zs.zoomRatio
                }
                cam?.cameraInfo?.exposureState?.let { es ->
                    exposureMin = es.exposureCompensationRange.lower
                    exposureMax = es.exposureCompensationRange.upper
                    val clamped = exposureIndex.coerceIn(exposureMin, exposureMax)
                    exposureIndex = clamped
                    cam.cameraControl.setExposureCompensationIndex(clamped)
                }
                cam?.cameraControl?.enableTorch(torchOn)
            } catch (e: Exception) {
                Log.e("CameraScreen", "bind failed", e)
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            boundCamera?.cameraControl?.enableTorch(false)
            provider?.unbindAll()
            boundCamera = null
        }
    }

    // ---- Focus ring auto-hide ----
    LaunchedEffect(focusRingPos) {
        if (focusRingPos != null) {
            delay(700)
            focusRingPos = null
        }
    }

    // ---- Selected package state ----
    var selectedPackage by remember {
        mutableStateOf(
            WidgetLaunchPrefs.getTargetPackage(context)?.let { listOf(it) } ?: emptyList()
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            WidgetLaunchPrefs.setExposure(context, exposureIndex)
        }
    }

    // ---- Helpers ----
    fun copySelection(): String {
        val current = currentSelectionText()
        val parts = accumulatedChunks + listOfNotNull(
            current.takeIf { it.isNotBlank() }
        )
        val text = parts.joinToString("\n\n")

        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("recognized", text))
        return text
    }

    fun applyTorch(on: Boolean) {
        torchOn = on
        boundCamera?.cameraControl?.enableTorch(on)
    }

    // ---- Root ----
    Box(
        modifier = Modifier
            .fillMaxSize()
            .noRippleClickable {}
    ) {

        when {
            !hasPermission -> PermissionRequest(
                onGrant = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                onCancel = onDismiss
            )

            capturedBitmap == null -> {
                // ================= LIVE CAMERA =================

                AndroidView(
                    factory = { previewView },
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(boundCamera, exposureIndex) {
                            detectTapGestures { offset ->
                                val cam = boundCamera ?: return@detectTapGestures
                                val point = previewView.meteringPointFactory
                                    .createPoint(offset.x, offset.y)

                                val flags = if (exposureIndex == 0) {
                                    FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
                                } else {
                                    FocusMeteringAction.FLAG_AF
                                }

                                val action = FocusMeteringAction.Builder(point, flags)
                                    .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                    .build()
                                cam.cameraControl.startFocusAndMetering(action)
                                focusRingPos = offset
                            }
                        }
                        .pointerInput(boundCamera, minZoom, maxZoom) {
                            detectTransformGestures { _, _, zoom, _ ->
                                val cam = boundCamera ?: return@detectTransformGestures
                                val newZoom = (zoomRatio * zoom).coerceIn(minZoom, maxZoom)
                                zoomRatio = newZoom
                                cam.cameraControl.setZoomRatio(newZoom)
                            }
                        }
                )

                // Focus ring overlay
                focusRingPos?.let { pos ->
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn() + scaleIn(initialScale = 1.6f),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset {
                                IntOffset(
                                    (pos.x - 40f).toInt(),
                                    (pos.y - 40f).toInt()
                                )
                            }
                    ) {
                        Canvas(modifier = Modifier.size(80.dp)) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.9f),
                                radius = size.minDimension / 2f - 3f,
                                style = Stroke(width = 3f)
                            )
                        }
                    }
                }

                // ---- Bottom row: exposure | shutter | torch ----
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(bottom = 24.dp, start = 23.dp, end = 32.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {

                    // Pill fades out as exposure compensation moves away from neutral.
                    // 0.22f at EV 0  →  0.05f at max |EV|.
                    val span = max(abs(exposureMin), abs(exposureMax)).toFloat().coerceAtLeast(1f)
                    val normalized = (abs(exposureIndex).toFloat() / span).coerceIn(0f, 1f)
                    val pillAlpha = 0.26f - normalized * 0.18f

                    if (exposureMax > exposureMin) {

                        Row(
                            modifier = Modifier
                                .height(44.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = pillAlpha))
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Slider(
                                value = (exposureMax + exposureMin) - exposureIndex.toFloat(),
                                onValueChange = { v ->
                                    val inverted = (exposureMax + exposureMin) - v
                                    val newIdx = inverted.toInt()
                                        .coerceIn(exposureMin, exposureMax)
                                    exposureIndex = newIdx
                                    boundCamera?.cameraControl
                                        ?.setExposureCompensationIndex(newIdx)
                                },
                                valueRange = exposureMin.toFloat()..exposureMax.toFloat(),
                                modifier = Modifier
                                    .width(110.dp)
                                    .height(28.dp),
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.White,
                                    activeTrackColor = Color.White.copy(alpha = 0.25f),
                                    inactiveTrackColor = Color.White.copy(alpha = 0.9f)
                                )
                            )
                            IconButton(
                                onClick = {
                                    exposureIndex = 0
                                    boundCamera?.cameraControl
                                        ?.setExposureCompensationIndex(0)
                                },
                                modifier = Modifier.padding(start = 3.dp).size(28.dp)
                            ) {
                                Icon(
                                    Icons.Default.Brightness6,
                                    contentDescription = "Auto exposure",
                                    tint = Color.White.copy(alpha = 0.75f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else {
                        Spacer(Modifier.width(150.dp))
                    }

                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(Color.Gray.copy(alpha = pillAlpha))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                capturePhoto(
                                    context = context,
                                    imageCapture = imageCapture,
                                    onCaptured = { bmp ->
                                        capturedBitmap = bmp
                                        isRecognizing = true
                                        boundCamera?.cameraControl?.enableTorch(false)
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                        )
                    }

                    IconButton(
                        onClick = { applyTorch(!torchOn) },
                        modifier = Modifier
                            .padding(start = 10.dp)
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                if (torchOn) Color.White.copy(alpha = 0.45f)
                                else Color.Gray.copy(alpha = pillAlpha)
                            )
                    ) {
                        Icon(
                            imageVector = if (torchOn) Icons.Default.FlashOn
                            else Icons.Default.FlashOff,
                            contentDescription = "Torch",
                            tint = Color.White
                        )
                    }
                }
            }

            else -> {
                // ================= FROZEN PHOTO =================
                val bmp = capturedBitmap!!

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onGloballyPositioned { containerSize = it.size }
                ) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )

                    if (isRecognizing) {
                        CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center),
                            color = Color.White
                        )
                    } else {
                        val geom = remember(containerSize, bmp) {
                            computeCropGeometry(
                                containerSize = containerSize,
                                imageWidth = bmp.width,
                                imageHeight = bmp.height
                            )
                        }

                        val dragTouched = remember { mutableSetOf<Int>() }

                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(lines, geom) {
                                    detectTapGestures { tap ->
                                        if (geom == null) return@detectTapGestures
                                        val imgX = (tap.x - geom.offsetX) / geom.scale
                                        val imgY = (tap.y - geom.offsetY) / geom.scale
                                        val hit = lines.firstOrNull {
                                            it.boundingBox.contains(
                                                imgX.toInt(),
                                                imgY.toInt()
                                            )
                                        }
                                        if (hit != null) {
                                            selectedIds = if (hit.id in selectedIds) {
                                                selectedIds - hit.id
                                            } else {
                                                selectedIds + hit.id
                                            }
                                        }
                                    }
                                }
                                .pointerInput(lines, geom) {
                                    detectDragGestures(
                                        onDragStart = { start ->
                                            dragTouched.clear()
                                            if (geom == null) return@detectDragGestures
                                            val imgX = (start.x - geom.offsetX) / geom.scale
                                            val imgY = (start.y - geom.offsetY) / geom.scale
                                            val hit = lines.firstOrNull {
                                                it.boundingBox.contains(
                                                    imgX.toInt(), imgY.toInt()
                                                )
                                            }
                                            if (hit != null && hit.id !in dragTouched) {
                                                dragTouched.add(hit.id)
                                                selectedIds = if (hit.id in selectedIds)
                                                    selectedIds - hit.id
                                                else
                                                    selectedIds + hit.id
                                            }
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            if (geom == null) return@detectDragGestures
                                            val imgX = (change.position.x - geom.offsetX) / geom.scale
                                            val imgY = (change.position.y - geom.offsetY) / geom.scale
                                            val hit = lines.firstOrNull {
                                                it.boundingBox.contains(
                                                    imgX.toInt(), imgY.toInt()
                                                )
                                            }
                                            if (hit != null && hit.id !in dragTouched) {
                                                dragTouched.add(hit.id)
                                                selectedIds = if (hit.id in selectedIds)
                                                    selectedIds - hit.id
                                                else
                                                    selectedIds + hit.id
                                            }
                                        },
                                        onDragEnd = { dragTouched.clear() },
                                        onDragCancel = { dragTouched.clear() }
                                    )
                                }
                        ) {
                            if (geom == null) return@Canvas
                            lines.forEach { line ->
                                val r = line.boundingBox
                                val left = geom.offsetX + r.left * geom.scale
                                val top = geom.offsetY + r.top * geom.scale
                                val right = geom.offsetX + r.right * geom.scale
                                val bottom = geom.offsetY + r.bottom * geom.scale
                                val w = right - left
                                val h = bottom - top

                                if (right < 0f || left > containerSize.width.toFloat() ||
                                    bottom < 0f || top > containerSize.height.toFloat()
                                ) return@forEach

                                val selected = line.id in selectedIds
                                val fillColor = if (selected)
                                    Color(0xFFFFD54F).copy(alpha = 0.45f)
                                else
                                    Color.White.copy(alpha = 0.08f)

                                val borderColor = if (selected)
                                    Color(0xFFFFB300)
                                else
                                    Color.White.copy(alpha = 0.18f)

                                drawRoundRect(
                                    color = fillColor,
                                    topLeft = Offset(left, top),
                                    size = Size(w, h),
                                    cornerRadius = CornerRadius(6f, 6f)
                                )
                                drawRoundRect(
                                    color = borderColor,
                                    topLeft = Offset(left, top),
                                    size = Size(w, h),
                                    cornerRadius = CornerRadius(6f, 6f),
                                    style = Stroke(
                                        width = if (selected) 3f else 1.5f
                                    )
                                )
                            }
                        }
                    }
                }

                // "next >" — bottom-left
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .navigationBarsPadding()
                        .padding(start = 20.dp, bottom = 20.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.2f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            val current = currentSelectionText()
                            if (current.isNotBlank()) {
                                accumulatedChunks = accumulatedChunks + current
                            }
                            capturedBitmap = null
                            lines = emptyList()
                            selectedIds = emptyList()
                            boundCamera?.cameraControl?.enableTorch(torchOn)
                        }
                        .padding(horizontal = 19.dp, vertical = 7.8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "next >",
                        color = Color.White,
                        fontSize = 13.sp
                    )
                }

                // Copy + open-in-app — bottom-right
                FloatingActions(
                    onCopy = {
                        copySelection()
                        onDismiss()
                    },
                    onApp = {
                        coroutineScope.launch {
                            val targetPackage = WidgetLaunchPrefs.getTargetPackage(context)
                            if (targetPackage == null) {
                                showAppPicker = true
                            } else {
                                val launched = launchApp(
                                    context,
                                    targetPackage,
                                    copiedText = copySelection()
                                )
                                if (launched) {
                                    accumulatedChunks = emptyList()
                                    onDismiss()
                                } else {
                                    showAppPicker = true
                                }
                            }
                        }
                    },
                    onAppLongPress = { showAppPicker = true },
                    modifier = Modifier.align(Alignment.BottomEnd)
                )

                LaunchedEffect(capturedBitmap) {
                    if (capturedBitmap != null && lines.isEmpty() && isRecognizing) {
                        lines = recognizeLines(context, capturedBitmap!!)
                        isRecognizing = false
                    }
                }
            }
        }

        // ---- Permanent back button (overlays everything) ----
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(start = 12.dp, top = 12.dp)
                .size(44.dp)
                .clip(CircleShape)
//                .background(Color.Black.copy(alpha = 0.12f))
                .noRippleClickable(onDismiss),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.ArrowBackIosNew,
                contentDescription = "Back",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
    }

    // ---- App picker ----
    if (showAppPicker) {
        AppPickerBottomSheet(
            selectedPackages = selectedPackage,
            onAppSelected = { pkg ->
                WidgetLaunchPrefs.setTargetPackage(context, pkg)
                selectedPackage = listOf(pkg)
            },
            onDismiss = { showAppPicker = false }
        )
    }
}

// ---------- Floating actions (copy + open app) ----------
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FloatingActions(
    onCopy: () -> Unit,
    onApp: () -> Unit,
    onAppLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .navigationBarsPadding()
            .padding(end = 20.dp, bottom = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.14f))
                .noRippleClickable(onCopy),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.ContentCopy,
                contentDescription = "Copy",
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }

        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.14f))
                .combinedClickable(
                    onClick = onApp,
                    onLongClick = onAppLongPress,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.OpenInNew,
                contentDescription = "Open app (long-press to change)",
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

// ---------- Permission UI ----------
@Composable
private fun PermissionRequest(onGrant: () -> Unit, onCancel: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    val textColor = colorScheme.onSurface.copy(0.87f)

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("camera permission required", color = colorScheme.onSurfaceVariant, fontSize = 14.sp)
        Spacer(Modifier.height(16.dp))

        Row(Modifier.fillMaxWidth(0.8f), horizontalArrangement = Arrangement.Center) {
            Button(
                onClick = onGrant,
                colors = ButtonDefaults.buttonColors(containerColor = colorScheme.surfaceContainer),
                shape = RoundedCornerShape(9.5.dp)
            ) {
                Text("grant", color = textColor)
            }
            Spacer(Modifier.fillMaxWidth(0.166f))
            TextButton(onClick = onCancel) {
                Text("cancel", color = textColor)
            }
        }
    }
}

// ---------- Coordinate geometry ----------
private data class ImageGeometry(
    val scale: Float,
    val offsetX: Float,
    val offsetY: Float,
)

private fun computeCropGeometry(
    containerSize: IntSize,
    imageWidth: Int,
    imageHeight: Int,
): ImageGeometry? {
    if (containerSize.width == 0 || containerSize.height == 0) return null
    if (imageWidth == 0 || imageHeight == 0) return null

    val containerW = containerSize.width.toFloat()
    val containerH = containerSize.height.toFloat()
    val scale = max(containerW / imageWidth, containerH / imageHeight)
    val displayW = imageWidth * scale
    val displayH = imageHeight * scale
    val offsetX = (containerW - displayW) / 2f
    val offsetY = (containerH - displayH) / 2f
    return ImageGeometry(scale, offsetX, offsetY)
}

// ---------- Photo capture ----------
private fun capturePhoto(
    context: Context,
    imageCapture: ImageCapture,
    onCaptured: (Bitmap) -> Unit
) {
    imageCapture.takePicture(
        ContextCompat.getMainExecutor(context),
        object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: ImageProxy) {
                val bmp = imageProxyToBitmap(image)
                image.close()
                if (bmp != null) onCaptured(bmp)
            }

            override fun onError(exception: ImageCaptureException) {
                Log.e("CameraScreen", "capture failed", exception)
            }
        }
    )
}

private fun imageProxyToBitmap(image: ImageProxy): Bitmap? = try {
    val buffer = image.planes[0].buffer
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)
    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
    val matrix = Matrix().apply { postRotate(image.imageInfo.rotationDegrees.toFloat()) }
    Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
} catch (e: Exception) {
    Log.e("CameraScreen", "bitmap conversion failed", e)
    null
}

// ---------- ML Kit ----------
private suspend fun recognizeLines(
    context: Context,
    bitmap: Bitmap
): List<RecognizedLine> = suspendCancellableCoroutine { cont ->
    val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    val image = InputImage.fromBitmap(bitmap, 0)
    recognizer.process(image)
        .addOnSuccessListener { result ->
            var id = 0
            val out = mutableListOf<RecognizedLine>()
            result.textBlocks.forEach { block ->
                block.lines.forEach { line ->
                    val box = line.boundingBox
                    if (box != null && line.text.isNotBlank()) {
                        out.add(RecognizedLine(id++, line.text, box))
                    }
                }
            }
            cont.resume(out)
        }
        .addOnFailureListener { e ->
            Log.e("CameraScreen", "mlkit failed", e)
            cont.resume(emptyList())
        }
}

// ---------- Launch app ----------
private fun launchApp(context: Context, pkg: String, copiedText: String): Boolean {
    val isInstalled = runCatching {
        context.packageManager.getPackageInfo(pkg, 0)
        true
    }.getOrDefault(false)

    if (!isInstalled) return false

    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, copiedText)
        setPackage(pkg)
    }
    val launch = context.packageManager.getLaunchIntentForPackage(pkg)

    return runCatching {
        when {
            sendIntent.resolveActivity(context.packageManager) != null -> {
                context.startActivity(sendIntent); true
            }

            launch != null -> {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launch); true
            }

            else -> false
        }
    }.getOrDefault(false)
}

// ---------- Widget launch preferences ----------
object WidgetLaunchPrefs {

    private const val PREFS_NAME = "widget_launch_prefs"

    private const val KEY_TARGET_PACKAGE = "target_package"
    private const val KEY_INIT_CAMERA = "init_camera"
    private const val KEY_EXPOSURE = "exposure_index"

    private const val DEFAULT_INIT_CAMERA = false
    private const val DEFAULT_EXPOSURE = 0

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

    fun getTargetPackage(context: Context): String? =
        prefs(context).getString(KEY_TARGET_PACKAGE, null)

    fun getInitCamera(context: Context): Boolean =
        prefs(context).getBoolean(KEY_INIT_CAMERA, DEFAULT_INIT_CAMERA)

    fun getExposure(context: Context): Int =
        prefs(context).getInt(KEY_EXPOSURE, DEFAULT_EXPOSURE)

    fun setTargetPackage(context: Context, packageName: String?) {
        prefs(context).edit().apply {
            if (packageName.isNullOrBlank()) {
                remove(KEY_TARGET_PACKAGE)
            } else {
                putString(KEY_TARGET_PACKAGE, packageName)
            }
        }.apply()
    }

    fun setInitCamera(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_INIT_CAMERA, value).apply()
    }

    fun setExposure(context: Context, value: Int) {
        prefs(context).edit().putInt(KEY_EXPOSURE, value).apply()
    }

    fun clear(context: Context) {
        prefs(context).edit().clear().apply()
    }
}