package mob.alarm.solupp.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.ViewModel
import androidx.navigation.NavBackStackEntry
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.ParametersDefinition

// ✅ Create a CompositionLocal for the current back stack entry
val LocalBackStackEntry = staticCompositionLocalOf<NavBackStackEntry> {
    error("No NavBackStackEntry found! Make sure you're using this inside a NavHost composable.")
}

// ✅ Extension function - clean and simple!
@Composable
inline fun <reified T : ViewModel> koinScopedViewModel(
    noinline parameters: ParametersDefinition? = null
): T {
    val backStackEntry = LocalBackStackEntry.current
    return koinViewModel(
        viewModelStoreOwner = backStackEntry,
        parameters = parameters
    )
}
