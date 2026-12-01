package mob.alarm.solupp.features.settings.appearance.utils

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Badge
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.compose.SubcomposeAsyncImage
import coil3.decode.BitmapFactoryDecoder
import coil3.request.crossfade
import mob.alarm.solupp.core.ui.theme.background.ThumbnailHelper
import java.io.File

@Composable
fun ImageThumbnail(
    filename: String,
    context: Context,
    modifier: Modifier = Modifier
) {
    if (filename.isBlank()) {
        Box(modifier = modifier)
        return
    }

    val file = remember(filename) { File(context.filesDir, filename) }
    val isValid = remember(file) { file.exists() && file.isFile && file.canRead() }

    if (!isValid) {
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "File not found",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp
            )
        }
        return
    }

    val isVideo = filename.endsWith(".mp4", ignoreCase = true)
    val isGif = filename.endsWith(".gif", ignoreCase = true)

    // Use Coil's built-in caching with custom image loader
    val imageLoader = remember {
        ImageLoader.Builder(context)
            .components {
                add(BitmapFactoryDecoder.Factory())
            }
            .crossfade(true)
            .build()
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        when {
            isVideo -> {
                var thumbnail by remember(filename) { mutableStateOf<Bitmap?>(null) }

                LaunchedEffect(filename) {
                    thumbnail = withContext(Dispatchers.IO) {
                        ThumbnailHelper.generateVideoThumbnail(file, 120, 140)
                    }
                }

                if (thumbnail != null) {
                    AsyncImage(
                        model = thumbnail,
                        imageLoader = imageLoader,
                        contentDescription = "Video thumbnail",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    // Video icon overlay
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.3f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Videocam,
                            contentDescription = "Video",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp
                        )
                    }
                }
            }

            isGif -> {
                // Load GIF with Coil (it will handle caching)
                SubcomposeAsyncImage(
                    model = file,
                    imageLoader = imageLoader,
                    contentDescription = "GIF thumbnail",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    loading = {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp
                            )
                        }
                    },
                    error = {
                        Text(
                            text = "Failed to load",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp
                        )
                    }
                )
            }

            else -> {
                // Load static image with Coil caching
                SubcomposeAsyncImage(
                    model = file,
                    imageLoader = imageLoader,
                    contentDescription = "Image thumbnail",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    loading = {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp
                            )
                        }
                    },
                    error = {
                        Text(
                            text = "Failed to load",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp
                        )
                    }
                )
            }
        }
    }
}