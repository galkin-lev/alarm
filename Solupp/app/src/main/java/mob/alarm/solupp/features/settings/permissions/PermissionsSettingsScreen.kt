// PermissionsSettingsScreen.kt
package mob.alarm.solupp.features.settings.permissions

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import mob.alarm.solupp.core.ui.theme.LocalAppModificationsMode
import mob.alarm.solupp.core.ui.theme.LocalGradient
import mob.alarm.solupp.core.ui.theme.LocalIsDark
//import mob.alarm.solupp.features.common.edit_alarm.presentation.SoundTab.sound_list_item.getDarkGradientSettingsHub
import mob.alarm.solupp.features.common.edit_alarm.presentation.SoundTab.sound_list_item.getLightGradient
import mob.alarm.solupp.features.common.edit_alarm.presentation.SoundTab.sound_list_item.gradientBackground
import mob.alarm.solupp.features.common.components.TopBar
import mob.alarm.solupp.features.common.edit_alarm.presentation.SoundTab.sound_list_item.getDarkGradient
import mob.alarm.solupp.features.settings.permissions.components.AppModificationsToggle
import mob.alarm.solupp.features.settings.permissions.components.PermissionNoticeBottomSheet
import mob.alarm.solupp.features.settings.permissions.components.PermissionNameToggle
import mob.alarm.solupp.features.settings.permissions.components.PermissionPillWithoutToggle
import mob.alarm.solupp.features.settings.permissions.components.RevokePermissionBottomSheet

