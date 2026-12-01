package mob.alarm.solupp_test.core.ui.theme.model


import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable



@Serializable
data class ThemeColors(
    val primary: Long,
    val onPrimary: Long,
    val secondary: Long,
    val onSecondary: Long,
    val tertiary: Long,
    val background: Long,
    val onBackground: Long,
    val surface: Long,
    val onSurface: Long,
    val error: Long,
    val onError: Long
) {
    companion object {
        fun fromColors(
            primary: Color,
            onPrimary: Color,
            secondary: Color,
            onSecondary: Color,
            tertiary: Color,
            background: Color,
            onBackground: Color,
            surface: Color,
            onSurface: Color,
            error: Color,
            onError: Color
        ): ThemeColors = ThemeColors(
            primary = primary.value.toLong(),
            onPrimary = onPrimary.value.toLong(),
            secondary = secondary.value.toLong(),
            onSecondary = onSecondary.value.toLong(),
            tertiary = tertiary.value.toLong(),
            background = background.value.toLong(),
            onBackground = onBackground.value.toLong(),
            surface = surface.value.toLong(),
            onSurface = onSurface.value.toLong(),
            error = error.value.toLong(),
            onError = onError.value.toLong()
        )

        fun fromLongs(
            primary: Long,
            onPrimary: Long,
            secondary: Long,
            onSecondary: Long,
            tertiary: Long,
            background: Long,
            onBackground: Long,
            surface: Long,
            onSurface: Long,
            error: Long,
            onError: Long
        ): ThemeColors = ThemeColors(
            primary = primary,
            onPrimary = onPrimary,
            secondary = secondary,
            onSecondary = onSecondary,
            tertiary = tertiary,
            background = background,
            onBackground = onBackground,
            surface = surface,
            onSurface = onSurface,
            error = error,
            onError = onError
        )
    }

    fun toComposeColors(): ThemeColorsCompose = ThemeColorsCompose(
        primary = Color(primary),
        onPrimary = Color(onPrimary),
        secondary = Color(secondary),
        onSecondary = Color(onSecondary),
        tertiary = Color(tertiary),
        background = Color(background),
        onBackground = Color(onBackground),
        surface = Color(surface),
        onSurface = Color(onSurface),
        error = Color(error),
        onError = Color(onError)
    )
}

data class ThemeColorsCompose(
    val primary: Color,
    val onPrimary: Color,
    val secondary: Color,
    val onSecondary: Color,
    val tertiary: Color,
    val background: Color,
    val onBackground: Color,
    val surface: Color,
    val onSurface: Color,
    val error: Color,
    val onError: Color
)