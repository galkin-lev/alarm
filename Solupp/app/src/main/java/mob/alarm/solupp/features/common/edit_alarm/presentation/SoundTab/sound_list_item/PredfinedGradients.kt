package mob.alarm.solupp.features.common.edit_alarm.presentation.SoundTab.sound_list_item

// PreMadeGradients.kt

import android.graphics.Paint
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import mob.alarm.solupp.core.ui.theme.LocalGradient
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin


// Modifiers

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import kotlin.random.Random


fun Modifier.gradientBackground(
    isEnabled: Boolean,
    shape: Shape,
    outlineColor: Color,
    gradient: PreMadeGradient,
    colorScheme: ColorScheme,
    alpha: Float = 1f
): Modifier = this
    .clip(shape)
    .then(
        if (isEnabled) {
            Modifier.drawBehind {
                drawPreMadeGradient(
                    size = size,
                    colorScheme = colorScheme,
                    gradient = gradient.copy(
                        alphas = gradient.alphas.map { it * alpha }
                    )
                )
            }
        } else Modifier
    )
    .border(1.dp, outlineColor, shape)

fun Modifier.solidBackground(
    shape: Shape,
    outlineColor: Color,
    surfaceColor: Color
): Modifier = this
    .clip(shape)
    .background(surfaceColor)
    .border(1.dp, outlineColor, shape)

fun Modifier.cardVaultBackground(
    isGradientEnabled: Boolean,
    shape: Shape,
    outlineColor: Color,
    gradient: PreMadeGradient,
    colorScheme: ColorScheme
): Modifier = this
    .clip(shape)
    .then(
        if (isGradientEnabled) {
            Modifier
                .drawBehind {
                    // Draw the gradient with full alpha
                    drawPreMadeGradient(
                        size = size,
                        colorScheme = colorScheme,
                        gradient = gradient
                    )
                }
                .drawBehind {
                    // Draw background color overlay with high opacity
                    drawRect(
                        color = colorScheme.background.copy(alpha = 0.56f),
                        size = size
                    )
                }
        } else {
            Modifier.background(
                colorScheme.surfaceVariant.copy(alpha = 0.45f)
            )
        }
    )
    .border(1.dp, outlineColor, shape)


// ==================== PUBLIC GETTER FUNCTIONS ====================

/**
 * Get a dark gradient by its index (O(1) array access)
 */
fun getDarkGradient(index: Int = Random.nextInt(0, DARK_GRADIENTS.size + 1)): PreMadeGradient {
    return DARK_GRADIENTS[index % DARK_GRADIENTS.size]
}

/**
 * Get a light gradient by its index (O(1) array access)
 */
fun getLightGradient(index: Int =  Random.nextInt(0, LIGHT_GRADIENTS.size + 1)): PreMadeGradient {
    return LIGHT_GRADIENTS[index % LIGHT_GRADIENTS.size]
}

/**
 * Get a dark gradient by its index - excludes warm and wave/ripple gradients
 * Returns only cool/metallic gradients (indices 0-23)
 */
//fun getDarkGradientSettingsHub(index: Int): PreMadeGradient {
//    val gradient = DARK_GRADIENTS[index]
//    return if (gradient.isWave) {
//        gradient.copy(isWave = false, waveParams = null)
//    } else {
//        gradient
//    }
//}

/**
 * Get a dark gradient by its index - includes ALL gradients (including warm and wave)
 */
fun getAnyDarkGradient(index: Int): PreMadeGradient {
    return DARK_GRADIENTS[index % DARK_GRADIENTS.size]
}


/**
 * Get a random gradient from ALL dark gradients (including warm and wave)
 */
fun getRandomDarkGradient(): PreMadeGradient {
    return DARK_GRADIENTS.random()
}

/**
 * Get a cool gradient by seed (deterministic, excludes warm and wave)
 */
fun getCoolDarkGradientBySeed(seed: String): PreMadeGradient {
    val hash = abs(seed.hashCode())
    val index = hash % 24 // Only 0-23 (cool gradients only)
    return DARK_GRADIENTS[index]
}










// ==================== PRE-MADE GRADIENT DEFINITIONS ====================

/**
 * 30 pre-made gradients - each with a unique index
 * All gradients are pre-defined and require NO computation at runtime
 */
data class PreMadeGradient(
    val id: Int,
    val name: String,
    val colors: List<Color>,
    val alphas: List<Float> = emptyList(),
    val isDark: Boolean = true,
    val isWave: Boolean = false,
    val waveParams: List<WaveParams>? = null,
    val isGlow: Boolean = false,
    val glowParams: GlowParams? = null,
    val isSpotlight: Boolean = false,
    val spotlightParams: SpotlightParams? = null,
    val isVignette: Boolean = false,
    val vignetteParams: VignetteParams? = null
)

