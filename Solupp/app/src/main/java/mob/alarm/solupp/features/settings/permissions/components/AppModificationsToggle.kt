// AppModificationsToggle.kt
package mob.alarm.solupp.features.settings.permissions.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import mob.alarm.solupp.features.settings.data.AppDataStore
import org.koin.compose.koinInject

@Composable
fun AppModificationsToggle(
    isEnabled: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    name: String = "app modifications",
    description: String = "Allows advanced control over app behavior",
    subPermissions: List<String> = listOf("auto-restart closed alarm activity", "consume swipe actions during alarm")
) {
    val colorScheme = MaterialTheme.colorScheme
    val coroutineScope = rememberCoroutineScope()
    val appDataStore: AppDataStore = koinInject()

    // Animate container background color (same as PermissionNameToggle)
    val containerBackgroundColor by animateColorAsState(
        targetValue = if (isEnabled)
            colorScheme.tertiaryContainer.copy(alpha = 0.15f)
        else
            colorScheme.surfaceContainerLowest.copy(alpha = 0.77f),
        animationSpec = tween(durationMillis = 300)
    )

    val containerBorderColor by animateColorAsState(
        targetValue = if (isEnabled)
            colorScheme.primary.copy(alpha = 0.37f)
        else
            colorScheme.outlineVariant.copy(alpha = 0.6f),
        animationSpec = tween(durationMillis = 300)
    )

    val textColor by animateColorAsState(
        targetValue = if (isEnabled)
            colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
        else
            colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
        animationSpec = tween(durationMillis = 300)
    )

    Column(
        modifier = modifier
    ) {
        // Container with rounded corners - using same visuals as PermissionNameToggle
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(containerBackgroundColor)
                .border(
                    width = 0.5.dp,
                    color = containerBorderColor,
                    shape = RoundedCornerShape(20.dp)
                ),
            colors = CardDefaults.cardColors(
                containerColor = Color.Transparent
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(0.dp)
            ) {
                // Toggle pill
                PermissionNameToggle(
                    isEnabled = isEnabled,
                    onToggle = {
                        if (isEnabled) {
                            // If currently enabled, disable immediately
                            coroutineScope.launch {
                                appDataStore.setAppModificationsMode(false)
                            }
                            onToggle(false)
                        } else {
                            // If currently disabled, trigger dialog through parent
                            onToggle(true)
                        }
                    },
                    name = name,
                    description = "",
                    showInstruction = false,
                    instruction = "",
                    isRevocable = false,
                    modifier = Modifier.fillMaxWidth()
                )

                // Sub-permissions with bullet points (always shown when enabled)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    subPermissions.forEach { subPermission ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Bullet point
                            Text(
                                text = "•",
                                color = textColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(start = 4.dp)
                            )

                            Text(
                                text = subPermission,
                                style = MaterialTheme.typography.bodySmall,
                                color = textColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // Description (shown below the whole card)
        if (description.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurface.copy(alpha = 0.6f),
                modifier = Modifier.padding(start = 12.dp),
                fontSize = 11.sp
            )
        }
    }
}