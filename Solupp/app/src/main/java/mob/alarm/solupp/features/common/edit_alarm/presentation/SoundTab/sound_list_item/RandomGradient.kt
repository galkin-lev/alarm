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
import java.security.MessageDigest
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random



// consistent

// ==================== CONSISTENT GRADIENT GENERATOR ====================

/**
 * Generates a consistent dark gradient based on a seed (URI or hex string)
 * Same seed = same gradient every time, including the effect type
 */
fun DrawScope.drawConsistentDarkGradient(
    size: Size,
    colorScheme: ColorScheme,
    seed: String
) {
    val hash = generateHash(seed)
    val effectType = DarkGradientEffect.values()[hash % DarkGradientEffect.values().size]

    when (effectType) {
        DarkGradientEffect.SMOOTH_DARK -> drawConsistentSmoothDarkGradient(size, colorScheme, hash)
        DarkGradientEffect.DEEP_GLOW -> drawConsistentDeepGlowGradient(size, colorScheme, hash)
        DarkGradientEffect.SPOTLIGHT -> drawConsistentSpotlightGradient(size, colorScheme, hash)
        DarkGradientEffect.VIGNETTE -> drawConsistentVignetteGradient(size, colorScheme, hash)
        DarkGradientEffect.NOIR -> drawConsistentNoirGradient(size, colorScheme, hash)
        DarkGradientEffect.DARK_WAVES -> drawConsistentDarkWavesGradient(size, colorScheme, hash)
        DarkGradientEffect.SUBTLE_AURORA -> drawConsistentSubtleAuroraGradient(size, colorScheme, hash)
        DarkGradientEffect.MOOD -> drawConsistentMoodGradient(size, colorScheme, hash)
    }
}

/**
 * Generates a consistent light gradient based on a seed (URI or hex string)
 * Same seed = same gradient every time, including the effect type
 */
fun DrawScope.drawConsistentLightGradient(
    size: Size,
    colorScheme: ColorScheme,
    seed: String
) {
    val hash = generateHash(seed)
    val effectType = LightGradientEffect.values()[hash % LightGradientEffect.values().size]

    when (effectType) {
        LightGradientEffect.SMOOTH_LIGHT -> drawConsistentSmoothLightGradient(size, colorScheme, hash)
        LightGradientEffect.SOFT_GLOW -> drawConsistentSoftGlowGradient(size, colorScheme, hash)
        LightGradientEffect.SUNBEAM -> drawConsistentSunbeamGradient(size, colorScheme, hash)
        LightGradientEffect.VIGNETTE_LIGHT -> drawConsistentVignetteLightGradient(size, colorScheme, hash)
        LightGradientEffect.PASTEL -> drawConsistentPastelGradient(size, colorScheme, hash)
        LightGradientEffect.LIGHT_WAVES -> drawConsistentLightWavesGradient(size, colorScheme, hash)
        LightGradientEffect.SOFT_AURORA -> drawConsistentSoftAuroraGradient(size, colorScheme, hash)
        LightGradientEffect.FRESH -> drawConsistentFreshGradient(size, colorScheme, hash)
    }
}

// ==================== HELPER FUNCTIONS ====================
// ==================== HELPER FUNCTIONS ====================

private fun generateHash(input: String): Int {
    val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
    // Use absolute value to ensure non-negative
    return abs(((bytes[0].toInt() and 0xFF) shl 24) or
            ((bytes[1].toInt() and 0xFF) shl 16) or
            ((bytes[2].toInt() and 0xFF) shl 8) or
            (bytes[3].toInt() and 0xFF))
}

private fun consistentRandom(hash: Int, index: Int, max: Int): Int {
    // Ensure hash is non-negative and use absolute value of XOR result
    val positiveHash = abs(hash)
    val seed = positiveHash xor ((index * 0x9e3779b9).toInt())
    // Use absolute value and mod to ensure within bounds
    return abs(seed) % max
}

private fun consistentRandomFloat(hash: Int, index: Int, min: Float, max: Float): Float {
    val positiveHash = abs(hash)
    val seed = positiveHash xor ((index * 0x9e3779b9).toInt())
    val normalized = (abs(seed) % 10000) / 10000f
    return min + normalized * (max - min)
}

private fun consistentPickColor(hash: Int, index: Int, colors: List<Color>): Color {
    // Ensure colors list is not empty
    if (colors.isEmpty()) {
        return Color.Unspecified // or some default color
    }
    val idx = consistentRandom(hash, index, colors.size)
    return colors[idx]
}

private fun consistentAlpha(hash: Int, index: Int, range: ClosedFloatingPointRange<Float>): Float {
    return consistentRandomFloat(hash, index, range.start, range.endInclusive)
}


// ==================== CONSISTENT DARK GRADIENT IMPLEMENTATIONS ====================

private fun DrawScope.drawConsistentSmoothDarkGradient(
    size: Size,
    colorScheme: ColorScheme,
    hash: Int
) {
    val darkColors = listOf(
        colorScheme.primary.copy(red = colorScheme.primary.red * 0.3f, green = colorScheme.primary.green * 0.3f, blue = colorScheme.primary.blue * 0.3f),
        colorScheme.secondary.copy(red = colorScheme.secondary.red * 0.3f, green = colorScheme.secondary.green * 0.3f, blue = colorScheme.secondary.blue * 0.3f),
        colorScheme.tertiary.copy(red = colorScheme.tertiary.red * 0.3f, green = colorScheme.tertiary.green * 0.3f, blue = colorScheme.tertiary.blue * 0.3f),
        Color(0xFF0a0a0a),
        Color(0xFF1a1a1a),
        Color(0xFF0f0f0f),
        Color(0xFF050505)
    )

    val midColors = listOf(
        colorScheme.primary.copy(alpha = 0.3f),
        colorScheme.secondary.copy(alpha = 0.3f),
        colorScheme.tertiary.copy(alpha = 0.3f),
        Color(0xFF2a2a3a).copy(alpha = 0.3f),
        Color(0xFF3a3a4a).copy(alpha = 0.3f)
    )

    val darkColor = consistentPickColor(hash, 0, darkColors)
    val midColor = consistentPickColor(hash, 1, midColors)

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                darkColor.copy(alpha = consistentAlpha(hash, 2, 0.85f..0.95f)),
                midColor.copy(alpha = consistentAlpha(hash, 3, 0.4f..0.6f)),
                darkColor.copy(alpha = consistentAlpha(hash, 4, 0.85f..0.95f))
            ),
            startX = 0f,
            endX = size.width
        ),
        size = size
    )
}

private fun DrawScope.drawConsistentDeepGlowGradient(
    size: Size,
    colorScheme: ColorScheme,
    hash: Int
) {
    val glowColors = listOf(
        colorScheme.primary,
        colorScheme.secondary,
        colorScheme.tertiary,
        Color(0xFF6c5ce7),
        Color(0xFF00b894),
        Color(0xFFe17055)
    )

    val glowColor = consistentPickColor(hash, 0, glowColors)

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color(0xFF0a0a0a),
                Color(0xFF1a1a1a),
                Color(0xFF0a0a0a)
            )
        ),
        size = size
    )

    val glowWidth = size.width * consistentRandomFloat(hash, 1, 0.3f, 0.6f)
    val centerX = size.width / 2

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                glowColor.copy(alpha = consistentAlpha(hash, 2, 0.15f..0.25f)),
                glowColor.copy(alpha = consistentAlpha(hash, 3, 0.25f..0.35f)),
                glowColor.copy(alpha = consistentAlpha(hash, 4, 0.15f..0.25f)),
                Color.Transparent
            ),
            startX = centerX - glowWidth/2,
            endX = centerX + glowWidth/2
        ),
        size = size
    )

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                Color.White.copy(alpha = 0.05f),
                Color.Transparent
            ),
            startX = centerX - glowWidth/3,
            endX = centerX + glowWidth/3
        ),
        size = size
    )
}