data class WaveParams(
    val amplitude: Float,
    val frequency: Float,
    val phase: Float,
    val verticalOffset: Float
)

data class GlowParams(
    val glowWidth: Float,
    val centerX: Float,
    val glowAlpha: Float
)

data class SpotlightParams(
    val beamWidth: Float,
    val beamX: Float,
    val accentAlpha: Float
)

data class VignetteParams(
    val centerX: Float,
    val centerY: Float,
    val radius: Float,
    val alpha1: Float,
    val alpha2: Float
)

// ==================== 30 PRE-MADE DARK GRADIENTS ====================

// ==================== ENHANCED DARK GRADIENTS ====================

// ==================== BALANCED DARK GRADIENTS WITH LIGHT ====================

// ==================== PREMIUM METALLIC DARK GRADIENTS ====================

// ==================== PREMIUM DARK GRADIENTS ====================

// ==================== PREMIUM DARK GRADIENTS WITH GLOW EFFECTS ====================

// ==================== PREMIUM DARK GRADIENTS (Right to Left - Dark to Light) ====================

// ==================== PREMIUM METALLIC BLUE GRADIENTS WITH CENTER GLOW ====================

// ==================== PREMIUM DARK GRADIENTS WITH CENTER GLOW ====================

// ==================== PREMIUM DARK GRADIENTS - VARIED PATTERNS ====================

// ==================== PREMIUM DARK GRADIENTS - VARIED PATTERNS ====================

// ==================== PREMIUM DARK GRADIENTS - REORGANIZED ====================

// ==================== PREMIUM DARK GRADIENTS - REORGANIZED ====================

// ==================== PREMIUM DARK GRADIENTS - REORGANIZED ====================

// ==================== PREMIUM DARK GRADIENTS - REORGANIZED ====================

