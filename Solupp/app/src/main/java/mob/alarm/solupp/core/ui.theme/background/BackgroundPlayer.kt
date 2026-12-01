package mob.alarm.solupp.core.ui.theme.background

import android.graphics.BitmapFactory
import android.net.Uri
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.annotation.OptIn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector

import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import java.io.File

// core/ui/BackgroundPlayer.kt
@OptIn(UnstableApi::class)
@Composable
fun BackgroundPlayer(
    modifier: Modifier = Modifier,
    filePath: String,
    isPlaying: Boolean = true,
    volumePercent: Int,
    isVolumeEnabled: Boolean = false
) {
    val context = LocalContext.current




    if (filePath.isBlank()) return
    val file = remember(filePath) { File(context.filesDir, filePath) }
    if (!file.exists()) return
//    Log.d("background player fle= ", filePath + volumePercent + isVolumeEnabled )

    val cacheKey = "${file.absolutePath}_${file.lastModified()}"


    val fileType = remember(filePath) {
        when {
            filePath.endsWith(".mp4", true) -> MediaType.VIDEO
            filePath.endsWith(".gif", true) -> MediaType.GIF
            else -> MediaType.IMAGE
        }
    }


    when (fileType) {
        MediaType.VIDEO -> {

            VideoPlayer(
                uri = Uri.fromFile(file),
                isPlaying = isPlaying,
                modifier = modifier,
                volumePercent = if(isVolumeEnabled) volumePercent else 0
            )
        }

        MediaType.GIF -> {

            val staticFrame = remember(file) {
                BitmapFactory.decodeFile(file.absolutePath)
            }



            // GIF image loader
            val imageLoader = SingletonImageLoader.get(context)

            val animatedAlpha by animateFloatAsState(
                targetValue = if (isPlaying) 1f else 0f,
                animationSpec = tween(300),
                label = "gif_alpha"
            )

            Box(modifier = modifier) {
                staticFrame?.let {


                    Image(
                        bitmap = it.asImageBitmap(),
                        contentDescription = "Static background",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }

                // Animated GIF (fades in/out)
                if (isPlaying) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)

                            .data(file)
                            .crossfade(true)
                            .memoryCacheKey(cacheKey)
                            .diskCacheKey(cacheKey)
                            .build(),
                        imageLoader = imageLoader,
                        contentDescription = "Animated GIF",
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = animatedAlpha },
                        contentScale = ContentScale.Crop
                    )
                }
            }


            DisposableEffect(file) {
                onDispose {
                    staticFrame?.recycle()
                }
            }
        }

        MediaType.IMAGE -> {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(file)
                    .crossfade(true)
                    .memoryCacheKey(cacheKey)
                    .diskCacheKey(cacheKey)
                    .build(),
//                imageLoader = imageLoader,
                contentDescription = "Background image",
                modifier = modifier,
                contentScale = ContentScale.Crop
            )
        }
    }
}

enum class MediaType {
    IMAGE, GIF, VIDEO
}