@Composable
fun PermissionsSettingsScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val colorScheme = MaterialTheme.colorScheme
    val lifecycleOwner = LocalLifecycleOwner.current
    val isDark = LocalIsDark.current
    val appModifications = LocalAppModificationsMode.current

    // State
    var permissionGroups by remember { mutableStateOf<List<PermissionGroup>>(emptyList()) }
    var selectedPermission by remember { mutableStateOf<PermissionToShow?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var showRevokeSheet by remember { mutableStateOf(false) }
    var permissionToRevoke by remember { mutableStateOf<PermissionToShow?>(null) }
    var previousAppModifications by remember { mutableStateOf(appModifications) }
    var isInitialLoad by remember { mutableStateOf(true) }

    // Filter permissions into groups
    val systemPermissions = remember(permissionGroups) {
        permissionGroups.filter { it.title == "System Permissions" }
    }

    val deviceSettingsPermissions = remember(permissionGroups) {
        permissionGroups.filter { it.title == "Device Settings" }
    }

    val failSafePermissions = remember(permissionGroups, appModifications) {
        permissionGroups.filter { it.title == "Fail-Safe Mode" }.map { group ->
            // Update app_modifications isGranted based on LocalAppModificationsMode
            group.copy(
                permissions = group.permissions.map { permission ->
                    if (permission.id == "app_modifications") {
                        permission.copy(isGranted = appModifications)
                    } else {
                        permission
                    }
                }
            )
        }
    }

    // Shared values
    val shape = RoundedCornerShape(16.dp)
    val outlineColor = colorScheme.outline.copy(alpha = 0.2f)

    // Create permission provider
    val permissionProvider = remember {
        PermissionProvider(
            context,
            coroutineScope = coroutineScope
        )
    }

    // Function to refresh permissions
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun refreshPermissions() {
        permissionGroups = permissionProvider.getAllPermissions()
    }


    BackHandler {
        onBack()
    }

    // Initial load
    LaunchedEffect(Unit) {
        refreshPermissions()
        isInitialLoad = false
    }

    // Show app modifications dialog when toggle is enabled (not on initial load)
//    LaunchedEffect(appModifications) {
//        if (!isInitialLoad && appModifications && previousAppModifications != appModifications && permissionGroups.isNotEmpty()) {
//            val appModPermission = permissionGroups
//                .flatMap { it.permissions }
//                .find { it.id == "app_modifications" }
//
//            if (appModPermission != null) {
//                selectedPermission = appModPermission
//                showDialog = true
//            }
//        }
//        previousAppModifications = appModifications
//    }

    // Refresh when returning from settings (onResume)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }



    // Permission click handler
// Permission click handler
    fun onPermissionClick(permission: PermissionToShow) {
        val skipEnableDialogPermissions = listOf("battery_optimization", "dnd_access")
        val isDeviceSettings = permissionGroups
            .filter { it.title == "Device Settings" }
            .flatMap { it.permissions }
            .any { it.id == permission.id }

        if (permission.id == "app_modifications") {
            // For app modifications, show dialog when trying to enable (not already granted)
            if (!permission.isGranted) {
                selectedPermission = permission
                showDialog = true
            }
        } else if (permission.isGranted && permission.needsUserAction) {
            permissionToRevoke = permission
            showRevokeSheet = true
        } else if (!permission.isGranted && permission.needsUserAction) {
            if (skipEnableDialogPermissions.contains(permission.id) || isDeviceSettings) {
                permission.action()
            } else {
                selectedPermission = permission
                showDialog = true
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
    ) {
        TopBar(
            goBack = onBack,
            text = "permissions",
            rightButtonText = { false },
            rightButtonCallBack = {}
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp)),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(vertical = 16.dp, horizontal = 16.dp)
        ) {
            item { Spacer(Modifier.height(10.dp)) }

            // Fail-Safe Mode Group
            items(failSafePermissions) { group ->
                PermissionGroupCard(
                    group = group,
                    shape = shape,
                    outlineColor = outlineColor,
                    colorScheme = colorScheme,
                    isDark = isDark,
                    onPermissionClick = ::onPermissionClick,
                    isFailSafeGroup = true
                )
            }

            // System Permissions Group
            items(systemPermissions) { group ->
                PermissionGroupCard(
                    group = group,
                    shape = shape,
                    outlineColor = outlineColor,
                    colorScheme = colorScheme,
                    isDark = isDark,
                    onPermissionClick = ::onPermissionClick,
                    isFailSafeGroup = false
                )
            }

            // Device Settings Group
            if (deviceSettingsPermissions.isNotEmpty()) {
                items(deviceSettingsPermissions) { group ->
                    PermissionGroupCard(
                        group = group,
                        shape = shape,
                        outlineColor = outlineColor,
                        colorScheme = colorScheme,
                        isDark = isDark,
                        onPermissionClick = ::onPermissionClick,
                        isFailSafeGroup = false
                    )
                }
            }

            // Footer
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = colorScheme.surfaceContainerLow.copy(alpha = 0.5f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "some permissions may require restarting your device to take effect.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                        Text(
                            text = "all permissions are used solely for alarm functionality.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Permission Dialog for enabling
    if (showDialog && selectedPermission != null) {

        PermissionNoticeBottomSheet(
            permission = selectedPermission!!,
            onDismiss = {
                showDialog = false
                selectedPermission = null
            },
            onConfirm = {
                showDialog = false
                val permission = selectedPermission
                selectedPermission = null
                permission?.action?.invoke()
            }
        )

    }

    // Revoke Permission Bottom Sheet
    if (showRevokeSheet && permissionToRevoke != null) {
        RevokePermissionBottomSheet(
            permission = permissionToRevoke!!,
            onDismiss = {
                showRevokeSheet = false
                permissionToRevoke = null
            },
            onRevoke = {
                showRevokeSheet = false
                val permission = permissionToRevoke
                permissionToRevoke = null
                permission?.action?.invoke()
            }
        )

    }
}

@Composable
private fun PermissionGroupCard(
    group: PermissionGroup,
    shape: RoundedCornerShape,
    outlineColor: Color,
    colorScheme: ColorScheme,
    isDark: Boolean,
    onPermissionClick: (PermissionToShow) -> Unit,
    isFailSafeGroup: Boolean = false
) {
    // Check if ALL permissions in THIS GROUP are enabled
    val allGroupPermissionsEnabled = remember(group.permissions) {
        group.permissions.all { it.isGranted }
    }

    // Gradient for this specific card (disabled for Fail-Safe group)

    val isGradient = LocalGradient.current

    var gradientModifier by remember(allGroupPermissionsEnabled) {
        mutableStateOf(
            if (allGroupPermissionsEnabled && !isFailSafeGroup && isGradient) {
                val gradientIndex = (0..15).random()


                val cardGradient = if (allGroupPermissionsEnabled && !isFailSafeGroup) {
                    if (isDark) getDarkGradient(gradientIndex)
                    else getLightGradient(gradientIndex)
                } else null

                cardGradient?.let {
                    Modifier.gradientBackground(
                        isEnabled = true,
                        shape = shape,
                        outlineColor = outlineColor,
                        gradient = cardGradient,
                        colorScheme = colorScheme
                    )
                } ?: Modifier


            } else {
                Modifier
            }
        )
    }



    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    gradientModifier
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                // Group Title
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = group.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.primary,
                        modifier = Modifier
                            .weight(1f)
                            .padding(bottom = 12.dp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (allGroupPermissionsEnabled) {
                        Text(
                            text = "✓ all granted",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.primary,
                            modifier = Modifier
                                .padding(start = 8.dp, bottom = 12.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Permission Toggles with padding between them
                group.permissions.forEachIndexed { index, permission ->
                    val isDeviceSettings = group.title == "Device Settings"

                    when {
                        // In PermissionsSettingsScreen.kt, update the AppModificationsToggle usage in PermissionGroupCard:

                        permission.id == "app_modifications" -> {
                            // Use AppModificationsToggle with DataStore
                            AppModificationsToggle(
                                isEnabled = permission.isGranted,
                                onToggle = { newValue ->
                                    if (newValue && !permission.isGranted) {
                                        // Trying to enable - show dialog
                                        onPermissionClick(permission)
                                    } else if (!newValue) {
                                        // Disabling - already handled in AppModificationsToggle
                                        // Just refresh
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        bottom = if (index < group.permissions.size - 1) 16.dp else 0.dp
                                    ),
                                name = permission.title,
                                description = permission.description,
                                subPermissions = permission.subPermissions
                            )
                        }

                        isDeviceSettings -> {
                            // Use pill without toggle for Device Settings
                            PermissionPillWithoutToggle(
                                name = permission.title,
                                description = permission.description,
                                showInstruction = permission.instruction != null,
                                instruction = permission.instruction ?: "",
                                onClick = {
                                    permission.action()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        bottom = if (index < group.permissions.size - 1) 16.dp else 0.dp
                                    )
                            )
                        }

                        else -> {
                            // Use regular PermissionNameToggle for System Permissions
                            PermissionNameToggle(
                                isEnabled = permission.isGranted,
                                onToggle = {
                                    onPermissionClick(permission)
                                },
                                name = permission.title,
                                description = permission.description,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        bottom = if (index < group.permissions.size - 1) 16.dp else 0.dp
                                    ),
                                showInstruction = permission.instruction != null && !permission.isGranted,
                                instruction = permission.instruction ?: "",
                                isRevocable = permission.isGranted && permission.needsUserAction,
                            )
                        }
                    }
                }
            }
        }
    }
}