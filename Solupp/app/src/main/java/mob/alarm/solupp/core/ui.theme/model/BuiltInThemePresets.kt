// features/ui/theme/model/ColorPreset.kt
package mob.alarm.solupp.core.ui.theme.model

import androidx.compose.ui.graphics.Color

data class ColorPreset(
    val id: String,
    val name: String,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color
)

object BuiltInThemePresets {

    val yotsuba = ColorPreset(
        id = "yotsuba",
        name = "Yotsuba",
        primary = Color(0xFF789922),      // Fresh green
        secondary = Color(0xFF6A9C6A),    // Muted green
        tertiary = Color(0xFFDAA6A6)      // Warm brown
    )

    val monochrome = ColorPreset(
        id = "monochrome",
        name = "Monochrome",
        primary = Color(0xFF3D3D3D),      // Pure neutral dark gray
        secondary = Color(0xFF6E6E6E),    // Pure neutral medium gray
        tertiary = Color(0xFF9E9E9E)      // Pure neutral light gray
    )

    val midnight = ColorPreset(
        id = "midnight",
        name = "Midnight",
        primary = Color(0xFF1A1A3A),      // Deep indigo (almost black with purple tint)
        secondary = Color(0xFF2D2D5E),    // Dark indigo
        tertiary = Color(0xFF4A4A7A)      // Muted indigo
    )

    val forest = ColorPreset(
        id = "forest",
        name = "Forest",
        primary = Color(0xFF1B5E20),      // Dark pine green
        secondary = Color(0xFF2E7D32),    // Forest green
        tertiary = Color(0xFF4CAF50)      // Lighter green accent
    )

    val fern = ColorPreset(
        id = "fern",
        name = "Fern",
        primary = Color(0xFFF6EB88),      // Deep orange
        secondary = Color(0xFFEEE79B),    // Orange
        tertiary = Color(0xFFDCB896)      // Amber accent
    )

    val ocean = ColorPreset(
        id = "ocean",
        name = "Ocean",
        primary = Color(0xFF01579B),      // Deep blue
        secondary = Color(0xFF0277BD),    // Ocean blue
        tertiary = Color(0xFF03A9F4)      // Light blue accent
    )

    val lavender = ColorPreset(
        id = "lavender",
        name = "Lavender",
        primary = Color(0xFF4A148C),      // Deep purple
        secondary = Color(0xFF6A1B9A),    // Purple
        tertiary = Color(0xFFAB47BC)      // Light purple accent
    )

    val cherry = ColorPreset(
        id = "cherry",
        name = "Cherry Blossom",
        primary = Color(0xFFF48FB1),      // Soft pink
        secondary = Color(0xFFF06292),    // Medium pink
        tertiary = Color(0xFFEC407A)      // Bright pink accent
    )

    val mint = ColorPreset(
        id = "mint",
        name = "Mint",
        primary = Color(0xFF004D40),      // Deep teal-green
        secondary = Color(0xFF00695C),    // Mint teal
        tertiary = Color(0xFF26A69A)      // Bright mint accent
    )

    val coffee = ColorPreset(
        id = "coffee",
        name = "Coffee",
        primary = Color(0xFF3B231E),      // Very dark espresso (almost black-brown)
        secondary = Color(0xFF3A221F),    // Dark brown
        tertiary = Color(0xFF543A31)      // Medium brown accent
    )


    // All presets in a list for easy iteration
    val all = listOf(
        yotsuba,
        monochrome,
        cherry,
        midnight,
        forest,
        ocean,
        lavender,
        fern,
        mint,
        coffee
    )


    // Helper to get by ID
    fun getById(id: String): ColorPreset {
        return all.find { it.id == id } ?: yotsuba
    }
}