@OptIn(UnstableApi::class)
@Composable
fun VideoPlayer(
    uri: Uri,
    isPlaying: Boolean,
    volumePercent: Int = 0,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var videoSize by remember { mutableStateOf<VideoSize?>(null) }

    val displayMetrics = context.resources.displayMetrics
    val screenWidthPx = displayMetrics.widthPixels
    val screenHeightPx = displayMetrics.heightPixels
    val maxScreenSize = maxOf(screenWidthPx, screenHeightPx)

    val exoPlayer = remember(uri, screenWidthPx, screenHeightPx) {
        ExoPlayer.Builder(context)
            .setTrackSelector(DefaultTrackSelector(context).apply {
                setParameters(
                    buildUponParameters()
                        .setMaxVideoSize(maxScreenSize, maxScreenSize)  // 👈 Decode at screen resolution
                        .setMaxVideoBitrate(5_000_000)
                        .build()
                )
            })
            .build()
            .apply {
                setMediaItem(MediaItem.fromUri(uri))
                prepare()
                repeatMode = ExoPlayer.REPEAT_MODE_ALL
                playWhenReady = false
                volume = volumePercent / 100f
            }
    }

    // Listen for video size
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(size: VideoSize) {
                videoSize = size
            }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener) }
    }

    // Update volume
    LaunchedEffect(volumePercent) {
        exoPlayer.volume = volumePercent / 100f
    }

    // Play/Pause
    LaunchedEffect(isPlaying, exoPlayer) {
        if (isPlaying) {
            exoPlayer.play()
        } else {
            exoPlayer.pause()
        }
    }

    // Lifecycle handling
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> if (isPlaying) exoPlayer.pause()
                Lifecycle.Event.ON_RESUME -> if (isPlaying) exoPlayer.play()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Cleanup
    DisposableEffect(Unit) {
        onDispose {
            exoPlayer.release()
        }
    }

    // Crop to fill height (no black bars)
    AndroidView(
        factory = { ctx ->
            object : SurfaceView(ctx) {
                override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                    val size = videoSize
                    if (size != null && size.width > 0 && size.height > 0) {
                        val viewHeight = MeasureSpec.getSize(heightMeasureSpec)
                        val videoAspect = size.width.toFloat() / size.height.toFloat()
                        val finalWidth = (viewHeight * videoAspect).toInt()
                        val finalHeight = viewHeight

                        setMeasuredDimension(finalWidth, finalHeight)
                    } else {
                        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
                    }
                }
            }.apply {
                holder.addCallback(object : SurfaceHolder.Callback {
                    override fun surfaceCreated(holder: SurfaceHolder) {
                        exoPlayer.setVideoSurfaceHolder(holder)
                    }
                    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {}
                    override fun surfaceDestroyed(holder: SurfaceHolder) {
                        exoPlayer.clearVideoSurfaceHolder(holder)
                    }
                })
            }
        },
        modifier = modifier
    )
}






//
//@OptIn(UnstableApi::class)
//@Composable
//fun VideoPlayer(
//    uri: Uri,
//    isPlaying: Boolean,
//    volumePercent: Int = 0,
//    modifier: Modifier = Modifier
//) {
//    val context = LocalContext.current
//
//
//    val exoPlayer = remember(uri) {
//        ExoPlayer.Builder(context).build().apply {
//            setMediaItem(MediaItem.fromUri(uri))
//            prepare()
//            repeatMode = ExoPlayer.REPEAT_MODE_ALL
//            playWhenReady = false
//            volume = volumePercent / 100f  // 👈 Set initial volume
//
//            addListener(object : Player.Listener {
//                override fun onPlaybackStateChanged(playbackState: Int) {
//                }
//
//                override fun onIsPlayingChanged(isPlaying: Boolean) {
//                }
//            })
//        }
//    }
//
//    LaunchedEffect(volumePercent) {
//        exoPlayer.volume = volumePercent / 100f
//    }
//
//
//
//
//
//    DisposableEffect(Unit) {
//        onDispose {
//            exoPlayer.release()
//        }
//    }
//
//
//    AndroidView(
//        factory = { ctx ->
//            android.view.SurfaceView(ctx).apply {
//                holder.addCallback(object : SurfaceHolder.Callback {
//                    override fun surfaceCreated(holder: SurfaceHolder) {
//                        exoPlayer.setVideoSurfaceHolder(holder)
//                    }
//                    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {}
//                    override fun surfaceDestroyed(holder: SurfaceHolder) {
//                        exoPlayer.clearVideoSurfaceHolder(holder)
//                    }
//                })
//            }
//        },
//        modifier = modifier
//    )
//}