private fun DrawScope.drawConsistentSpotlightGradient(
    size: Size,
    colorScheme: ColorScheme,
    hash: Int
) {
    val baseColors = listOf(
        Color(0xFF0a0a0a),
        Color(0xFF0f0f1a),
        Color(0xFF0a0a1a)
    )
    val baseColor = consistentPickColor(hash, 0, baseColors)

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                baseColor,
                baseColor.copy(red = baseColor.red + 0.05f, green = baseColor.green + 0.05f, blue = baseColor.blue + 0.05f),
                baseColor
            )
        ),
        size = size
    )

    val beamWidth = size.width * consistentRandomFloat(hash, 1, 0.2f, 0.4f)
    val beamX = size.width * consistentRandomFloat(hash, 2, 0.1f, 0.7f)

    val accentColors = listOf(
        colorScheme.primary,
        colorScheme.secondary,
        colorScheme.tertiary
    )
    val accentColor = consistentPickColor(hash, 3, accentColors)

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                accentColor.copy(alpha = consistentAlpha(hash, 4, 0.08f..0.15f)),
                accentColor.copy(alpha = consistentAlpha(hash, 5, 0.15f..0.25f)),
                accentColor.copy(alpha = consistentAlpha(hash, 6, 0.08f..0.15f)),
                Color.Transparent
            ),
            startX = beamX,
            endX = beamX + beamWidth
        ),
        size = size
    )
}

private fun DrawScope.drawConsistentVignetteGradient(
    size: Size,
    colorScheme: ColorScheme,
    hash: Int
) {
    val baseColors = listOf(
        Color(0xFF0a0a0a),
        Color(0xFF0d0d14),
        Color(0xFF08080d)
    )
    val baseColor = consistentPickColor(hash, 0, baseColors)

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                baseColor,
                Color(0xFF1a1a1a),
                baseColor
            )
        ),
        size = size
    )

    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.Transparent,
                Color.Transparent,
                Color.Black.copy(alpha = consistentAlpha(hash, 1, 0.3f..0.5f)),
                Color.Black.copy(alpha = consistentAlpha(hash, 2, 0.6f..0.8f))
            ),
            center = Offset(
                size.width * consistentRandomFloat(hash, 3, 0.3f, 0.7f),
                size.height * consistentRandomFloat(hash, 4, 0.3f, 0.7f)
            ),
            radius = size.maxDimension * 0.7f
        ),
        size = size
    )

    val accentColors = listOf(
        colorScheme.primary,
        colorScheme.secondary,
        colorScheme.tertiary
    )
    val accentColor = consistentPickColor(hash, 5, accentColors)

    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                accentColor.copy(alpha = consistentAlpha(hash, 6, 0.05f..0.1f)),
                Color.Transparent
            ),
            center = Offset(size.width * 0.5f, size.height * 0.5f),
            radius = size.maxDimension * 0.3f
        ),
        size = size
    )
}

private fun DrawScope.drawConsistentNoirGradient(
    size: Size,
    colorScheme: androidx.compose.material3.ColorScheme,
    hash: Int
) {
    val darkColors = listOf(
        Color(0xFF0a0a0a),
        Color(0xFF0d0d0d),
        Color(0xFF121212)
    )
    val darkGray = consistentPickColor(hash, 0, darkColors)

    val midColors = listOf(
        Color(0xFF1a1a1a),
        Color(0xFF222222),
        Color(0xFF2a2a2a)
    )
    val midGray = consistentPickColor(hash, 1, midColors)

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                darkGray,
                midGray,
                darkGray
            )
        ),
        size = size
    )

    val colorCasts = listOf(
        colorScheme.primary.copy(alpha = 0.05f),
        colorScheme.secondary.copy(alpha = 0.05f),
        colorScheme.tertiary.copy(alpha = 0.05f)
    )
    val colorCast = consistentPickColor(hash, 2, colorCasts)

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                colorCast,
                Color.Transparent
            ),
            startX = size.width * 0.3f,
            endX = size.width * 0.7f
        ),
        size = size
    )
}

private fun DrawScope.drawConsistentDarkWavesGradient(
    size: Size,
    colorScheme: androidx.compose.material3.ColorScheme,
    hash: Int
) {
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color(0xFF080808),
                Color(0xFF141414),
                Color(0xFF080808)
            )
        ),
        size = size
    )

    drawIntoCanvas { canvas ->
        val paint = android.graphics.Paint().apply {
            isAntiAlias = true
            style = android.graphics.Paint.Style.FILL
        }

        val waveColors = listOf(
            colorScheme.primary.copy(alpha = 0.08f),
            colorScheme.secondary.copy(alpha = 0.08f),
            colorScheme.tertiary.copy(alpha = 0.08f)
        )

        repeat(3) { layer ->
            val color = waveColors[consistentRandom(hash, layer, waveColors.size)]
            paint.color = color.toArgb()

            val path = Path().apply {
                val amplitude = size.height * consistentRandomFloat(hash, layer + 10, 0.02f, 0.06f)
                val frequency = consistentRandomFloat(hash, layer + 20, 1.5f, 3f)
                val phase = consistentRandomFloat(hash, layer + 30, 0f, 2f * Math.PI.toFloat())
                val verticalOffset = size.height * (0.2f + layer * 0.3f)

                moveTo(0f, verticalOffset)

                for (x in 0..size.width.toInt() step 2) {
                    val y = amplitude * sin(x / size.width * frequency * 2f * Math.PI.toFloat() + phase) + verticalOffset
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

private fun DrawScope.drawConsistentSubtleAuroraGradient(
    size: Size,
    colorScheme: androidx.compose.material3.ColorScheme,
    hash: Int
) {
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF0a0a12),
                Color(0xFF0f0f1a),
                Color(0xFF0a0a12)
            )
        ),
        size = size
    )

    val auroraColors = listOf(
        colorScheme.primary.copy(alpha = 0.06f),
        colorScheme.secondary.copy(alpha = 0.06f),
        colorScheme.tertiary.copy(alpha = 0.06f),
        Color(0xFF2d1b69).copy(alpha = 0.06f),
        Color(0xFF1b3a5c).copy(alpha = 0.06f)
    )

    repeat(2) { layer ->
        val color = consistentPickColor(hash, layer + 10, auroraColors)
        val bandHeight = size.height * consistentRandomFloat(hash, layer + 20, 0.15f, 0.25f)
        val yOffset = size.height * consistentRandomFloat(hash, layer + 30, 0.1f, 0.8f)

        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    color,
                    color.copy(alpha = color.alpha * 0.5f),
                    Color.Transparent
                ),
                startX = -size.width * 0.2f,
                endX = size.width * 1.2f
            ),
            topLeft = Offset(0f, yOffset - bandHeight/2),
            size = Size(size.width, bandHeight)
        )
    }
}

private fun DrawScope.drawConsistentMoodGradient(
    size: Size,
    colorScheme: androidx.compose.material3.ColorScheme,
    hash: Int
) {
    val moodColorSets = listOf(
        listOf(Color(0xFF0a0a0a), Color(0xFF1a0a2e), Color(0xFF0a0a0a)),
        listOf(Color(0xFF0a0a0a), Color(0xFF0a1a2e), Color(0xFF0a0a0a)),
        listOf(Color(0xFF0a0a0a), Color(0xFF2e1a0a), Color(0xFF0a0a0a)),
        listOf(Color(0xFF0a0a0a), Color(0xFF0a2e1a), Color(0xFF0a0a0a)),
        listOf(Color(0xFF0a0a0a), Color(0xFF1a0a0a), Color(0xFF0a0a0a))
    )
    val moodColors = moodColorSets[consistentRandom(hash, 0, moodColorSets.size)]

    drawRect(
        brush = Brush.horizontalGradient(
            colors = moodColors.map { it.copy(alpha = consistentAlpha(hash, 1, 0.7f..0.95f)) },
            startX = 0f,
            endX = size.width
        ),
        size = size
    )

    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.02f),
                Color.Transparent,
                Color.Black.copy(alpha = 0.1f)
            )
        ),
        size = size
    )
}