val DARK_GRADIENTS = listOf(
    // 0-1: SOFT METALLIC GLOW (Subtle, elegant)
    PreMadeGradient(
        id = 0, name = "Platinum Sheen",
        colors = listOf(
            Color(0xFF08080C), Color(0xFF14141E), Color(0xFF2A2A3E),
            Color(0xFF4A4A5E), Color(0xFF7A7A8A)
        ),
        alphas = listOf(0.98f, 0.9f, 0.75f, 0.55f, 0.35f),
        isGlow = true,
        glowParams = GlowParams(
            glowWidth = 0.7f,
            centerX = 0.5f,
            glowAlpha = 0.2f
        )
    ),
    PreMadeGradient(
        id = 1, name = "Silver Mist",
        colors = listOf(
            Color(0xFF060608), Color(0xFF101016), Color(0xFF22222E),
            Color(0xFF3E3E4E), Color(0xFF6E6E7E)
        ),
        alphas = listOf(0.98f, 0.9f, 0.75f, 0.55f, 0.35f),
        isGlow = true,
        glowParams = GlowParams(
            glowWidth = 0.8f,
            centerX = 0.5f,
            glowAlpha = 0.15f
        )
    ),

    // 2-3: DRAMATIC SPOTLIGHT (Strong center focus)
    PreMadeGradient(
        id = 2, name = "Spotlight",
        colors = listOf(
            Color(0xFF040406), Color(0xFF0A0A10), Color(0xFF161626),
            Color(0xFF323246), Color(0xFF5E5E72)
        ),
        alphas = listOf(0.98f, 0.9f, 0.75f, 0.5f, 0.3f),
        isSpotlight = true,
        spotlightParams = SpotlightParams(
            beamWidth = 0.35f,
            beamX = 0.5f,
            accentAlpha = 0.4f
        )
    ),
    PreMadeGradient(
        id = 3, name = "Cool Spotlight",
        colors = listOf(
            Color(0xFF06080A), Color(0xFF0C1216), Color(0xFF18242C),
            Color(0xFF2E3E48), Color(0xFF4A5A64)
        ),
        alphas = listOf(0.98f, 0.9f, 0.75f, 0.5f, 0.3f),
        isSpotlight = true,
        spotlightParams = SpotlightParams(
            beamWidth = 0.4f,
            beamX = 0.45f,
            accentAlpha = 0.38f
        )
    ),

    // 4-5: VIGNETTE EFFECTS (Edge darkening)
    PreMadeGradient(
        id = 4, name = "Vignette",
        colors = listOf(
            Color(0xFF060608), Color(0xFF0C0C12), Color(0xFF181826),
            Color(0xFF323240), Color(0xFF5E5E6E)
        ),
        alphas = listOf(0.98f, 0.9f, 0.75f, 0.55f, 0.35f),
        isVignette = true,
        vignetteParams = VignetteParams(
            centerX = 0.5f, centerY = 0.5f, radius = 0.7f,
            alpha1 = 0.0f, alpha2 = 0.6f
        )
    ),

    // 6-8: METALLIC SHINE (Brushed metal look) - HIGHER OPACITY
    PreMadeGradient(
        id = 6, name = "Brushed Metal",
        colors = listOf(
            Color(0xFF08080A), Color(0xFF14141A), Color(0xFF2A2A3A),
            Color(0xFF4A4A5A), Color(0xFF7A7A8A)
        ),
        alphas = listOf(0.99f, 0.95f, 0.85f, 0.65f, 0.45f),
        isGlow = true,
        glowParams = GlowParams(
            glowWidth = 0.5f,
            centerX = 0.7f,
            glowAlpha = 0.3f
        )
    ),
    PreMadeGradient(
        id = 7, name = "Satin Finish",
        colors = listOf(
            Color(0xFF06060A), Color(0xFF0C0C14), Color(0xFF181826),
            Color(0xFF323240), Color(0xFF5E5E6E)
        ),
        alphas = listOf(0.99f, 0.95f, 0.85f, 0.65f, 0.45f),
        isGlow = true,
        glowParams = GlowParams(
            glowWidth = 0.4f,
            centerX = 0.3f,
            glowAlpha = 0.35f
        )
    ),
    PreMadeGradient(
        id = 8, name = "Chrome Finish",
        colors = listOf(
            Color(0xFF080A0C), Color(0xFF10161A), Color(0xFF1C262E),
            Color(0xFF324048), Color(0xFF4E5C64)
        ),
        alphas = listOf(0.99f, 0.95f, 0.85f, 0.65f, 0.45f),
        isGlow = true,
        glowParams = GlowParams(
            glowWidth = 0.55f,
            centerX = 0.6f,
            glowAlpha = 0.28f
        )
    ),

    // 9-12: CLEAN GRADIENTS - Distinct variants
    PreMadeGradient(
        id = 9, name = "Lavender Sheen",
        colors = listOf(
            Color(0xFF07070A), Color(0xFF12121A), Color(0xFF222230),
            Color(0xFF3A3A4A), Color(0xFF626274)
        ),
        alphas = listOf(0.98f, 0.9f, 0.75f, 0.55f, 0.35f),
        isGlow = true,
        glowParams = GlowParams(
            glowWidth = 0.65f,
            centerX = 0.45f,
            glowAlpha = 0.2f
        )
    ),
    PreMadeGradient(
        id = 10, name = "Sky Blue Sheen",
        colors = listOf(
            Color(0xFF06080A), Color(0xFF0E1418), Color(0xFF1A242E),
            Color(0xFF303E4A), Color(0xFF52626E)
        ),
        alphas = listOf(0.98f, 0.9f, 0.75f, 0.55f, 0.35f),
        isGlow = true,
        glowParams = GlowParams(
            glowWidth = 0.7f,
            centerX = 0.55f,
            glowAlpha = 0.22f
        )
    ),
    PreMadeGradient(
        id = 11, name = "Deep Shadow",
        colors = listOf(
            Color(0xFF040406), Color(0xFF08080C), Color(0xFF10101A),
            Color(0xFF22222E), Color(0xFF42424E)
        ),
        alphas = listOf(0.98f, 0.9f, 0.75f, 0.55f, 0.35f)
    ),

    PreMadeGradient(
        id = 15, name = "Pale Shimmer",
        colors = listOf(
            Color(0xFF0A0A0C), Color(0xFF101014), Color(0xFF181820),
            Color(0xFF282830), Color(0xFF3E3E48)
        ),
        alphas = listOf(0.9f, 0.75f, 0.55f, 0.35f, 0.2f),
        isGlow = true,
        glowParams = GlowParams(
            glowWidth = 0.95f,
            centerX = 0.5f,
            glowAlpha = 0.06f
        )
    ),

    // 13-14: MATCHING SILVER/GREY TONES
    PreMadeGradient(
        id = 16, name = "Steel Veil",
        colors = listOf(
            Color(0xFF07070A), Color(0xFF0F0F16), Color(0xFF1A1A28),
            Color(0xFF2E2E3E), Color(0xFF4E4E5E)
        ),
        alphas = listOf(0.95f, 0.85f, 0.65f, 0.45f, 0.25f),
        isGlow = true,
        glowParams = GlowParams(
            glowWidth = 0.75f,
            centerX = 0.5f,
            glowAlpha = 0.18f
        )
    ),
    PreMadeGradient(
        id = 17, name = "Shadow Sheen",
        colors = listOf(
            Color(0xFF050508), Color(0xFF0A0A12), Color(0xFF141422),
            Color(0xFF262636), Color(0xFF424252)
        ),
        alphas = listOf(0.93f, 0.8f, 0.6f, 0.4f, 0.22f),
        isGlow = true,
        glowParams = GlowParams(
            glowWidth = 0.8f,
            centerX = 0.5f,
            glowAlpha = 0.12f
        )
    ),
    PreMadeGradient(
        id = 5, name = "Slate Vignette",
        colors = listOf(
            Color(0xFF0A0A0E), Color(0xFF14141C), Color(0xFF222230),
            Color(0xFF3A3A4A), Color(0xFF5A5A6A)
        ),
        alphas = listOf(0.9f, 0.75f, 0.55f, 0.35f, 0.15f),
        isVignette = true,
        vignetteParams = VignetteParams(
            centerX = 0.5f, centerY = 0.5f, radius = 0.65f,
            alpha1 = 0.0f, alpha2 = 0.55f
        )
    ),
)
val LIGHT_GRADIENTS = listOf(
    // 0-1: SOFT METALLIC SHEEN
    PreMadeGradient(
        id = 0, name = "Platinum Sheen",
        colors = listOf(
            Color(0xFFF5F5F5), Color(0xFFECECF0), Color(0xFFDEDEE4),
            Color(0xFFCECED6), Color(0xFFBABAC4)
        ),
        alphas = listOf(0.98f, 0.9f, 0.75f, 0.5f, 0.25f),
        isDark = false,
        isGlow = true,
        glowParams = GlowParams(
            glowWidth = 0.7f,
            centerX = 0.5f,
            glowAlpha = 0.18f
        )
    ),
    PreMadeGradient(
        id = 1, name = "Silver Mist",
        colors = listOf(
            Color(0xFFF7F7F7), Color(0xFFF0F0F2), Color(0xFFE4E4E8),
            Color(0xFFD4D4DC), Color(0xFFC0C0CA)
        ),
        alphas = listOf(0.98f, 0.9f, 0.75f, 0.5f, 0.25f),
        isDark = false,
        isGlow = true,
        glowParams = GlowParams(
            glowWidth = 0.8f,
            centerX = 0.5f,
            glowAlpha = 0.15f
        )
    ),

    // 2-3: SOFT SPOTLIGHT
    PreMadeGradient(
        id = 2, name = "Spotlight",
        colors = listOf(
            Color(0xFFFAFAFA), Color(0xFFF4F4F6), Color(0xFFE8E8EE),
            Color(0xFFD6D6E0), Color(0xFFC0C0CE)
        ),
        alphas = listOf(0.99f, 0.92f, 0.72f, 0.42f, 0.18f),
        isDark = false,
        isSpotlight = true,
        spotlightParams = SpotlightParams(
            beamWidth = 0.35f,
            beamX = 0.5f,
            accentAlpha = 0.35f
        )
    ),
    PreMadeGradient(
        id = 3, name = "Cool Spotlight",
        colors = listOf(
            Color(0xFFF8F8FA), Color(0xFFF0F0F6), Color(0xFFE2E2EC),
            Color(0xFFD0D0DE), Color(0xFFBABACC)
        ),
        alphas = listOf(0.99f, 0.92f, 0.72f, 0.42f, 0.18f),
        isDark = false,
        isSpotlight = true,
        spotlightParams = SpotlightParams(
            beamWidth = 0.4f,
            beamX = 0.45f,
            accentAlpha = 0.32f
        )
    ),

    // 4-5: VIGNETTE EFFECTS
    PreMadeGradient(
        id = 4, name = "Vignette",
        colors = listOf(
            Color(0xFFF8F8F8), Color(0xFFF2F2F4), Color(0xFFE6E6EC),
            Color(0xFFD4D4DE), Color(0xFFBEBECC)
        ),
        alphas = listOf(0.99f, 0.92f, 0.72f, 0.5f, 0.25f),
        isDark = false,
        isVignette = true,
        vignetteParams = VignetteParams(
            centerX = 0.5f, centerY = 0.5f, radius = 0.7f,
            alpha1 = 0.0f, alpha2 = 0.55f
        )
    ),
    PreMadeGradient(
        id = 5, name = "Cool Vignette",
        colors = listOf(
            Color(0xFFF8F8FA), Color(0xFFF0F0F6), Color(0xFFE2E2EC),
            Color(0xFFD0D0DE), Color(0xFFBABACC)
        ),
        alphas = listOf(0.99f, 0.92f, 0.72f, 0.5f, 0.25f),
        isDark = false,
        isVignette = true,
        vignetteParams = VignetteParams(
            centerX = 0.5f, centerY = 0.5f, radius = 0.65f,
            alpha1 = 0.0f, alpha2 = 0.5f
        )
    ),

    // 6-8: METALLIC SHINE
    PreMadeGradient(
        id = 6, name = "Brushed Metal",
        colors = listOf(
            Color(0xFFF5F5F5), Color(0xFFECECF0), Color(0xFFDEDEE4),
            Color(0xFFCECED6), Color(0xFFBABAC4)
        ),
        alphas = listOf(0.99f, 0.92f, 0.72f, 0.5f, 0.25f),
        isDark = false,
        isGlow = true,
        glowParams = GlowParams(
            glowWidth = 0.5f,
            centerX = 0.7f,
            glowAlpha = 0.28f
        )
    ),
    PreMadeGradient(
        id = 7, name = "Satin Finish",
        colors = listOf(
            Color(0xFFFAFAFA), Color(0xFFF4F4F6), Color(0xFFE8E8EE),
            Color(0xFFD6D6E0), Color(0xFFC0C0CE)
        ),
        alphas = listOf(0.99f, 0.92f, 0.72f, 0.5f, 0.25f),
        isDark = false,
        isGlow = true,
        glowParams = GlowParams(
            glowWidth = 0.4f,
            centerX = 0.3f,
            glowAlpha = 0.32f
        )
    ),
    PreMadeGradient(
        id = 8, name = "Chrome Finish",
        colors = listOf(
            Color(0xFFF8F8FA), Color(0xFFF0F0F6), Color(0xFFE2E2EC),
            Color(0xFFD0D0DE), Color(0xFFBABACC)
        ),
        alphas = listOf(0.99f, 0.92f, 0.72f, 0.5f, 0.25f),
        isDark = false,
        isGlow = true,
        glowParams = GlowParams(
            glowWidth = 0.55f,
            centerX = 0.6f,
            glowAlpha = 0.26f
        )
    ),

    // 9-11: CLEAN GRADIENTS
    PreMadeGradient(
        id = 9, name = "Pure Gradient",
        colors = listOf(
            Color(0xFFF0F0F2), Color(0xFFE2E2E8), Color(0xFFD4D4DC),
            Color(0xFFC4C4CE), Color(0xFFAEAEBA)
        ),
        alphas = listOf(0.99f, 0.92f, 0.5f, 0.75f, 0.55f),
        isDark = false
    ),
    PreMadeGradient(
        id = 10, name = "Cool Gradient",
        colors = listOf(
            Color(0xFFF2F2F6), Color(0xFFE6E6EC), Color(0xFFD8D8E2),
            Color(0xFFCACAD6), Color(0xFFB8B8C6)
        ),
        alphas = listOf(0.99f, 0.92f, 0.78f, 0.55f, 0.32f),
        isDark = false
    ),
    PreMadeGradient(
        id = 11, name = "Deep Shadow",
        colors = listOf(
            Color(0xFFF6F6F6), Color(0xFFEEEEF0), Color(0xFFE2E2E8),
            Color(0xFFD4D4DC), Color(0xFFC2C2CC)
        ),
        alphas = listOf(0.99f, 0.92f, 0.78f, 0.55f, 0.32f),
        isDark = false
    ),

    // 12-19: WAVES (More solid, less transparent)
    PreMadeGradient(
        id = 12, name = "Warm Waves",
        colors = listOf(
            Color(0xFFF8F8F5), Color(0xFFF0EEE8), Color(0xFFE4E0D8)
        ),
        alphas = listOf(0.95f, 0.7f, 0.4f),
        isDark = false,
        isWave = true,
        waveParams = listOf(
            WaveParams(amplitude = 0.03f, frequency = 1.5f, phase = 0.0f, verticalOffset = 0.25f),
            WaveParams(amplitude = 0.02f, frequency = 2.0f, phase = 1.5f, verticalOffset = 0.55f),
            WaveParams(amplitude = 0.012f, frequency = 2.5f, phase = 2.8f, verticalOffset = 0.85f)
        )
    ),
    PreMadeGradient(
        id = 13, name = "Ripple",
        colors = listOf(
            Color(0xFFF5F5F8), Color(0xFFECECF2), Color(0xFFE0E0EA)
        ),
        alphas = listOf(0.95f, 0.65f, 0.38f),
        isDark = false,
        isWave = true,
        waveParams = listOf(
            WaveParams(amplitude = 0.04f, frequency = 2.0f, phase = 0.0f, verticalOffset = 0.3f),
            WaveParams(amplitude = 0.03f, frequency = 2.5f, phase = 1.2f, verticalOffset = 0.6f),
            WaveParams(amplitude = 0.02f, frequency = 1.8f, phase = 2.5f, verticalOffset = 0.9f)
        )
    ),
    PreMadeGradient(
        id = 14, name = "Gentle Flow",
        colors = listOf(
            Color(0xFFF8F8FA), Color(0xFFF0F0F5), Color(0xFFE6E6EE)
        ),
        alphas = listOf(0.94f, 0.6f, 0.35f),
        isDark = false,
        isWave = true,
        waveParams = listOf(
            WaveParams(amplitude = 0.035f, frequency = 1.8f, phase = 0.5f, verticalOffset = 0.25f),
            WaveParams(amplitude = 0.025f, frequency = 2.2f, phase = 1.8f, verticalOffset = 0.55f),
            WaveParams(amplitude = 0.015f, frequency = 2.5f, phase = 3.0f, verticalOffset = 0.85f)
        )
    ),
    PreMadeGradient(
        id = 15, name = "Subtle Waves",
        colors = listOf(
            Color(0xFFFAFAFA), Color(0xFFF5F5F5), Color(0xFFEBEBEE)
        ),
        alphas = listOf(0.96f, 0.7f, 0.4f),
        isDark = false,
        isWave = true,
        waveParams = listOf(
            WaveParams(amplitude = 0.025f, frequency = 1.6f, phase = 0.8f, verticalOffset = 0.2f),
            WaveParams(amplitude = 0.018f, frequency = 2.1f, phase = 2.2f, verticalOffset = 0.5f),
            WaveParams(amplitude = 0.012f, frequency = 2.8f, phase = 1.5f, verticalOffset = 0.8f)
        )
    ),
    PreMadeGradient(
        id = 16, name = "Silver Waves",
        colors = listOf(
            Color(0xFFF5F5F5), Color(0xFFECECEE), Color(0xFFE0E0E6)
        ),
        alphas = listOf(0.95f, 0.68f, 0.38f),
        isDark = false,
        isWave = true,
        waveParams = listOf(
            WaveParams(amplitude = 0.028f, frequency = 1.9f, phase = 0.3f, verticalOffset = 0.28f),
            WaveParams(amplitude = 0.02f, frequency = 2.3f, phase = 1.7f, verticalOffset = 0.58f),
            WaveParams(amplitude = 0.014f, frequency = 2.0f, phase = 2.9f, verticalOffset = 0.88f)
        )
    ),
    PreMadeGradient(
        id = 17, name = "Soft Drift",
        colors = listOf(
            Color(0xFFF8F8F8), Color(0xFFF2F2F4), Color(0xFFE8E8EC)
        ),
        alphas = listOf(0.96f, 0.7f, 0.4f),
        isDark = false,
        isWave = true,
        waveParams = listOf(
            WaveParams(amplitude = 0.032f, frequency = 1.7f, phase = 0.0f, verticalOffset = 0.3f),
            WaveParams(amplitude = 0.022f, frequency = 2.4f, phase = 2.0f, verticalOffset = 0.6f),
            WaveParams(amplitude = 0.015f, frequency = 1.9f, phase = 1.2f, verticalOffset = 0.9f)
        )
    ),
    PreMadeGradient(
        id = 18, name = "Misty Waves",
        colors = listOf(
            Color(0xFFFAFAFC), Color(0xFFF3F3F6), Color(0xFFE9E9EE)
        ),
        alphas = listOf(0.95f, 0.68f, 0.38f),
        isDark = false,
        isWave = true,
        waveParams = listOf(
            WaveParams(amplitude = 0.03f, frequency = 2.1f, phase = 1.0f, verticalOffset = 0.22f),
            WaveParams(amplitude = 0.02f, frequency = 1.8f, phase = 2.5f, verticalOffset = 0.52f),
            WaveParams(amplitude = 0.013f, frequency = 2.6f, phase = 0.6f, verticalOffset = 0.82f)
        )
    ),
    PreMadeGradient(
        id = 19, name = "Pearl Waves",
        colors = listOf(
            Color(0xFFF6F6F8), Color(0xFFEEEEF2), Color(0xFFE4E4EA)
        ),
        alphas = listOf(0.94f, 0.65f, 0.38f),
        isDark = false,
        isWave = true,
        waveParams = listOf(
            WaveParams(amplitude = 0.026f, frequency = 1.85f, phase = 0.5f, verticalOffset = 0.25f),
            WaveParams(amplitude = 0.019f, frequency = 2.35f, phase = 1.9f, verticalOffset = 0.55f),
            WaveParams(amplitude = 0.013f, frequency = 2.15f, phase = 2.4f, verticalOffset = 0.85f)
        )
    )
)

