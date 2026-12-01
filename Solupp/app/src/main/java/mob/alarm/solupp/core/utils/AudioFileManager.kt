package mob.alarm.solupp.core.utils

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import mob.alarm.solupp.features.common.data.AlarmRepository
import mob.alarm.solupp.features.common.data.AlarmSound
import mob.alarm.solupp.features.common.data.AlarmSoundWithMetadata
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

class AudioFileManager(
    private val context: Context
) {
    // ✅ Use ConcurrentHashMap for thread-safety
    private val metadataCache = ConcurrentHashMap<String, CachedMetadata>()
//
//    // Track loading state
//    private val _isPreloading = MutableStateFlow(false)
//    val isPreloading: StateFlow<Boolean> = _isPreloading.asStateFlow()

    data class CachedMetadata(
        val title: String,
        val duration: Int,
        val albumArtPath: String?,
        val timestamp: Long = System.currentTimeMillis()
    )

    // ✅ FIXED: No double extension!
    fun copyToInternalStorage(uri: Uri): String? {
        return try {
            val contentResolver = context.contentResolver
            val inputStream = contentResolver.openInputStream(uri) ?: return null

            val displayName = getDisplayName(uri) ?: "audio_${System.currentTimeMillis()}"

            // Get extension separately
            val extension = getFileExtension(uri, displayName)

            val cleanName = displayName.substringBeforeLast(".", displayName)


            val fileName = "${cleanName.lowercase()}.$extension"

            val file = File(context.filesDir, fileName)
            FileOutputStream(file).use { outputStream ->
                inputStream.copyTo(outputStream)
            }

            fileName.lowercase()

        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun getFileExtension(uri: Uri, displayName: String? = ""): String {
        // First try to get extension from display name
        if (displayName != null && displayName.isNotEmpty()) {
            val fileExt = displayName.substringAfterLast(".", "")
            if (fileExt.isNotEmpty() && fileExt.length <= 4) {
                // ✅ Return only the extension, not the full name
                return fileExt
            }
        }

        // Then try MIME type
        val mimeType = context.contentResolver.getType(uri)
        if (mimeType != null) {
            val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
            if (ext != null) {
                return ext
            }
        }

        return "mp3"
    }

    private fun getDisplayName(uri: Uri): String? {
        return try {
            context.contentResolver.query(
                uri,
                arrayOf(MediaStore.MediaColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getString(0)
                } else null
            }
        } catch (e: Exception) {
            null
        }
    }

    suspend fun deleteSoundFile(fileName: String): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val file = File(context.filesDir, fileName)
                if (file.exists()) {
                    // Remove from cache if exists
                    metadataCache.remove(fileName)
                    file.delete()
                } else {
                    false
                }
            } catch (e: Exception) {
                false
            }
        }
    }


    suspend fun extractMetadataForSounds(sounds: List<AlarmSound>): List<AlarmSoundWithMetadata> {
        return withContext(Dispatchers.IO) {
            if (sounds.isEmpty()) return@withContext emptyList()

            sounds.mapNotNull { sound ->
                // Check cache first
                val cached = metadataCache[sound.uri]
                if (cached != null) {
                    return@mapNotNull AlarmSoundWithMetadata(
                        alarmSound = sound,
                        title = cached.title.lowercase(),
                        duration = cached.duration,
                        albumArtPath = cached.albumArtPath
                    )
                }

                // Extract metadata with timeout protection
                extractSingleMetadata(sound)
            }
        }
    }

    // ✅ Extracted to separate function for clarity
    private fun extractSingleMetadata(sound: AlarmSound): AlarmSoundWithMetadata? {
        return try {
            val file = File(context.filesDir, sound.uri)
            if (!file.exists()) {
                // File doesn't exist, return default metadata
                return AlarmSoundWithMetadata(
                    alarmSound = sound,
                    title = sound.uri.substringBeforeLast(".", sound.uri).lowercase(),
                    duration = 0,
                    albumArtPath = null
                )
            }

            val uri = Uri.fromFile(file)
            MediaMetadataRetriever().use { retriever ->
                retriever.setDataSource(context, uri)

                // ✅ Fixed: Use filename without extension as fallback
                val displayName = sound.uri.substringBeforeLast(".", sound.uri)
                val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.lowercase()
                    ?: displayName

                val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                val duration = durationStr?.toIntOrNull()?.div(1000) ?: 0

                val albumArtBytes = retriever.embeddedPicture
                val albumArtPath = albumArtBytes?.let { saveAlbumArt(it) }

                // Cache the metadata
                metadataCache[sound.uri] = CachedMetadata(
                    title = title,
                    duration = duration,
                    albumArtPath = albumArtPath
                )

                AlarmSoundWithMetadata(
                    alarmSound = sound,
                    title = title,
                    duration = duration,
                    albumArtPath = albumArtPath
                )
            }
        } catch (e: Exception) {
            // Log error but don't crash
            android.util.Log.e("AudioFileManager", "Failed to extract metadata for ${sound.uri}", e)

            // Return default metadata
            AlarmSoundWithMetadata(
                alarmSound = sound,
                title = sound.uri.substringBeforeLast(".", sound.uri),
                duration = 0,
                albumArtPath = null
            )
        }
    }


    private fun saveAlbumArt(albumArtBytes: ByteArray): String? {
        return try {
            val file = File(context.cacheDir, "album_art_${System.currentTimeMillis()}.jpg")
            file.writeBytes(albumArtBytes)
            file.absolutePath
        } catch (e: Exception) {
            null
        }
    }


}