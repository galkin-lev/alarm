package mob.alarm.solupp.features.card_vault

import mob.alarm.solupp.features.card_vault.data.CardRetypeSentence
import mob.alarm.solupp.features.card_vault.data.Tag

// CardVaultEvent.kt

sealed class CardVaultEvent {

    // ===== INITIALIZATION =====
    object LoadData : CardVaultEvent()
    object RefreshData : CardVaultEvent()

    // ===== SENTENCE CRUD =====

    data class UpdateCurrentCard(val updatedCard: CardRetypeSentence) : CardVaultEvent()
//    data class SaveSentence(
//        val sentenceId: Long?,
//        val content: String,
//        val tagIds: Set<Long>  // ✅ Tags from editor/tag dialog
//    ) : CardVaultEvent()

    data class DeleteSentence(val sentenceId: Long) : CardVaultEvent()
    data class DeleteSentences(val sentenceIds: List<Long>) : CardVaultEvent()
    data class ToggleSuspended(val sentenceId: Long) : CardVaultEvent()

    // ===== SENTENCE TAGS (DIRECT DB SAVE) =====
    data class SetSentenceTags(val sentenceId: Long, val tagIds: Set<Long>) : CardVaultEvent()
    // AddTagToSentence and RemoveTagFromSentence are NOT needed for the editor flow
    // They exist for other use cases (bulk operations, etc.)

    // ===== TAG CRUD =====
    data class CreateTag(
        val name: String,
        val color: Int = DEFAULT_TAG_COLOR,
        val onSuccess: (Tag) -> Unit = {}
    ) : CardVaultEvent()

    data class UpdateTag(val tag: Tag) : CardVaultEvent()
    data class DeleteTag(val tagId: Long) : CardVaultEvent()

    // ===== BULK OPERATIONS =====
    data class BulkResetReviewCount(val sentenceIds: List<Long>) : CardVaultEvent()
    data class BulkClearTags(val sentenceIds: List<Long>) : CardVaultEvent()
    data class SetTagsForSelected(
        val addTagIds: List<Long>,
        val removeTagIds: List<Long>
    ) : CardVaultEvent()

    // ===== FILTERS =====
    data class UpdateSearchQuery(val query: String) : CardVaultEvent()
    data class SetFilterTags(
        val includeTagIds: Set<Long>,
        val excludeTagIds: Set<Long>
    ) : CardVaultEvent()

    object ClearTagFilters : CardVaultEvent()
    data class ClearTagFromFilters(val tagId: Long) : CardVaultEvent()
    object ToggleShowSuspended : CardVaultEvent()
    data class SetSortType(val sortType: SortType) : CardVaultEvent()
    object ToggleSortDirection : CardVaultEvent()

//    // ===== PAGINATION =====
//    object NextPage : CardVaultEvent()
//    object PreviousPage : CardVaultEvent()
//    data class GoToPage(val page: Int) : CardVaultEvent()

    // ===== SELECTION (Bulk Operations) =====
    data class ToggleSentenceSelection(val sentenceId: Long) : CardVaultEvent()
    data class SelectAllSentences(val select: Boolean) : CardVaultEvent()
    object ClearSelection : CardVaultEvent()
    data class ToggleSelectionMode(val enabled: Boolean) : CardVaultEvent()
    data class BulkSetTagsToSelected(
        val selectedTagsId: Set<Long>,
        val deselectedTagsId: Set<Long>
    ) : CardVaultEvent()
    object BulkDeleteSelected : CardVaultEvent()
    data class BulkToggleSuspendedSelected(val suspended: Boolean) : CardVaultEvent()

    // ===== DIALOGS =====
    data class ShowEditSentenceDialog(val sentenceId: Long? = null) : CardVaultEvent()
    object DismissEditSentenceDialog : CardVaultEvent()
    object ShowTagManagementDialog : CardVaultEvent()
    object DismissTagManagementDialog : CardVaultEvent()
    object ShowTagFilterDialog : CardVaultEvent()
    object DismissTagFilterDialog : CardVaultEvent()

    // ===== EDITING TAGS (UI STATE ONLY - NO DB) =====
    data class UpdateEditingTags(val tagIds: Set<Long>) : CardVaultEvent()

    // ===== ERROR HANDLING =====
    object ClearError : CardVaultEvent()
}

const val DEFAULT_TAG_COLOR = 0xFF9E9E9E.toInt()