// PermissionPillWithoutToggle.kt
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun PermissionPillWithoutToggle(
    modifier: Modifier = Modifier,
    name: String = "permission",
    description: String = "",
    showInstruction: Boolean = false,
    instruction: String = "",
    onClick: () -> Unit = {}
) {
    val colorScheme = MaterialTheme.colorScheme
    val scrollState = rememberScrollState()

    // Always show as "enabled" style but without toggle
    val backgroundColor = colorScheme.primary.copy(alpha = 0.25f)
    val borderColor = colorScheme.primary.copy(alpha = 0.37f)
    val textColor = colorScheme.onSurfaceVariant.copy(alpha = 0.8f)

    Column(
        modifier = modifier
    ) {
        // Clickable pill container (no toggle thumb)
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
                .clickable { onClick() }
                .padding(horizontal = 6.dp, vertical = 4.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left side - Permission name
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

                // Arrow/Chevron indicator instead of toggle thumb
                Text(
                    text = "›",
                    fontSize = 18.sp,
                    color = textColor,
                    modifier = Modifier.padding(end = 4.dp)
                )
            }
        }

        // Description (shown below the pill)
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

        // Navigation instruction
        if (showInstruction && instruction.isNotEmpty()) {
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