// ==================== CONSISTENT LIGHT GRADIENT IMPLEMENTATIONS ====================

private fun DrawScope.drawConsistentSmoothLightGradient(
    size: Size,
    colorScheme: androidx.compose.material3.ColorScheme,
    hash: Int
) {
    val lightColors = listOf(
        colorScheme.primary.copy(
            red = min(1f, colorScheme.primary.red * 1.5f),
            green = min(1f, colorScheme.primary.green * 1.5f),
            blue = min(1f, colorScheme.primary.blue * 1.5f)
        ),
        colorScheme.secondary.copy(
            red = min(1f, colorScheme.secondary.red * 1.5f),
            green = min(1f, colorScheme.secondary.green * 1.5f),
            blue = min(1f, colorScheme.secondary.blue * 1.5f)
        ),
        colorScheme.tertiary.copy(
            red = min(1f, colorScheme.tertiary.red * 1.5f),
            green = min(1f, colorScheme.tertiary.green * 1.5f),
            blue = min(1f, colorScheme.tertiary.blue * 1.5f)
        ),
        Color(0xFFf5f5f5),
        Color(0xFFfafafa),
        Color(0xFFf0f0f0),
        Color(0xFFe8e8e8),
        Color(0xFFe0e0e0),
        Color(0xFFf8f8ff)
    )

    val midColors = listOf(
        colorScheme.primary.copy(alpha = 0.12f, red = min(1f, colorScheme.primary.red * 0.8f)),
        colorScheme.secondary.copy(alpha = 0.12f, green = min(1f, colorScheme.secondary.green * 0.8f)),
        colorScheme.tertiary.copy(alpha = 0.12f, blue = min(1f, colorScheme.tertiary.blue * 0.8f)),
        Color(0xFFd5d5d5).copy(alpha = 0.12f),
        Color(0xFFe8e8e8).copy(alpha = 0.12f),
        Color(0xFFd0d0d0).copy(alpha = 0.12f),
        Color(0xFFc8c8c8).copy(alpha = 0.12f)
    )

    val lightColor = consistentPickColor(hash, 0, lightColors)
    val midColor = consistentPickColor(hash, 1, midColors)

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                lightColor.copy(alpha = consistentAlpha(hash, 2, 0.85f..0.95f)),
                midColor.copy(alpha = consistentAlpha(hash, 3, 0.25f..0.4f)),
                lightColor.copy(alpha = consistentAlpha(hash, 4, 0.85f..0.95f))
            ),
            startX = 0f,
            endX = size.width
        ),
        size = size
    )
}

private fun DrawScope.drawConsistentSoftGlowGradient(
    size: Size,
    colorScheme: androidx.compose.material3.ColorScheme,
    hash: Int
) {
    val glowColors = listOf(
        colorScheme.primary.copy(
            red = min(1f, colorScheme.primary.red * 1.3f),
            green = min(1f, colorScheme.primary.green * 1.3f),
            blue = min(1f, colorScheme.primary.blue * 1.3f)
        ),
        colorScheme.secondary.copy(
            red = min(1f, colorScheme.secondary.red * 1.3f),
            green = min(1f, colorScheme.secondary.green * 1.3f),
            blue = min(1f, colorScheme.secondary.blue * 1.3f)
        ),
        colorScheme.tertiary.copy(
            red = min(1f, colorScheme.tertiary.red * 1.3f),
            green = min(1f, colorScheme.tertiary.green * 1.3f),
            blue = min(1f, colorScheme.tertiary.blue * 1.3f)
        ),
        Color(0xFFd4b8e8),
        Color(0xFFe8d4b8),
        Color(0xFFd4e8b8),
        Color(0xFFf8d4b8),
        Color(0xFFd4f8e8),
        Color(0xFFf0e8d4),
        Color(0xFFd4e8f0),
        Color(0xFFf8e8d4)
    )

    val glowColor = consistentPickColor(hash, 0, glowColors)

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color(0xFFfafafa),
                Color(0xFFf5f5f5),
                Color(0xFFfafafa)
            )
        ),
        size = size
    )

    val glowWidth = size.width * consistentRandomFloat(hash, 1, 0.3f, 0.6f)
    val centerX = size.width / 2

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                glowColor.copy(alpha = consistentAlpha(hash, 2, 0.04f..0.08f)),
                glowColor.copy(alpha = consistentAlpha(hash, 3, 0.08f..0.12f)),
                glowColor.copy(alpha = consistentAlpha(hash, 4, 0.04f..0.08f)),
                Color.Transparent
            ),
            startX = centerX - glowWidth/2,
            endX = centerX + glowWidth/2
        ),
        size = size
    )

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                Color.White.copy(alpha = 0.3f),
                Color.Transparent
            ),
            startX = centerX - glowWidth/3,
            endX = centerX + glowWidth/3
        ),
        size = size
    )
}

private fun DrawScope.drawConsistentSunbeamGradient(
    size: Size,
    colorScheme: androidx.compose.material3.ColorScheme,
    hash: Int
) {
    val baseColors = listOf(
        Color(0xFFf8f8f8),
        Color(0xFFfaf5f0),
        Color(0xFFf5f5fa),
        Color(0xFFf0f8f8),
        Color(0xFFEADDEA),
        Color(0xFFf8f8f0),
        Color(0xFFf5f0f0),
        Color(0xFFf0f5f0)
    )
    val baseColor = consistentPickColor(hash, 0, baseColors)

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                baseColor,
                baseColor.copy(red = baseColor.red - 0.03f, green = baseColor.green - 0.03f, blue = baseColor.blue - 0.02f),
                baseColor
            )
        ),
        size = size
    )

    val beamWidth = size.width * consistentRandomFloat(hash, 1, 0.2f, 0.4f)
    val beamX = size.width * consistentRandomFloat(hash, 2, 0.1f, 0.7f)

    val accentColors = listOf(
        colorScheme.primary.copy(alpha = 0.08f, red = min(1f, colorScheme.primary.red * 1.2f)),
        colorScheme.secondary.copy(alpha = 0.08f, green = min(1f, colorScheme.secondary.green * 1.2f)),
        colorScheme.tertiary.copy(alpha = 0.08f, blue = min(1f, colorScheme.tertiary.blue * 1.2f)),
        Color(0xFFB9AB76).copy(alpha = 0.08f),
        Color(0xFFf8bbd0).copy(alpha = 0.08f),
        Color(0xFFc8e6c9).copy(alpha = 0.08f),
        Color(0xFFffe0b2).copy(alpha = 0.08f),
        Color(0xFFd1c4e9).copy(alpha = 0.08f),
        Color(0xFFf0f4c3).copy(alpha = 0.08f)
    )
    val accentColor = consistentPickColor(hash, 3, accentColors)

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                accentColor.copy(alpha = consistentAlpha(hash, 4, 0.03f..0.06f)),
                accentColor.copy(alpha = consistentAlpha(hash, 5, 0.06f..0.1f)),
                accentColor.copy(alpha = consistentAlpha(hash, 6, 0.03f..0.06f)),
                Color.Transparent
            ),
            startX = beamX,
            endX = beamX + beamWidth
        ),
        size = size
    )
}

