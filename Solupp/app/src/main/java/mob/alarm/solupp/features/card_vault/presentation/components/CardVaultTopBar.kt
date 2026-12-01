package mob.alarm.solupp.features.card_vault.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import mob.alarm.solupp.features.card_vault.CardVaultEvent
import mob.alarm.solupp.features.card_vault.CardVaultUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardVaultTopBar(
    uiState: CardVaultUiState,
    onEvent: (CardVaultEvent) -> Unit = {},
    onNavigateBack: () -> Unit = {},
    showConfirmation: (String, () -> Unit) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val textColor = colorScheme.onBackground.copy(alpha = 0.8f)
    val backColor = colorScheme.onSurface.copy(alpha = 0.68f)
    val coroutineScope = rememberCoroutineScope()

    var showDropdown by remember { mutableStateOf(false) }
    var isSearchActive by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    // Confirmation bottom sheet state
//    var showConfirmationSheet by remember { mutableStateOf(false) }
    var confirmationMessage by remember { mutableStateOf("") }
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val isSelectionMode = uiState.isSelectionMode
    val selectedCount = uiState.selectedCount
    val totalFiltered = uiState.filteredSentences.size
    val allSelected = isSelectionMode && (selectedCount == totalFiltered && totalFiltered > 0  || totalFiltered == 0 && selectedCount > 0) // all selected || something is selected when totalFiltered=0

    // Check if all selected are suspended
    val allSelectedSuspended = if (isSelectionMode) {
        val selectedIds = uiState.selectedSentenceIds
        val selectedSentences = uiState.allSentences.filter {
            selectedIds.contains(it.sentence.id)
        }
        selectedSentences.isNotEmpty() && selectedSentences.all { it.sentence.suspended }
    } else false

    // Helper to show confirmation
//    fun showConfirmation(message: String, action: () -> Unit) {
//        confirmationMessage = message
//        pendingAction = action
//        showConfirmationSheet = true
//        showDropdown = false
//    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.8.dp)
            .height(40.dp)
            .background(color = MaterialTheme.colorScheme.background),
    ) {

        Spacer(Modifier.weight(1f))

        // Top row: Back + Title/Search + Actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .padding(end = 9.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start
        ) {
            // Back button (closes search if active)
            Icon(
                modifier = Modifier
                    .padding(start = 14.dp, end = 9.dp, top = 4.dp)
                    .size(15.5.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        if (isSearchActive) {
                            isSearchActive = false
                            onEvent(CardVaultEvent.UpdateSearchQuery(""))
                        } else {
                            onNavigateBack()
                        }
                    },
                imageVector = Icons.Default.ArrowBackIosNew,
                tint = backColor,
                contentDescription = if (isSearchActive) "close search" else "go back",
            )

            Spacer(modifier = Modifier.width(4.dp))

            // Title or Search Field
            if (isSearchActive) {
                BasicTextField(
                    value = uiState.searchQuery,
                    onValueChange = { onEvent(CardVaultEvent.UpdateSearchQuery(it)) },
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp)
                        .focusRequester(focusRequester),
                    textStyle = TextStyle(
                        color = textColor,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        platformStyle = PlatformTextStyle(
                            includeFontPadding = false
                        )
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    singleLine = true,
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                        ) {
                            if (uiState.searchQuery.isEmpty()) {
                                Text(
                                    text = "search cards",
                                    color = textColor.copy(alpha = 0.5f),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                            innerTextField()
                        }
                    }
                )

                LaunchedEffect(isSearchActive) {
                    if (isSearchActive) {
                        focusRequester.requestFocus()
                    }
                }
            } else {
                // Title
                Text(
                    text = "card vault",
                    color = textColor,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f).offset(y = 2.dp)  .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            onNavigateBack()
                        },
                )
            }

            // Right: Search + Dropdown
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Search Icon - transforms to close/clear when search is active
                if (isSearchActive) {
                    IconButton(
                        onClick = {
                            if (uiState.searchQuery.isNotEmpty()) {
                                onEvent(CardVaultEvent.UpdateSearchQuery(""))
                                focusRequester.requestFocus()
                            } else {
                                isSearchActive = false
                            }
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "clear search",
                            tint = textColor.copy(alpha = 0.7f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                } else {
                    IconButton(
                        onClick = {
                            isSearchActive = true
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = "search",
                            tint = textColor.copy(alpha = 0.7f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Three dots dropdown - USING POPUP INSTEAD OF DROPDOWNMENU
                Box(
                    modifier = Modifier.wrapContentSize()
                ) {
                    IconButton(
                        onClick = { showDropdown = !showDropdown },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Default.MoreVert,
                            contentDescription = "more options",
                            tint = textColor.copy(alpha = 0.7f),
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    // Popup dropdown - OVERLAY that doesn't affect layout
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
                            offset = popupOffset, // Position below the button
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
                                    .background(
                                        color = colorScheme.background
                                    ),
                                colors = CardDefaults.cardColors(
                                    containerColor = Color.Transparent
                                ),
                                elevation = CardDefaults.cardElevation(0.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth(0.5f)
//                                        .width(200.dp)
                                ) {
                                    // Selection mode toggle
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                if (isSelectionMode) "exit selection" else "select mode",
                                                fontSize = 11.3.sp,
                                                fontWeight = FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            if (isSelectionMode) {
                                                coroutineScope.launch {
                                                    showDropdown = false
                                                    delay(100)
                                                    onEvent(CardVaultEvent.ClearSelection)
                                                    onEvent(CardVaultEvent.ToggleSelectionMode(false))
                                                }
                                            } else {
                                                coroutineScope.launch {
                                                    delay(20)
                                                onEvent(CardVaultEvent.ToggleSelectionMode(true))
                                                }
                                            }
                                        },
                                        leadingIcon = {
                                            Icon(
                                                if (isSelectionMode) Icons.Default.CheckCircle else Icons.Default.Circle,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    )

                                    HorizontalDivider(
                                        Modifier.padding(horizontal = 10.dp),
                                        thickness = 0.7.dp,
                                        color = colorScheme.outline.copy(0.25f)
                                    )

                                    // Select All / Deselect All
                                    if (isSelectionMode && (totalFiltered>0 || selectedCount>0)) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    if (allSelected) "deselect (${selectedCount})" else "select all (${totalFiltered})",
                                                    fontSize = 11.3.sp,
                                                    fontWeight = FontWeight.Normal
                                                )
                                            },
                                            onClick = {
                                                coroutineScope.launch {
                                                    delay(20)
                                                  onEvent(CardVaultEvent.SelectAllSentences(!allSelected))
                                                }
                                                // ✅ Keep dropdown open
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    if (allSelected) Icons.Default.Deselect else Icons.Default.SelectAll,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        )
                                    }

                                    // Show/Hide Suspended
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                uiState.showSuspended?.let {if (uiState.showSuspended == true) "hide suspended" else  "only suspended" } ?: "include all",
                                                fontSize = 11.3.sp,
                                                fontWeight = FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            onEvent(CardVaultEvent.ToggleShowSuspended)
                                            // ✅ Keep dropdown open
                                        },
                                        leadingIcon = {
                                            Icon(
                                                uiState.showSuspended?.let { if (uiState.showSuspended == true) Icons.Default.VisibilityOff else Icons.Default.History } ?: Icons.Default.Visibility,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    )



                                    // Selection-only actions
                                    if (isSelectionMode && selectedCount > 0) {

                                        HorizontalDivider(
                                        Modifier.padding(horizontal = 10.dp),
                                        thickness = 0.7.dp,
                                        color = colorScheme.outline.copy(0.25f)
                                    )
                                        // Suspend/Unsuspend Selected
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    if (allSelectedSuspended) "unsuspend" else "suspend",
                                                    fontSize = 11.3.sp,
                                                    fontWeight = FontWeight.Normal,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            },
                                            onClick = {
                                                val action = if (allSelectedSuspended) {
                                                    CardVaultEvent.BulkToggleSuspendedSelected(false)
                                                } else {
                                                    CardVaultEvent.BulkToggleSuspendedSelected(true)
                                                }
                                                showConfirmation(
                                                    if (allSelectedSuspended) "selected cards will be unsuspended" else "selected cards will be suspended",
                                                    { onEvent(action) }
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    if (allSelectedSuspended) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        )

                                        // Reset Review Count
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    "reset review count",
                                                    fontSize = 11.3.sp,
                                                    fontWeight = FontWeight.Normal
                                                )
                                            },
                                            onClick = {
                                                val sentenceIds = uiState.selectedSentenceIds.toList()
                                                showConfirmation(
                                                    "review count for selected cards will be set to 0",
                                                    {
                                                        onEvent(CardVaultEvent.BulkResetReviewCount(sentenceIds))
//                                                        showDropdown = !showDropdown
                                                    }
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Default.Refresh,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        )

                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    "set tags",
                                                    fontSize = 11.3.sp,
                                                    fontWeight = FontWeight.Normal
                                                )
                                            },
                                            onClick = {

                                                onEvent(CardVaultEvent.ShowTagManagementDialog)
//                                                showConfirmation(
//                                                    "all tags for selected cards will be changed",
//                                                    {  }
//                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Default.Label,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        )

                                        // Clear All Tags
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    "clear all tags",
                                                    fontSize = 11.3.sp,
                                                    fontWeight = FontWeight.Normal
                                                )
                                            },
                                            onClick = {
                                                val sentenceIds = uiState.selectedSentenceIds.toList()
                                                showConfirmation(
                                                    "all tags for selected cards will be cleared",
                                                    {
                                                        onEvent(CardVaultEvent.BulkClearTags(sentenceIds))
                                                    }
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Default.LabelOff,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        )

                                        Divider()

                                        // Delete Selected
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    "delete",
                                                    fontSize = 11.3.sp,
                                                    fontWeight = FontWeight.Normal,
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                            },
                                            onClick = {
                                                showConfirmation(
                                                    "selected cards will be permanently deleted",
                                                    {
                                                        onEvent(CardVaultEvent.BulkDeleteSelected)
                                                        showDropdown = !showDropdown
                                                    }
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Default.Delete,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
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

    // ============================================================
    // CONFIRMATION BOTTOM SHEET
    // ============================================================

}