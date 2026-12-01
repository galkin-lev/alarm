package mob.alarm.solupp.features.common.edit_alarm.presentation.taskManagement.components


import android.net.Uri
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import mob.alarm.solupp.core.ui.theme.LocalAlarmBackgroundImage
import mob.alarm.solupp.core.ui.theme.LocalSurfaceOpacity
import mob.alarm.solupp.features.common.alarm_tasks.TaskManagementViewModel
import mob.alarm.solupp.features.common.alarm_tasks.data.TaskId
import mob.alarm.solupp.features.common.edit_alarm.presentation.taskManagement.getTaskDescription
import mob.alarm.solupp.features.common.edit_alarm.presentation.taskManagement.getTaskTitle
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import java.io.File


@Composable
fun TaskSelectionCard(
    taskId: TaskId,
    isSelected: Boolean,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onToggleSelect: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val surfaceOpacity = LocalSurfaceOpacity.current
    val textAlpha = 1f - surfaceOpacity * 0.2f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isExpanded) { onToggleExpand() }
            .animateContentSize(),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected)
                colorScheme.surfaceVariant.copy(alpha = 0.8f)
            else
                colorScheme.surface.copy(alpha = 0.92f)
        ),
        border = when {
            isSelected -> BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.4f))
            isExpanded -> BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.6f))
            else -> BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.3f))
        },
        elevation = CardDefaults.cardElevation(if (isExpanded) 8.dp else 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            // Header row – no icon, just title + description
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = getTaskTitle(taskId),
                        color = if (isSelected) colorScheme.primary.copy(alpha = textAlpha)
                        else colorScheme.onBackground.copy(alpha = textAlpha),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = if (isSelected) "selected" else getTaskDescription(taskId),
                        color = if (isSelected) colorScheme.primary.copy(alpha = 0.6f)
                        else colorScheme.onBackground.copy(alpha = 0.6f),
                        fontSize = 12.sp
                    )
                }

                // Right indicator: checkmark if selected, else expand arrow
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(50))
                            .background(colorScheme.primary.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = "selected",
                            tint = colorScheme.primary.copy(alpha = 0.7f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else {
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.Close else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (isExpanded) "collapse" else "expand",
                        tint = colorScheme.onBackground.copy(alpha = 0.4f),
                        modifier = Modifier.clickable { onToggleExpand() }
                    )
                }
            }

            // Expanded preview (static demo)
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(tween(300)) + fadeIn(tween(300)),
                exit = shrinkVertically(tween(200)) + fadeOut(tween(200))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    HorizontalDivider(
                        color = colorScheme.outlineVariant.copy(alpha = 0.3f),
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    // Task‑specific preview content
                    TaskPreviewStatic(taskId = taskId)

                    Spacer(modifier = Modifier.height(16.dp))

                    // Select / Remove button
                    Button(
                        onClick = onToggleSelect,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSelected) colorScheme.error else colorScheme.primary,
                            contentColor = colorScheme.onPrimary
                        )
                    ) {
                        Text(
                            if (isSelected) "remove task" else "select task",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TaskPreviewStatic(taskId: TaskId) {
    val colorScheme = MaterialTheme.colorScheme
    // Static, non‑interactive preview for each task type
    when (taskId) {
        TaskId.LIGHT_LOCK -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Light Lock Preview", color = colorScheme.primary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(8.dp))
                // Fake progress bar
                LinearProgressIndicator(
                    progress = 0.8f,
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                    color = colorScheme.primary,
                    trackColor = colorScheme.surfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text("simulated sensor", color = colorScheme.onBackground.copy(alpha = 0.5f), fontSize = 11.sp)
                Spacer(modifier = Modifier.height(12.dp))
                // Disabled slider placeholder
                Button(
                    onClick = {},
                    enabled = false,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(disabledContainerColor = colorScheme.surfaceVariant)
                ) {
                    Text("swipe to complete", color = colorScheme.onBackground.copy(alpha = 0.3f))
                }
            }
        }
        TaskId.MATH -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Math Exercise Preview", color = colorScheme.primary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(8.dp))
                // Sample problem card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Text(
                        "24 + 17 = ?",
                        modifier = Modifier.padding(16.dp),
                        color = colorScheme.onBackground,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = "",
                    onValueChange = {},
                    enabled = false,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("answer") },
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledTextColor = colorScheme.onBackground.copy(alpha = 0.3f),
                        disabledBorderColor = colorScheme.outlineVariant
                    )
                )
            }
        }
        TaskId.CARD_RETYPE -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Card Retype Preview", color = colorScheme.primary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(8.dp))
                // Tag chip and mode selector (disabled)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(onClick = {}, label = { Text("tag: default") }, enabled = false)
                    AssistChip(onClick = {}, label = { Text("mode: typing") }, enabled = false)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {}, enabled = false, modifier = Modifier.weight(1f)) { Text("add") }
                    Button(onClick = {}, enabled = false, modifier = Modifier.weight(1f)) { Text("review") }
                }
            }
        }
        TaskId.OPEN_APP -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Open App Preview", color = colorScheme.primary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {},
                    enabled = false,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(disabledContainerColor = colorScheme.surfaceVariant)
                ) {
                    Icon(Icons.Default.OpenInBrowser, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("open ankiDroid", color = colorScheme.onBackground.copy(alpha = 0.3f))
                }
            }
        }
    }
}