//    var videoSize by remember { mutableStateOf<VideoSize?>(null) }
//
//    // Listen to video size changes (correct API for newer ExoPlayer)
//    DisposableEffect(exoPlayer) {
//        val listener = object : Player.Listener {
//            override fun onVideoSizeChanged(size: VideoSize) {
//                videoSize = size
//            }
//        }
//        exoPlayer.addListener(listener)
//        onDispose { exoPlayer.removeListener(listener) }
//    }
//
//    AndroidView(
//        factory = { ctx ->
//            object : SurfaceView(ctx) {
//                override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
//                    val size = videoSize
//                    if (size != null && size.width > 0 && size.height > 0) {
//                        val videoAspectRatio = size.width.toFloat() / size.height.toFloat()
//                        val viewWidth = MeasureSpec.getSize(widthMeasureSpec)
//                        val viewHeight = (viewWidth / videoAspectRatio).toInt()
//                        setMeasuredDimension(viewWidth, viewHeight)
//                    } else {
//                        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
//                    }
//                }
//            }.apply {
//                holder.addCallback(object : SurfaceHolder.Callback {
//                    override fun surfaceCreated(holder: SurfaceHolder) {
//                        exoPlayer.setVideoSurfaceHolder(holder)
//                    }
//
//                    override fun surfaceChanged(
//                        holder: SurfaceHolder,
//                        format: Int,
//                        width: Int,
//                        height: Int
//                    ) {
//                    }
//
//                    override fun surfaceDestroyed(holder: SurfaceHolder) {
//                        exoPlayer.clearVideoSurfaceHolder(holder)
//                    }
//                })
//            }
//        },
//
//


