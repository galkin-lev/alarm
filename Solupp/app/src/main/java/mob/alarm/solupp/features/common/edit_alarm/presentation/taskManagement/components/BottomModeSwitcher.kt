package mob.alarm.solupp.features.common.edit_alarm.presentation.taskManagement.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import mob.alarm.solupp.features.common.edit_alarm.presentation.taskManagement.TaskManagementMode

// ============================================================
// BOTTOM MODE SWITCHER
// ============================================================
@Composable
fun BottomModeSwitcher(
    currentMode: TaskManagementMode,
    onBack: () -> Unit,
    onModeChange: (TaskManagementMode) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Back arrow
        Icon(
            modifier = Modifier
                .padding(start = 14.dp, end = 9.dp)
                .size(20.dp)
                .clickable { onBack() },
            imageVector = Icons.Default.ArrowBackIosNew,
            tint = colorScheme.onBackground.copy(alpha = 0.5f),
            contentDescription = "go back"
        )

        // Three-mode toggle with background
        Surface(
            shape = CircleShape,
            color = colorScheme.background.copy(alpha = 0.36f),
            modifier = Modifier.padding(4.dp)
        ) {
            Row(
                modifier = Modifier.padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ModeToggleButton(
                    icon = Icons.Default.Checklist,
                    isSelected = currentMode == TaskManagementMode.SELECTION,
                    onClick = { onModeChange(TaskManagementMode.SELECTION) }
                )
                ModeToggleButton(
                    icon = Icons.Default.PlayArrow,
                    isSelected = currentMode == TaskManagementMode.PREVIEW,
                    onClick = { onModeChange(TaskManagementMode.PREVIEW) }
                )
                ModeToggleButton(
                    icon = Icons.Default.Settings,
                    isSelected = currentMode == TaskManagementMode.CONFIGS,
                    onClick = { onModeChange(TaskManagementMode.CONFIGS) }
                )
            }
        }
    }
}

@Composable
private fun ModeToggleButton(
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme

    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(if (isSelected) colorScheme.primary.copy(alpha = 0.25f) else Color.Transparent)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon, null,
            tint = if (isSelected) colorScheme.primary else colorScheme.onBackground.copy(alpha = 0.4f),
            modifier = Modifier.size(24.dp)
        )
    }
}
