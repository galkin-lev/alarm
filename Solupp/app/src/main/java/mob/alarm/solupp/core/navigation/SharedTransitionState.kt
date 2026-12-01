package mob.alarm.solupp.core.navigation

import androidx.compose.runtime.staticCompositionLocalOf

// core/navigation/SharedTransitionState.kt
data class SharedTransitionState(
    val progress: Float = 0f,
    val isDragging: Boolean = false,
    val navigateToSettings: () -> Unit = {},
    val navigateBack: () -> Unit = {}
)

val LocalSharedTransition = staticCompositionLocalOf { SharedTransitionState() }

