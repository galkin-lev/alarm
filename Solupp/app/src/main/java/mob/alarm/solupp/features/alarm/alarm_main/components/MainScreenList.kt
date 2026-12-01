package mob.alarm.solupp.features.alarm.alarm_main.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mob.alarm.solupp.features.alarm.alarm_main.MainEvent
import mob.alarm.solupp.features.alarm.helpers.TimeHelper
import mob.alarm.solupp.features.common.data.Alarm


//@Composable
//fun MainScreenList(
//    alarms: List<Alarm>,
//    isLoading: Boolean,
//    onEvent: (MainEvent) -> Unit,
//    onNavigateToEditAlarm: (Long) -> Unit,
////    onAlarmRing: (Long) -> Unit,
//    modifier: Modifier = Modifier
//) {
//    when {
//        isLoading -> {
//            Box(
//                modifier = modifier,
//                contentAlignment = Alignment.Center
//            ) {
//                CircularProgressIndicator()
//            }
//        }
//        alarms.isEmpty() -> {
//            EmptyAlarmState(modifier = modifier)
//        }
//        else -> {
//            LazyColumn(
//                modifier = modifier
//                    .padding(horizontal = 16.dp),
//                verticalArrangement = Arrangement.spacedBy(8.dp)
//            ) {
//                items(
//                    items = alarms.filter { it.id != null },
//                    key = { it.id!! }
//                ) { alarm ->
//                    AlarmListItem(
//                        alarm = alarm,
//                        onToggle = {
//                            onEvent(MainEvent.ToggleAlarm(alarm.id!!))
//                        },
//                        onEdit = {
//                            onNavigateToEditAlarm(alarm.id!!)
//                        },
//                        onDelete = {
//                            onEvent(MainEvent.DeleteAlarm(alarm.id!!))
//                        },
////                        onRing = {
////                            onAlarmRing(alarm.id!!)
////                        }
//                    )
//                }
//            }
//        }
//    }
//}
//
//@Composable
//fun EmptyAlarmState(modifier: Modifier = Modifier) {
//    Column(
//        modifier = modifier,
//        horizontalAlignment = Alignment.CenterHorizontally,
//        verticalArrangement = Arrangement.Center
//    ) {
//        Icon(
//            imageVector = Icons.Default.Alarm,
//            contentDescription = "No Alarms",
//            modifier = Modifier.size(80.dp),
//            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
//        )
//        Spacer(modifier = Modifier.height(16.dp))
//        Text(
//            text = "No alarms yet",
//            style = MaterialTheme.typography.headlineSmall,
//            color = MaterialTheme.colorScheme.onSurfaceVariant
//        )
//        Text(
//            text = "Tap the + button to add one",
//            style = MaterialTheme.typography.bodyMedium,
//            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
//        )
//    }
//}
//
//@Composable
//fun AlarmListItem(
//    alarm: Alarm,
//    onToggle: () -> Unit,
//    onEdit: () -> Unit,
//    onDelete: () -> Unit,
//    onRing: () -> Unit
//) {
//    Card(
//        modifier = Modifier
//            .fillMaxWidth()
//            .clickable { onEdit() },
//        colors = CardDefaults.cardColors(
//            containerColor = if (alarm.enabled)
//                MaterialTheme.colorScheme.surface
//            else
//                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
//        ),
//        elevation = CardDefaults.cardElevation(2.dp)
//    ) {
//        Row(
//            modifier = Modifier
//                .fillMaxWidth()
//                .padding(16.dp),
//            horizontalArrangement = Arrangement.SpaceBetween,
//            verticalAlignment = Alignment.CenterVertically
//        ) {
//            // Left: Time + Days + Label
//            Column(
//                modifier = Modifier.weight(1f)
//            ) {
//                Text(
//                    text = TimeHelper.toString(alarm.time),
//                    fontSize = 28.sp,
//                    fontWeight = FontWeight.Bold,
//                    color = if (alarm.enabled)
//                        MaterialTheme.colorScheme.onBackground
//                    else
//                        MaterialTheme.colorScheme.onSurfaceVariant
//                )
//                Text(
//                    text = "",
//                    fontSize = 13.sp,
//                    color = if (alarm.enabled)
//                        MaterialTheme.colorScheme.onSurfaceVariant
//                    else
//                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
//                )
//                if (!alarm.label.isNullOrEmpty()) {
//                    Text(
//                        text = alarm.label,
//                        fontSize = 14.sp,
//                        color = MaterialTheme.colorScheme.primary
//                    )
//                }
//            }
//
//            // Right: Ring + Toggle + Delete
//            Row(
//                horizontalArrangement = Arrangement.spacedBy(4.dp),
//                verticalAlignment = Alignment.CenterVertically
//            ) {
//                // Test Ring button (hidden in production)
//                IconButton(
//                    onClick = onRing,
//                    modifier = Modifier.size(32.dp)
//                ) {
//                    Icon(
//                        imageVector = Icons.Default.Notifications,
//                        contentDescription = "Test Ring",
//                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
//                        modifier = Modifier.size(18.dp)
//                    )
//                }
//                IconButton(
//                    onClick = onDelete,
//                    modifier = Modifier.size(36.dp)
//                ) {
//                    Icon(
//                        imageVector = Icons.Default.Delete,
//                        contentDescription = "Delete Alarm",
//                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
//                    )
//                }
//                Switch(
//                    checked = alarm.enabled,
//                    onCheckedChange = { onToggle() }
//                )
//            }
//        }
//    }
//}