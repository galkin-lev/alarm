package mob.alarm.solupp.features.alarm.alarm_main.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import mob.alarm.solupp.core.ui.theme.utils.noRippleClickable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainTopBar(
    isNotEmpty: Boolean,

    selectedCount: Int,
//    totalCount: Int,
    onSettingsClick: () -> Unit,
    onSelectAll: () -> Unit,
    onDeselectAll: () -> Unit,
    onSelectEnabled: () -> Unit,
    onDeselectEnabled: () -> Unit,
    onDeleteSelected: () -> Unit,
    onSkipSelected: () -> Unit,
    onEnableSelected: (Boolean) -> Unit,
    allSelected: Boolean,
    allEnabledSelected: Boolean,
    allSelectedEnabled: Boolean,
    allSelectedSkipped: Boolean,
    ) {
    val colorScheme = MaterialTheme.colorScheme
    val textColor = colorScheme.onBackground.copy(alpha = 0.8f)
    val backColor = colorScheme.onSurface.copy(alpha = 0.68f)

    val coroutineScope = rememberCoroutineScope()
    var showDropdown by remember { mutableStateOf(false) }

    val hasSelection = selectedCount > 0

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 15.2.dp, end = 9.dp, top = 8.dp)
            .wrapContentHeight()
            .padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start
    ) {
        // Menu button
        Icon(
            modifier = Modifier
                .size(17.dp)
                .offset(y = 2.dp)
                .noRippleClickable(onSettingsClick),
            imageVector = Icons.Default.Menu,
            tint = backColor,
            contentDescription = "menu",
        )

        Spacer(modifier = Modifier.width(14.dp))

        // Title - ALWAYS "Alarms"
        Text(
            text = "Alarms",
            color = textColor,
            fontSize = 17.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            modifier = Modifier.noRippleClickable(onSettingsClick).weight(1f)
        )

        // Three dots dropdown
        Box(
            modifier = Modifier.wrapContentSize()
        ) {
            IconButton(
                onClick = { showDropdown = !showDropdown },
                modifier = Modifier.size(36.dp),
                enabled = !isNotEmpty
            ) {
                Icon(
                    Icons.Default.MoreVert,
                    contentDescription = "more options",
                    tint = textColor.copy(alpha = 0.7f),
                    modifier = Modifier.size(22.dp)
                )
            }

            if (showDropdown) {
                val density = LocalDensity.current
                val popupOffset = remember(density) {
                    IntOffset(
                        x = with(density) { 2.dp.toPx() }.toInt(),
                        y = with(density) { 37.dp.toPx() }.toInt()
                    )
                }

                Popup(
                    alignment = Alignment.TopEnd,
                    offset = popupOffset,
                    onDismissRequest = { showDropdown = false },
                    properties = PopupProperties(
                        focusable = true,
                        dismissOnBackPress = true,
                        dismissOnClickOutside = true
                    )
                ) {
                    Card(
                        modifier = Modifier
                            .wrapContentWidth()
                            .border(
                                width = 0.7.dp,
                                color = colorScheme.outline.copy(alpha = 0.25f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .padding(vertical = 3.5.dp, horizontal = 1.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(color = colorScheme.background),
                        colors = CardDefaults.cardColors(
                            containerColor = Color.Transparent
                        ),
                        elevation = CardDefaults.cardElevation(0.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth(0.5f)                                    .clip(RoundedCornerShape(12.dp))

                        ) {
                            // ============================================
                            // SELECTION SECTION - Always visible
                            // ============================================

                            // Select All / Deselect All - with icon
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (allSelected) "deselect all" else "select all",
                                        fontSize = 11.3.sp,
                                        fontWeight = FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    coroutineScope.launch {
                                        if (allSelected) {
                                            onDeselectAll()
                                        } else {
                                            onSelectAll()
                                        }
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        if (allSelected) Icons.Default.Deselect else Icons.Default.SelectAll,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth().clickable{ coroutineScope.launch {
                                        if (allEnabledSelected) {
                                            onDeselectEnabled()
                                        } else {
                                            onSelectEnabled()
                                        }
                                    }}
                                    .horizontalScroll(rememberScrollState()).padding(vertical = 10.dp, horizontal = 27.dp),
                                horizontalArrangement = Arrangement.Start
                            ) {
                                Text(
                                    if (allEnabledSelected) "deselect enabled" else "select enabled",
                                    fontSize = 11.3.sp,
                                    fontWeight = FontWeight.Normal,
                                    maxLines = 1,
                                    modifier = Modifier
                                )
                            }


                            // ============================================
                            // DIVIDER - Only when there's selection
                            // ============================================
                            if (hasSelection) {
                                Divider(
                                    Modifier.padding(horizontal = 10.dp),
                                    thickness = 0.7.dp,
                                    color = colorScheme.outline.copy(0.25f)
                                )

                                // ============================================
                                // ACTION SECTION - Only visible when has selection
                                // ============================================

                                // Enable / Disable - NORMAL color (not primary)
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 8.dp , end = 8.dp , top = 12.dp , bottom = 4.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    color = colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                ) {
                                    Text(
                                        if (allSelectedEnabled) "disable" else "enable",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colorScheme.onSurface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(

                                            ) {
                                                coroutineScope.launch {
                                                    showDropdown = false
                                                    delay(100)
                                                    onEnableSelected(!allSelectedEnabled)
                                                }
                                            }
                                            .padding(vertical = 8.dp),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }

                                // Skip / Unskip - NORMAL color (not primary)
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    color = colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                ) {
                                    Text(
                                        if (allSelectedSkipped) "unskip" else "skip",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colorScheme.onSurface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(

                                            ) {
                                                coroutineScope.launch {
                                                    showDropdown = false
                                                    delay(100)
                                                    onSkipSelected()
                                                }
                                            }
                                            .padding(vertical = 8.dp),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }

                                // Delete - WITH weight(1f)
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 8.dp , end = 8.dp , bottom = 12.dp , top = 4.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    color = colorScheme.error.copy(alpha = 0.1f)
                                ) {
                                    Text(
                                        "delete",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colorScheme.error,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable() {
                                                coroutineScope.launch {
                                                    showDropdown = false
                                                    delay(100)
                                                    onDeleteSelected()
                                                }
                                            }
                                            .padding(vertical = 8.dp),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}