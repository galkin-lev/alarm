package mob.alarm.solupp.core.ui.theme.model


import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable
import mob.alarm.solupp_test.core.ui.theme.model.ThemeColors

@Serializable
data class Theme(
    val id: String = generateThemeId(),
    val name: String,
    val type: ThemeType,
    val colors: ThemeColors
) {
    fun toColorScheme(isDark: Boolean): ColorScheme {
        return if (isDark) {
            darkColorScheme(
                primary = Color(colors.primary),
                onPrimary = Color(colors.onPrimary),
                secondary = Color(colors.secondary),
                onSecondary = Color(colors.onSecondary),
                tertiary = Color(colors.tertiary),
                background = Color(colors.background),
                onBackground = Color(colors.onBackground),
                surface = Color(colors.surface),
                onSurface = Color(colors.onSurface),
                error = Color(colors.error),
                onError = Color(colors.onError)
            )
        } else {
            lightColorScheme(
                primary = Color(colors.primary),
                onPrimary = Color(colors.onPrimary),
                secondary = Color(colors.secondary),
                onSecondary = Color(colors.onSecondary),
                tertiary = Color(colors.tertiary),
                background = Color(colors.background),
                onBackground = Color(colors.onBackground),
                surface = Color(colors.surface),
                onSurface = Color(colors.onSurface),
                error = Color(colors.error),
                onError = Color(colors.onError)
            )
        }
    }
}

enum class ThemeType {
    PRESET, CUSTOM
}

enum class ThemeMode {
    LIGHT, DARK, AMOLED
}

fun generateThemeId(): String = "theme_${System.currentTimeMillis()}"