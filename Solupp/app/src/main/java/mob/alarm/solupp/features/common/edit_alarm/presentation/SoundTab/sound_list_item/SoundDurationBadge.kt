package mob.alarm.solupp.features.common.edit_alarm.components.sound_list_item

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.common.io.Files.getFileExtension


// no excess recompose , stable
@Composable
fun SoundDurationBadge(
    fileUri: String,
    isPlaying: Boolean,
    onPlayToggle: () -> Unit,
    duration: Int,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme

    val duration by remember { mutableStateOf(formatDuration(duration)) }


    Row(
        modifier = modifier
            .height(34.dp)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                shape = RoundedCornerShape(20.dp)
            )
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Duration with icon
        Row(
            modifier = Modifier
                .background(
                    color = colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(horizontal = 12.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.AccessTime,
                contentDescription = "Duration",
                modifier = Modifier.size(13.dp),
                tint = colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )

            Text(
                text = duration,
                fontSize = 12.sp,
                style = MaterialTheme.typography.bodySmall.copy(
                    platformStyle = PlatformTextStyle(
                        includeFontPadding = false
                    ),
                    lineHeight = 12.sp
                ),
                color = colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )

            // File extension badge
            Box(
                modifier = Modifier
                    .background(
                        color = colorScheme.primary.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(4.dp)
                    )
                    .padding(horizontal = 5.dp, vertical = 1.5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = ".${getFileExtension(fileUri)}",
                    fontSize = 9.sp,
                    style = MaterialTheme.typography.labelSmall.copy(
                        platformStyle = PlatformTextStyle(
                            includeFontPadding = false
                        ),
                        lineHeight = 9.sp
                    ),
                    color = colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Play button
        Box(
            modifier = Modifier
                .wrapContentSize(unbounded = true).size(28.dp)
                .clip(CircleShape)
                .background(
                    color = if (isPlaying)
                        colorScheme.primary.copy(alpha = 0.12f)
                    else
                        colorScheme.primary.copy(alpha = 0.08f)
                )
                .clickable { onPlayToggle() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                modifier = Modifier.size(18.dp),
                tint = colorScheme.primary
            )
        }
    }
}

public fun formatDuration(seconds: Int): String {
    val minutes = seconds / 60
    val remainingSeconds = seconds % 60
    return if (minutes > 0) {
        String.format("%d:%02d", minutes, remainingSeconds)
    } else {
        "${seconds}s"
    }
}

public val daysList = listOf('M', 'T', 'W', 'R', 'F', 'S', 'U')