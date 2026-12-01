// core/audio/AudioPlayer.kt

package mob.alarm.solupp.core.audio

import android.content.Context
import android.content.res.AssetFileDescriptor
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import androidx.annotation.RawRes
import kotlinx.coroutines.*
import mob.alarm.solupp.R
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.coroutineContext
import kotlin.math.exp
import kotlin.math.pow

class AudioPlayer(
    private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var mediaPlayer: MediaPlayer? = null
    private var currentUri: String? = null
    private var currentFadeJob: Job? = null
    private val playerLock = Any()
    private val fadeJobLock = Any()
    private var fadeJob: Job? = null
    private val isFading = AtomicBoolean(false)

    fun getContext(): Context {
        return context
    }

    companion object {
        private const val TAG = "AudioPlayer"
        private const val UPDATE_INTERVAL_MS = 50L
        private const val FADE_IN_DURATION_MS = 15_000L
        private const val FADE_OUT_DURATION_MS = 15_000L
        private const val FULL_VOLUME_DURATION_MS = 20_000L
        private const val TOTAL_BURST_MS = 50_000L

        /**
         * Pre-generated Phase 1 fade curve (300 steps, 15 seconds)
         * Generated from tested .bin file - exact values preserved
         */
        private val fadeMultipliers = floatArrayOf(
            0.050000f,
            0.070128f,
            0.084256f,
            0.098385f,
            0.110513f,
            0.12041f,
            0.126769f,
            0.131897f,
            0.138026f,
            0.146154f,
            0.151282f,
            0.156410f,
            0.161538f,
            0.166667f,
            0.171795f,
            0.176923f,
            0.182051f,
            0.187180f,
            0.192308f,
            0.197436f,
            0.202564f,
            0.207692f,
            0.212821f,
            0.217949f,
            0.223077f,
            0.228205f,
            0.233333f,
            0.238462f,
            0.243590f,
            0.248718f,
            0.253846f,
            0.258974f,
            0.264103f,
            0.269231f,
            0.274359f,
            0.279487f,
            0.284615f,
            0.289744f,
            0.294872f,
            0.300000f,
            0.300000f,
            0.300010f,
            0.300042f,
            0.300094f,
            0.300167f,
            0.300261f,
            0.300376f,
            0.300511f,
            0.300668f,
            0.300845f,
            0.301044f,
            0.301263f,
            0.301503f,
            0.301764f,
            0.302045f,
            0.302348f,
            0.302671f,
            0.303016f,
            0.303381f,
            0.303767f,
            0.304174f,
            0.304602f,
            0.305051f,
            0.305520f,
            0.306011f,
            0.306522f,
            0.307054f,
            0.307607f,
            0.308181f,
            0.308776f,
            0.309392f,
            0.310028f,
            0.310686f,
            0.311364f,
            0.312063f,
            0.312783f,
            0.313524f,
            0.314286f,
            0.315068f,
            0.315872f,
            0.316696f,
            0.317541f,
            0.318408f,
            0.319295f,
            0.320202f,
            0.321131f,
            0.322081f,
            0.323051f,
            0.324043f,
            0.325055f,
            0.326088f,
            0.327142f,
            0.328217f,
            0.329312f,
            0.330429f,
            0.331566f,
            0.332725f,
            0.333904f,
            0.335104f,
            0.336325f,
            0.337567f,
            0.338829f,
            0.340113f,
            0.341417f,
            0.342742f,
            0.344088f,
            0.345455f,
            0.346843f,
            0.348252f,
            0.349682f,
            0.351132f,
            0.352604f,
            0.354096f,
            0.355609f,
            0.357143f,
            0.358698f,
            0.360273f,
            0.361870f,
            0.363487f,
            0.365126f,
            0.366785f,
            0.368465f,
            0.370166f,
            0.371888f,
            0.373630f,
            0.375394f,
            0.377178f,
            0.378984f,
            0.380810f,
            0.382657f,
            0.384525f,
            0.386413f,
            0.388323f,
            0.390254f,
            0.392205f,
            0.394177f,
            0.396170f,
            0.398184f,
            0.400219f,
            0.402275f,
            0.404351f,
            0.406449f,
            0.408567f,
            0.410706f,
            0.412867f,
            0.415047f,
            0.417249f,
            0.419472f,
            0.421716f,
            0.423980f,
            0.426265f,
            0.428571f,
            0.430898f,
            0.433246f,
            0.435615f,
            0.438005f,
            0.440415f,
            0.442847f,
            0.445299f,
            0.447772f,
            0.450266f,
            0.452781f,
            0.455317f,
            0.457873f,
            0.460451f,
            0.463049f,
            0.465668f,
            0.468309f,
            0.470969f,
            0.473651f,
            0.476354f,
            0.479078f,
            0.481822f,
            0.484587f,
            0.487373f,
            0.490181f,
            0.493008f,
            0.495857f,
            0.498727f,
            0.501617f,
            0.504529f,
            0.507461f,
            0.510414f,
            0.513388f,
            0.516383f,
            0.519399f,
            0.522436f,
            0.525493f,
            0.528571f,
            0.531671f,
            0.534791f,
            0.537932f,
            0.541094f,
            0.544276f,
            0.547480f,
            0.550704f,
            0.553950f,
            0.557216f,
            0.560503f,
            0.563811f,
            0.567140f,
            0.570489f,
            0.573860f,
            0.577251f,
            0.580664f,
            0.584097f,
            0.587551f,
            0.591026f,
            0.594522f,
            0.598038f,
            0.601576f,
            0.605134f,
            0.608713f,
            0.612314f,
            0.615934f,
            0.619576f,
            0.623239f,
            0.626923f,
            0.630627f,
            0.634353f,
            0.638099f,
            0.641866f,
            0.645654f,
            0.649463f,
            0.653292f,
            0.657143f,
            0.661014f,
            0.664907f,
            0.668820f,
            0.672754f,
            0.676709f,
            0.680685f,
            0.684681f,
            0.688699f,
            0.692737f,
            0.696796f,
            0.700877f,
            0.704978f,
            0.709099f,
            0.713242f,
            0.717406f,
            0.721590f,
            0.725796f,
            0.730022f,
            0.734269f,
            0.738537f,
            0.742826f,
            0.747136f,
            0.751466f,
            0.755818f,
            0.760190f,
            0.764583f,
            0.768997f,
            0.773432f,
            0.777888f,
            0.782365f,
            0.786862f,
            0.791381f,
            0.795920f,
            0.800480f,
            0.805061f,
            0.809663f,
            0.814286f,
            0.818929f,
            0.823594f,
            0.828279f,
            0.832985f,
            0.837713f,
            0.842461f,
            0.847229f,
            0.852019f,
            0.856830f,
            0.861661f,
            0.866514f,
            0.871387f,
            0.876281f,
            0.881196f,
            0.886132f,
            0.891088f,
            0.896066f,
            0.901064f,
            0.906084f,
            0.911124f,
            0.916185f,
            0.921267f,
            0.926370f,
            0.931493f,
            0.936638f,
            0.941803f,
            0.946989f,
            0.952197f,
            0.957425f,
            0.962673f,
            0.967943f,
            0.973234f,
            0.978545f,
            0.983878f,
            0.989231f,
            0.994605f,
            1.000000f
        )

        private fun userVolumeToAmplitude(userVolume: Float): Float {
            if (userVolume <= 0f) return 0f
            if (userVolume >= 1f) return 1f
            return userVolume.pow(2.0f)
        }
    }


    /**
     * Play a single Phase 1 burst iteration with random sound selection and random start position.
     * If the audio file is shorter than 50s, it will loop seamlessly.
     *
     * @param uris List of sound file URIs to choose from randomly
     * @param targetVolume User's alarm volume (0.0 to 1.0)
     * @param fadeMultipliers Pre-generated fade curve multipliers
     * @param useAlarmStream Use alarm audio stream for priority
     * @param onCompletion Called when burst finishes
     */
    suspend fun playPhaseOneIteration(
        uris: List<String>,
        targetVolume: Float,
//        fadeMultipliers: FloatArray,
        useAlarmStream: Boolean = true,
        onCompletion: (() -> Unit)? = null
    ) {
        try {
            // Convert user volume to actual amplitude
            val amplitude = userVolumeToAmplitude(targetVolume)

            // Select random URI from the list
            val uri = uris.random()

            Log.d(TAG, "🎲 playPhaseOneIteration: START")
            Log.d(TAG, "  📁 Selected URI: $uri (from ${uris.size} options)")
            Log.d(TAG, "  🎯 Target volume: $targetVolume (amplitude: $amplitude)")
            Log.d(TAG, "  📊 Fade steps: ${fadeMultipliers.size}")

            val file = File(context.filesDir, uri)
            if (!file.exists()) {
                Log.e(TAG, "❌ File not found: $uri")
                onCompletion?.invoke()
                return
            }

            // Stop any current playback
            stop()

            if (amplitude <= 0.005f) {
                Log.w(TAG, "  ⚠️ Volume is 0, skipping playback")
                onCompletion?.invoke()
                return
            }

            currentUri = uri

            // Prepare MediaPlayer
            val mp = withContext(Dispatchers.IO) {
                MediaPlayer().apply {
                    setDataSource(context, Uri.fromFile(file))
                    val attributes = AudioAttributes.Builder()
                        .setUsage(
                            if (useAlarmStream) AudioAttributes.USAGE_ALARM
                            else AudioAttributes.USAGE_MEDIA
                        )
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    setAudioAttributes(attributes)
                    prepare()
                }
            }

            val trackDuration = mp.duration  // in milliseconds
            Log.d(TAG, "  🎵 Track duration: ${trackDuration}ms (${trackDuration / 1000}s)")

            // Calculate random start position
            // If track is shorter than burst, loop will handle it
            val burstDurationMs = TOTAL_BURST_MS
            val randomStartMs = if (trackDuration > 0) {
                (0 until trackDuration).random().toLong()
            } else {
                0L
            }

            mp.seekTo(randomStartMs.toInt())
            Log.d(TAG, "  🎲 Random start position: ${randomStartMs}ms (${randomStartMs / 1000}s)")

            // Calculate if we need looping
            val remainingTimeMs = trackDuration - randomStartMs
            val needsLooping = remainingTimeMs < burstDurationMs

            if (needsLooping) {
                Log.d(
                    TAG,
                    "  🔄 Track too short (remaining: ${remainingTimeMs}ms), enabling looping"
                )
                Log.d(
                    TAG,
                    "     Will loop approximately ${(burstDurationMs + trackDuration - 1) / trackDuration} times"
                )
                mp.isLooping = true
            } else {
                Log.d(TAG, "  ✅ Track long enough, no looping needed")
                mp.isLooping = false
            }

            // Start at minimum volume
            val startVolume = fadeMultipliers.first() * amplitude
            mp.setVolume(startVolume, startVolume)
            mp.start()

            synchronized(playerLock) {
                mediaPlayer = mp
            }

            Log.d(
                TAG,
                "  ▶️ MediaPlayer started at volume: ${"%.4f".format(startVolume)} (${
                    "%.1f".format(startVolume * 100)
                }%)"
            )
            Log.d(
                TAG,
                "  📍 Playing from: ${randomStartMs / 1000}s, remaining: ${remainingTimeMs / 1000}s"
            )

            // Apply the full fade sequence
            // ✅ New call (2 parameters + callback)
            applyFadeSequence(mp, amplitude) {
                // When burst is done, stop looping and cleanup
                Log.d(TAG, "  ⏹️ Burst complete, stopping playback")
                synchronized(playerLock) {
                    try {
                        if (mediaPlayer === mp) {
                            mp.isLooping = false
                            if (mp.isPlaying) {
                                mp.stop()
                            }
                            mp.release()
                            mediaPlayer = null
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Error cleaning up after burst", e)
                    }
                }
                onCompletion?.invoke()
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error in playPhaseOneIteration", e)
            onCompletion?.invoke()
        }
    }



    /**
     * Apply the complete fade sequence: fade-in → full volume → fade-out
     * Uses the static fadeMultipliers from companion object
     */
    private fun applyFadeSequence(
        player: MediaPlayer,
        targetVolume: Float,
        onCompletion: (() -> Unit)?
    ) {
        currentFadeJob = scope.launch {
            try {
                val fadeSteps = fadeMultipliers.size
                val holdDurationMs = FULL_VOLUME_DURATION_MS

                Log.d(TAG, "📉 Starting fade sequence:")
                Log.d(TAG, "  Fade-in: $fadeSteps steps (${FADE_IN_DURATION_MS / 1000}s)")
                Log.d(TAG, "  Full volume: ${holdDurationMs / 1000}s (optimized - single delay)")
                Log.d(TAG, "  Fade-out: $fadeSteps steps (${FADE_OUT_DURATION_MS / 1000}s)")
                Log.d(TAG, "  Total: ${TOTAL_BURST_MS / 1000}s")

                // PHASE 1: FADE IN
                for (i in 0 until fadeSteps) {
                    if (!isPlayerValid(player)) break

                    val multiplier = fadeMultipliers[i]
                    val actualVolume = multiplier * targetVolume
                    safeSetVolume(player, actualVolume)

                    if (i % 20 == 0 || i < 3 || i > fadeSteps - 3) {
                        Log.d(
                            TAG,
                            "  🔺 Fade-in step $i/$fadeSteps: ${"%.4f".format(multiplier)} × ${
                                "%.4f".format(targetVolume)
                            } = ${"%.4f".format(actualVolume)} (${"%.1f".format(actualVolume * 100)}%)"
                        )
                    }

                    delay(UPDATE_INTERVAL_MS)
                }

                // PHASE 2: FULL VOLUME - OPTIMIZED (single delay instead of stepping)
                if (isPlayerValid(player)) {
                    Log.d(
                        TAG,
                        "  ⏹️ Full volume phase: ${holdDurationMs / 1000}s at ${
                            "%.4f".format(targetVolume)
                        } (${"%.1f".format(targetVolume * 100)}%)"
                    )
                    safeSetVolume(player, targetVolume)  // Set once
                    delay(holdDurationMs)                 // Wait without stepping
                    Log.d(TAG, "  ⏹️ Hold complete")
                }

                // PHASE 3: FADE OUT (reversed multipliers)
                if (isPlayerValid(player)) {
                    Log.d(TAG, "  🔻 Starting fade-out (reversed)")
                    for (i in 0 until fadeSteps) {
                        if (!isPlayerValid(player)) break

                        val multiplier = fadeMultipliers[fadeSteps - 1 - i]
                        val actualVolume = multiplier * targetVolume
                        safeSetVolume(player, actualVolume)

                        if (i % 20 == 0 || i < 3 || i > fadeSteps - 3) {
                            Log.d(
                                TAG,
                                "  🔻 Fade-out step $i/$fadeSteps: ${"%.4f".format(multiplier)} × ${
                                    "%.4f".format(targetVolume)
                                } = ${"%.4f".format(actualVolume)} (${"%.1f".format(actualVolume * 100)}%)"
                            )
                        }

                        delay(UPDATE_INTERVAL_MS)
                    }
                }

                // Cleanup after burst
                Log.d(TAG, "  ✅ Burst complete")

                synchronized(playerLock) {
                    try {
                        if (mediaPlayer === player && player.isPlaying) {
                            player.stop()
                            player.release()
                        }
                        if (mediaPlayer === player) {
                            mediaPlayer = null
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Error stopping player after burst", e)
                    }
                }

                onCompletion?.invoke()

            } catch (e: CancellationException) {
                Log.d(TAG, "  ⚠️ Fade sequence cancelled")
            } catch (e: Exception) {
                Log.e(TAG, "  ❌ Fade sequence error", e)
                synchronized(playerLock) {
                    try {
                        if (mediaPlayer === player) {
                            player.release()
                            mediaPlayer = null
                        }
                    } catch (ex: Exception) {
                        Log.e(TAG, "Error during cleanup", ex)
                    }
                }
                onCompletion?.invoke()
            }
        }
    }

    /**
     * Check if MediaPlayer is still valid and playing
     */
    private fun isPlayerValid(player: MediaPlayer): Boolean {
        return try {
            synchronized(playerLock) {
                mediaPlayer === player && player.isPlaying
            }
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Safely set volume with error handling
     */
    private fun safeSetVolume(player: MediaPlayer, volume: Float) {
        try {
            synchronized(playerLock) {
                if (mediaPlayer === player) {
                    player.setVolume(volume, volume)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to set volume (player may be released)", e)
            throw CancellationException("Player released")
        }
    }

    // ============================================================
    // PLAY WITH SETTINGS (Phase 2 play method)
    // ============================================================

//    fun playWithSettings(
//        uri: String,
//        volume: Float,
//        fadeInSeconds: Float,
//        useAlarmStream: Boolean = true,
//        onCompletion: (() -> Unit)? = null
//    ) {
//        scope.launch {
//            try {
//                val file = File(context.filesDir, uri)
//                if (!file.exists()) {
//                    Log.e(TAG, "File not found: $uri")
//                    return@launch
//                }
//
//                stop()
//
//                if (volume <= 0f) {
//                    return@launch
//                }
//
//                val rawVolume = volume.coerceIn(0f, 1f)
//                val targetVolume = linearToPerceivedVolume(rawVolume)
//                currentUri = uri
//
//                mediaPlayer = MediaPlayer().apply {
//                    setDataSource(context, Uri.fromFile(file))
//
//                    val attributes = AudioAttributes.Builder()
//                        .setUsage(
//                            if (useAlarmStream) {
//                                AudioAttributes.USAGE_ALARM
//                            } else {
//                                AudioAttributes.USAGE_MEDIA
//                            }
//                        )
//                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
//                        .build()
//                    setAudioAttributes(attributes)
//
//                    prepare()
//
//                    if (fadeInSeconds > 0f && rawVolume > 0f) {
//                        val startVolume = 0.003f
//                        setVolume(startVolume, startVolume)
//                        start()
//                        startFadeInSafely(
//                            durationSeconds = fadeInSeconds,
//                            targetVolume = targetVolume,
//                            startVolume = startVolume,
//                            rawVolume = rawVolume
//                        )
//                    } else {
//                        setVolume(targetVolume, targetVolume)
//                        start()
//                    }
//
//                    setOnCompletionListener {
//                        fadeJob?.cancel()
//                        isFading.set(false)
//                        release()
//                        mediaPlayer = null
//                        currentUri = null
//                        onCompletion?.invoke()
//                    }
//                }
//            } catch (e: Exception) {
//                Log.e(TAG, "Error playing audio", e)
//            }
//        }
//    }
//

    // AudioPlayer.kt — updated playWithSettings

    fun playWithSettings(
        uri: String,
        volume: Float,
        fadeInSeconds: Float,
        useAlarmStream: Boolean = true,
        loop: Boolean = false,          // ✅ NEW
        onCompletion: (() -> Unit)? = null
    ) {
        scope.launch {
            try {
                val file = File(context.filesDir, uri)
                if (!file.exists()) {
                    Log.e(TAG, "File not found: $uri")
                    return@launch
                }

                stop()

                if (volume <= 0f) {
                    return@launch
                }

                val rawVolume = volume.coerceIn(0f, 1f)
                val targetVolume = linearToPerceivedVolume(rawVolume)
                currentUri = uri

                mediaPlayer = MediaPlayer().apply {
                    setDataSource(context, Uri.fromFile(file))

                    val attributes = AudioAttributes.Builder()
                        .setUsage(
                            if (useAlarmStream) {
                                AudioAttributes.USAGE_ALARM
                            } else {
                                AudioAttributes.USAGE_MEDIA
                            }
                        )
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    setAudioAttributes(attributes)

                    isLooping = loop   // ✅ Set looping BEFORE prepare

                    prepare()

                    if (fadeInSeconds > 0f && rawVolume > 0f) {
                        val startVolume = 0.003f
                        setVolume(startVolume, startVolume)
                        start()
                        startFadeInSafely(
                            durationSeconds = fadeInSeconds,
                            targetVolume = targetVolume,
                            startVolume = startVolume,
                            rawVolume = rawVolume
                        )
                    } else {
                        setVolume(targetVolume, targetVolume)
                        start()
                    }

                    setOnCompletionListener {
                        // Only fires if NOT looping
                        fadeJob?.cancel()
                        isFading.set(false)
                        release()
                        mediaPlayer = null
                        currentUri = null
                        onCompletion?.invoke()
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error playing audio", e)
            }
        }
    }



    fun playFallbackResource(
        volume: Float,
        fadeInSeconds: Float,
        useAlarmStream: Boolean = true,
        loop: Boolean = false,
        onCompletion: (() -> Unit)? = null
    ) {
        scope.launch {
            try {
                // Use the fallback resource
                val resourceUri = "android.resource://${context.packageName}/${R.raw.pink_candy}"

                stop() // Stop any currently playing audio

                if (volume <= 0f) {
                    return@launch
                }

                val rawVolume = volume.coerceIn(0f, 1f)
                val targetVolume = linearToPerceivedVolume(rawVolume)
                currentUri = resourceUri

                mediaPlayer = MediaPlayer().apply {
                    // Use the resource URI directly
                    setDataSource(context, Uri.parse(resourceUri))

                    val attributes = AudioAttributes.Builder()
                        .setUsage(
                            if (useAlarmStream) {
                                AudioAttributes.USAGE_ALARM
                            } else {
                                AudioAttributes.USAGE_MEDIA
                            }
                        )
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    setAudioAttributes(attributes)

                    isLooping = loop

                    prepare()

                    if (fadeInSeconds > 0f && rawVolume > 0f) {
                        val startVolume = 0.003f
                        setVolume(startVolume, startVolume)
                        start()
                        startFadeInSafely(
                            durationSeconds = fadeInSeconds,
                            targetVolume = targetVolume,
                            startVolume = startVolume,
                            rawVolume = rawVolume
                        )
                    } else {
                        setVolume(targetVolume, targetVolume)
                        start()
                    }

                    setOnCompletionListener {
                        fadeJob?.cancel()
                        isFading.set(false)
                        release()
                        mediaPlayer = null
                        currentUri = null
                        onCompletion?.invoke()
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error playing fallback audio", e)
            }
        }
    }
    // ============================================================
    // PLAY WITH SETTINGS EXTENDED (KEPT AS IS)
    // ============================================================
//
//    suspend fun playWithSettingsExtended(
//        uri: String,
//        volume: Float,
//        fadeInSeconds: Float,
//        fadeOutSeconds: Float = 0f,
//        durationSeconds: Float = Float.MAX_VALUE,
//        loop: Boolean = false,
//        randomSeek: Boolean = false,
//        useAlarmStream: Boolean = true,
//        onCompletion: (() -> Unit)? = null
//    ) {
//        val completionHandled = AtomicBoolean(false)
//
//        suspend fun handleCompletion() {
//            if (completionHandled.compareAndSet(false, true)) {
//                cancelFade()
//                cleanupMediaPlayer()
//                onCompletion?.invoke()
//            }
//        }
//
//        try {
//            cancelFade()
//
//            val file = File(context.filesDir, uri)
//            if (!file.exists()) {
//                Log.e(TAG, "File not found: $uri")
//                handleCompletion()
//                return
//            }
//
//            stop()
//
//            if (volume <= 0f) {
//                handleCompletion()
//                return
//            }
//
//            val targetVolume = volume.coerceIn(0f, 1f)
//            currentUri = uri
//
//            val mp = withContext(Dispatchers.IO) {
//                MediaPlayer().apply {
//                    setDataSource(context, Uri.fromFile(file))
//                    val attributes = AudioAttributes.Builder()
//                        .setUsage(if (useAlarmStream) AudioAttributes.USAGE_ALARM
//                        else AudioAttributes.USAGE_MEDIA)
//                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
//                        .build()
//                    setAudioAttributes(attributes)
//                    prepare()
//                }
//            }
//
//            var playerCompleted = false
//
//            synchronized(playerLock) {
//                mediaPlayer = mp
//
//                if (randomSeek) {
//                    val trackDuration = mp.duration
//                    val burstDurationMs = (durationSeconds * 1000).toInt()
//                    if (trackDuration > burstDurationMs) {
//                        val maxSeek = ((trackDuration - burstDurationMs) * RANDOM_SEEK_RANGE_FACTOR).toInt()
//                        val seekPosition = if (maxSeek > 0) (0..maxSeek).random() else 0
//                        mp.seekTo(seekPosition)
//                        Log.d(TAG, "🎲 Random seek: ${seekPosition}ms")
//                    }
//                }
//
//                mp.isLooping = loop
//
//                mp.setOnCompletionListener {
//                    synchronized(playerLock) {
//                        if (!playerCompleted) {
//                            playerCompleted = true
//                            scope.launch {
//                                handleCompletion()
//                            }
//                        }
//                    }
//                }
//
//                if (fadeInSeconds > 0f) {
//                    mp.setVolume(0f, 0f)
//                    mp.start()
//                } else {
//                    mp.setVolume(targetVolume, targetVolume)
//                    mp.start()
//                }
//            }
//
//            if (fadeInSeconds > 0f) {
//                val job = scope.launch {
//                    try {
//                        fadeVolume(
//                            from = 0f,
//                            to = targetVolume,
//                            durationSeconds = fadeInSeconds
//                        )
//                    } catch (e: CancellationException) {
//                        Log.d(TAG, "Fade-in cancelled")
//                    } catch (e: Exception) {
//                        Log.e(TAG, "Fade-in error", e)
//                    }
//                }
//
//                synchronized(fadeJobLock) {
//                    fadeJob = job
//                }
//            }
//
//            if (durationSeconds < Float.MAX_VALUE) {
//                delay((durationSeconds * 1000).toLong())
//
//                val shouldFadeOut = synchronized(playerLock) {
//                    if (!playerCompleted && mediaPlayer != null && mediaPlayer?.isPlaying == true) {
//                        true
//                    } else {
//                        false
//                    }
//                }
//
//                if (shouldFadeOut) {
//                    cancelFade()
//
//                    if (fadeOutSeconds > 0f) {
//                        try {
//                            fadeVolume(
//                                from = targetVolume,
//                                to = 0f,
//                                durationSeconds = fadeOutSeconds,
//                                isCancellable = false
//                            )
//                        } catch (e: Exception) {
//                            Log.e(TAG, "Fade-out error", e)
//                        }
//                    }
//
//                    synchronized(playerLock) {
//                        if (!playerCompleted && mediaPlayer != null) {
//                            playerCompleted = true
//                            mp.isLooping = false
//                            if (mp.isPlaying) mp.stop()
//                        }
//                    }
//
//                    handleCompletion()
//                }
//            }
//
//        } catch (e: Exception) {
//            Log.e(TAG, "Error in playWithSettingsExtended", e)
//            if (completionHandled.compareAndSet(false, true)) {
//                cancelFade()
//                cleanupMediaPlayer()
//                onCompletion?.invoke()
//            }
//        }
//    }

    // ============================================================
    // CONTROL METHODS
    // ============================================================

    fun pause() {
        mediaPlayer?.pause()
        fadeJob?.cancel()
        isFading.set(false)
    }

    fun resume() {
        mediaPlayer?.start()
    }

    fun stop() {
        // Cancel fade jobs first
        fadeJob?.cancel()
        fadeJob = null
        isFading.set(false)

        currentFadeJob?.cancel()
        currentFadeJob = null

        // Then safely release MediaPlayer
        synchronized(playerLock) {
            try {
                mediaPlayer?.let { player ->
                    if (player.isPlaying) {
                        player.stop()
                    }
                    player.release()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error in stop()", e)
            } finally {
                mediaPlayer = null
                currentUri = null
            }
        }
    }

    fun isPlaying(): Boolean = mediaPlayer?.isPlaying == true

    fun isPlaying(uri: String): Boolean = currentUri == uri && isPlaying()

    fun getCurrentTime(): Int {
        return try {
            mediaPlayer?.currentPosition ?: 0
        } catch (e: IllegalStateException) {
            Log.e(TAG, "getCurrentTime: MediaPlayer in invalid state", e)
            0
        }
    }

    fun getDuration(): Int {
        return try {
            mediaPlayer?.duration ?: 0
        } catch (e: IllegalStateException) {
            Log.e(TAG, "getDuration: MediaPlayer in invalid state", e)
            0
        }
    }

    fun seekTo(position: Int) {
        mediaPlayer?.seekTo(position)
    }

    fun setVolume(volumePercent: Int) {
        val rawVolume = (volumePercent / 100f).coerceIn(0f, 1f)
        val perceivedVolume = linearToPerceivedVolume(rawVolume)
        mediaPlayer?.setVolume(perceivedVolume, perceivedVolume)
    }

    fun release() {
        mediaPlayer?.release()
        mediaPlayer = null
        currentUri = null
        fadeJob?.cancel()
        isFading.set(false)
        currentFadeJob?.cancel()
        currentFadeJob = null
    }

    // ============================================================
    // PRIVATE METHODS
    // ============================================================

    private suspend fun fadeVolume(
        from: Float,
        to: Float,
        durationSeconds: Float,
        isCancellable: Boolean = true
    ) {
        val durationMs = (durationSeconds * 1000).toLong()
        if (durationMs <= 0) {
            setPlayerVolume(to)
            return
        }

        val startTime = System.currentTimeMillis()
        val currentJob = coroutineContext[Job]

        if (isCancellable && currentJob != null) {
            synchronized(fadeJobLock) {
                fadeJob = currentJob
            }
        }

        try {
            while (true) {
                val elapsed = System.currentTimeMillis() - startTime

                if (elapsed >= durationMs) {
                    setPlayerVolume(to)
                    break
                }

                if (isCancellable) {
                    coroutineContext.ensureActive()
                }

                val progress = (elapsed.toFloat() / durationMs)
                val fadeProgress = easeInOutQuad(progress.coerceIn(0f, 1f))
                val currentVolume = from + (to - from) * fadeProgress

                setPlayerVolume(currentVolume.coerceIn(0f, 1f))
                delay(50L)
            }
        } catch (e: CancellationException) {
            if (to > from) {
                setPlayerVolume(0f)
            }
            throw e
        } finally {
            if (isCancellable) {
                synchronized(fadeJobLock) {
                    if (fadeJob === currentJob) {
                        fadeJob = null
                    }
                }
            }
        }
    }

    private fun setPlayerVolume(volume: Float) {
        synchronized(playerLock) {
            mediaPlayer?.setVolume(volume, volume)
        }
    }

    private fun cancelFade() {
        synchronized(fadeJobLock) {
            fadeJob?.cancel()
            fadeJob = null
        }
    }

    private fun cleanupMediaPlayer() {
        synchronized(playerLock) {
            try {
                mediaPlayer?.apply {
                    if (isPlaying) stop()
                    reset()
                    release()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Cleanup error", e)
            } finally {
                mediaPlayer = null
                currentUri = null
            }
        }
    }

    private fun easeInOutQuad(t: Float): Float {
        return if (t < 0.5f) {
            2f * t * t
        } else {
            1f - Math.pow((-2f * t + 2f).toDouble(), 2.0).toFloat() / 2f
        }
    }

    private fun startFadeInSafely(
        durationSeconds: Float,
        targetVolume: Float,
        startVolume: Float,
        rawVolume: Float
    ) {
        scope.launch {
            isFading.set(true)
            val startTime = System.currentTimeMillis()
            val durationMs = (durationSeconds * 1000).toLong()

            // ✅ Ensure we have a valid range
            val safeStartVolume = startVolume.coerceAtLeast(0.001f)
            val safeTargetVolume = targetVolume.coerceAtLeast(0.001f)

            Log.d("AudioPlayer", "🎯 Fade: start=$safeStartVolume, target=$safeTargetVolume")

            while (System.currentTimeMillis() - startTime < durationMs) {
                val mp = mediaPlayer
                if (mp == null || !mp.isPlaying || !isFading.get()) {
                    break
                }

                val elapsed = System.currentTimeMillis() - startTime
                val progress = (elapsed.toFloat() / durationMs).coerceIn(0f, 1f)

                val fadeFactor = logarithmicFade(progress)

                // ✅ FIX: Calculate volume and then coerce it, not the difference
                val volume = (safeStartVolume + fadeFactor * (safeTargetVolume - safeStartVolume))
                    .coerceIn(safeStartVolume, safeTargetVolume)  // ✅ Coerce the final volume, not the diff

                if (isFading.get()) {
                    mp.setVolume(volume, volume)
                }

                delay(50)
            }

            if (isFading.get() && mediaPlayer?.isPlaying == true) {
                mediaPlayer?.setVolume(safeTargetVolume, safeTargetVolume)
            }

            isFading.set(false)
            fadeJob = null
        }
    }

    private fun linearToPerceivedVolume(linear: Float): Float {
        if (linear <= 0f) return 0f
        if (linear >= 1f) return 1f
        return linear.coerceIn(0f, 1f).pow(2.2f)
    }

    private fun logarithmicFade(progress: Float): Float {
        if (progress <= 0f) return 0f
        if (progress >= 1f) return 1f
        return ((exp(progress * 5.0) - 1.0) / (exp(5.0) - 1.0)).toFloat()
    }
}