private fun DrawScope.drawConsistentVignetteLightGradient(
    size: Size,
    colorScheme: androidx.compose.material3.ColorScheme,
    hash: Int
) {
    val baseColors = listOf(
        Color(0xFFf8f8f8),
        Color(0xFFfafafa),
        Color(0xFFf5f5f8),
        Color(0xFFf8f5f5),
        Color(0xFFf5f8f5),
        Color(0xFFf8f8f5),
        Color(0xFFf5f5f5)
    )
    val baseColor = consistentPickColor(hash, 0, baseColors)

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                baseColor,
                Color(0xFFeeeeee),
                baseColor
            )
        ),
        size = size
    )

    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.Transparent,
                Color.Transparent,
                Color.Black.copy(alpha = consistentAlpha(hash, 1, 0.02f..0.04f)),
                Color.Black.copy(alpha = consistentAlpha(hash, 2, 0.04f..0.06f))
            ),
            center = Offset(
                size.width * consistentRandomFloat(hash, 3, 0.3f, 0.7f),
                size.height * consistentRandomFloat(hash, 4, 0.3f, 0.7f)
            ),
            radius = size.maxDimension * 0.7f
        ),
        size = size
    )

    val accentColors = listOf(
        colorScheme.primary.copy(alpha = 0.03f),
        colorScheme.secondary.copy(alpha = 0.03f),
        colorScheme.tertiary.copy(alpha = 0.03f),
        Color(0xFFEAEAFA).copy(alpha = 0.03f),
        Color(0xFFEEDFDF).copy(alpha = 0.03f),
        Color(0xFFE3EFE3).copy(alpha = 0.03f)
    )
    val accentColor = consistentPickColor(hash, 5, accentColors)

    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                accentColor.copy(alpha = consistentAlpha(hash, 6, 0.015f..0.03f)),
                Color.Transparent
            ),
            center = Offset(size.width * 0.5f, size.height * 0.5f),
            radius = size.maxDimension * 0.3f
        ),
        size = size
    )
}

private fun DrawScope.drawConsistentPastelGradient(
    size: Size,
    colorScheme: androidx.compose.material3.ColorScheme,
    hash: Int
) {
    val pastelColorSets = listOf(
        listOf(Color(0xFFfdf0f0), Color(0xFFf5e8f0), Color(0xFFfdf0f0)),
        listOf(Color(0xFFf0fdf0), Color(0xFFe8f5e8), Color(0xFFf0fdf0)),
        listOf(Color(0xFFfdfaf0), Color(0xFFf5f0e8), Color(0xFFfdfaf0)),
        listOf(Color(0xFFfaf0fd), Color(0xFFf0e8f5), Color(0xFFfaf0fd)),
        listOf(Color(0xFFfdf0f8), Color(0xFFf5e8f0), Color(0xFFfdf0f8)),
        listOf(Color(0xFFf0fdf8), Color(0xFFe8f5f0), Color(0xFFf0fdf8)),
        listOf(Color(0xFFf8f8f8), Color(0xFFf0f0f0), Color(0xFFf8f8f8)),
        listOf(Color(0xFFfdf8f0), Color(0xFFf5f0e8), Color(0xFFfdf8f0)),
        listOf(Color(0xFFf8f0fd), Color(0xFFf0e8f5), Color(0xFFf8f0fd)),
        listOf(Color(0xFFf0fdfd), Color(0xFFe8f5f5), Color(0xFFf0fdfd))
    )
    val pastelColors = pastelColorSets[consistentRandom(hash, 0, pastelColorSets.size)]

    drawRect(
        brush = Brush.horizontalGradient(
            colors = pastelColors,
            startX = 0f,
            endX = size.width
        ),
        size = size
    )

    val accentColors = listOf(
        colorScheme.primary.copy(alpha = 0.03f),
        colorScheme.secondary.copy(alpha = 0.03f),
        colorScheme.tertiary.copy(alpha = 0.03f)
    )
    val accentColor = consistentPickColor(hash, 1, accentColors)

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                accentColor,
                Color.Transparent
            ),
            startX = size.width * 0.2f,
            endX = size.width * 0.8f
        ),
        size = size
    )
}

private fun DrawScope.drawConsistentLightWavesGradient(
    size: Size,
    colorScheme: androidx.compose.material3.ColorScheme,
    hash: Int
) {
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color(0xFFf8f8f8),
                Color(0xFFf0f0f0),
                Color(0xFFf8f8f8)
            )
        ),
        size = size
    )

    drawIntoCanvas { canvas ->
        val paint = android.graphics.Paint().apply {
            isAntiAlias = true
            style = android.graphics.Paint.Style.FILL
        }

        val waveColors = listOf(
            colorScheme.primary.copy(alpha = 0.04f),
            colorScheme.secondary.copy(alpha = 0.04f),
            colorScheme.tertiary.copy(alpha = 0.04f)
        )

        repeat(3) { layer ->
            val color = waveColors[consistentRandom(hash, layer, waveColors.size)]
            paint.color = color.toArgb()

            val path = Path().apply {
                val amplitude = size.height * consistentRandomFloat(hash, layer + 10, 0.015f, 0.04f)
                val frequency = consistentRandomFloat(hash, layer + 20, 1.5f, 3f)
                val phase = consistentRandomFloat(hash, layer + 30, 0f, 2f * Math.PI.toFloat())
                val verticalOffset = size.height * (0.2f + layer * 0.3f)

                moveTo(0f, verticalOffset)

                for (x in 0..size.width.toInt() step 2) {
                    val y = amplitude * sin(x / size.width * frequency * 2f * Math.PI.toFloat() + phase) + verticalOffset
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

private fun DrawScope.drawConsistentSoftAuroraGradient(
    size: Size,
    colorScheme: androidx.compose.material3.ColorScheme,
    hash: Int
) {
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFFf5f5f8),
                Color(0xFFf0f0f5),
                Color(0xFFf5f5f8)
            )
        ),
        size = size
    )

    val auroraColors = listOf(
        colorScheme.primary.copy(alpha = 0.03f),
        colorScheme.secondary.copy(alpha = 0.03f),
        colorScheme.tertiary.copy(alpha = 0.03f),
        Color(0xFFd4b8e8).copy(alpha = 0.03f),
        Color(0xFFb8d4e8).copy(alpha = 0.03f)
    )

    repeat(3) { layer ->
        val color = consistentPickColor(hash, layer + 10, auroraColors)
        val bandHeight = size.height * consistentRandomFloat(hash, layer + 20, 0.15f, 0.25f)
        val yOffset = size.height * consistentRandomFloat(hash, layer + 30, 0.1f, 0.8f)

        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    color,
                    color.copy(alpha = color.alpha * 0.5f),
                    Color.Transparent
                ),
                startX = -size.width * 0.2f,
                endX = size.width * 1.2f
            ),
            topLeft = Offset(0f, yOffset - bandHeight/2),
            size = Size(size.width, bandHeight)
        )
    }
}

private fun DrawScope.drawConsistentFreshGradient(
    size: Size,
    colorScheme: androidx.compose.material3.ColorScheme,
    hash: Int
) {
    val freshColorSets = listOf(
        listOf(Color(0xFFf8f8f8), Color(0xFFe8f0f8), Color(0xFFf8f8f8)),
        listOf(Color(0xFFf8f8f8), Color(0xFFf0f8e8), Color(0xFFf8f8f8)),
        listOf(Color(0xFFf8f8f8), Color(0xFFf8e8f0), Color(0xFFf8f8f8)),
        listOf(Color(0xFFf8f8f8), Color(0xFFf0f0f8), Color(0xFFf8f8f8)),
        listOf(Color(0xFFf8f8f8), Color(0xFFf8f0e8), Color(0xFFf8f8f8))
    )
    val freshColors = freshColorSets[consistentRandom(hash, 0, freshColorSets.size)]

    drawRect(
        brush = Brush.horizontalGradient(
            colors = freshColors.map { it.copy(alpha = consistentAlpha(hash, 1, 0.7f..0.95f)) },
            startX = 0f,
            endX = size.width
        ),
        size = size
    )

    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.3f),
                Color.Transparent,
                Color.Black.copy(alpha = 0.03f)
            )
        ),
        size = size
    )

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                Color.White.copy(alpha = 0.2f),
                Color.Transparent
            ),
            startX = size.width * 0.3f,
            endX = size.width * 0.7f
        ),
        size = size
    )
}










