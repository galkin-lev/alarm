// PermissionDialog.kt
package mob.alarm.solupp.features.settings.permissions.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import mob.alarm.solupp.features.settings.permissions.PermissionToShow
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionNoticeBottomSheet(
    permission: PermissionToShow,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    var isAgreed by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )
    val listState = rememberLazyListState()
    var hasScrolledToEnd by remember { mutableStateOf(false) }
    val appDataStore: AppDataStore = koinInject() // needed for enabling app modification permission

    // Check if user has scrolled to the end
    LaunchedEffect(listState.isScrollInProgress, listState.layoutInfo.visibleItemsInfo) {
        if (listState.layoutInfo.visibleItemsInfo.isNotEmpty()) {
            val lastVisibleItem = listState.layoutInfo.visibleItemsInfo.last()
            val totalItems = listState.layoutInfo.totalItemsCount
            hasScrolledToEnd = lastVisibleItem.index == totalItems - 1
        }
    }

    // Checkbox can only be checked if scrolled to end
    val canCheck = hasScrolledToEnd

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        sheetGesturesEnabled = false,
        scrimColor = Color.Black.copy(alpha = 0.7f),
        tonalElevation = 15.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 26.dp)
        ) {
            // Header Row with Title
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: Title
                Text(
                    text = permission.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.onSurface,
                    letterSpacing = 0.5.sp
                )
            }

            // Terms List Card
            val terms = getTerms(permission.id)

            if (terms.isNotEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(terms) { term ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "•",
                                    fontSize = 11.sp,
                                    color = colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.padding(end = 10.dp)
                                )
                                Text(
                                    text = term.lowercase(),
                                    fontSize = 11.sp,
                                    color = colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Navigation instruction (shown below the list)
            if (permission.instruction != null) {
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
                        text = permission.instruction,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurface.copy(alpha = 0.6f),
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Agreement Checkbox
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = canCheck) {
                        isAgreed = !isAgreed
                    },
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = isAgreed,
                    onCheckedChange = {
                        if (canCheck) {
                            isAgreed = it
                        }
                    },
                    enabled = canCheck
                )
                Text(
                    text = if (canCheck) {
                        "i understand and agree to the terms above"
                    } else {
                        "please read all terms above to continue"
                    },
                    fontSize = 11.sp,
                    color = if (canCheck) {
                        if (isAgreed) colorScheme.onSurface else colorScheme.onSurface.copy(alpha = 0.6f)
                    } else {
                        colorScheme.onSurface.copy(alpha = 0.4f)
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Close Button
            Button(
                onClick = {
                    if (isAgreed) {
                        // Save to DataStore for app modifications

                        coroutineScope.launch {
                            if (permission.id == "app_modifications") {
                                appDataStore.setAppModificationsMode(true)
                            }
                            // Then call onConfirm and dismiss
                            onConfirm()
                        }
                    } else {
                        coroutineScope.launch {
                            onDismiss()
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.inverseOnSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
                    .height(44.dp)
            ) {
                Text(
                    text = if (isAgreed) "accept & continue" else "close",
                    fontSize = 13.sp,
                    color = colorScheme.onSurface,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

// Helper functions
private fun getTerms(permissionId: String): List<String> {
    return when (permissionId) {
        "app_modifications" -> listOf(
            "the alarm will automatically restart if you try to close it without completing required actions",
            "you won't be able to dismiss the alarm by swiping it away or pressing back",
            "the alarm interface will stay active until all tasks are completed",
            "this prevents accidental or intentional alarm dismissal without completing it"
        )
        "overlay" -> listOf(
            "the alarm will appear on top of other apps when it's ringing",
            "you won't be able to hide the alarm behind other applications",
            "the overlay only appears during active alarms and disappears once dismissed",
        )
        "full_screen_intent" -> listOf(
            "the alarm will show as a full-screen notification on your lock screen",
            "You won't be able to disable the alarm without either dismissing it or force-stopping the app — even when your phone is locked",
            "the full-screen notification only appears when the alarm is active",
        )
        else -> listOf(
            "this permission is required for the app to function properly",
            "it will only be used for alarm functionality",
            "no data will be collected or shared without your consent",
            "you can revoke this permission at any time in settings"
        )
    }
}