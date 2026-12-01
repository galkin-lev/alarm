package mob.alarm.solupp.features.common.components

import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mob.alarm.solupp.features.common.data.AlarmSoundDao
import mob.alarm.solupp.features.settings.data.AppDataStore
import org.koin.java.KoinJavaComponent.getKoin
import java.io.File

private const val TAG = "OrphanageCleaner"
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClearOrphanedFiles(
    onResult: (CleanupResult) -> Unit = {},
    uiStateUnsavedSounds: List<String> = emptyList()
) {
    val textColor = MaterialTheme.colorScheme.surfaceBright
    val coroutineScope = rememberCoroutineScope()


    var showResultsSheet by remember { mutableStateOf(false) }
    var cleanupResult by remember { mutableStateOf<CleanupResult?>(null) }
    var isCleaning by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        Text(
            text = "delete orphaned files",
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.5f),
            modifier = Modifier.fillMaxWidth().offset(y= (-70).dp).clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                enabled = !isCleaning
            ) {
                isCleaning = true
                coroutineScope.launch {
                    val result = cleanOrphanedMedia(
                        dryRun = false,
                        unsavedSounds = uiStateUnsavedSounds
                    )
                    cleanupResult = result
                    isCleaning = false
                    showResultsSheet = true
                    onResult(result)
                }
            }.clip(
                RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.tertiaryContainer.copy(0.24f)).padding(vertical = 5.dp),
            textAlign = TextAlign.Center
        )
    }

    // Results Bottom Sheet
    if (showResultsSheet && cleanupResult != null) {
        val result = cleanupResult!!
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        ModalBottomSheet(
            onDismissRequest = {
                showResultsSheet = false
            },
            sheetState = sheetState,
            dragHandle = null,
            sheetGesturesEnabled = false,
            scrimColor = Color.Black.copy(alpha = 0.7f),
            tonalElevation = 15.dp,
        ) {
            val colorScheme = MaterialTheme.colorScheme

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 26.dp)
            ) {
                // Header Row with Status and Stats
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: Status text
                    Text(
                        text = if (result.success) {
                            if (result.totalOrphanedFiles > 0) "cleaned"
                            else "all clean"
                        } else "error",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = colorScheme.onSurface,
                        letterSpacing = 0.5.sp
                    )

                    // Right: Stats
                    if (result.success && result.totalOrphanedFiles > 0) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StatText(
                                text = "${result.totalAudioFilesOrphaned} audio",
                                colorScheme = colorScheme
                            )
                            StatText(
                                text = "${result.totalImageFilesOrphaned} images",
                                colorScheme = colorScheme
                            )
                            StatText(
                                text = result.formattedFreedSpace.lowercase(),
                                colorScheme = colorScheme,
                                isHighlight = true
                            )
                        }
                    }
                }

                // File List Card
                val deletedFiles = remember(result) {
                    buildList {
                        result.orphanedAudioFiles.forEach { file ->
                            add(DeletedFile(file, isAudio = true))
                        }
                        result.orphanedImageFiles.forEach { file ->
                            add(DeletedFile(file, isAudio = false))
                        }
                    }
                }

                if (deletedFiles.isNotEmpty()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            items(deletedFiles) { file ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (file.isAudio) {
                                            Icons.Outlined.MusicNote
                                        } else {
                                            Icons.Outlined.Image
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    // Horizontally scrollable filename
                                    Box(
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        HorizontalScroll(
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = file.name.lowercase(),
                                                fontSize = 12.5.sp,
                                                color = colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier
                                                    .wrapContentWidth()
                                                    .padding(end = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Close Button
                Button(
                    onClick = {
                        coroutineScope.launch {
                            sheetState.hide()
                            showResultsSheet = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.inverseOnSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp)
                        .height(44.dp)
                ) {
                    Text(
                        "close",
                        fontSize = 13.sp,
                        color = colorScheme.onSurface,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.5.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun StatText(
    text: String,
    colorScheme: ColorScheme,
    isHighlight: Boolean = false
) {
    Text(
        text = text,
        fontSize = 11.5.sp,
        color = if (isHighlight) {
            colorScheme.primary
        } else {
            colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
        },
        letterSpacing = 0.3.sp
    )
}

@Composable
private fun HorizontalScroll(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    androidx.compose.foundation.layout.Box(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
    ) {
        content()
    }
}

private data class DeletedFile(
    val name: String,
    val isAudio: Boolean
)
/**
 * Cleans ALL orphaned media files from internal storage.
 * Thoroughly scans every file and subdirectory.
 */
suspend fun cleanOrphanedMedia(
    dryRun: Boolean = false,
    unsavedSounds: List<String> = emptyList()
): CleanupResult = withContext(Dispatchers.IO) {

    val context: Context = getKoin().get()
    val alarmSoundDao: AlarmSoundDao = getKoin().get()
    val appDataStore: AppDataStore = getKoin().get()

    Log.d(TAG, "========== STARTING THOROUGH ORPHANAGE CLEANUP ==========")
    Log.d(TAG, "📁 App files directory: ${context.filesDir.absolutePath}")

    try {
        // ===== STEP 1: GET ALL PROTECTED FILES =====
        Log.d(TAG, "========== STEP 1: FETCHING PROTECTED FILES ==========")

        val usedAudioFileNames = getUsedAudioFileNames(context, alarmSoundDao)
        Log.d(TAG, "🎵 Used audio from database: ${usedAudioFileNames.size}")
        Log.d(TAG, "📋 FULL LIST OF DATABASE FILES:")
        usedAudioFileNames.forEachIndexed { index, name ->
            Log.d(TAG, "  ${index + 1}. 🎵 $name")
        }

        val usedImageFileNames = getUsedImageFileNames(appDataStore)
        Log.d(TAG, "🖼️ Used images from DataStore: ${usedImageFileNames.size}")
        Log.d(TAG, "📋 FULL LIST OF DATASTORE IMAGES:")
        usedImageFileNames.forEachIndexed { index, name ->
            Log.d(TAG, "  ${index + 1}. 🖼️ $name")
        }

        val unsavedFilenames = unsavedSounds.map {
            it.substringAfterLast("/")
        }.toSet()
        Log.d(TAG, "🛡️ Unsaved sounds from UI: ${unsavedFilenames.size}")
        Log.d(TAG, "📋 FULL LIST OF UNSAVED SOUNDS:")
        unsavedFilenames.forEachIndexed { index, name ->
            Log.d(TAG, "  ${index + 1}. 🛡️ $name")
        }

        val protectedFileNames = (usedAudioFileNames + usedImageFileNames + unsavedFilenames).toSet()
        Log.d(TAG, "🔒 Total protected files: ${protectedFileNames.size}")
        Log.d(TAG, "📋 FULL LIST OF ALL PROTECTED FILES:")
        protectedFileNames.forEachIndexed { index, name ->
            Log.d(TAG, "  ${index + 1}. 🔒 $name")
        }

        // ===== STEP 2: SCAN EVERY SINGLE FILE =====
        Log.d(TAG, "========== STEP 2: SCANNING ALL FILES ==========")

        val allFiles = mutableListOf<File>()
        val allDirectories = mutableListOf<File>()

        context.filesDir.walkTopDown().forEach { file ->
            if (file.isFile) {
                allFiles.add(file)
            } else if (file.isDirectory && file != context.filesDir) {
                allDirectories.add(file)
            }
        }

        Log.d(TAG, "📊 Found ${allFiles.size} files in ${allDirectories.size + 1} directories")
        Log.d(TAG, "📋 FULL LIST OF ALL FILES IN STORAGE:")
        allFiles.forEachIndexed { index, file ->
            Log.d(TAG, "  ${index + 1}. 📄 ${file.name} (${file.length() / 1024} KB) - ext: ${file.extension}")
        }

        Log.d(TAG, "📁 Directories found:")
        allDirectories.forEach { dir ->
            val fileCount = dir.listFiles()?.size ?: 0
            Log.d(TAG, "  📁 ${dir.absolutePath} - $fileCount files")
        }

        // ===== STEP 3: CATEGORIZE FILES =====
        Log.d(TAG, "========== STEP 3: CATEGORIZING FILES ==========")

        // ✅ FIXED: EXTENSIONS WITHOUT THE DOT
        val audioExtensions = setOf(
            "mp3", "wav", "aac", "ogg", "m4a", "flac", "wma", "3gp",
            "opus", "amr", "awb", "mid", "midi", "xmf", "mxmf",
            "rtttl", "rtx", "ota", "imy", "mpga"
        )

        val imageExtensions = setOf(
            "jpg", "jpeg", "png", "gif", "bmp", "webp", "svg",
            "tiff", "tif", "heic", "heif", "ico"
        )

        // Separate files using file.extension (returns without the dot)
        val audioFiles = allFiles.filter { file ->
            val ext = file.extension.lowercase()
            audioExtensions.contains(ext)
        }

        val imageFiles = allFiles.filter { file ->
            val ext = file.extension.lowercase()
            imageExtensions.contains(ext)
        }

        val otherFiles = allFiles.filter { file ->
            val ext = file.extension.lowercase()
            !audioExtensions.contains(ext) && !imageExtensions.contains(ext)
        }

        Log.d(TAG, "🎵 Audio files: ${audioFiles.size}")
        Log.d(TAG, "📋 FULL LIST OF AUDIO FILES FOUND:")
        audioFiles.forEachIndexed { index, file ->
            Log.d(TAG, "  ${index + 1}. 🎵 ${file.name} (${file.length() / 1024} KB) - ext: ${file.extension}")
        }

        Log.d(TAG, "🖼️ Image files: ${imageFiles.size}")
        Log.d(TAG, "📋 FULL LIST OF IMAGE FILES FOUND:")
        imageFiles.forEachIndexed { index, file ->
            Log.d(TAG, "  ${index + 1}. 🖼️ ${file.name} (${file.length() / 1024} KB) - ext: ${file.extension}")
        }

        Log.d(TAG, "📄 Other files: ${otherFiles.size}")
        Log.d(TAG, "📋 FULL LIST OF OTHER FILES FOUND:")
        otherFiles.forEachIndexed { index, file ->
            Log.d(TAG, "  ${index + 1}. 📄 ${file.name} (${file.length() / 1024} KB) - ext: ${file.extension}")
        }

        // ===== STEP 4: FIND ORPHANED AUDIO =====
        Log.d(TAG, "========== STEP 4: FINDING ORPHANED AUDIO ==========")

        val orphanedAudio = mutableListOf<File>()
        audioFiles.forEach { file ->
            val isProtected = file.name in protectedFileNames
            if (isProtected) {
                Log.d(TAG, "  ✅ Protected audio: ${file.name} (${file.length() / 1024} KB)")
            } else {
                Log.d(TAG, "  ❌ ORPHANED AUDIO: ${file.name} (${file.length() / 1024} KB)")
                orphanedAudio.add(file)
            }
        }

        // ===== STEP 5: FIND ORPHANED IMAGES =====
        Log.d(TAG, "========== STEP 5: FINDING ORPHANED IMAGES ==========")

        val orphanedImages = mutableListOf<File>()
        imageFiles.forEach { file ->
            val isProtected = file.name in usedImageFileNames
            if (isProtected) {
                Log.d(TAG, "  ✅ Protected image: ${file.name} (${file.length() / 1024} KB)")
            } else {
                Log.d(TAG, "  ❌ ORPHANED IMAGE: ${file.name} (${file.length() / 1024} KB)")
                orphanedImages.add(file)
            }
        }

        // ===== STEP 6: SKIPPED - No fallback needed =====
        Log.d(TAG, "========== STEP 6: SKIPPED (no fallback needed) ==========")

        // ===== STEP 7: CHECK EMPTY DIRECTORIES =====
        Log.d(TAG, "========== STEP 7: CHECKING EMPTY DIRECTORIES ==========")

        val emptyDirs = mutableListOf<File>()
        allDirectories.forEach { dir ->
            val files = dir.listFiles()
            if (files == null || files.isEmpty()) {
                Log.d(TAG, "📁 Empty directory: ${dir.absolutePath}")
                emptyDirs.add(dir)
            }
        }

        // ===== STEP 8: PREVIEW OR DELETE =====
        if (dryRun) {
            Log.d(TAG, "========== DRY RUN SUMMARY ==========")
            Log.d(TAG, "🗑️ Would delete ${orphanedAudio.size} audio files")
            Log.d(TAG, "🗑️ Would delete ${orphanedImages.size} image files")
            Log.d(TAG, "📁 Would remove ${emptyDirs.size} empty directories")

            val totalSize = orphanedAudio.sumOf { it.length() } + orphanedImages.sumOf { it.length() }
            Log.d(TAG, "💾 Would free ${totalSize / (1024 * 1024)} MB")

            return@withContext CleanupResult(
                success = true,
                orphanedAudioFiles = orphanedAudio.map { "${it.absolutePath} (${it.length() / 1024} KB)" },
                orphanedImageFiles = orphanedImages.map { "${it.absolutePath} (${it.length() / 1024} KB)" },
                totalAudioFilesOrphaned = orphanedAudio.size,
                totalImageFilesOrphaned = orphanedImages.size,
                freedSpaceBytes = totalSize,
                dryRun = true,
                protectedAudioFiles = unsavedFilenames.toList(),
                emptyDirectoriesRemoved = emptyDirs.map { it.absolutePath }
            )
        }

        // ===== STEP 9: DELETE ORPHANED FILES =====
        Log.d(TAG, "========== STEP 9: DELETING ORPHANED FILES ==========")

        val deletedAudio = mutableListOf<String>()
        val deletedImages = mutableListOf<String>()
        var totalFreedBytes = 0L

        orphanedAudio.forEach { file ->
            val size = file.length()
            if (file.delete()) {
                deletedAudio.add("${file.name} (${size / 1024} KB)")
                totalFreedBytes += size
                Log.d(TAG, "✅ Deleted audio: ${file.name}")
            } else {
                Log.e(TAG, "❌ Failed to delete: ${file.name}")
            }
        }

        orphanedImages.forEach { file ->
            val size = file.length()
            if (file.delete()) {
                deletedImages.add("${file.name} (${size / 1024} KB)")
                totalFreedBytes += size
                Log.d(TAG, "✅ Deleted image: ${file.name}")
            } else {
                Log.e(TAG, "❌ Failed to delete: ${file.name}")
            }
        }

        // ===== STEP 10: REMOVE EMPTY DIRECTORIES =====
        Log.d(TAG, "========== STEP 10: REMOVING EMPTY DIRECTORIES ==========")

        val removedDirs = mutableListOf<String>()
        emptyDirs.forEach { dir ->
            if (dir.delete()) {
                removedDirs.add(dir.absolutePath)
                Log.d(TAG, "📁 Removed empty directory: ${dir.name}")
            }
        }

        // ===== STEP 11: FINAL CLEANUP =====
        Log.d(TAG, "========== STEP 11: FINAL CLEANUP ==========")

        var cleanedAny = true
        var passCount = 0
        while (cleanedAny && passCount < 5) {
            cleanedAny = false
            passCount++

            context.filesDir.walkTopDown().forEach { dir ->
                if (dir.isDirectory && dir != context.filesDir) {
                    val files = dir.listFiles()
                    if (files == null || files.isEmpty()) {
                        if (dir.delete()) {
                            cleanedAny = true
                            Log.d(TAG, "📁 Removed nested empty directory: ${dir.name}")
                        }
                    }
                }
            }
        }

        // ===== FINAL SUMMARY =====
        Log.d(TAG, "========== CLEANUP COMPLETE ==========")
        Log.d(TAG, "✅ Deleted ${deletedAudio.size} audio files")
        Log.d(TAG, "✅ Deleted ${deletedImages.size} image files")
        Log.d(TAG, "📁 Removed ${removedDirs.size} empty directories")
        Log.d(TAG, "💾 Freed ${totalFreedBytes / (1024 * 1024)} MB")

        return@withContext CleanupResult(
            success = true,
            orphanedAudioFiles = deletedAudio,
            orphanedImageFiles = deletedImages,
            totalAudioFilesOrphaned = deletedAudio.size,
            totalImageFilesOrphaned = deletedImages.size,
            freedSpaceBytes = totalFreedBytes,
            dryRun = false,
            protectedAudioFiles = unsavedFilenames.toList(),
            emptyDirectoriesRemoved = removedDirs,
            totalDirectoriesScanned = allDirectories.size + 1,
            totalFilesScanned = allFiles.size
        )

    } catch (e: Exception) {
        Log.e(TAG, "❌ Cleanup failed", e)
        return@withContext CleanupResult(
            success = false,
            error = e.message ?: "Unknown error"
        )
    }
}

// ===== Helper Functions =====

private suspend fun getUsedAudioFileNames(
    context: Context,
    alarmSoundDao: AlarmSoundDao
): Set<String> {
    val allSoundUris = alarmSoundDao.getAllSoundUris()
    Log.d(TAG, "📊 Raw URIs from database: ${allSoundUris.size}")
    Log.d(TAG, "📋 RAW DATABASE URI LIST:")
    allSoundUris.forEachIndexed { index, uri ->
        Log.d(TAG, "  ${index + 1}. 📄 $uri")
    }

    val filenames = allSoundUris.mapNotNull { uriString ->
        extractFileNameFromUri(context, uriString)
    }.toSet()

    Log.d(TAG, "📊 Extracted filenames from database: ${filenames.size}")
    Log.d(TAG, "📋 EXTRACTED DATABASE FILENAMES:")
    filenames.forEachIndexed { index, name ->
        Log.d(TAG, "  ${index + 1}. 🎵 $name")
    }

    return filenames
}

private suspend fun getUsedImageFileNames(
    appDataStore: AppDataStore
): Set<String> {
    val imageList = appDataStore.getAlarmImgList()
    Log.d(TAG, "📊 Raw images from DataStore: ${imageList.size}")
    Log.d(TAG, "📋 RAW DATASTORE IMAGE LIST:")
    imageList.forEachIndexed { index, image ->
        Log.d(TAG, "  ${index + 1}. 🖼️ $image")
    }

    val filenames = imageList.mapNotNull { imageEntry ->
        when {
            imageEntry.startsWith("content://") || imageEntry.startsWith("file://") -> {
                imageEntry.substringAfterLast("/")
            }
            else -> imageEntry
        }
    }.toSet()

    Log.d(TAG, "📊 Extracted image filenames: ${filenames.size}")
    Log.d(TAG, "📋 EXTRACTED DATASTORE FILENAMES:")
    filenames.forEachIndexed { index, name ->
        Log.d(TAG, "  ${index + 1}. 🖼️ $name")
    }

    return filenames
}

private fun extractFileNameFromUri(context: Context, uriString: String): String? {
    return try {
        val uri = Uri.parse(uriString)
        when {
            uri.scheme == "content" -> {
                context.contentResolver.query(
                    uri,
                    arrayOf(MediaStore.MediaColumns.DISPLAY_NAME),
                    null, null, null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        return cursor.getString(0)
                    }
                }
                uri.lastPathSegment
            }
            uri.scheme == "file" || uri.scheme == null -> {
                uriString.substringAfterLast("/")
            }
            else -> {
                uriString.substringAfterLast("/")
            }
        }
    } catch (e: Exception) {
        Log.w(TAG, "Failed to extract filename from: $uriString", e)
        uriString.substringAfterLast("/").takeIf { it.isNotEmpty() }
    }
}

// ===== Data Class =====

data class CleanupResult(
    val success: Boolean,
    val orphanedAudioFiles: List<String> = emptyList(),
    val orphanedImageFiles: List<String> = emptyList(),
    val totalAudioFilesOrphaned: Int = 0,
    val totalImageFilesOrphaned: Int = 0,
    val freedSpaceBytes: Long = 0,
    val error: String? = null,
    val dryRun: Boolean = false,
    val protectedAudioFiles: List<String> = emptyList(),
    val emptyDirectoriesRemoved: List<String> = emptyList(),
    val totalDirectoriesScanned: Int = 0,
    val totalFilesScanned: Int = 0
) {
    val totalOrphanedFiles: Int = totalAudioFilesOrphaned + totalImageFilesOrphaned
    val formattedFreedSpace: String get() = formatSize(freedSpaceBytes)

    private fun formatSize(bytes: Long): String {
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> "${bytes / 1024} KB"
            bytes < 1024 * 1024 * 1024 -> "${bytes / (1024 * 1024)} MB"
            else -> "${bytes / (1024 * 1024 * 1024)} GB"
        }
    }
}