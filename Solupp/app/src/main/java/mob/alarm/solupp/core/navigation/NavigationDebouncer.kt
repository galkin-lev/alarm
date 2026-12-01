package mob.alarm.solupp.core.navigation

import android.util.Log
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.NavOptions

private const val NAVIGATION_DEBOUNCE_MS = 500L
private val navLastTimeMap = mutableMapOf<String, Long>()

//fun NavController.navigateDebounced(
//    route: String,
//    navOptions: NavOptions? = null,
//    key: String = "default"
//) {
//    val now = System.currentTimeMillis()
//    val lastTime = navLastTimeMap[key] ?: 0L
//
//    if (now - lastTime >= NAVIGATION_DEBOUNCE_MS) {
//        navLastTimeMap[key] = now
//        if (navOptions != null) {
//            navigate(route, navOptions)
//        } else {
//            navigate(route)
//        }
//    } else {
//        Log.d("NavigationDebouncer", "Debounced: $route")
//    }
//}

fun NavController.popBackStackDebounced(key: String = "pop"): Boolean {
    val now = System.currentTimeMillis()
    val lastTime = navLastTimeMap[key] ?: 0L

    if (now - lastTime >= NAVIGATION_DEBOUNCE_MS) {
        navLastTimeMap[key] = now
        return popBackStack()
    }
    return false
}

fun NavController.navigateUpDebounced(key: String = "up"): Boolean {
    val now = System.currentTimeMillis()
    val lastTime = navLastTimeMap[key] ?: 0L

    if (now - lastTime >= NAVIGATION_DEBOUNCE_MS) {
        navLastTimeMap[key] = now
        return navigateUp()
    }
    return false
}