package mob.alarm.solupp.features.card_vault.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import mob.alarm.solupp.core.navigation.koinScopedViewModel
import mob.alarm.solupp.core.ui.theme.LocalIsDark
import mob.alarm.solupp.core.ui.theme.LocalSurfaceOpacity
import mob.alarm.solupp.features.card_vault.CardVaultEvent
import mob.alarm.solupp.features.card_vault.CardVaultUiState
import mob.alarm.solupp.features.card_vault.CardVaultViewModel
import mob.alarm.solupp.features.card_vault.card_vault_textEditor.CardVaultTextEditor
//import mob.alarm.solupp.features.card_vault.data.CardRetypeMetadata
import mob.alarm.solupp.features.card_vault.data.CardRetypeSentence
import mob.alarm.solupp.features.card_vault.data.SentenceWithTags
import mob.alarm.solupp.features.card_vault.presentation.components.CardVaultFilterRow
import mob.alarm.solupp.features.card_vault.presentation.components.OverlayTagsRow
import mob.alarm.solupp.features.card_vault.presentation.components.TagFilterDialog
import mob.alarm.solupp.features.card_vault.presentation.components.TagSelectionDialog
import mob.alarm.solupp.features.card_vault.presentation.components.cardVaultListItem.CardVaultItem
import mob.alarm.solupp.features.card_vault.presentation.components.confirmationDialog.ConfirmationDialog
import mob.alarm.solupp.features.card_vault.presentation.components.confirmationDialog.ConfirmationState
import org.koin.androidx.compose.koinViewModel