// ==================== GRADIENT LOOKUP ====================

/**
 * Get a pre-made gradient by its ID
 */
fun getGradientById(id: Int, isDark: Boolean): PreMadeGradient? {
    return if (isDark) {
        DARK_GRADIENTS.find { it.id == id }
    } else {
        LIGHT_GRADIENTS.find { it.id == id }
    }
}

/**
 * Get a pre-made gradient by its name
 */
fun getGradientByName(name: String, isDark: Boolean): PreMadeGradient? {
    return if (isDark) {
        DARK_GRADIENTS.find { it.name == name }
    } else {
        LIGHT_GRADIENTS.find { it.name == name }
    }
}

/**
 * Get a random pre-made gradient
 */
fun getRandomGradient(isDark: Boolean): PreMadeGradient {
    return if (isDark) {
        DARK_GRADIENTS.random()
    } else {
        LIGHT_GRADIENTS.random()
    }
}

/**
 * Get a gradient based on seed (deterministic)
 */
fun getGradientBySeed(seed: String, isDark: Boolean): PreMadeGradient {
    val hash = abs(seed.hashCode())
    val list = if (isDark) DARK_GRADIENTS else LIGHT_GRADIENTS
    val index = hash % list.size  // Use actual list size
    return list[index]
}

// ==================== ULTRA-FAST DRAWING ====================

