package mob.alarm.solupp.features.common.alarm_tasks.stepAway
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

import androidx.compose.ui.text.style.TextOverflow

// ============================================================
// UPDATED TASK TITLE SECTION
// ============================================================
@Composable
private fun TaskTitleSection(
    title: String,
    statusText: String,
    isCompleted: Boolean,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    
    Column(modifier = modifier) {
        Text(
            title,
            color = colorScheme.onBackground.copy(alpha = if (isCompleted) 0.5f else 0.8f),
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            statusText,
            color = if (isCompleted)
                colorScheme.onBackground.copy(alpha = 0.3f)
            else
                colorScheme.primary.copy(alpha = 0.6f),
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
