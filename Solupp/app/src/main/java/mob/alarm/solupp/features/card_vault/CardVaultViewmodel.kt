package mob.alarm.solupp.features.card_vault

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import mob.alarm.solupp.features.card_vault.data.CardRetypeSentence
import mob.alarm.solupp.features.card_vault.data.CardVaultRepository
import mob.alarm.solupp.features.card_vault.data.SentenceWithTags
import mob.alarm.solupp.features.card_vault.data.Tag
import kotlin.collections.mapNotNull

class CardVaultViewModel(
    private val repository: CardVaultRepository,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    // ===== STATE =====
    private val _uiState = MutableStateFlow(CardVaultUiState())
    val uiState: StateFlow<CardVaultUiState> = _uiState.asStateFlow()

    // ===== METADATA CACHE =====
    private val metadataCache = mutableMapOf<Long, CardMetadata>()

    // ===== PERFORMANCE =====
    private val searchDebouncer = MutableStateFlow("")
    private val filterMutex = Mutex()
    private var filterJob: Job? = null
    private var loadJob: Job? = null
    private var isLoading = false  // ← ADD THIS

    init {
        setupSearchDebounce()
        observeTags()
        loadDataIncrementally()
    }

    // ============================================================
    // SEARCH DEBOUNCE
    // ============================================================

    private fun setupSearchDebounce() {
        viewModelScope.launch {
            searchDebouncer
                .debounce(150)
                .distinctUntilChanged()
                .collect { query ->
                    _uiState.update { state ->
                        state.copy(
                            filterConfig = state.filterConfig.copy(searchQuery = query)
                        )
                    }
                    applyFiltersAsync()
                }
        }
    }

    // ============================================================
    // EVENT HANDLER
    // ============================================================

    fun onEvent(event: CardVaultEvent) {
        when (event) {
            CardVaultEvent.LoadData -> loadDataIncrementally()
            CardVaultEvent.RefreshData -> refreshData()

            is CardVaultEvent.DeleteSentence -> deleteSentence(event.sentenceId)
            is CardVaultEvent.DeleteSentences -> deleteSentences(event.sentenceIds)
            is CardVaultEvent.ToggleSuspended -> toggleSuspended(event.sentenceId)
            is CardVaultEvent.UpdateCurrentCard -> updateCurrentCard(event.updatedCard)

            is CardVaultEvent.SetSentenceTags -> setSentenceTags(
                event.sentenceId,
                event.tagIds
            )

            is CardVaultEvent.CreateTag -> createTag(
                event.name,
                event.color,
                event.onSuccess
            )
            is CardVaultEvent.UpdateTag -> updateTag(event.tag)
            is CardVaultEvent.DeleteTag -> deleteTag(event.tagId)

            is CardVaultEvent.BulkResetReviewCount -> bulkResetReviewCount(
                event.sentenceIds
            )
            is CardVaultEvent.BulkClearTags -> bulkClearTags(event.sentenceIds)
            is CardVaultEvent.SetTagsForSelected -> setTagsForSelected(
                event.addTagIds,
                event.removeTagIds
            )

            is CardVaultEvent.UpdateSearchQuery -> {
                _uiState.update { state ->
                    state.copy(
                        filterConfig = state.filterConfig.copy(searchQuery = event.query)
                    )
                }
                searchDebouncer.value = event.query
            }

            is CardVaultEvent.SetFilterTags -> setFilterTags(
                event.includeTagIds,
                event.excludeTagIds
            )
            CardVaultEvent.ClearTagFilters -> clearTagFilters()
            is CardVaultEvent.ClearTagFromFilters -> clearTagFromFilters(event.tagId)
            CardVaultEvent.ToggleShowSuspended -> toggleShowSuspended()
            is CardVaultEvent.SetSortType -> setSortType(event.sortType)
            CardVaultEvent.ToggleSortDirection -> toggleSortDirection()

            is CardVaultEvent.ToggleSentenceSelection -> toggleSentenceSelection(
                event.sentenceId
            )
            is CardVaultEvent.SelectAllSentences -> selectAllSentences(event.select)
            CardVaultEvent.ClearSelection -> clearSelection()
            is CardVaultEvent.ToggleSelectionMode -> toggleSelectionMode(event.enabled)
            is CardVaultEvent.BulkSetTagsToSelected -> bulkSetTagsToSelected(
                event.selectedTagsId,
                event.deselectedTagsId
            )
            CardVaultEvent.BulkDeleteSelected -> bulkDeleteSelected()
            is CardVaultEvent.BulkToggleSuspendedSelected -> bulkToggleSuspendedSelected(
                event.suspended
            )

            is CardVaultEvent.ShowEditSentenceDialog -> showEditSentenceDialog(
                event.sentenceId
            )
            CardVaultEvent.DismissEditSentenceDialog -> dismissEditSentenceDialog()
            CardVaultEvent.ShowTagManagementDialog -> showTagManagementDialog()
            CardVaultEvent.DismissTagManagementDialog -> dismissTagManagementDialog()
            CardVaultEvent.DismissTagFilterDialog -> dismissTagFilterDialog()
            CardVaultEvent.ShowTagFilterDialog -> showTagFilterDialog()

            is CardVaultEvent.UpdateEditingTags -> updateEditingTags(event.tagIds)
            CardVaultEvent.ClearError -> clearError()
        }
    }

    // ============================================================
    // METADATA CACHE HELPERS
    // ============================================================

    private fun getCardMetadata(sentence: CardRetypeSentence): CardMetadata {
        return metadataCache.getOrPut(sentence.id) {
            CardMetadata(
                createdAt = sentence.createdAt,
                reviewCount = sentence.reviewCount,
                lastReviewed = sentence.lastReviewed
            )
        }
    }

    private fun invalidateMetadataCache(sentenceId: Long) {
        metadataCache.remove(sentenceId)
    }

    private fun buildMetadataCache(sentences: List<SentenceWithTags>): Map<Long, CardMetadata> {
        return sentences.associate { sentence ->
            sentence.sentence.id to getCardMetadata(sentence.sentence)
        }
    }

    // ============================================================
    // LOGGING HELPER
    // ============================================================

    private fun logState(tag: String, state: CardVaultUiState) {
        Log.d("CardVault-State", "$tag: visibleIds=${state.visibleIds.size}, filteredIds=${state.filteredIds.size}, sentenceIds=${state.sentenceIds.size}")
    }

    // ============================================================
    // INCREMENTAL LOADING - NO FILTERS APPLIED!
    // ============================================================

    private fun loadDataIncrementally() {
        loadJob?.cancel()
        filterJob?.cancel()

        loadJob = viewModelScope.launch(dispatcher) {
            isLoading = true  // ← SET LOADING FLAG

            _uiState.update {
                it.copy(isLoading = true, error = null)
            }

            try {
                val totalCount = repository.getTotalSentenceCount()

                if (totalCount == 0) {
                    withContext(Dispatchers.Main) {
                        _uiState.update {
                            it.copy(isLoading = false, error = null)
                        }
                    }
                    isLoading = false  // ← CLEAR LOADING FLAG
                    return@launch
                }

                val batchSize = 50
                var offset = 0
                val allSentences = mutableListOf<SentenceWithTags>()

                while (offset < totalCount && isActive) {
                    val batch = repository.loadSentencesBatch(offset, batchSize)

                    if (batch.isEmpty()) break

                    allSentences.addAll(batch)
                    offset += batch.size

                    Log.d("CardVault", "Loaded ${allSentences.size} cards, offset=$offset")

                    withContext(Dispatchers.Main) {
                        updateData(sentences = allSentences.toList())

                        val currentState = _uiState.value
                        Log.d("CardVault", "After updateData call: visibleIds=${currentState.visibleIds.size}, filteredIds=${currentState.filteredIds.size}")
                    }
                }

                if (!isActive) {
                    isLoading = false  // ← CLEAR LOADING FLAG
                    return@launch
                }

                withContext(Dispatchers.Main) {
                    updateData(sentences = allSentences)
                }

                isLoading = false  // ← CLEAR LOADING FLAG

            } catch (e: CancellationException) {
                isLoading = false  // ← CLEAR LOADING FLAG
                withContext(Dispatchers.Main) {
                    _uiState.update {
                        it.copy(isLoading = false, error = null)
                    }
                }
            } catch (e: Exception) {
                isLoading = false  // ← CLEAR LOADING FLAG
                withContext(Dispatchers.Main) {
                    _uiState.update {
                        it.copy(isLoading = false, error = e.message ?: "Failed to load data")
                    }
                }
            }
        }
    }
//    private fun observeTags() {
//        viewModelScope.launch {
//            repository.loadAllTagsFlow()
//                .catch { e -> Log.e("CardVault", "Tags flow error", e) }
//                .collect { tags ->
//                    val tagMap = tags.associateBy { it.id }
//                    _uiState.update { state ->
//                        state.copy(
//                            allTags = tags,
//                            tagMap = tagMap
//                        )
//                    }
//                }
//        }
//    }

    private fun observeTags() {
        viewModelScope.launch {
            repository.loadAllTagsFlow()
                .catch { e -> Log.e("CardVault", "Tags flow error", e) }
                .collect { tags ->
                    val tagMap = tags.associateBy { it.id }
                    val validIds = tagMap.keys

                    var configChanged = false

                    _uiState.update { state ->
                        val prunedSelected = state.filterConfig.selectedTagIds.intersect(validIds)
                        val prunedDeselected = state.filterConfig.deselectedTagIds.intersect(validIds)

                        configChanged =
                            prunedSelected.size != state.filterConfig.selectedTagIds.size ||
                                    prunedDeselected.size != state.filterConfig.deselectedTagIds.size

                        state.copy(
                            allTags = tags,
                            tagMap = tagMap,
                            filterConfig = if (configChanged) {
                                state.filterConfig.copy(
                                    selectedTagIds = prunedSelected,
                                    deselectedTagIds = prunedDeselected
                                )
                            } else state.filterConfig
                        )
                    }

                    if (configChanged) {
                        applyFiltersAsync()
                    }
                }
        }
    }


    private suspend fun updateData(
        sentences: List<SentenceWithTags>
    ) {
        val newMap = sentences.associateBy { it.sentence.id }
        val newMetadata = buildMetadataCache(sentences)
        val newIds = sentences.map { it.sentence.id }

        Log.d("CardVault", "updateData: newIds.size=${newIds.size}")

        _uiState.update { state ->
            logState("Before updateData", state)

            val newState = state.copy(
                sentenceMap = newMap,
                sentenceIds = newIds,
                filteredIds = newIds,
                visibleIds = newIds,
                loadedCount = sentences.size,
                totalCount = sentences.size,
                metadataCache = newMetadata,
                isLoading = false,
                error = null
            )

            logState("After updateData", newState)
            newState
        }
    }

    private fun refreshData() {
        metadataCache.clear()
        loadDataIncrementally()
    }

    // ============================================================
    // FILTERING - ONLY CALLED WHEN USER INTERACTS WITH FILTER UI
    // ============================================================

    private fun applyFiltersAsync() {
        // ← ADD THIS CHECK!
        if (isLoading) {
            Log.d("CardVault", "applyFiltersAsync: SKIPPED because isLoading=true")
            return
        }

        filterJob?.cancel()
        filterJob = viewModelScope.launch {
            filterMutex.withLock {
                applyFiltersInternal()
            }
        }
    }

    private suspend fun applyFiltersInternal() {
        val state = _uiState.value
        val config = state.filterConfig

        Log.d("CardVault", "applyFiltersInternal: START - visibleIds=${state.visibleIds.size}, filteredIds=${state.filteredIds.size}, sentenceIds=${state.sentenceIds.size}")

        val result = withContext(dispatcher) {
            state.sentenceIds
                .filter { id ->
                    val sentence = state.sentenceMap[id]
                    if (sentence == null) return@filter false
                    matchesFilter(sentence, config)
                }
                .sortedWith(createComparator(config, state.sentenceMap))
        }

        Log.d("CardVault", "applyFiltersInternal: result.size=${result.size}")

        withContext(Dispatchers.Main) {
            _uiState.update { state ->
                logState("Before applyFilters", state)
                val newState = state.copy(
                    filteredIds = result,
                    visibleIds = result
                )
                logState("After applyFilters", newState)
                newState
            }
        }
    }

    private inline fun matchesFilter(
        sentence: SentenceWithTags,
        config: FilterConfig
    ): Boolean {
        when (config.showSuspended) {
            null -> if (!sentence.sentence.suspended) return false
            false -> if (sentence.sentence.suspended) return false
            true -> { /* Show all */ }
        }

        if (config.searchQuery.isNotEmpty()) {
            if (!sentence.sentence.content.contains(config.searchQuery, ignoreCase = true)) {
                return false
            }
        }

        val sentenceTagIds = sentence.tags.map { it.id }.toSet()

        if (config.selectedTagIds.isNotEmpty()) {
            if (!config.selectedTagIds.all { it in sentenceTagIds }) {
                return false
            }
        }

        if (config.deselectedTagIds.isNotEmpty()) {
            if (config.deselectedTagIds.any { it in sentenceTagIds }) {
                return false
            }
        }

        return true
    }

    private fun createComparator(
        config: FilterConfig,
        sentenceMap: Map<Long, SentenceWithTags>
    ): Comparator<Long> {
        return when (config.sortType) {
            SortType.CREATED_AT -> {
                compareBy<Long> { id ->
                    sentenceMap[id]?.sentence?.createdAt ?: 0L
                }
            }
            SortType.REVIEW_COUNT -> {
                compareBy<Long> { id ->
                    sentenceMap[id]?.sentence?.reviewCount ?: 0
                }
            }
            SortType.LAST_REVIEWED -> {
                compareBy<Long> { id ->
                    sentenceMap[id]?.sentence?.lastReviewed ?: 0L
                }
            }
            SortType.ALPHABETICAL -> {
                compareBy<Long> { id ->
                    sentenceMap[id]?.sentence?.content ?: ""
                }
            }
        }.let { comparator ->
            if (config.sortAscending) comparator else comparator.reversed()
        }
    }

    // ============================================================
    // CRUD OPERATIONS - ALL NOW CALL applyFiltersAsync() after changes
    // ============================================================

    fun updateCurrentCard(card: CardRetypeSentence) {
        viewModelScope.launch(dispatcher) {
            try {
                val sentenceId = card.id
                val tagIds = _uiState.value.editingSentenceTags

                val isNew = sentenceId == null || sentenceId == -1L

                if (isNew) {
                    val newId = repository.createSentence(card.content)

                    if (tagIds.isNotEmpty()) {
                        repository.setTagsForSentence(newId, tagIds)
                    }

                    val tags = tagIds.mapNotNull { tagId ->
                        _uiState.value.tagMap[tagId]
                    }

                    val newEntry = SentenceWithTags(
                        sentence = CardRetypeSentence(
                            id = newId,
                            content = card.content,
                            suspended = false,
                            createdAt = System.currentTimeMillis(),
                            reviewCount = 0,
                            lastReviewed = 0L
                        ),
                        tags = tags
                    )

                    withContext(Dispatchers.Main) {
                        _uiState.update { state ->
                            state.copy(
                                editingSentenceId = newId,
                                sentenceMap = state.sentenceMap + (newId to newEntry),
                                sentenceIds = listOf(newId) + state.sentenceIds,
                                error = null
                            )
                        }
                        applyFiltersAsync()
                    }
                } else {
                    val existingEntry = _uiState.value.sentenceMap[sentenceId]
                        ?: return@launch

                    val updatedSentence = existingEntry.sentence.copy(content = card.content)
                    repository.updateSentence(updatedSentence)

                    val currentTagIds = existingEntry.tags.map { it.id }
                    if (currentTagIds != tagIds) {
                        repository.setTagsForSentence(sentenceId, tagIds)
                    }

                    val updatedTags = tagIds.mapNotNull { tagId ->
                        _uiState.value.tagMap[tagId]
                    }

                    val updatedEntry = existingEntry.copy(
                        sentence = updatedSentence,
                        tags = updatedTags
                    )

                    invalidateMetadataCache(sentenceId)

                    withContext(Dispatchers.Main) {
                        _uiState.update { state ->
                            state.copy(
                                sentenceMap = state.sentenceMap + (sentenceId to updatedEntry),
                                error = null
                            )
                        }
                        applyFiltersAsync()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(error = e.message ?: "Failed to save sentence") }
                }
            }
        }
    }

    private fun deleteSentence(sentenceId: Long) {
        viewModelScope.launch(dispatcher) {
            try {
                repository.deleteSentence(sentenceId)
                invalidateMetadataCache(sentenceId)

                withContext(Dispatchers.Main) {
                    _uiState.update { state ->
                        state.copy(
                            sentenceMap = state.sentenceMap - sentenceId,
                            sentenceIds = state.sentenceIds.filter { it != sentenceId },
                            sentenceToDelete = null,
                            error = null
                        )
                    }
                    applyFiltersAsync()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(error = e.message ?: "Failed to delete sentence") }
                }
            }
        }
    }

    private fun deleteSentences(sentenceIds: List<Long>) {
        if (sentenceIds.isEmpty()) return

        viewModelScope.launch(dispatcher) {
            try {
                repository.deleteSentences(sentenceIds)
                sentenceIds.forEach { invalidateMetadataCache(it) }

                val idSet = sentenceIds.toSet()
                withContext(Dispatchers.Main) {
                    _uiState.update { state ->
                        state.copy(
                            sentenceMap = state.sentenceMap.filterKeys { it !in idSet },
                            sentenceIds = state.sentenceIds.filter { it !in idSet },
                            selectedSentenceIds = emptySet(),
                            isSelectionMode = false,
                            error = null
                        )
                    }
                    applyFiltersAsync()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(error = e.message ?: "Failed to delete sentences") }
                }
            }
        }
    }

    private fun toggleSuspended(sentenceId: Long) {
        viewModelScope.launch(dispatcher) {
            try {
                val entry = _uiState.value.sentenceMap[sentenceId] ?: return@launch

                val updatedSentence = entry.sentence.copy(
                    suspended = !entry.sentence.suspended
                )
                repository.updateSentence(updatedSentence)
                invalidateMetadataCache(sentenceId)

                _uiState.update { state ->
                    val updatedEntry = entry.copy(sentence = updatedSentence)
                    state.copy(
                        sentenceMap = state.sentenceMap + (sentenceId to updatedEntry)
                    )
                }
                applyFiltersAsync()

            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message ?: "Failed to toggle suspended") }
            }
        }
    }

    private fun setSentenceTags(sentenceId: Long, tagIds: Set<Long>) {
        viewModelScope.launch(dispatcher) {
            try {
                repository.setTagsForSentence(sentenceId, tagIds)

                val tags = tagIds.mapNotNull { tagId ->
                    _uiState.value.tagMap[tagId]
                }

                withContext(Dispatchers.Main) {
                    val existingEntry = _uiState.value.sentenceMap[sentenceId]
                    if (existingEntry != null) {
                        val updatedEntry = existingEntry.copy(tags = tags)
                        _uiState.update { state ->
                            state.copy(
                                sentenceMap = state.sentenceMap + (sentenceId to updatedEntry)
                            )
                        }
                        applyFiltersAsync()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(error = e.message ?: "Failed to update tags") }
                }
            }
        }
    }

    private fun setTagsForSelected(addTagIds: List<Long>, removeTagIds: List<Long>) {
        viewModelScope.launch(dispatcher) {
            val sentenceIds = _uiState.value.selectedSentenceIds.toList()
            if (sentenceIds.isEmpty()) return@launch

            try {
                if (addTagIds.isNotEmpty()) {
                    addTagIds.forEach { tagId ->
                        repository.addTagToSentences(tagId, sentenceIds)
                    }
                }
                if (removeTagIds.isNotEmpty()) {
                    removeTagIds.forEach { tagId ->
                        repository.removeTagFromSentences(tagId, sentenceIds)
                    }
                }

                val addSet = addTagIds.toSet()
                val removeSet = removeTagIds.toSet()
                val tagMap = _uiState.value.tagMap

                withContext(Dispatchers.Main) {
                    _uiState.update { state ->
                        val newMap = state.sentenceMap.toMutableMap()
                        sentenceIds.forEach { id ->
                            newMap[id]?.let { entry ->
                                val currentTagIds = entry.tags.map { it.id }.toSet()
                                val newTagIds = (currentTagIds + addSet) - removeSet
                                val updatedTags = newTagIds.mapNotNull { tagMap[it] }
                                newMap[id] = entry.copy(tags = updatedTags)
                            }
                        }
                        state.copy(
                            sentenceMap = newMap.toMap(),
                            error = null
                        )
                    }
                    applyFiltersAsync()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _uiState.update {
                        it.copy(error = e.message ?: "Failed to update tags for selected")
                    }
                }
            }
        }
    }

    private fun createTag(name: String, color: Int, onSuccess: (Tag) -> Unit = {}) {
        if (name.isBlank()) {
            _uiState.update { it.copy(error = "Tag name cannot be empty") }
            return
        }

        viewModelScope.launch(dispatcher) {
            try {
                val tagId = repository.createTag(name, color)
                val newTag = Tag(id = tagId, name = name, color = color)

                withContext(Dispatchers.Main) {
//                    _uiState.update { state ->
//                        state.copy(
//                            allTags = listOf(newTag) + state.allTags,
//                            tagMap = state.tagMap + (tagId to newTag),
//                            error = null
//                        )
//                    }
                    onSuccess(newTag)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(error = e.message ?: "Failed to create tag") }
                }
            }
        }
    }

    private fun updateTag(tag: Tag) {
        viewModelScope.launch(dispatcher) {
            try {
                repository.updateTag(tag)

//                withContext(Dispatchers.Main) {
//                    _uiState.update { state ->
//                        val updatedTags = state.allTags.map {
//                            if (it.id == tag.id) tag else it
//                        }
//                        state.copy(
//                            allTags = updatedTags,
//                            tagMap = state.tagMap + (tag.id to tag),
//                            error = null
//                        )
//                    }
//                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(error = e.message ?: "Failed to update tag") }
                }
            }
        }
    }

    private fun deleteTag(tagId: Long) {
        viewModelScope.launch(dispatcher) {
            try {
                repository.deleteTag(tagId)

                withContext(Dispatchers.Main) {
                    _uiState.update { state ->
                        val newMap = state.sentenceMap.toMutableMap()
                        newMap.forEach { (id, entry) ->
                            val updatedTags = entry.tags.filter { it.id != tagId }
                            newMap[id] = entry.copy(tags = updatedTags)
                        }

                        state.copy(
                            sentenceMap = newMap.toMap(),
//                            allTags = state.allTags.filter { it.id != tagId },
                            tagMap = state.tagMap - tagId,
                            filterConfig = state.filterConfig.copy(
                                selectedTagIds = state.filterConfig.selectedTagIds - tagId,
                                deselectedTagIds = state.filterConfig.deselectedTagIds - tagId
                            ),
                            error = null
                        )
                    }
                    applyFiltersAsync()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(error = e.message ?: "Failed to delete tag") }
                }
            }
        }
    }

    private fun bulkResetReviewCount(sentenceIds: List<Long>) {
        if (sentenceIds.isEmpty()) return

        viewModelScope.launch(dispatcher) {
            try {
                val updatedSentences = mutableListOf<CardRetypeSentence>()
                val idSet = sentenceIds.toSet()

                _uiState.update { state ->
                    val newMap = state.sentenceMap.toMutableMap()
                    idSet.forEach { id ->
                        newMap[id]?.let { entry ->
                            val newSentence = entry.sentence.copy(
                                reviewCount = 0,
                            )
                            newMap[id] = entry.copy(sentence = newSentence)
                            updatedSentences.add(newSentence)
                            invalidateMetadataCache(id)
                        }
                    }
                    state.copy(
                        sentenceMap = newMap.toMap(),
                        error = null
                    )
                }

                if (updatedSentences.isNotEmpty()) {
                    repository.saveSentences(updatedSentences)
                }

                applyFiltersAsync()

            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(error = e.message ?: "Failed to reset review count") }
                }
            }
        }
    }

    private fun bulkClearTags(sentenceIds: List<Long>) {
        if (sentenceIds.isEmpty()) return

        viewModelScope.launch(dispatcher) {
            try {
                repository.removeAllTagsFromSentences(sentenceIds)

                withContext(Dispatchers.Main) {
                    val idSet = sentenceIds.toSet()
                    _uiState.update { state ->
                        val newMap = state.sentenceMap.toMutableMap()
                        idSet.forEach { id ->
                            newMap[id]?.let { entry ->
                                newMap[id] = entry.copy(tags = emptyList())
                            }
                        }
                        state.copy(
                            sentenceMap = newMap.toMap(),
                            error = null
                        )
                    }
                    applyFiltersAsync()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(error = e.message ?: "Failed to clear tags") }
                }
            }
        }
    }

    private fun setFilterTags(includeTagIds: Set<Long>, excludeTagIds: Set<Long>) {
        _uiState.update { state ->
            state.copy(
                filterConfig = state.filterConfig.copy(
                    selectedTagIds = includeTagIds,
                    deselectedTagIds = excludeTagIds
                )
            )
        }
        applyFiltersAsync()
    }

    private fun clearTagFilters() {
        _uiState.update { state ->
            state.copy(
                filterConfig = state.filterConfig.copy(
                    selectedTagIds = emptySet(),
                    deselectedTagIds = emptySet()
                )
            )
        }
        applyFiltersAsync()
    }

    private fun clearTagFromFilters(tagId: Long) {
        _uiState.update { state ->
            state.copy(
                filterConfig = state.filterConfig.copy(
                    selectedTagIds = state.filterConfig.selectedTagIds - tagId,
                    deselectedTagIds = state.filterConfig.deselectedTagIds - tagId
                ),
                selectedSentenceIds = emptySet(),
                isSelectionMode = false
            )
        }
        applyFiltersAsync()
    }

    private fun toggleShowSuspended() {
        _uiState.update { state ->
            val current = state.filterConfig.showSuspended
            val new = when (current) {
                true -> false
                false -> null
                null -> true
            }

            val updatedSelection = if (new == false) {
                state.selectedSentenceIds.filter { sentenceId ->
                    state.sentenceMap[sentenceId]?.sentence?.suspended == false
                }.toSet()
            } else {
                state.selectedSentenceIds
            }

            state.copy(
                filterConfig = state.filterConfig.copy(showSuspended = new),
                selectedSentenceIds = updatedSelection,
            )
        }
        applyFiltersAsync()
    }

    private fun setSortType(sortType: SortType) {
        _uiState.update { state ->
            state.copy(
                filterConfig = state.filterConfig.copy(sortType = sortType)
            )
        }
        applyFiltersAsync()
    }

    private fun toggleSortDirection() {
        _uiState.update { state ->
            state.copy(
                filterConfig = state.filterConfig.copy(
                    sortAscending = !state.filterConfig.sortAscending
                )
            )
        }
        applyFiltersAsync()
    }

    private fun toggleSentenceSelection(sentenceId: Long) {
        _uiState.update { state ->
            val newSelection = if (state.selectedSentenceIds.contains(sentenceId)) {
                state.selectedSentenceIds - sentenceId
            } else {
                state.selectedSentenceIds + sentenceId
            }
            state.copy(
                selectedSentenceIds = newSelection,
                isSelectionMode = newSelection.isNotEmpty()
            )
        }
    }

    private fun selectAllSentences(select: Boolean) {
        _uiState.update { state ->
            if (select) {
                val allIds = state.filteredIds.toSet()
                state.copy(
                    selectedSentenceIds = allIds,
                )
            } else {
                state.copy(
                    selectedSentenceIds = emptySet(),
                )
            }
        }
    }

    private fun clearSelection() {
        _uiState.update { state ->
            state.copy(
                selectedSentenceIds = emptySet(),
                isSelectionMode = false
            )
        }
    }

    private fun toggleSelectionMode(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(
                isSelectionMode = enabled,
                selectedSentenceIds = if (!enabled) emptySet() else state.selectedSentenceIds
            )
        }
    }

    private fun bulkSetTagsToSelected(toAddTagIds: Set<Long>, toRemoveTagIds: Set<Long>) {
        if (toAddTagIds.isEmpty() && toRemoveTagIds.isEmpty()) {
            return
        }
        setTagsForSelected(toAddTagIds.toList(), toRemoveTagIds.toList())
    }

    private fun bulkDeleteSelected() {
        val sentenceIds = _uiState.value.selectedSentenceIds.toList()
        if (sentenceIds.isNotEmpty()) {
            deleteSentences(sentenceIds)
        }
    }

    private fun bulkToggleSuspendedSelected(suspended: Boolean) {
        val sentenceIds = _uiState.value.selectedSentenceIds.toList()
        if (sentenceIds.isEmpty()) return

        viewModelScope.launch(dispatcher) {
            try {
                sentenceIds.forEach { sentenceId ->
                    _uiState.value.sentenceMap[sentenceId]?.let { entry ->
                        val updatedSentence = entry.sentence.copy(suspended = suspended)
                        repository.updateSentence(updatedSentence)
                    }
                }

                withContext(Dispatchers.Main) {
                    _uiState.update { state ->
                        val newMap = state.sentenceMap.toMutableMap()
                        sentenceIds.forEach { id ->
                            newMap[id]?.let { entry ->
                                newMap[id] = entry.copy(
                                    sentence = entry.sentence.copy(suspended = suspended)
                                )
                            }
                        }
                        state.copy(
                            sentenceMap = newMap.toMap(),
                            error = null
                        )
                    }
                    applyFiltersAsync()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(error = e.message ?: "Failed to update selected") }
                }
            }
        }
    }

    private fun showEditSentenceDialog(sentenceId: Long?) {
        val tags = if (sentenceId != null && sentenceId != -1L) {
            _uiState.value.sentenceMap[sentenceId]
                ?.tags
                ?.map { it.id }
                ?.toSet()
                ?: emptySet()
        } else {
            uiState.value.selectedTagIds
        }

        _uiState.update {
            it.copy(
                showEditSentenceDialog = true,
                editingSentenceId = sentenceId,
                editingSentenceTags = tags,
                error = null
            )
        }
    }

    private fun dismissEditSentenceDialog() {
        _uiState.update {
            it.copy(
                showEditSentenceDialog = false,
                editingSentenceId = null,
                editingSentenceTags = emptySet(),
                error = null
            )
        }
    }

    private fun updateEditingTags(tagIds: Set<Long>) {
        _uiState.update { state ->
            state.copy(
                editingSentenceTags = tagIds
            )
        }
    }

    private fun showTagManagementDialog() {
        _uiState.update { it.copy(showTagManagementDialog = true) }
    }

    private fun dismissTagManagementDialog() {
        _uiState.update { it.copy(showTagManagementDialog = false) }
    }

    private fun showTagFilterDialog() {
        _uiState.update { it.copy(showTagFilterDialog = true) }
    }

    private fun dismissTagFilterDialog() {
        _uiState.update { it.copy(showTagFilterDialog = false) }
    }

    private fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    override fun onCleared() {
        super.onCleared()
        filterJob?.cancel()
        loadJob?.cancel()
        metadataCache.clear()
    }
}