fun DrawScope.drawConsistentDarkGradient(
    size: Size,
    colorScheme: ColorScheme,
    seed: String
) {
    val gradient = getGradientBySeed(seed, true)
    drawPreMadeGradient(size, colorScheme, gradient)
}

fun DrawScope.drawConsistentLightGradient(
    size: Size,
    colorScheme: ColorScheme,
    seed: String
) {
    val gradient = getGradientBySeed(seed, false)
    drawPreMadeGradient(size, colorScheme, gradient)
}

fun DrawScope.drawDarkGradient(
    size: Size,
    colorScheme: ColorScheme,
    effectType: DarkGradientEffect = DarkGradientEffect.values().random()
) {
    val gradient = getRandomGradient(true)
    drawPreMadeGradient(size, colorScheme, gradient)
}

fun DrawScope.drawLightGradient(
    size: Size,
    colorScheme: ColorScheme,
    effectType: LightGradientEffect = LightGradientEffect.values().random()
) {
    val gradient = getRandomGradient(false)
    drawPreMadeGradient(size, colorScheme, gradient)
}

// ==================== DRAW PRE-MADE GRADIENT ====================

fun DrawScope.drawPreMadeGradient(
    size: Size,
    colorScheme: ColorScheme,
    gradient: PreMadeGradient
) {
    when {
        gradient.isWave -> drawWaveGradient(size, colorScheme, gradient)
        gradient.isGlow -> drawGlowGradient(size, colorScheme, gradient)
        gradient.isSpotlight -> drawSpotlightGradient(size, colorScheme, gradient)
        gradient.isVignette -> drawVignetteGradient(size, colorScheme, gradient)
        else -> drawSimpleGradient(size, gradient)
    }
}

