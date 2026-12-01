package mob.alarm.solupp.core.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight

import mob.alarm.solupp.R

val baseline = Typography()


object AppFonts {
    val bodyFontFamily = FontFamily(
        Font(R.font.majormonodisplay_regular)
    )

    val bodySmallChakraPatchFontFamily = FontFamily(
        Font(R.font.chakrapetch_light, weight = FontWeight.Light)
    )

    val bodyMediumItalicChakraPatchFontFamily = FontFamily(
        Font(
            R.font.chakrapetch_lightitalic,
            weight = FontWeight.Medium,
            style = FontStyle.Italic
        )
    )

    val bodyMediumChakraPatchFontFamily = FontFamily(
        Font(
            R.font.chakrapetch_regular,
            weight = FontWeight.SemiBold
        )
    )
    val labelMediumDmmonoItalic = FontFamily(
        Font(R.font.dmmono_italic)
    )

    val displayFontFamily = FontFamily(
        Font(R.font.dmmono_regular)
    )
}


val AppTypography = Typography(
    displayLarge = baseline.displayLarge.copy(fontFamily = AppFonts.displayFontFamily),
    displayMedium = baseline.displayMedium.copy(fontFamily = AppFonts.bodyMediumChakraPatchFontFamily),
    displaySmall = baseline.displaySmall.copy(fontFamily = AppFonts.displayFontFamily),
    headlineLarge = baseline.headlineLarge.copy(fontFamily = AppFonts.displayFontFamily),
    headlineMedium = baseline.headlineMedium.copy(fontFamily = AppFonts.displayFontFamily),
    headlineSmall = baseline.headlineSmall.copy(fontFamily = AppFonts.displayFontFamily),
    titleLarge = baseline.titleLarge.copy(fontFamily = AppFonts.displayFontFamily),
    titleMedium = baseline.titleMedium.copy(fontFamily = AppFonts.displayFontFamily),
    titleSmall = baseline.titleSmall.copy(fontFamily = AppFonts.displayFontFamily),
    bodyLarge = baseline.bodyLarge.copy(fontFamily = AppFonts.bodyFontFamily),
    bodyMedium = baseline.bodyMedium.copy(fontFamily = AppFonts.bodySmallChakraPatchFontFamily),
    bodySmall = baseline.bodySmall.copy(fontFamily = AppFonts.bodyMediumItalicChakraPatchFontFamily),
    labelLarge = baseline.labelLarge.copy(fontFamily = AppFonts.bodyFontFamily),
    labelMedium = baseline.labelMedium.copy(fontFamily = AppFonts.bodyFontFamily),
    labelSmall = baseline.labelSmall.copy(fontFamily = AppFonts.bodyFontFamily),
)

