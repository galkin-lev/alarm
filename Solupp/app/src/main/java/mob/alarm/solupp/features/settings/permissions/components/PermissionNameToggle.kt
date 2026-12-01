// PermissionNameToggle.kt
package mob.alarm.solupp.features.settings.permissions.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mob.alarm.solupp.features.common.components.AnimatedToggleThumb

@Composable
fun PermissionNameToggle(
    isEnabled: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    name: String = "permission",
    description: String = "",
    showInstruction: Boolean = false,
    instruction: String = "",
    isRevocable: Boolean = false
) {
    val colorScheme = MaterialTheme.colorScheme
    val scrollState = rememberScrollState()

    // Animate background colors (same as WakeUpToggle)
    val backgroundColor by animateColorAsState(
        targetValue = if (isEnabled)
            colorScheme.primary.copy(alpha = 0.25f)
        else
            colorScheme.surfaceVariant.copy(alpha = 0.77f),
        animationSpec = tween(durationMillis = 300)
    )

    val borderColor by animateColorAsState(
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
        // Toggle container
        Box(
            modifier = Modifier
                .height(40.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(backgroundColor)
                .border(
                    width = 0.5.dp,
                    color = borderColor,
                    shape = RoundedCornerShape(20.dp)
                )
                .clickable {
                    onToggle(!isEnabled)
                }
                .padding(horizontal = 6.dp, vertical = 4.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left side - Permission name (horizontally scrollable for safety)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 10.dp)
                        .horizontalScroll(scrollState)
                ) {
                    Text(
                        text = name.lowercase(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = textColor,
                        modifier = Modifier.animateContentSize()
                    )
                }

                // Animated toggle thumb (fixed width)
                AnimatedToggleThumb(
                    isEnabled = isEnabled,
                    colorScheme = colorScheme,
                )
            }
        }

        // Description (shown below the toggle)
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

        // Navigation instruction (shown below description when permission is disabled)
        if (showInstruction && instruction.isNotEmpty() && !isEnabled) {
            Spacer(modifier = Modifier.height(6.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        colorScheme.primary.copy(alpha = 0.08f)
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = instruction,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurface.copy(alpha = 0.6f),
                    fontSize = 11.sp
                )
            }
        }
    }
}