package mob.alarm.solupp.core.ui.theme.utils

import android.os.Build
import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import mob.alarm.solupp.core.ui.theme.LocalIsDark
@Composable
fun interceptStatusBarColorsChange(
    backgroundColor: Color = Color.Transparent
) {
    val isDark = LocalIsDark.current
    val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
    val activity = LocalView.current.context as? ComponentActivity

    SideEffect {
        listOfNotNull(dialogWindow, activity?.window).forEach { window ->
            window.apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    // Make window translucent
                    if (backgroundColor == Color.Transparent) {
                        // Set window to be translucent
                        addFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
                        addFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION)
                    }

                    // Don't clear FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS
                    clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)

                    // Set status bar to transparent
                    statusBarColor = backgroundColor.toArgb()

                    // Set window background to transparent
                    setBackgroundDrawable(android.graphics.drawable.ColorDrawable(backgroundColor.toArgb()))

                    // Allow content to draw behind status bar
                    val flags = decorView.systemUiVisibility or
                            View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    decorView.systemUiVisibility = flags

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        val flags2 = decorView.systemUiVisibility
                        decorView.systemUiVisibility = if (isDark) {
                            flags2 and View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR.inv()
                        } else {
                            flags2 or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                        }
                    }
                }
            }
        }
    }
}