/**
 *
 * package mob.timer.teilt.core.ui.theme.background
 *
 * import android.R.attr.saveEnabled
 * import android.content.Context
 * import android.graphics.Bitmap
 * import android.graphics.BitmapFactory
 * import android.net.Uri
 * import android.os.Build
 * import android.os.Build.VERSION.SDK_INT
 * import android.view.SurfaceHolder
 * import android.view.SurfaceView
 * import android.view.TextureView
 * import androidx.annotation.OptIn
 * import androidx.compose.animation.core.animateFloatAsState
 * import androidx.compose.animation.core.tween
 * import androidx.compose.foundation.Image
 * import androidx.compose.foundation.background
 * import androidx.compose.foundation.layout.Box
 * import androidx.compose.foundation.layout.fillMaxSize
 * import androidx.compose.material3.MaterialTheme
 * import androidx.compose.runtime.*
 * import androidx.compose.ui.Alignment
 * import androidx.compose.ui.Modifier
 * import androidx.compose.ui.graphics.asImageBitmap
 * import androidx.compose.ui.graphics.graphicsLayer
 * import androidx.compose.ui.layout.ContentScale
 * import androidx.compose.ui.platform.LocalContext
 * import androidx.compose.ui.viewinterop.AndroidView
 * import androidx.lifecycle.Lifecycle
 * import androidx.lifecycle.LifecycleEventObserver
 * import androidx.lifecycle.ViewModel
 * import androidx.lifecycle.compose.LocalLifecycleOwner
 * import androidx.media3.common.MediaItem
 * import androidx.media3.common.PlaybackException
 * import androidx.media3.common.Player
 * import androidx.media3.common.VideoSize
 * import androidx.media3.common.util.Log
 * import androidx.media3.common.util.UnstableApi
 * import androidx.media3.exoplayer.ExoPlayer
 * import androidx.media3.ui.AspectRatioFrameLayout
 * import androidx.media3.ui.PlayerView
 *
 * import coil3.ImageLoader
 * import coil3.compose.AsyncImage
 * import coil3.compose.rememberAsyncImagePainter
 * import coil3.gif.AnimatedImageDecoder
 * import coil3.gif.GifDecoder
 * import coil3.request.ImageRequest
 * import coil3.request.crossfade
 * import kotlinx.coroutines.Dispatchers
 * import kotlinx.coroutines.delay
 * import kotlinx.coroutines.flow.MutableStateFlow
 * import kotlinx.coroutines.flow.StateFlow
 * import kotlinx.coroutines.flow.asStateFlow
 * import kotlinx.coroutines.withContext
 * import mob.timer.teilt.core.ui.theme.surfaceDark
 * import org.koin.androidx.compose.koinViewModel
 * import java.io.File
 *
 * // core/ui/BackgroundPlayer.kt
 * @OptIn(UnstableApi::class)
 * @Composable
 * fun BackgroundPlayer(
 *     filePath: String,
 *     isPlaying: Boolean = true,
 *     modifier: Modifier = Modifier,
 *     volumePercent: Int,
 *     isVolumeEnabled: Boolean = false
 * ) {
 *     val context = LocalContext.current
 *     val file = remember(filePath) { File(context.filesDir, filePath) }
 *
 *
 *     if (!file.exists()) return
 *
 *     val cacheKey = "${file.absolutePath}_${file.lastModified()}"
 *
 *
 *     val fileType = when {
 *         filePath.endsWith(".mp4", ignoreCase = true) -> MediaType.VIDEO
 *         filePath.endsWith(".gif", ignoreCase = true) -> MediaType.GIF
 *         else -> MediaType.IMAGE
 *     }
 *     val gifEnabledLoader = ImageLoader.Builder(context)
 *         .components {
 *             if (SDK_INT >= 28) {
 *                 add(AnimatedImageDecoder.Factory()) // Or ImageDecoderDecoder.Factory()
 *             } else {
 *                 add(GifDecoder.Factory())
 *             }
 *         }
 *         .build()
 *
 *     when (fileType) {
 *         MediaType.VIDEO -> {
 *
 *             VideoPlayer(
 *                 uri = Uri.fromFile(file),
 *                 isPlaying = isPlaying,
 *                 modifier = modifier,
 *                 volumePercent = if(isVolumeEnabled) volumePercent else 0
 *             )
 *         }
 *
 *         MediaType.GIF -> {
 *
 *             val staticFrame = remember(file) {
 *                 BitmapFactory.decodeFile(file.absolutePath)
 *             }
 *
 *             var isImageReady by remember { mutableStateOf(false) }
 *             var thumbnail by remember { mutableStateOf<Bitmap?>(null) }
 *
 *             // Preload thumbnail asynchronously
 *             LaunchedEffect(file) {
 *                 withContext(Dispatchers.IO) {
 *                     val options = BitmapFactory.Options().apply {
 *                         inSampleSize = 2
 *                     }
 *                     thumbnail = BitmapFactory.decodeFile(file.absolutePath, options)
 *                     isImageReady = true
 *                 }
 *             }
 *
 *             // GIF image loader
 *             val imageLoader = ImageLoader.Builder(context)
 *                 .components {
 *                     add(GifDecoder.Factory())
 *                 }
 *                 .build()
 *
 *             // Animate opacity when playing state changes
 *             val animatedAlpha by animateFloatAsState(
 *                 targetValue = if (isPlaying) 1f else 0f,
 *                 animationSpec = tween(300),
 *                 label = "gif_alpha"
 *             )
 *             android.util.Log.d("background player", "recomposition")
 *
 *             Box(modifier = modifier) {
 *                 // Static frame (always visible)
 *                 staticFrame?.let {
 *
 * //                    AsyncImage(
 * //                        model = ImageRequest.Builder(context)
 * //
 * //                            .data(file) // 你的 GIF 文件
 * //                            .crossfade(true)
 * //                            .memoryCacheKey(cacheKey) // Forces a cache miss
 * //                            .diskCacheKey(cacheKey)
 * //                            .build(),
 * //                        contentDescription = "Background image",
 * //                        modifier = modifier,
 * //                        contentScale = ContentScale.Crop
 * //                    )
 *
 *                     Image(
 *                         bitmap = it.asImageBitmap(),
 *                         contentDescription = "Static background",
 *                         modifier = Modifier.fillMaxSize(),
 *                         contentScale = ContentScale.Crop
 *                     )
 *                 }
 *
 *                 // Animated GIF (fades in/out)
 *                 if (isPlaying) {
 *                     AsyncImage(
 *                         model = ImageRequest.Builder(context)
 *
 *                             .data(file) // 你的 GIF 文件
 *                             .crossfade(true)
 *                             .memoryCacheKey(cacheKey) // Forces a cache miss
 *                             .diskCacheKey(cacheKey)
 *                             .build(),
 *                         imageLoader = imageLoader,
 *                         contentDescription = "Animated GIF",
 *                         modifier = Modifier
 *                             .fillMaxSize()
 *                             .graphicsLayer { alpha = animatedAlpha },
 *                         contentScale = ContentScale.Crop
 *                     )
 *                 }
 *             }
 *
 *
 * //            if (isPlaying) {
 * //
 * //                val imageLoader = ImageLoader.Builder(context)
 * //                    .components {
 * //                        add(GifDecoder.Factory())
 * //                    }
 * //                    .build()
 * //
 * //                AsyncImage(
 * //                    model = ImageRequest.Builder(context)
 * //                        .data(file)
 * //                        .crossfade(true)
 * //                        .memoryCacheKey(cacheKey) // Forces a cache miss
 * //                        .diskCacheKey(cacheKey)
 * //                        .build(),
 * //                    imageLoader = imageLoader,
 * //                    contentDescription = "Animated GIF",
 * //                    modifier = modifier,
 * //                    contentScale = ContentScale.Crop
 * //                )
 * //            } else {
 * //
 * //                var imgBitmap: Bitmap? = BitmapFactory.decodeFile(
 * //                    file.absolutePath
 * ////                    File(context.filesDir.path + "/" + file.name).absolutePath
 * //                )
 * //                // Use regular decoder (first frame only, no animation)
 * //                Image(
 * //                    painter = rememberAsyncImagePainter(model = imgBitmap),
 * //                    contentDescription = "Image",
 * //                    contentScale = ContentScale.Crop,
 * //
 * //                    modifier = modifier
 * //                )
 * //            }
 *         }
 *
 *         MediaType.IMAGE -> {
 *             AsyncImage(
 *                 model = ImageRequest.Builder(context)
 *                     .data(file) // 你的 GIF 文件
 *                     .crossfade(true)
 *                     .memoryCacheKey(cacheKey) // Forces a cache miss
 *                     .diskCacheKey(cacheKey)
 *                     .build(),
 *                 contentDescription = "Background image",
 *                 modifier = modifier,
 *                 contentScale = ContentScale.Crop
 *             )
 *         }
 *     }
 * }
 *
 * enum class MediaType {
 *     IMAGE, GIF, VIDEO
 * }
 *
 *
 * @OptIn(UnstableApi::class)
 * @Composable
 * fun VideoPlayer(
 *     uri: Uri,
 *     isPlaying: Boolean,
 *     volumePercent: Int = 0,
 *     modifier: Modifier = Modifier
 * ) {
 *     val context = LocalContext.current
 *     val lifecycleOwner = LocalLifecycleOwner.current
 *
 *     Log.d("VideoPlayer", "Recomposing - isPlaying: $isPlaying, volume: $volumePercent")
 *
 *     val exoPlayer = remember(uri) {
 *         Log.d("VideoPlayer", "Creating NEW ExoPlayer for uri: $uri")
 *         ExoPlayer.Builder(context).build().apply {
 *             setMediaItem(MediaItem.fromUri(uri))
 *             prepare()
 *             repeatMode = ExoPlayer.REPEAT_MODE_ALL
 *             playWhenReady = false
 *             volume = volumePercent / 100f  // 👈 Set initial volume
 *
 *             addListener(object : Player.Listener {
 *                 override fun onPlaybackStateChanged(playbackState: Int) {
 *                     Log.d("VideoPlayer", "Playback state changed: $playbackState")
 *                 }
 *
 *                 override fun onIsPlayingChanged(isPlaying: Boolean) {
 *                     Log.d("VideoPlayer", "Is playing changed: $isPlaying")
 *                 }
 *             })
 *         }
 *     }
 *
 *     // 👈 Update volume when it changes
 *     LaunchedEffect(volumePercent) {
 *         exoPlayer.volume = volumePercent / 100f
 *         Log.d("VideoPlayer", "Volume updated to: ${volumePercent}%")
 *     }
 *
 *     LaunchedEffect(isPlaying, exoPlayer) {
 *         Log.d("VideoPlayer", "LaunchedEffect triggered - isPlaying: $isPlaying")
 *         if (isPlaying) {
 *             Log.d("VideoPlayer", "Calling exoPlayer.play()")
 *             exoPlayer.play()
 *         } else {
 *             Log.d("VideoPlayer", "Calling exoPlayer.pause()")
 *             exoPlayer.pause()
 *         }
 *     }
 *
 *     DisposableEffect(lifecycleOwner) {
 *         Log.d("VideoPlayer", "DisposableEffect - adding lifecycle observer")
 *         val observer = LifecycleEventObserver { _, event ->
 *             Log.d("VideoPlayer", "Lifecycle event: $event")
 *         }
 *         lifecycleOwner.lifecycle.addObserver(observer)
 *         onDispose {
 *             Log.d("VideoPlayer", "DisposableEffect - cleaning up")
 *             lifecycleOwner.lifecycle.removeObserver(observer)
 *         }
 *     }
 *
 *     DisposableEffect(Unit) {
 *         onDispose {
 *             Log.d("VideoPlayer", "Disposing ExoPlayer")
 *             exoPlayer.release()
 *         }
 *     }
 *
 *     AndroidView(
 *         factory = { ctx ->
 *             android.view.SurfaceView(ctx).apply {
 *                 holder.addCallback(object : SurfaceHolder.Callback {
 *                     override fun surfaceCreated(holder: SurfaceHolder) {
 *                         exoPlayer.setVideoSurfaceHolder(holder)
 *                     }
 *                     override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {}
 *                     override fun surfaceDestroyed(holder: SurfaceHolder) {
 *                         exoPlayer.clearVideoSurfaceHolder(holder)
 *                     }
 *                 })
 *             }
 *         },
 *         modifier = modifier
 *     )
 * }
 *
 *
 * //    var videoSize by remember { mutableStateOf<VideoSize?>(null) }
 * //
 * //    // Listen to video size changes (correct API for newer ExoPlayer)
 * //    DisposableEffect(exoPlayer) {
 * //        val listener = object : Player.Listener {
 * //            override fun onVideoSizeChanged(size: VideoSize) {
 * //                videoSize = size
 * //            }
 * //        }
 * //        exoPlayer.addListener(listener)
 * //        onDispose { exoPlayer.removeListener(listener) }
 * //    }
 * //
 * //    AndroidView(
 * //        factory = { ctx ->
 * //            object : SurfaceView(ctx) {
 * //                override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
 * //                    val size = videoSize
 * //                    if (size != null && size.width > 0 && size.height > 0) {
 * //                        val videoAspectRatio = size.width.toFloat() / size.height.toFloat()
 * //                        val viewWidth = MeasureSpec.getSize(widthMeasureSpec)
 * //                        val viewHeight = (viewWidth / videoAspectRatio).toInt()
 * //                        setMeasuredDimension(viewWidth, viewHeight)
 * //                    } else {
 * //                        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
 * //                    }
 * //                }
 * //            }.apply {
 * //                holder.addCallback(object : SurfaceHolder.Callback {
 * //                    override fun surfaceCreated(holder: SurfaceHolder) {
 * //                        exoPlayer.setVideoSurfaceHolder(holder)
 * //                    }
 * //
 * //                    override fun surfaceChanged(
 * //                        holder: SurfaceHolder,
 * //                        format: Int,
 * //                        width: Int,
 * //                        height: Int
 * //                    ) {
 * //                    }
 * //
 * //                    override fun surfaceDestroyed(holder: SurfaceHolder) {
 * //                        exoPlayer.clearVideoSurfaceHolder(holder)
 * //                    }
 * //                })
 * //            }
 * //        },
 * //
 * //
 * **/