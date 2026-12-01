// PermissionProvider.kt
package mob.alarm.solupp.features.settings.permissions

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.annotation.RequiresApi
// import androidx.datastore.preferences.core.booleanPreferencesKey
// import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.CoroutineScope
// import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// Data classes
data class PermissionToShow(
    val id: String,
    val title: String,
    val description: String,
    val isGranted: Boolean,
    val needsUserAction: Boolean = true,
    val action: () -> Unit = {},
    val instruction: String? = null,
    val isToggle: Boolean = false,
    val toggleAction: ((Boolean) -> Unit)? = null,
    val subPermissions: List<String> = emptyList()
)

data class PermissionGroup(
    val title: String,
    val permissions: List<PermissionToShow>
)

class PermissionProvider(
    private val context: Context,
    private val coroutineScope: CoroutineScope
) {

    // private val IS_APP_MODIFICATIONS_ENABLED = booleanPreferencesKey("is_app_modifications_enabled")

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun getAllPermissions(): List<PermissionGroup> {
        val groups = mutableListOf<PermissionGroup>()
        val sdkInt = Build.VERSION.SDK_INT

        // GROUP 1: System Permissions
        val systemPermissions = mutableListOf<PermissionToShow>()
        systemPermissions.add(getExactAlarmPermission())
        systemPermissions.add(getBatteryOptimizationPermission())
        systemPermissions.add(getDndPermission())
        if (sdkInt >= Build.VERSION_CODES.Q) {
            systemPermissions.add(getFullScreenIntentPermission())
        }
        if (sdkInt >= Build.VERSION_CODES.TIRAMISU) {
            systemPermissions.add(getNotificationPermission())
        }
        if (sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            systemPermissions.add(getForegroundServicePermission())
        }
        groups.add(PermissionGroup("System Permissions", systemPermissions))

        // GROUP 2: Device Settings
        val manufacturerPermissions = getManufacturerPermissions()
        if (manufacturerPermissions.isNotEmpty()) {
            groups.add(PermissionGroup("Device Settings", manufacturerPermissions))
        }

        // GROUP 3: Fail-Safe Mode
        val failSafePermissions = mutableListOf<PermissionToShow>()
        failSafePermissions.add(getAppModificationsToggle())
        failSafePermissions.add(getOverlayPermission())
        groups.add(PermissionGroup("Fail-Safe Mode", failSafePermissions))

        return groups
    }

    // ========================================
    // SYSTEM PERMISSIONS
    // ========================================

    private fun getExactAlarmPermission(): PermissionToShow {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
        val isGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else true

        return PermissionToShow(
            id = "exact_alarm",
            title = "exact alarms",
            description = "Ensures your alarm fires at the exact time.",
            isGranted = isGranted,
            needsUserAction = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
            action = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                    }
                    context.startActivity(intent)
                }
            },
            instruction = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                "settings → apps → sollupp → permissions → allow exact alarms"
            } else null
        )
    }

    private fun getBatteryOptimizationPermission(): PermissionToShow {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val isGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            powerManager.isIgnoringBatteryOptimizations(context.packageName)
        } else true

        return PermissionToShow(
            id = "battery_optimization",
            title = "battery optimization",
            description = "Prevents android from delaying your alarms to save battery.",
            isGranted = isGranted,
            action = {
                try {
                    // If already granted or not, open battery optimization settings for this app
                    // This shows the user where to change the setting
                    val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                    context.startActivity(intent)
                } catch (_: Exception) {
                    try {
                        // Fallback: Open app-specific settings
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                        context.startActivity(intent)
                    } catch (_: Exception) {
                        try {
                            // Fallback: Open battery saver settings
                            val intent = Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
                            context.startActivity(intent)
                        } catch (_: Exception) {
                            try {
                                // Final fallback: Open main settings
                                val intent = Intent(Settings.ACTION_SETTINGS)
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                // Do nothing
                            }
                        }
                    }
                }
            },
            instruction = "settings → battery → battery optimization → sollupp → don't optimize"
        )
    }

    private fun getDndPermission(): PermissionToShow {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val isGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            notificationManager.isNotificationPolicyAccessGranted
        } else true

        return PermissionToShow(
            id = "dnd_access",
            title = "do not disturb override",
            description = "Allows your alarm to ring even when your phone is in silent/dnd mode.",
            isGranted = isGranted,
            action = {
                val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                context.startActivity(intent)
            },
            instruction = "settings → sound → do not disturb → sollupp → allow"
        )
    }

    private fun getFullScreenIntentPermission(): PermissionToShow {
        val isGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            context.checkSelfPermission(android.Manifest.permission.USE_FULL_SCREEN_INTENT) ==
                    android.content.pm.PackageManager.PERMISSION_GRANTED
        } else true

        return PermissionToShow(
            id = "full_screen_intent",
            title = "full screen alarms",
            description = "Allows alarm to appear as a full-screen notification.",
            isGranted = isGranted,
            action = { openAppSettings() },
            instruction = "settings → apps → sollupp → permissions → full screen notifications"
        )
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun getNotificationPermission(): PermissionToShow {
        val isGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
                    android.content.pm.PackageManager.PERMISSION_GRANTED
        } else true

        return PermissionToShow(
            id = "notifications",
            title = "notifications",
            description = "Required to show alarm notifications and controls.",
            isGranted = isGranted,
            action = {
                if (context is androidx.activity.ComponentActivity) {
                    androidx.core.app.ActivityCompat.requestPermissions(
                        context,
                        arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                        1001
                    )
                } else {
                    openAppSettings()
                }
            },
            instruction = "settings → apps → sollupp → permissions → notifications"
        )
    }

    private fun getForegroundServicePermission(): PermissionToShow {
        val isGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            context.checkSelfPermission(android.Manifest.permission.FOREGROUND_SERVICE_SYSTEM_EXEMPTED) ==
                    android.content.pm.PackageManager.PERMISSION_GRANTED
        } else true

        return PermissionToShow(
            id = "foreground_service",
            title = "background service",
            description = "Allows alarm to run in background for reliable ringing.",
            isGranted = isGranted,
            action = { openAppSettings() },
            instruction = "settings → apps → sollupp → permissions → background service"
        )
    }

    // ========================================
    // FAIL-SAFE MODE PERMISSIONS
    // ========================================

    private fun getAppModificationsToggle(): PermissionToShow {

        // Temporary - always false until DataStore is integrated
        val isEnabled = false

        return PermissionToShow(
            id = "app_modifications",
            title = "app modifications",
            description = "Allows advanced control over app behavior",
            isGranted = isEnabled,
            needsUserAction = false,
            action = {},
            instruction = null,
            isToggle = true,
            toggleAction = { enabled ->
//                println("App Modifications toggled to: $enabled")
            },
            subPermissions = listOf(
                "auto-restart closed alarm activity", "consume swipe actions during alarm"
            )
        )
    }

    private fun getOverlayPermission(): PermissionToShow {
        val isGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else true

        return PermissionToShow(
            id = "overlay",
            title = "overlay permission",
            description = "Allows alarm to appear above other apps.",
            isGranted = isGranted,
            action = {
                val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                }
                context.startActivity(intent)
            },
            instruction = "settings → apps → sollupp → permissions → display over other apps"
        )
    }

    // ========================================
    // MANUFACTURER PERMISSIONS (Fixed)
    // ========================================

    private fun getManufacturerPermissions(): List<PermissionToShow> {
        val manufacturer = Build.MANUFACTURER.lowercase()
        val permissions = mutableListOf<PermissionToShow>()

        when {
            // XIAOMI / REDMI / POCO
            manufacturer.contains("xiaomi") || manufacturer.contains("redmi") || manufacturer.contains("poco") -> {
                permissions.add(
                    PermissionToShow(
                        id = "xiaomi_autostart",
                        title = "auto-start (xiaomi)",
                        description = "Allows alarm to work after phone restart.",
                        isGranted = false,
                        action = {
                            try {
                                // Try MIUI auto-start settings
                                val intent = Intent("miui.intent.action.APP_PERM_EDITOR").apply {
                                    putExtra("extra_pkgname", context.packageName)
                                }
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                try {
                                    // Alternative MIUI
                                    val intent = Intent().apply {
                                        setClassName(
                                            "com.miui.securitycenter",
                                            "com.miui.permcenter.autostart.AutoStartManagementActivity"
                                        )
                                    }
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    openAppSettings()
                                }
                            }
                        },
                        instruction = "settings → apps → sollupp → autostart → enable"
                    )
                )
                permissions.add(
                    PermissionToShow(
                        id = "xiaomi_battery",
                        title = "battery saver (xiaomi)",
                        description = "Set to 'no restrictions' to prevent miui from killing your alarm.",
                        isGranted = false,
                        action = {
                            try {
                                // Direct to MIUI battery optimization
                                val intent = Intent().apply {
                                    setClassName(
                                        "com.miui.securitycenter",
                                        "com.miui.permcenter.installed.AppsInstalledActivity"
                                    )
                                }
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                try {
                                    // Alternative: Open battery settings
                                    val intent = Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    openAppSettings()
                                }
                            }
                        },
                        instruction = "settings → battery → battery saver → sollupp → no restrictions"
                    )
                )
            }

            // SAMSUNG
            manufacturer.contains("samsung") -> {
                permissions.add(
                    PermissionToShow(
                        id = "samsung_device_care",
                        title = "never sleeping apps (samsung)",
                        description = "Add to 'never sleeping apps' to prevent samsung's battery optimization.",
                        isGranted = false,
                        action = {
                            try {
                                // Try Samsung Device Care
                                val intent = Intent().apply {
                                    setClassName(
                                        "com.samsung.android.lool",
                                        "com.samsung.android.sm.ui.battery.BatteryActivity"
                                    )
                                }
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                try {
                                    // Alternative Samsung
                                    val intent = Intent().apply {
                                        setClassName(
                                            "com.samsung.android.sm",
                                            "com.samsung.android.sm.ui.battery.BatteryActivity"
                                        )
                                    }
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    try {
                                        // Fallback: Open battery settings
                                        val intent = Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
                                        context.startActivity(intent)
                                    } catch (_: Exception) {
                                        openAppSettings()
                                    }
                                }
                            }
                        },
                        instruction = "settings → device care → battery → background usage limits → never sleeping apps → add sollupp"
                    )
                )
            }

            // HUAWEI / HONOR
            manufacturer.contains("huawei") || manufacturer.contains("honor") -> {
                permissions.add(
                    PermissionToShow(
                        id = "huawei_autostart",
                        title = "auto-start (huawei)",
                        description = "Required for alarm to work after reboot.",
                        isGranted = false,
                        action = {
                            try {
                                // Try Huawei auto-start
                                val intent = Intent().apply {
                                    setClassName(
                                        "com.huawei.systemmanager",
                                        "com.huawei.systemmanager.appcontrol.activity.StartupAppControlActivity"
                                    )
                                }
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                try {
                                    // Alternative Huawei
                                    val intent = Intent().apply {
                                        setClassName(
                                            "com.huawei.systemmanager",
                                            "com.huawei.systemmanager.optimize.process.ProtectActivity"
                                        )
                                    }
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    openAppSettings()
                                }
                            }
                        },
                        instruction = "settings → apps → sollupp → autostart → enable"
                    )
                )
            }

            // OPPO / REALME
            manufacturer.contains("oppo") || manufacturer.contains("realme") -> {
                permissions.add(
                    PermissionToShow(
                        id = "oppo_autostart",
                        title = "auto-start (oppo)",
                        description = "Allow app to start automatically after reboot.",
                        isGranted = false,
                        action = {
                            try {
                                // Try Oppo auto-start
                                val intent = Intent().apply {
                                    setClassName(
                                        "com.coloros.safecenter",
                                        "com.coloros.safecenter.startup.StartupAppListActivity"
                                    )
                                }
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                try {
                                    // Alternative Oppo
                                    val intent = Intent().apply {
                                        setClassName(
                                            "com.oppo.safe",
                                            "com.oppo.safe.permission.startup.StartupAppListActivity"
                                        )
                                    }
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    openAppSettings()
                                }
                            }
                        },
                        instruction = "settings → apps → sollupp → autostart → enable"
                    )
                )
            }

            // ONEPLUS
            manufacturer.contains("oneplus") -> {
                permissions.add(
                    PermissionToShow(
                        id = "oneplus_battery",
                        title = "battery optimization (oneplus)",
                        description = "Disable 'deep optimization' for reliable alarms.",
                        isGranted = false,
                        action = {
                            try {
                                // Try OnePlus battery optimization
                                val intent = Intent().apply {
                                    setClassName(
                                        "com.oneplus.security",
                                        "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity"
                                    )
                                }
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                try {
                                    // Alternative: Open battery settings
                                    val intent = Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    openAppSettings()
                                }
                            }
                        },
                        instruction = "settings → battery → battery optimization → sollupp → don't optimize"
                    )
                )
            }
        }

        return permissions
    }

    // ========================================
    // HELPERS
    // ========================================

    private fun openAppSettings() {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                // Fallback to app info
                val intent = Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS)
                context.startActivity(intent)
            } catch (_: Exception) {
                // Do nothing
            }
        }
    }

    // Temporary runBlocking for when DataStore is uncommented
    // private inline fun <T> runBlocking(crossinline block: suspend () -> T): T {
    //     return kotlinx.coroutines.runBlocking { block() }
    // }
}