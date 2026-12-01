package mob.alarm.solupp.core.ui.theme.background

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.rememberAsyncImagePainter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File


@Composable
fun ImageThumbnailByFilename(filename: String, context: Context) {


    if (filename.isBlank()) {
        Box(modifier = Modifier.width(150.dp).padding(horizontal = 18.5.dp))
        return
    }

    val file = remember(filename) { File(context.filesDir, filename) }

    val isValid = remember(file) { file.exists() && file.isFile && file.canRead() }

    if (!isValid) {
        Box(modifier = Modifier.width(150.dp).padding(horizontal = 18.5.dp))
        return
    }

    val isVideo = filename.endsWith(".mp4", ignoreCase = true)
    val isGif = filename.endsWith(".gif", ignoreCase = true)

    Box(
        modifier = Modifier
            .width(150.dp)
            .padding(horizontal = 18.5.dp),
        contentAlignment = Alignment.Center
    ) {
        when {
            isVideo -> {
                var thumbnail by remember(filename) { mutableStateOf<Bitmap?>(null) }

                LaunchedEffect(filename) {
                    thumbnail = withContext(Dispatchers.IO) {
                        ThumbnailHelper.generateVideoThumbnail(file, 60, 120)
                    }
                }

                if (thumbnail != null) {
                    AsyncImage(
                        model = thumbnail,
                        contentDescription = "Video thumbnail",
                        modifier = Modifier.clip(RoundedCornerShape(3.dp)),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Box(
                        modifier = Modifier.size(60.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Videocam, contentDescription = "Video")
                    }
                }
            }

            isGif -> {
                val staticFrame = remember(file) {
                    val options = BitmapFactory.Options().apply {
                        inSampleSize = 8  // 👈 Reduces resolution: 800x600 → 200x150
                    }
                    BitmapFactory.decodeFile(file.absolutePath, options)
                }
                staticFrame?.let {
                    Image(
                        painter = rememberAsyncImagePainter(model = it),
                        contentDescription = "GIF thumbnail",
                        modifier = Modifier.clip(RoundedCornerShape(3.dp)),
                        contentScale = ContentScale.Fit
                    )
                }
            }

            else -> {
                val thumbnail = remember(file) {
                    val options = BitmapFactory.Options().apply {
                        inSampleSize = 8
                    }
                    BitmapFactory.decodeFile(file.absolutePath, options)
                }

                AsyncImage(
                    model = thumbnail,
                    contentDescription = "Image thumbnail",
                    modifier = Modifier.clip(RoundedCornerShape(3.dp)),
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
}