@Composable
fun CardVaultScreen(
    onNavigateToSettingsHub: () -> Unit
) {
    val viewModel: CardVaultViewModel = koinScopedViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    CardVaultScreenContent(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onNavigateToSettingsHub = onNavigateToSettingsHub
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardVaultScreenContent(
    uiState: CardVaultUiState,
    onEvent: (CardVaultEvent) -> Unit,
    onNavigateToSettingsHub: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val coroutineScope = rememberCoroutineScope()

    // Create confirmation state
    val confirmationState = remember { ConfirmationState() }

    // Helper to show confirmation - can be called from anywhere
    fun showConfirmation(message: String, action: () -> Unit) {
        confirmationState.showConfirmation(message, action)
    }

    BackHandler {
        if(uiState.selectedSentenceIds.isNotEmpty()){
//            onEvent(CardVaultEvent.SelectAllSentences(false))
            onEvent(CardVaultEvent.ToggleSelectionMode(false))
        }else {

            onNavigateToSettingsHub()
        }
    }

    // Dialog state
    var editingContent by remember { mutableStateOf("") }
    var editingTagIds by remember { mutableStateOf<List<Long>>(emptyList()) }

    // Sync with ViewModel state
    LaunchedEffect(uiState.showEditSentenceDialog) {
        if (uiState.showEditSentenceDialog) {
            val sentenceId = uiState.editingSentenceId
            if (sentenceId != null) {
                val sentence = uiState.allSentences.find { it.sentence.id == sentenceId }
                if (sentence != null) {
                    editingContent = sentence.sentence.content
                    editingTagIds = sentence.tags.map { it.id }
                }
            } else {
                editingContent = ""
                editingTagIds = emptyList()
            }
        }
    }

    val isSelectionMode = uiState.isSelectionMode
    val totalFiltered = uiState.filteredSentences.size


    val showCombinedRow =   uiState.selectedTagIds.size < 4

    Scaffold(
        topBar = {
            CardVaultTopBar(
                uiState = uiState,
                onEvent = { event -> onEvent(event) },
                onNavigateBack = { onNavigateToSettingsHub() },
                showConfirmation = { message, action -> showConfirmation(message, action) }
            )
        },
        floatingActionButton = {
            if (!isSelectionMode) {
                FloatingActionButton(
                    onClick = { onEvent(CardVaultEvent.ShowEditSentenceDialog(null)) },
                    containerColor = colorScheme.onSecondary,
                    contentColor = colorScheme.onSurface.copy(0.75f)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Card")
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // ============================================================
            // FILTER OVERLAY ROW
            // ============================================================
            CardVaultFilterRow(
                totalFiltered = totalFiltered,
                isFiltering = uiState.isFiltering,
                selectedTagIds = uiState.selectedTagIds,
                allTags = uiState.allTags,
                sortType = uiState.sortType,
                sortAscending = uiState.sortAscending,
//                onRemoveTagFilter = { onEvent(CardVaultEvent.ClearTagFromFilters(it)) },
                onShowTagsSelectionDialog = { onEvent(CardVaultEvent.ShowTagFilterDialog) },
                onSetSortType = { onEvent(CardVaultEvent.SetSortType(it)) },
                onToggleSortDirection = { onEvent(CardVaultEvent.ToggleSortDirection) },
                deselectedTagIds = uiState.deselectedTagIds,
            )

            // Content
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                // 1. LazyColumn content (scrollable list)
                when {
                    uiState.isLoading -> {
//                        Box(
//                            modifier = Modifier.fillMaxSize(),
//                            contentAlignment = Alignment.Center
//                        ) {
//                            CircularProgressIndicator()
//                        }
                    }

                    uiState.error != null -> {
                        // Error state
                    }

                    uiState.filteredSentences.isEmpty() -> {
                        EmptyCardVault(
                            isFiltering = uiState.isFiltering
                        )
                    }

                    else -> {
                        CardVaultList(
                            sentences = uiState.filteredSentences,
                            onEditCard = { sentenceId ->
                                onEvent(CardVaultEvent.ShowEditSentenceDialog(sentenceId))
                            },
                            onToggleSuspended = { sentenceId ->
                                onEvent(CardVaultEvent.ToggleSuspended(sentenceId))
                            },
                            isSelectionMode = isSelectionMode,
                            isSelected = { sentenceId ->
                                uiState.selectedSentenceIds.contains(sentenceId)
                            },
                            onToggleSelection = { sentenceId ->
                                onEvent(CardVaultEvent.ToggleSentenceSelection(sentenceId))
                            },
                            onDeleteCard = { onEvent(CardVaultEvent.DeleteSentence(it)) },
                            showFirstRow = uiState.selectedTagIds.isNotEmpty() || uiState.deselectedTagIds.isNotEmpty(),

                            showSecondRow = uiState.selectedTagIds.isNotEmpty() && uiState.deselectedTagIds.isNotEmpty() && !showCombinedRow,
                        )
                    }
                }

                val overlayModifier = remember(uiState.selectedTagIds, uiState.deselectedTagIds) {
                    if(uiState.selectedTagIds.isNotEmpty() || uiState.deselectedTagIds.isNotEmpty()){
                        Modifier.fillMaxWidth().background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    colorScheme.background.copy(alpha = 0.8f),
                                    colorScheme.background.copy(alpha = 0.4f),
                                    Color.Transparent
                                )

                            )
                        )

                    }else{
                        Modifier.fillMaxWidth()
                    }
                }

                // 2. Gradient overlay - drawn ON TOP of the LazyColumn
                Box(
                    modifier = overlayModifier
                        .align(Alignment.TopCenter)
                        .pointerInput(Unit) {
                            // Allow touch events to pass through to the list below
                        }
                ) {




                    OverlayTagsRow(
                        selectedTagIds = uiState.selectedTagIds,
                        allTags = uiState.allTags,
                        onRemoveTagFilter = { onEvent(CardVaultEvent.ClearTagFromFilters(it)) },
                        deselectedTagIds = uiState.deselectedTagIds,
                        showCombinedRow = showCombinedRow,
                    )
                }
            }
        }

        // ============================================================
        // EDIT SENTENCE DIALOG
        // ============================================================
        val editingSentence = remember(
            uiState.showEditSentenceDialog, uiState.editingSentenceId,
            uiState.filteredSentences
        ) {
            if (uiState.showEditSentenceDialog) {
                uiState.editingSentenceId?.let { uiState.getSentence(it) }
            } else {
                null
            }
        }

        if (uiState.showEditSentenceDialog) {

            val selectedTags = uiState.editingSentenceTags.mapNotNull { tagId ->
                uiState.tagMap[tagId]
            }
            val card = remember(editingSentence?.sentence) {
                editingSentence?.sentence ?: CardRetypeSentence(
                    id = -1L,
                    content = "",
                    suspended = false,
                )

            }


            CardVaultTextEditor(
                onDismiss = {
                    onEvent(CardVaultEvent.DismissEditSentenceDialog)
                },
                onSave = { card ->
                    onEvent(

                        CardVaultEvent.UpdateCurrentCard(
                            updatedCard = card,
                        )

                    )
                },
                onDelete = {
                    // Fixed: Show confirmation with proper action
                    val sentenceId = editingSentence?.sentence?.id
                    if (sentenceId != null) {
                        showConfirmation(
                            "permanently delete card #${sentenceId}",
                            {
                                coroutineScope.launch {
                                    // First dismiss the dialog
                                    onEvent(CardVaultEvent.DismissEditSentenceDialog)
                                    // Then delete the sentence
                                    onEvent(CardVaultEvent.DeleteSentence(sentenceId))
                                }
                            }
                        )
                    }
                },
                onSuspend = {
                    editingSentence?.sentence?.id?.let { id ->
                        onEvent(CardVaultEvent.ToggleSuspended(id))
                    }
                },
                onOpenTagManagementDialog = {
                    onEvent(CardVaultEvent.ShowTagManagementDialog)
                },
                sentence = card,
                selectedTags = selectedTags,
                showMoreHoriz = uiState.editingSentenceId != null
            )
        }

        // ============================================================
        // TAG MANAGEMENT DIALOG (OUTSIDE SCAFFOLD)
        // ============================================================
        if (uiState.showTagManagementDialog) {

            if (uiState.selectedCount == 0) {
                TagSelectionDialog(
                    title = "tags",
                    availableTags = uiState.allTags,
                    selectedTagIds = uiState.editingSentenceTags,
                    onDismiss = { onEvent(CardVaultEvent.DismissTagManagementDialog) },
                    onConfirm = { selectedIds ->
                        onEvent(CardVaultEvent.UpdateEditingTags(selectedIds))
                    },
                    onCreateTag = { name, color, onSuccess ->
                        onEvent(CardVaultEvent.CreateTag(name, color, onSuccess))
                    },
                    onEditTag = { tag ->
                        onEvent(CardVaultEvent.UpdateTag(tag))
                    },
                    onDeleteTag = { tagId ->
                        onEvent(CardVaultEvent.DeleteTag(tagId))
                    }
                )
            } else {
                val commonTags = getCommonTagIdsAcrossSelected(
                    selectedIds = uiState.selectedSentenceIds,
                    allSentences = uiState.allSentences
                )

                TagFilterDialog(
                    title = "set tags",
                    availableTags = uiState.allTags,
                    onDismiss = {
                        onEvent(CardVaultEvent.DismissTagManagementDialog)
                    },
                    onConfirm = { selectedIds, deselectedIds ->
                        onEvent(CardVaultEvent.BulkSetTagsToSelected(selectedIds, deselectedIds))
                    },
                    onCreateTag = { name, color, onSuccess ->
                        onEvent(CardVaultEvent.CreateTag(name, color, onSuccess))
                    },
                    onEditTag = { onEvent(CardVaultEvent.UpdateTag(it)) },
                    onDeleteTag = { onEvent(CardVaultEvent.DeleteTag(it)) },
                    selectedTags = commonTags,
                    deselectedTags = emptySet(),
                    radioButtonAlwaysEnabled = true,
                )
            }
        }

        // ============================================================
        // TAG FILTER DIALOG
        // ============================================================
        if (uiState.showTagFilterDialog) {
            TagFilterDialog(
                title = "filter by tags",
                availableTags = uiState.allTags,
                onDismiss = { onEvent(CardVaultEvent.DismissTagFilterDialog) },
                onConfirm = { selectedIds, deselectedIds ->
                    onEvent(
                        CardVaultEvent.SetFilterTags(
                            includeTagIds = selectedIds,
                            excludeTagIds = deselectedIds
                        )
                    )
                },
                onCreateTag = { name, color, onSuccess ->
                    onEvent(CardVaultEvent.CreateTag(name, color, onSuccess))
                },
                onEditTag = { onEvent(CardVaultEvent.UpdateTag(it)) },
                onDeleteTag = { onEvent(CardVaultEvent.DeleteTag(it)) },
                selectedTags = uiState.selectedTagIds,
                deselectedTags = uiState.deselectedTagIds,
                radioButtonAlwaysEnabled = false,
            )
        }
    }

    // ============================================================
    // CONFIRMATION BOTTOM SHEET (MOVED OUTSIDE SCAFFOLD)
    // ============================================================
    if (confirmationState.showConfirmationSheet) {
        val sheetState = rememberModalBottomSheetState(
            skipPartiallyExpanded = true
        )
        ConfirmationDialog(
            sheetState = sheetState,
            confirmationState = confirmationState,
            coroutineScope = coroutineScope,
            colorScheme = colorScheme
        )
    }
}