private fun DrawScope.drawSimpleGradient(
    size: Size,
    gradient: PreMadeGradient
) {
    val colors = if (gradient.alphas.isNotEmpty()) {
        gradient.colors.mapIndexed { index, color ->
            if (index < gradient.alphas.size) {
                color.copy(alpha = gradient.alphas[index])
            } else {
                color
            }
        }
    } else {
        gradient.colors
    }

    drawRect(
        brush = Brush.horizontalGradient(
            colors = colors,
            startX = 0f,
            endX = size.width
        ),
        size = size
    )
}

private fun DrawScope.drawWaveGradient(
    size: Size,
    colorScheme: ColorScheme,
    gradient: PreMadeGradient
) {
    // Draw base
    drawRect(
        brush = Brush.horizontalGradient(
            colors = gradient.colors,
            startX = 0f,
            endX = size.width
        ),
        size = size
    )

    // Draw waves
    gradient.waveParams?.let { waveParams ->
        drawIntoCanvas { canvas ->
            val paint = Paint().apply {
                isAntiAlias = true
                style = Paint.Style.FILL
            }

            val waveColor = colorScheme.primary.copy(alpha = if (gradient.isDark) 0.08f else 0.04f)
            paint.color = waveColor.toArgb()

            waveParams.forEach { params ->
                val path = Path().apply {
                    val amplitude = size.height * params.amplitude
                    val verticalOffset = size.height * params.verticalOffset

                    moveTo(0f, verticalOffset)

                    for (x in 0..size.width.toInt() step 2) {
                        val y = amplitude * sin(x / size.width * params.frequency * 2f * Math.PI.toFloat() + params.phase) + verticalOffset
                        lineTo(x.toFloat(), y)
                    }
                    lineTo(size.width, verticalOffset + amplitude * 2f)
                    lineTo(0f, verticalOffset + amplitude * 2f)
                    close()
                }

                canvas.nativeCanvas.drawPath(path.asAndroidPath(), paint)
            }
        }
    }
}