// ==================== DARK GRADIENT GENERATOR ====================

/**
 * Generates only dark gradients with pattern: dark → lighter → dark
 * Perfect for dark mode UIs with content on top
 */
fun DrawScope.drawDarkGradient(
    size: Size,
    colorScheme: androidx.compose.material3.ColorScheme,
    effectType: DarkGradientEffect = DarkGradientEffect.values().random()
) {
    when (effectType) {
        DarkGradientEffect.SMOOTH_DARK -> drawSmoothDarkGradient(size, colorScheme)
        DarkGradientEffect.DEEP_GLOW -> drawDeepGlowGradient(size, colorScheme)
        DarkGradientEffect.SPOTLIGHT -> drawSpotlightGradient(size, colorScheme)
        DarkGradientEffect.VIGNETTE -> drawVignetteGradient(size, colorScheme)
        DarkGradientEffect.NOIR -> drawNoirGradient(size, colorScheme)
        DarkGradientEffect.DARK_WAVES -> drawDarkWavesGradient(size, colorScheme)
        DarkGradientEffect.SUBTLE_AURORA -> drawSubtleAuroraGradient(size, colorScheme)
        DarkGradientEffect.MOOD -> drawMoodGradient(size, colorScheme)
    }
}

// 1. Smooth Dark Gradient (dark → lighter → dark)
private fun DrawScope.drawSmoothDarkGradient(
    size: Size,
    colorScheme: androidx.compose.material3.ColorScheme
) {
    val random = Random(System.currentTimeMillis())

    val darkColors = listOf(
        colorScheme.primary.copy(red = colorScheme.primary.red * 0.3f, green = colorScheme.primary.green * 0.3f, blue = colorScheme.primary.blue * 0.3f),
        colorScheme.secondary.copy(red = colorScheme.secondary.red * 0.3f, green = colorScheme.secondary.green * 0.3f, blue = colorScheme.secondary.blue * 0.3f),
        colorScheme.tertiary.copy(red = colorScheme.tertiary.red * 0.3f, green = colorScheme.tertiary.green * 0.3f, blue = colorScheme.tertiary.blue * 0.3f),
        Color(0xFF0a0a0a),
        Color(0xFF1a1a1a),
        Color(0xFF0f0f0f),
        Color(0xFF050505)
    )

    val midColors = listOf(
        colorScheme.primary.copy(alpha = 0.3f),
        colorScheme.secondary.copy(alpha = 0.3f),
        colorScheme.tertiary.copy(alpha = 0.3f),
        Color(0xFF2a2a3a).copy(alpha = 0.3f),
        Color(0xFF3a3a4a).copy(alpha = 0.3f)
    )

    val darkColor = darkColors.random()
    val midColor = midColors.random()

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                darkColor.copy(alpha = randomAlpha(0.85f..0.95f)),
                midColor.copy(alpha = randomAlpha(0.4f..0.6f)),
                darkColor.copy(alpha = randomAlpha(0.85f..0.95f))
            ),
            startX = 0f,
            endX = size.width
        ),
        size = size
    )
}

// 2. Deep Glow (dark → glowing center → dark)
private fun DrawScope.drawDeepGlowGradient(
    size: Size,
    colorScheme: androidx.compose.material3.ColorScheme
) {
    val random = Random(System.currentTimeMillis())

    val glowColors = listOf(
        colorScheme.primary,
        colorScheme.secondary,
        colorScheme.tertiary,
        Color(0xFF6c5ce7),
        Color(0xFF00b894),
        Color(0xFFe17055)
    )

    val glowColor = glowColors.random()

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color(0xFF0a0a0a),
                Color(0xFF1a1a1a),
                Color(0xFF0a0a0a)
            )
        ),
        size = size
    )

    val glowWidth = size.width * random.nextFloat(0.3f, 0.6f)
    val centerX = size.width / 2

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                glowColor.copy(alpha = randomAlpha(0.15f..0.25f)),
                glowColor.copy(alpha = randomAlpha(0.25f..0.35f)),
                glowColor.copy(alpha = randomAlpha(0.15f..0.25f)),
                Color.Transparent
            ),
            startX = centerX - glowWidth/2,
            endX = centerX + glowWidth/2
        ),
        size = size
    )

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                Color.White.copy(alpha = 0.05f),
                Color.Transparent
            ),
            startX = centerX - glowWidth/3,
            endX = centerX + glowWidth/3
        ),
        size = size
    )
}

// 3. Spotlight Effect
private fun DrawScope.drawSpotlightGradient(
    size: Size,
    colorScheme: androidx.compose.material3.ColorScheme
) {
    val random = Random(System.currentTimeMillis())

    val baseColor = listOf(
        Color(0xFF0a0a0a),
        Color(0xFF0f0f1a),
        Color(0xFF0a0a1a)
    ).random()

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                baseColor,
                baseColor.copy(red = baseColor.red + 0.05f, green = baseColor.green + 0.05f, blue = baseColor.blue + 0.05f),
                baseColor
            )
        ),
        size = size
    )

    val beamWidth = size.width * random.nextFloat(0.2f, 0.4f)
    val beamX = size.width * random.nextFloat(0.1f, 0.7f)

    val accentColor = listOf(
        colorScheme.primary,
        colorScheme.secondary,
        colorScheme.tertiary
    ).random()

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                accentColor.copy(alpha = randomAlpha(0.08f..0.15f)),
                accentColor.copy(alpha = randomAlpha(0.15f..0.25f)),
                accentColor.copy(alpha = randomAlpha(0.08f..0.15f)),
                Color.Transparent
            ),
            startX = beamX,
            endX = beamX + beamWidth
        ),
        size = size
    )
}

// 4. Vignette Dark Gradient
private fun DrawScope.drawVignetteGradient(
    size: Size,
    colorScheme: androidx.compose.material3.ColorScheme
) {
    val random = Random(System.currentTimeMillis())

    val baseColor = listOf(
        Color(0xFF0a0a0a),
        Color(0xFF0d0d14),
        Color(0xFF08080d)
    ).random()

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                baseColor,
                Color(0xFF1a1a1a),
                baseColor
            )
        ),
        size = size
    )

    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.Transparent,
                Color.Transparent,
                Color.Black.copy(alpha = randomAlpha(0.3f..0.5f)),
                Color.Black.copy(alpha = randomAlpha(0.6f..0.8f))
            ),
            center = Offset(
                size.width * random.nextFloat(0.3f, 0.7f),
                size.height * random.nextFloat(0.3f, 0.7f)
            ),
            radius = size.maxDimension * 0.7f
        ),
        size = size
    )

    val accentColor = listOf(
        colorScheme.primary,
        colorScheme.secondary,
        colorScheme.tertiary
    ).random()

    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                accentColor.copy(alpha = randomAlpha(0.05f..0.1f)),
                Color.Transparent
            ),
            center = Offset(size.width * 0.5f, size.height * 0.5f),
            radius = size.maxDimension * 0.3f
        ),
        size = size
    )
}