// ============================================================
// HELPER FUNCTIONS
// ============================================================

private fun getCommonTagIdsAcrossSelected(
    selectedIds: Set<Long>,
    allSentences: List<SentenceWithTags>
): Set<Long> {
    if (selectedIds.isEmpty()) return emptySet()

    val selectedSentences = allSentences
        .filter { it.sentence.id in selectedIds }

    if (selectedSentences.isEmpty()) return emptySet()
    if (selectedSentences.size == 1) {
        return selectedSentences.first().tags.map { it.id }.toSet()
    }

    val firstSentenceTagIds = selectedSentences.first().tags.map { it.id }.toSet()

    return selectedSentences.drop(1).fold(firstSentenceTagIds) { acc, sentenceWithTags ->
        val sentenceTagIds = sentenceWithTags.tags.map { it.id }.toSet()
        acc.intersect(sentenceTagIds)
    }
}

// ============================================================
// EMPTY STATE
// ============================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EmptyCardVault(
    isFiltering: Boolean
) {
    val colorScheme = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(all = 10.dp)
            .offset(y = (-30).dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            colorScheme.tertiaryContainer.copy(0.3f),
                            colorScheme.primary
                        ),
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Layers,
                contentDescription = "cards",
                tint = colorScheme.onSurface.copy(alpha = 0.8f),
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(modifier = Modifier.width(28.dp))
        Text(
            if (isFiltering) "no matching cards" else "no cards added",
            color = colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )


    }


}