fun PreMadeGradient.withAlpha(alpha: Float): PreMadeGradient {
    return this.copy(
        colors = this.colors.map { color ->
            color.copy(alpha = (color.alpha * alpha).coerceIn(0f, 1f))
        },
        alphas = this.alphas.map { a ->
            (a * alpha).coerceIn(0f, 1f)
        }
    )
}

private fun DrawScope.drawGlowGradient(
    size: Size,
    colorScheme: ColorScheme,
    gradient: PreMadeGradient
) {
    // Draw base
    drawRect(
        brush = Brush.horizontalGradient(
            colors = gradient.colors,
            startX = 0f,
            endX = size.width
        ),
        size = size
    )

    // Draw glow
    gradient.glowParams?.let { params ->
        val glowWidth = size.width * params.glowWidth
        val centerX = size.width * params.centerX

        val glowColor = if (gradient.isDark) {
            colorScheme.primary
        } else {
            colorScheme.primary.copy(
                red = min(1f, colorScheme.primary.red * 1.3f),
                green = min(1f, colorScheme.primary.green * 1.3f),
                blue = min(1f, colorScheme.primary.blue * 1.3f)
            )
        }

        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    glowColor.copy(alpha = params.glowAlpha * 0.6f),
                    glowColor.copy(alpha = params.glowAlpha),
                    glowColor.copy(alpha = params.glowAlpha * 0.6f),
                    Color.Transparent
                ),
                startX = centerX - glowWidth/2,
                endX = centerX + glowWidth/2
            ),
            size = size
        )
    }
}