// 5. Noir Style
private fun DrawScope.drawNoirGradient(
    size: Size,
    colorScheme: androidx.compose.material3.ColorScheme
) {
    val random = Random(System.currentTimeMillis())

    val darkGray = listOf(
        Color(0xFF0a0a0a),
        Color(0xFF0d0d0d),
        Color(0xFF121212)
    ).random()

    val midGray = listOf(
        Color(0xFF1a1a1a),
        Color(0xFF222222),
        Color(0xFF2a2a2a)
    ).random()

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                darkGray,
                midGray,
                darkGray
            )
        ),
        size = size
    )

    val colorCast = listOf(
        colorScheme.primary.copy(alpha = 0.05f),
        colorScheme.secondary.copy(alpha = 0.05f),
        colorScheme.tertiary.copy(alpha = 0.05f)
    ).random()

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                colorCast,
                Color.Transparent
            ),
            startX = size.width * 0.3f,
            endX = size.width * 0.7f
        ),
        size = size
    )
}

// 6. Dark Waves
private fun DrawScope.drawDarkWavesGradient(
    size: Size,
    colorScheme: androidx.compose.material3.ColorScheme
) {
    val random = Random(System.currentTimeMillis())

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color(0xFF080808),
                Color(0xFF141414),
                Color(0xFF080808)
            )
        ),
        size = size
    )

    drawIntoCanvas { canvas ->
        val paint = android.graphics.Paint().apply {
            isAntiAlias = true
            style = android.graphics.Paint.Style.FILL
        }

        val waveColors = listOf(
            colorScheme.primary.copy(alpha = 0.08f),
            colorScheme.secondary.copy(alpha = 0.08f),
            colorScheme.tertiary.copy(alpha = 0.08f)
        )

        repeat(3) { layer ->
            val color = waveColors[layer % waveColors.size]
            paint.color = color.toArgb()

            val path = Path().apply {
                val amplitude = size.height * random.nextFloat(0.02f, 0.06f)
                val frequency = random.nextFloat(1.5f, 3f)
                val phase = random.nextFloat() * 2f * Math.PI.toFloat()
                val verticalOffset = size.height * (0.2f + layer * 0.3f)

                moveTo(0f, verticalOffset)

                for (x in 0..size.width.toInt() step 2) {
                    val y = amplitude * sin(x / size.width * frequency * 2f * Math.PI.toFloat() + phase) + verticalOffset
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

// 7. Subtle Aurora (dark version)
private fun DrawScope.drawSubtleAuroraGradient(
    size: Size,
    colorScheme: androidx.compose.material3.ColorScheme
) {
    val random = Random(System.currentTimeMillis())

    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF0a0a12),
                Color(0xFF0f0f1a),
                Color(0xFF0a0a12)
            )
        ),
        size = size
    )

    val auroraColors = listOf(
        colorScheme.primary.copy(alpha = 0.06f),
        colorScheme.secondary.copy(alpha = 0.06f),
        colorScheme.tertiary.copy(alpha = 0.06f),
        Color(0xFF2d1b69).copy(alpha = 0.06f),
        Color(0xFF1b3a5c).copy(alpha = 0.06f)
    )

    repeat(2) {
        val color = auroraColors.random()
        val bandHeight = size.height * random.nextFloat(0.15f, 0.25f)
        val yOffset = size.height * random.nextFloat(0.1f, 0.8f)

        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    color,
                    color.copy(alpha = color.alpha * 0.5f),
                    Color.Transparent
                ),
                startX = -size.width * 0.2f,
                endX = size.width * 1.2f
            ),
            topLeft = Offset(0f, yOffset - bandHeight/2),
            size = Size(size.width, bandHeight)
        )
    }
}

// 8. Moody Gradient
private fun DrawScope.drawMoodGradient(
    size: Size,
    colorScheme: androidx.compose.material3.ColorScheme
) {
    val random = Random(System.currentTimeMillis())

    val moodColors = listOf(
        listOf(Color(0xFF0a0a0a), Color(0xFF1a0a2e), Color(0xFF0a0a0a)),
        listOf(Color(0xFF0a0a0a), Color(0xFF0a1a2e), Color(0xFF0a0a0a)),
        listOf(Color(0xFF0a0a0a), Color(0xFF2e1a0a), Color(0xFF0a0a0a)),
        listOf(Color(0xFF0a0a0a), Color(0xFF0a2e1a), Color(0xFF0a0a0a)),
        listOf(Color(0xFF0a0a0a), Color(0xFF1a0a0a), Color(0xFF0a0a0a))
    ).random()

    drawRect(
        brush = Brush.horizontalGradient(
            colors = moodColors.map { it.copy(alpha = randomAlpha(0.7f..0.95f)) },
            startX = 0f,
            endX = size.width
        ),
        size = size
    )

    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.02f),
                Color.Transparent,
                Color.Black.copy(alpha = 0.1f)
            )
        ),
        size = size
    )
}

enum class DarkGradientEffect {
    SMOOTH_DARK,
    DEEP_GLOW,
    SPOTLIGHT,
    VIGNETTE,
    NOIR,
    DARK_WAVES,
    SUBTLE_AURORA,
    MOOD
}

// ==================== LIGHT GRADIENT GENERATOR ====================

/**
 * Generates only light gradients with pattern: light → darker → light
 * Perfect for light mode UIs with content on top
 */
fun DrawScope.drawLightGradient(
    size: Size,
    colorScheme: androidx.compose.material3.ColorScheme,
    effectType: LightGradientEffect = LightGradientEffect.values().random()
) {
    when (effectType) {
        LightGradientEffect.SMOOTH_LIGHT -> drawSmoothLightGradient(size, colorScheme)
        LightGradientEffect.SOFT_GLOW -> drawSoftGlowGradient(size, colorScheme)
        LightGradientEffect.SUNBEAM -> drawSunbeamGradient(size, colorScheme)
        LightGradientEffect.VIGNETTE_LIGHT -> drawVignetteLightGradient(size, colorScheme)
        LightGradientEffect.PASTEL -> drawPastelGradient(size, colorScheme)
        LightGradientEffect.LIGHT_WAVES -> drawLightWavesGradient(size, colorScheme)
        LightGradientEffect.SOFT_AURORA -> drawSoftAuroraGradient(size, colorScheme)
        LightGradientEffect.FRESH -> drawFreshGradient(size, colorScheme)
    }
}
// 1. Smooth Light Gradient (light → darker → light)
private fun DrawScope.drawSmoothLightGradient(
    size: Size,
    colorScheme: androidx.compose.material3.ColorScheme
) {
    val random = Random(System.currentTimeMillis())

    // Light colors only - NO sea blue or poor contrast colors
    val lightColors = listOf(
        colorScheme.primary.copy(
            red = min(1f, colorScheme.primary.red * 1.5f),
            green = min(1f, colorScheme.primary.green * 1.5f),
            blue = min(1f, colorScheme.primary.blue * 1.5f)
        ),
        colorScheme.secondary.copy(
            red = min(1f, colorScheme.secondary.red * 1.5f),
            green = min(1f, colorScheme.secondary.green * 1.5f),
            blue = min(1f, colorScheme.secondary.blue * 1.5f)
        ),
        colorScheme.tertiary.copy(
            red = min(1f, colorScheme.tertiary.red * 1.5f),
            green = min(1f, colorScheme.tertiary.green * 1.5f),
            blue = min(1f, colorScheme.tertiary.blue * 1.5f)
        ),
        Color(0xFFf5f5f5),  // White
        Color(0xFFfafafa),  // White
        Color(0xFFf0f0f0),  // Light gray
        Color(0xFFe8e8e8),  // Light gray
        Color(0xFFe0e0e0),  // Light gray
        Color(0xFFf8f8ff)   // Very light blue-white
    )

    // Slightly darker accent colors - NO sea blue
    val midColors = listOf(
        colorScheme.primary.copy(alpha = 0.12f, red = min(1f, colorScheme.primary.red * 0.8f)),
        colorScheme.secondary.copy(alpha = 0.12f, green = min(1f, colorScheme.secondary.green * 0.8f)),
        colorScheme.tertiary.copy(alpha = 0.12f, blue = min(1f, colorScheme.tertiary.blue * 0.8f)),
        Color(0xFFd5d5d5).copy(alpha = 0.12f),  // Light gray
        Color(0xFFe8e8e8).copy(alpha = 0.12f),  // Light gray
        Color(0xFFd0d0d0).copy(alpha = 0.12f),  // Light gray
        Color(0xFFc8c8c8).copy(alpha = 0.12f)   // Light gray
    )

    val lightColor = lightColors.random()
    val midColor = midColors.random()

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                lightColor.copy(alpha = randomAlpha(0.85f..0.95f)),
                midColor.copy(alpha = randomAlpha(0.25f..0.4f)),
                lightColor.copy(alpha = randomAlpha(0.85f..0.95f))
            ),
            startX = 0f,
            endX = size.width
        ),
        size = size
    )
}