// ============================================================
// CARD LIST
// ============================================================

@Composable
private fun CardVaultList(
    sentences: List<SentenceWithTags>,
    onEditCard: (Long) -> Unit,
    onDeleteCard: (Long) -> Unit,
    onToggleSuspended: (Long) -> Unit,
    isSelectionMode: Boolean,
    isSelected: (Long) -> Boolean,
    onToggleSelection: (Long) -> Unit,
    showFirstRow: Boolean = false,
    showSecondRow: Boolean = false
) {
    val colorScheme = MaterialTheme.colorScheme
    val shape = remember { RoundedCornerShape(12.dp) }
    val typography = MaterialTheme.typography
    val textStyle = remember { typography.bodyMedium }

    val showFirstRow = remember(showFirstRow) { showFirstRow}
    val showSecondRow = remember(showSecondRow) { showSecondRow}


    val isDark = LocalIsDark.current
    val isPureBlack = remember { colorScheme.background == Color.Black }
    val opacity = LocalSurfaceOpacity.current
    val cardColor = remember {
        when {
            isPureBlack -> {
                colorScheme.inverseOnSurface.copy(alpha = 0.22f + (opacity * 0.1f))
            }

            isDark -> {
                colorScheme.tertiaryFixedDim.copy(alpha = 0.14f + (opacity * 0.12f))
            }

            else -> {
                colorScheme.surfaceVariant.copy(alpha = 0.33f)
            }
        }
    }
    val selectedCardColor = remember {
        when {
            isDark -> {
                colorScheme.inverseOnSurface.copy(alpha = 0.66f)
            }

            else -> {
                colorScheme.tertiaryFixedDim.copy(alpha = 0.144f)
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(16.dp))
        ,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(horizontal = 9.dp)
    ) {
        item("spacer") {

                Spacer(Modifier.height(15.5.dp))






                AnimatedVisibility(
                    visible = showFirstRow,
                    enter = expandVertically(
                        animationSpec = tween(
                            durationMillis = 900,
                            easing = FastOutSlowInEasing
                        )
                    ),
                    exit = shrinkVertically(
                        animationSpec = tween(
                            durationMillis = 800,
                            easing = FastOutSlowInEasing
                        )
                    ),
                ) {
                    Text("", fontSize = 30.sp, modifier = Modifier.padding(5.8.dp))

                }




                AnimatedVisibility(
                    visible = showSecondRow,
                    enter = expandVertically(
                        animationSpec = tween(
                            durationMillis = 700,
                            easing = FastOutSlowInEasing
                        )
                    ),
                    exit = shrinkVertically(
                        animationSpec = tween(
                            durationMillis = 700,
                            easing = FastOutSlowInEasing
                        )
                    ),
                ) {

                    Text("", fontSize = 30.sp, modifier = Modifier.padding(5.5.dp))

                }




        }

        items(
            items = sentences,
            key = { it.sentence.id }
        ) { sentenceWithTags ->
            CardVaultItem(
                sentenceWithTags = sentenceWithTags,
                onEdit = { onEditCard(sentenceWithTags.sentence.id) },
                onDelete = { onDeleteCard(sentenceWithTags.sentence.id) },
                onToggleSuspended = { onToggleSuspended(sentenceWithTags.sentence.id) },
                isSelectionMode = isSelectionMode,
                isSelected = isSelected(sentenceWithTags.sentence.id),
                onToggleSelection = { onToggleSelection(sentenceWithTags.sentence.id) },
                shape = shape,
                cardColor = cardColor,
                selectedCardColor = selectedCardColor
            )
        }

        item("bottom"){
            Spacer(Modifier.height(100.dp))
        }


    }
}


