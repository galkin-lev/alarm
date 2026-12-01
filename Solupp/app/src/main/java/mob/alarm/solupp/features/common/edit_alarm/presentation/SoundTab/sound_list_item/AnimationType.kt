package mob.alarm.solupp.features.common.edit_alarm.presentation.SoundTab.sound_list_item

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import kotlin.math.pow
import kotlin.math.PI
import kotlin.math.sin

// ============================================================
// 3 SATISFYING ANIMATIONS
// ============================================================

enum class AnimationType {
    DEFAULT, // ~ fast in - slow out easing
    OLD_SPRING
}

// Data class to hold both current angle and rotation offset
//data class RotationState(
//    val currentAngle: Float = 0f,
//    val rotationOffset: Float = 0f, // Accumulated rotation beyond 360°
//    val isPlaying: Boolean = false,
//    val playingSoundUri: String? = null
//) {
//    val totalAngle: Float get() = currentAngle + rotationOffset
//}

public fun createDiscAnimationFromRotationAngle(
    startAngle: Float,
    type: AnimationType
): AnimationSpec<Float> {
    return when (type) {


        AnimationType.DEFAULT -> {

            val spins = (1..2).random()
            val duration = 1200 + (spins * 300) + (startAngle*2).toInt()

            tween(
                durationMillis = duration,
                easing = Easing { t ->
                    val eased = 1f - (1f - t).pow(3f)

//                    val overshoot = if (t > 0.88f) {
//                        val overshootProgress = (t - 0.88f) / 0.12f
//                        sin(overshootProgress * PI.toFloat() * 4) * 0.008f * (1f - overshootProgress)
//                    } else 0f

                    (eased ).coerceIn(0f, 1f)
                }
            )
        }

        AnimationType.OLD_SPRING -> {

            spring(
                dampingRatio = 0.2f,
                stiffness = 15f
            )
        }
    }
}