// 2. Soft Glow (light → glowing center → light)
private fun DrawScope.drawSoftGlowGradient(
    size: Size,
    colorScheme: androidx.compose.material3.ColorScheme
) {
    val random = Random(System.currentTimeMillis())

    // Pastel glow colors - NO sea blue or poor contrast colors
    val glowColors = listOf(
        colorScheme.primary.copy(
            red = min(1f, colorScheme.primary.red * 1.3f),
            green = min(1f, colorScheme.primary.green * 1.3f),
            blue = min(1f, colorScheme.primary.blue * 1.3f)
        ),
        colorScheme.secondary.copy(
            red = min(1f, colorScheme.secondary.red * 1.3f),
            green = min(1f, colorScheme.secondary.green * 1.3f),
            blue = min(1f, colorScheme.secondary.blue * 1.3f)
        ),
        colorScheme.tertiary.copy(
            red = min(1f, colorScheme.tertiary.red * 1.3f),
            green = min(1f, colorScheme.tertiary.green * 1.3f),
            blue = min(1f, colorScheme.tertiary.blue * 1.3f)
        ),
        Color(0xFFd4b8e8),  // Light purple - good contrast
        Color(0xFFe8d4b8),  // Light peach - good contrast
        Color(0xFFd4e8b8),  // Light green - good contrast
        Color(0xFFf8d4b8),  // Light orange - good contrast
        Color(0xFFd4f8e8),  // Light mint - good contrast
        Color(0xFFf0e8d4),  // Light beige - good contrast
        Color(0xFFd4e8f0),  // Light sky - good contrast
        Color(0xFFf8e8d4)   // Light cream - good contrast
    )

    val glowColor = glowColors.random()

    // Lighter background
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color(0xFFfafafa),
                Color(0xFFf5f5f5),
                Color(0xFFfafafa)
            )
        ),
        size = size
    )

    val glowWidth = size.width * random.nextFloat(0.3f, 0.6f)
    val centerX = size.width / 2

    // Very subtle glow - low alpha
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                glowColor.copy(alpha = randomAlpha(0.04f..0.08f)),
                glowColor.copy(alpha = randomAlpha(0.08f..0.12f)),
                glowColor.copy(alpha = randomAlpha(0.04f..0.08f)),
                Color.Transparent
            ),
            startX = centerX - glowWidth/2,
            endX = centerX + glowWidth/2
        ),
        size = size
    )

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                Color.White.copy(alpha = 0.3f),
                Color.Transparent
            ),
            startX = centerX - glowWidth/3,
            endX = centerX + glowWidth/3
        ),
        size = size
    )
}

// 3. Sunbeam Effect
private fun DrawScope.drawSunbeamGradient(
    size: Size,
    colorScheme: androidx.compose.material3.ColorScheme
) {
    val random = Random(System.currentTimeMillis())

    // Light bases only -
    val baseColor = listOf(
        Color(0xFFf8f8f8),  // White
        Color(0xFFfaf5f0),  // Warm white
        Color(0xFFf5f5fa),  // Cool white
        Color(0xFFf0f8f8),  // Light cyan
        Color(0xFFEADDEA),  // Light magenta
        Color(0xFFf8f8f0),  // Light yellow
        Color(0xFFf5f0f0),  // Light rose
        Color(0xFFf0f5f0)   // Light sage
    ).random()

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                baseColor,
                baseColor.copy(red = baseColor.red - 0.03f, green = baseColor.green - 0.03f, blue = baseColor.blue - 0.02f),
                baseColor
            )
        ),
        size = size
    )

    val beamWidth = size.width * random.nextFloat(0.2f, 0.4f)
    val beamX = size.width * random.nextFloat(0.1f, 0.7f)

    // Light accent colors - N
    val accentColor = listOf(
        colorScheme.primary.copy(alpha = 0.08f, red = min(1f, colorScheme.primary.red * 1.2f)),
        colorScheme.secondary.copy(alpha = 0.08f, green = min(1f, colorScheme.secondary.green * 1.2f)),
        colorScheme.tertiary.copy(alpha = 0.08f, blue = min(1f, colorScheme.tertiary.blue * 1.2f)),
        Color(0xFFB9AB76).copy(alpha = 0.08f),  // Light yellow - good contrast
        Color(0xFFf8bbd0).copy(alpha = 0.08f),  // Light pink - good contrast
        Color(0xFFc8e6c9).copy(alpha = 0.08f),  // Light green - good contrast
        Color(0xFFffe0b2).copy(alpha = 0.08f),  // Light orange - good contrast
        Color(0xFFd1c4e9).copy(alpha = 0.08f),  // Light purple - good contrast
        Color(0xFFf0f4c3).copy(alpha = 0.08f)   // Light lime - good contrast
    ).random()

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                accentColor.copy(alpha = randomAlpha(0.03f..0.06f)),
                accentColor.copy(alpha = randomAlpha(0.06f..0.1f)),
                accentColor.copy(alpha = randomAlpha(0.03f..0.06f)),
                Color.Transparent
            ),
            startX = beamX,
            endX = beamX + beamWidth
        ),
        size = size
    )
}

// 4. Vignette Light Gradient
private fun DrawScope.drawVignetteLightGradient(
    size: Size,
    colorScheme: androidx.compose.material3.ColorScheme
) {
    val random = Random(System.currentTimeMillis())

    // Light base colors only - NO sea blue
    val baseColor = listOf(
        Color(0xFFf8f8f8),  // White
        Color(0xFFfafafa),  // White
        Color(0xFFf5f5f8),  // Cool white
        Color(0xFFf8f5f5),  // Warm white
        Color(0xFFf5f8f5),  // Green-white
        Color(0xFFf8f8f5),  // Yellow-white
        Color(0xFFf5f5f5)   // Gray-white
    ).random()

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                baseColor,
                Color(0xFFeeeeee),  // Very light gray
                baseColor
            )
        ),
        size = size
    )

    // Very subtle vignette
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.Transparent,
                Color.Transparent,
                Color.Black.copy(alpha = randomAlpha(0.02f..0.04f)),
                Color.Black.copy(alpha = randomAlpha(0.04f..0.06f))
            ),
            center = Offset(
                size.width * random.nextFloat(0.3f, 0.7f),
                size.height * random.nextFloat(0.3f, 0.7f)
            ),
            radius = size.maxDimension * 0.7f
        ),
        size = size
    )

    // Light accent in center - NO sea blue
    val accentColor = listOf(
        colorScheme.primary.copy(alpha = 0.03f),
        colorScheme.secondary.copy(alpha = 0.03f),
        colorScheme.tertiary.copy(alpha = 0.03f),
        Color(0xFFEAEAFA).copy(alpha = 0.03f),  // Light cool
        Color(0xFFEEDFDF).copy(alpha = 0.03f),  // Light warm
        Color(0xFFE3EFE3).copy(alpha = 0.03f)   // Light neutral
    ).random()

    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                accentColor.copy(alpha = randomAlpha(0.015f..0.03f)),
                Color.Transparent
            ),
            center = Offset(size.width * 0.5f, size.height * 0.5f),
            radius = size.maxDimension * 0.3f
        ),
        size = size
    )
}

