package mob.alarm.solupp.features.card_vault

import mob.alarm.solupp.features.card_vault.data.SentenceWithTags
import mob.alarm.solupp.features.card_vault.data.Tag

//data class CardVaultUiState(
//    // ===== Data =====
//    val allSentences: List<SentenceWithTags> = emptyList(),
//    val allTags: List<Tag> = emptyList(),
//
//    // ===== Filtering =====
//    val searchQuery: String = "",
//    val selectedTagIds: Set<Long> = emptySet(),
//    val deselectedTagIds: Set<Long> = emptySet(),
//    val showSuspended: Boolean? = true,
//
//    // ===== Sorting =====
//    val sortType: SortType = SortType.CREATED_AT,  // What to sort by
//    val sortAscending: Boolean = false,            // true = ascending (↑), false = descending (↓)
//
//    // ===== UI State =====
//    val isLoading: Boolean = true,
//    val error: String? = null,
//
//    // ===== Selection =====
//    val selectedSentenceIds: Set<Long> = emptySet(),
//    val isSelectionMode: Boolean = false,
//
//    // ===== Dialog State =====
//    val showEditSentenceDialog: Boolean = false,
//
//    val editingSentenceId: Long? = null,
//
//    val showTagFilterDialog: Boolean = false,
//    val showTagManagementDialog: Boolean = false,
//    val sentenceToDelete: Long? = null,
//
//    // ===== Filtered & Sorted Results =====
//    val filteredSentences: List<SentenceWithTags> = emptyList()
//) {
//    val activeFilterCount: Int
//        get() = listOf(
//            searchQuery.isNotBlank(),
//            selectedTagIds.isNotEmpty(),
//            deselectedTagIds.isNotEmpty(),
//            showSuspended != true
//        ).count { it }
//
//    val isFiltering: Boolean = activeFilterCount > 0
//    val isSelectionEmpty: Boolean = selectedSentenceIds.isEmpty()
//    val selectedCount: Int = selectedSentenceIds.size
//}



data class CardVaultUiState(
    // ===== PRIMARY DATA (O(1) Access) =====
    val sentenceMap: Map<Long, SentenceWithTags> = emptyMap(),
    val sentenceIds: List<Long> = emptyList(),
    val tagMap: Map<Long, Tag> = emptyMap(),
    val allTags: List<Tag> = emptyList(),
    // ===== METADATA CACHE (For visible items) =====
    val metadataCache: Map<Long, CardMetadata> = emptyMap(),
    // ===== FILTERING =====
    val filterConfig: FilterConfig = FilterConfig(),
    val filteredIds: List<Long> = emptyList(),

    // ===== PAGINATION =====
    val currentPage: Int = 0,
    val pageSize: Int = 50,
    val visibleIds: List<Long> = emptyList(),

    // ===== LOADING STATE =====
    val isLoading: Boolean = true,
    val loadProgress: Int = 0,
    val totalCount: Int = 0,
    val loadedCount: Int = 0,

    // ===== UI STATE =====
    val error: String? = null,
    val selectedSentenceIds: Set<Long> = emptySet(),
    val isSelectionMode: Boolean = false,

    // ===== DIALOGS =====
    val showEditSentenceDialog: Boolean = false,
    val editingSentenceId: Long? = null,
    val editingSentenceTags: Set<Long> = emptySet(),
    val showTagFilterDialog: Boolean = false,
    val showTagManagementDialog: Boolean = false,
    val sentenceToDelete: Long? = null,
) {
    // ===== BACKWARD COMPATIBLE PROPERTIES =====

    /** All sentences as a list (computed from map) */
    val allSentences: List<SentenceWithTags>
        get() = sentenceMap.values.toList()

    /** Filtered sentences (computed from filteredIds) */
    val filteredSentences: List<SentenceWithTags>
        get() = filteredIds.mapNotNull { sentenceMap[it] }

    /** Selected tags for filtering */
    val selectedTagIds: Set<Long>
        get() = filterConfig.selectedTagIds

    /** Deselected tags for filtering */
    val deselectedTagIds: Set<Long>
        get() = filterConfig.deselectedTagIds

    /** Search query */
    val searchQuery: String
        get() = filterConfig.searchQuery

    /** Show suspended filter */
    val showSuspended: Boolean?
        get() = filterConfig.showSuspended

    /** Sort type */
    val sortType: SortType
        get() = filterConfig.sortType

    /** Sort ascending */
    val sortAscending: Boolean
        get() = filterConfig.sortAscending

    /** Is filtering active? */
    val isFiltering: Boolean
        get() = filterConfig.activeFilterCount > 0

    /** Selected count */
    val selectedCount: Int
        get() = selectedSentenceIds.size

    /** Filtered count */
    val filteredCount: Int
        get() = filteredIds.size

    // ===== O(1) Accessors =====
    fun getSentence(id: Long): SentenceWithTags? = sentenceMap[id]

    fun getTag(id: Long): Tag? = tagMap[id]

    // ===== Visible Data =====
    fun getVisibleSentences(): List<SentenceWithTags> =
        visibleIds.mapNotNull { sentenceMap[it] }

    // ===== Stats =====
    val totalPages: Int get() = if (filteredCount > 0) {
        (filteredCount + pageSize - 1) / pageSize
    } else 0
    val activeFilterCount: Int get() = filterConfig.activeFilterCount



}

data class FilterConfig(
    val searchQuery: String = "",
    val selectedTagIds: Set<Long> = emptySet(),
    val deselectedTagIds: Set<Long> = emptySet(),
    val showSuspended: Boolean? = true,
    val sortType: SortType = SortType.CREATED_AT,
    val sortAscending: Boolean = false,
) {
    val activeFilterCount: Int
        get() = listOf(
            searchQuery.isNotBlank(),
            selectedTagIds.isNotEmpty(),
            deselectedTagIds.isNotEmpty(),
            showSuspended != true
        ).count { it }
}

data class CardMetadata(
    val createdAt: Long,
    val reviewCount: Int,
    val lastReviewed: Long,
)

enum class SortType {
    CREATED_AT,

    LAST_REVIEWED,
    REVIEW_COUNT,

    ALPHABETICAL
}