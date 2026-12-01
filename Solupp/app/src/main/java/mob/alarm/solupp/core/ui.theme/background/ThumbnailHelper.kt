package mob.alarm.solupp.core.ui.theme.background

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.ThumbnailUtils
import android.provider.MediaStore
import java.io.File

object ThumbnailHelper {


    fun generateThumbnail(
        context: Context,
        filePath: String,
        width: Int,
        height: Int
    ): Bitmap? {
        val file = File(context.filesDir, filePath)
        if (!file.exists()) return null

        return when {
            filePath.endsWith(".mp4", ignoreCase = true) -> {
                generateVideoThumbnail(file, width, height)
            }
            else -> {
                generateImageThumbnail(file, width, height)
            }
        }
    }

    fun generateVideoThumbnail(file: File, width: Int, height: Int): Bitmap? {
        return try {
            val bitmap = ThumbnailUtils.createVideoThumbnail(
                file.absolutePath,
                MediaStore.Video.Thumbnails.MINI_KIND
            )
            bitmap?.let {
                Bitmap.createScaledBitmap(it, width, height, true)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun generateImageThumbnail(file: File, width: Int, height: Int): Bitmap? {
        return try {
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeFile(file.absolutePath, options)

            // Calculate sample size
            options.inSampleSize = calculateInSampleSize(options, width, height)
            options.inJustDecodeBounds = false
            options.inPreferredConfig = Bitmap.Config.RGB_565  // Lower quality, less memory

            val bitmap = BitmapFactory.decodeFile(file.absolutePath, options)
            bitmap?.let {
                Bitmap.createScaledBitmap(it, width, height, true)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun calculateInSampleSize(
        options: BitmapFactory.Options,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        val (height: Int, width: Int) = options.run { outHeight to outWidth }
        var inSampleSize = 1

        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2

            while (halfHeight / inSampleSize >= reqHeight &&
                halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}