// 5. Pastel Gradient
private fun DrawScope.drawPastelGradient(
    size: Size,
    colorScheme: androidx.compose.material3.ColorScheme
) {
    val random = Random(System.currentTimeMillis())

    // Pure pastel colors - NO sea blue or poor contrast colors
    val pastelColors = listOf(
        listOf(Color(0xFFfdf0f0), Color(0xFFf5e8f0), Color(0xFFfdf0f0)),  // Pink pastel
        listOf(Color(0xFFf0fdf0), Color(0xFFe8f5e8), Color(0xFFf0fdf0)),  // Green pastel
        listOf(Color(0xFFfdfaf0), Color(0xFFf5f0e8), Color(0xFFfdfaf0)),  // Peach pastel
        listOf(Color(0xFFfaf0fd), Color(0xFFf0e8f5), Color(0xFFfaf0fd)),  // Lavender pastel
        listOf(Color(0xFFfdf0f8), Color(0xFFf5e8f0), Color(0xFFfdf0f8)),  // Rose pastel
        listOf(Color(0xFFf0fdf8), Color(0xFFe8f5f0), Color(0xFFf0fdf8)),  // Mint pastel
        listOf(Color(0xFFf8f8f8), Color(0xFFf0f0f0), Color(0xFFf8f8f8)),  // Gray pastel
        listOf(Color(0xFFfdf8f0), Color(0xFFf5f0e8), Color(0xFFfdf8f0)),  // Cream pastel
        listOf(Color(0xFFf8f0fd), Color(0xFFf0e8f5), Color(0xFFf8f0fd)),  // Lilac pastel
        listOf(Color(0xFFf0fdfd), Color(0xFFe8f5f5), Color(0xFFf0fdfd))   // Ice pastel
    ).random()

    drawRect(
        brush = Brush.horizontalGradient(
            colors = pastelColors,
            startX = 0f,
            endX = size.width
        ),
        size = size
    )

    // Very subtle accent
    val accentColor = listOf(
        colorScheme.primary.copy(alpha = 0.03f),
        colorScheme.secondary.copy(alpha = 0.03f),
        colorScheme.tertiary.copy(alpha = 0.03f)
    ).random()

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                accentColor,
                Color.Transparent
            ),
            startX = size.width * 0.2f,
            endX = size.width * 0.8f
        ),
        size = size
    )
}
// 6. Light Waves
private fun DrawScope.drawLightWavesGradient(
    size: Size,
    colorScheme: androidx.compose.material3.ColorScheme
) {
    val random = Random(System.currentTimeMillis())

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color(0xFFf8f8f8),
                Color(0xFFf0f0f0),
                Color(0xFFf8f8f8)
            )
        ),
        size = size
    )

    drawIntoCanvas { canvas ->
        val paint = android.graphics.Paint().apply {
            isAntiAlias = true
            style = android.graphics.Paint.Style.FILL
        }

        val waveColors = listOf(
            colorScheme.primary.copy(alpha = 0.04f),
            colorScheme.secondary.copy(alpha = 0.04f),
            colorScheme.tertiary.copy(alpha = 0.04f)
        )

        repeat(3) { layer ->
            val color = waveColors[layer % waveColors.size]
            paint.color = color.toArgb()

            val path = Path().apply {
                val amplitude = size.height * random.nextFloat(0.015f, 0.04f)
                val frequency = random.nextFloat(1.5f, 3f)
                val phase = random.nextFloat() * 2f * Math.PI.toFloat()
                val verticalOffset = size.height * (0.2f + layer * 0.3f)

                moveTo(0f, verticalOffset)

                for (x in 0..size.width.toInt() step 2) {
                    val y = amplitude * sin(x / size.width * frequency * 2f * Math.PI.toFloat() + phase) + verticalOffset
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

// 7. Soft Aurora (light version)
private fun DrawScope.drawSoftAuroraGradient(
    size: Size,
    colorScheme: androidx.compose.material3.ColorScheme
) {
    val random = Random(System.currentTimeMillis())

    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFFf5f5f8),
                Color(0xFFf0f0f5),
                Color(0xFFf5f5f8)
            )
        ),
        size = size
    )

    val auroraColors = listOf(
        colorScheme.primary.copy(alpha = 0.03f),
        colorScheme.secondary.copy(alpha = 0.03f),
        colorScheme.tertiary.copy(alpha = 0.03f),
        Color(0xFFd4b8e8).copy(alpha = 0.03f),
        Color(0xFFb8d4e8).copy(alpha = 0.03f)
    )

    repeat(3) {
        val color = auroraColors.random()
        val bandHeight = size.height * random.nextFloat(0.15f, 0.25f)
        val yOffset = size.height * random.nextFloat(0.1f, 0.8f)

        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    color,
                    color.copy(alpha = color.alpha * 0.5f),
                    Color.Transparent
                ),
                startX = -size.width * 0.2f,
                endX = size.width * 1.2f
            ),
            topLeft = Offset(0f, yOffset - bandHeight/2),
            size = Size(size.width, bandHeight)
        )
    }
}

// 8. Fresh Gradient
private fun DrawScope.drawFreshGradient(
    size: Size,
    colorScheme: androidx.compose.material3.ColorScheme
) {
    val random = Random(System.currentTimeMillis())

    val freshColors = listOf(
        listOf(Color(0xFFf8f8f8), Color(0xFFe8f0f8), Color(0xFFf8f8f8)),
        listOf(Color(0xFFf8f8f8), Color(0xFFf0f8e8), Color(0xFFf8f8f8)),
        listOf(Color(0xFFf8f8f8), Color(0xFFf8e8f0), Color(0xFFf8f8f8)),
        listOf(Color(0xFFf8f8f8), Color(0xFFf0f0f8), Color(0xFFf8f8f8)),
        listOf(Color(0xFFf8f8f8), Color(0xFFf8f0e8), Color(0xFFf8f8f8))
    ).random()

    drawRect(
        brush = Brush.horizontalGradient(
            colors = freshColors.map { it.copy(alpha = randomAlpha(0.7f..0.95f)) },
            startX = 0f,
            endX = size.width
        ),
        size = size
    )

    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.3f),
                Color.Transparent,
                Color.Black.copy(alpha = 0.03f)
            )
        ),
        size = size
    )

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                Color.White.copy(alpha = 0.2f),
                Color.Transparent
            ),
            startX = size.width * 0.3f,
            endX = size.width * 0.7f
        ),
        size = size
    )
}

enum class LightGradientEffect {
    SMOOTH_LIGHT,
    SOFT_GLOW,
    SUNBEAM,
    VIGNETTE_LIGHT,
    PASTEL,
    LIGHT_WAVES,
    SOFT_AURORA,
    FRESH
}

// ==================== HELPER FUNCTIONS ====================

private fun randomAlpha(range: ClosedFloatingPointRange<Float>): Float {
    return Random.nextFloat() * (range.endInclusive - range.start) + range.start
}

private fun Random.nextFloat(from: Float, to: Float): Float {
    return nextFloat() * (to - from) + from
}


// ==================== COMPOSABLE USAGE ====================