private fun DrawScope.drawSpotlightGradient(
    size: Size,
    colorScheme: ColorScheme,
    gradient: PreMadeGradient
) {
    // Draw base
    drawRect(
        brush = Brush.horizontalGradient(
            colors = gradient.colors,
            startX = 0f,
            endX = size.width
        ),
        size = size
    )

    // Draw spotlight
    gradient.spotlightParams?.let { params ->
        val beamWidth = size.width * params.beamWidth
        val beamX = size.width * params.beamX

        val accentColor = colorScheme.primary.copy(alpha = params.accentAlpha)

        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    accentColor,
                    accentColor.copy(alpha = accentColor.alpha * 0.5f),
                    Color.Transparent
                ),
                startX = beamX,
                endX = beamX + beamWidth
            ),
            size = size
        )
    }
}

private fun DrawScope.drawVignetteGradient(
    size: Size,
    colorScheme: ColorScheme,
    gradient: PreMadeGradient
) {
    // Draw base
    drawRect(
        brush = Brush.horizontalGradient(
            colors = gradient.colors,
            startX = 0f,
            endX = size.width
        ),
        size = size
    )

    // Draw vignette
    gradient.vignetteParams?.let { params ->
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.Transparent,
                    Color.Black.copy(alpha = params.alpha1),
                    Color.Black.copy(alpha = params.alpha2)
                ),
                center = Offset(
                    size.width * params.centerX,
                    size.height * params.centerY
                ),
                radius = size.maxDimension * params.radius
            ),
            size = size
        )
    }
}

// ==================== ENUMS ====================

enum class DarkGradientEffect {
    SMOOTH_DARK, DEEP_GLOW, SPOTLIGHT, VIGNETTE, NOIR, DARK_WAVES, SUBTLE_AURORA, MOOD
}

enum class LightGradientEffect {
    SMOOTH_LIGHT, SOFT_GLOW, SUNBEAM, VIGNETTE_LIGHT, PASTEL, LIGHT_WAVES, SOFT_AURORA, FRESH
}