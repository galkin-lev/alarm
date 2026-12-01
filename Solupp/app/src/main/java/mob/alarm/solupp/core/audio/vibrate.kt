package mob.alarm.solupp.core.audio

import android.Manifest
import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.annotation.RequiresPermission

@RequiresPermission(Manifest.permission.VIBRATE)
fun vibrate(context: Context, durationMs: Long = 10, vibrationEffect: Int = 4) {
    val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (vibrator.hasVibrator()) {
        vibrator.vibrate(VibrationEffect.createOneShot(durationMs, vibrationEffect))
    }
}