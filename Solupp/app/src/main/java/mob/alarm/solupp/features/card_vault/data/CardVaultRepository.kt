package mob.alarm.solupp.features.card_vault.data

import android.util.Log
import kotlinx.coroutines.flow.Flow
import org.json.JSONObject

class CardVaultRepository(
    private val sentenceDao: CardRetypeSentenceDao,
    private val tagDao: TagDao,
    private val sentenceTagDao: SentenceTagDao,
) {

    // ============================================================
    // INCREMENTAL LOADING
    // ============================================================

    suspend fun loadSentencesIncrementally(
        chunkSize: Int = 50,
        onChunkLoaded: suspend (List<SentenceWithTags>, Int, Int) -> Unit
    ) {
        val totalCount = sentenceDao.getTotalCount()
        var offset = 0
        var loadedCount = 0

        while (offset < totalCount) {
            val sentences = sentenceDao.getSentencesPaginated(
                limit = chunkSize,
                offset = offset
            )

            val sentenceIds = sentences.map { it.id }
            val tagsMap = if (sentenceIds.isNotEmpty()) {
                loadTagsForSentences(sentenceIds)
            } else {
                emptyMap()
            }

            val sentencesWithTags = sentences.map { sentence ->
                SentenceWithTags(
                    sentence = sentence,
                    tags = tagsMap[sentence.id] ?: emptyList()
                )
            }

            loadedCount += sentencesWithTags.size
            onChunkLoaded(sentencesWithTags, loadedCount, totalCount)
            offset += chunkSize
        }
    }

    private suspend fun loadTagsForSentences(
        sentenceIds: List<Long>
    ): Map<Long, List<Tag>> {
        val results = sentenceTagDao.getTagsForSentences(sentenceIds)
        return results.groupBy { it.sentenceId }
            .mapValues { (_, details) ->
                details.map {
                    Tag(
                        id = it.tagId,
                        name = it.tagName,
                        color = it.tagColor
                    )
                }
            }
    }

    suspend fun loadFirstPage(pageSize: Int = 50): List<SentenceWithTags> {
        val sentences = sentenceDao.getSentencesPaginated(limit = pageSize, offset = 0)
        if (sentences.isEmpty()) return emptyList()

        val sentenceIds = sentences.map { it.id }
        val tagsMap = loadTagsForSentences(sentenceIds)

        return sentences.map { sentence ->
            SentenceWithTags(
                sentence = sentence,
                tags = tagsMap[sentence.id] ?: emptyList()
            )
        }
    }

    // ============================================================
    // LOAD ALL TAGS
    // ============================================================

    suspend fun loadAllTags(): List<Tag> {
        return tagDao.getAllTags()
    }

    fun loadAllTagsFlow(): Flow<List<Tag>> {
        return tagDao.getAllTagsFlow()
    }

    // ============================================================
    // SENTENCE CRUD
    // ============================================================

    suspend fun createSentence(content: String): Long {
        val sentence = CardRetypeSentence(
            content = content,
            suspended = false,
            createdAt = System.currentTimeMillis(),
            reviewCount = 0,
            lastReviewed = 0L
        )
        return sentenceDao.insertSentence(sentence)
    }

    // ============================================================
    // BULK METADATA OPERATIONS
    // ============================================================

    suspend fun bulkResetReviewCount(sentenceIds: List<Long>) {
        if (sentenceIds.isEmpty()) return
        sentenceIds.forEach { sentenceId ->
            sentenceDao.setReviewCount(sentenceId, 0, 0L)
        }
    }

    suspend fun bulkSetReviewCount(sentenceIds: List<Long>, count: Int) {
        if (sentenceIds.isEmpty()) return
        sentenceIds.forEach { sentenceId ->
            sentenceDao.setReviewCount(sentenceId, count, System.currentTimeMillis())
        }
    }

    suspend fun updateSentence(sentence: CardRetypeSentence) {
        sentenceDao.updateSentence(sentence)
    }
    suspend fun patchSentenceContent(content: String, sentenceId: Long) {
        sentenceDao.patchContent( sentenceId, content)
    }


    suspend fun updateSentences(sentences: List<CardRetypeSentence>) {
        sentenceDao.updateSentences(sentences)
    }

    suspend fun deleteSentence(sentenceId: Long) {
        sentenceDao.deleteSentence(sentenceId)
    }

    suspend fun deleteSentences(sentenceIds: List<Long>) {
        sentenceIds.forEach { sentenceDao.deleteSentence(it) }
    }

    suspend fun toggleSentenceSuspended(sentenceId: Long) {
        val sentence = sentenceDao.getSentence(sentenceId) ?: return
        val updated = if (sentence.suspended) {
            sentence.copy(suspended = false)
        } else {
            sentence.copy(suspended = true)
        }
        sentenceDao.updateSentence(updated)
    }

    // ============================================================
    // GET SENTENCES
    // ============================================================

    suspend fun getSentence(sentenceId: Long): CardRetypeSentence? {
        return sentenceDao.getSentence(sentenceId)
    }

    suspend fun getSentenceWithTagIds(sentenceId: Long): SentenceWithTagIdsRaw {
        return try {
            val sentence = sentenceDao.getSentence(sentenceId)
            val tagIds = if (sentence != null) {
                sentenceTagDao.getTagIdsForSentence(sentenceId).toSet()  // ✅ Convert to Set
            } else {
                emptySet()
            }
            SentenceWithTagIdsRaw(sentence, tagIds)
        } catch (e: Exception) {
            SentenceWithTagIdsRaw(null, emptySet())
        }
    }

    suspend fun loadAllSentencesWithTags(): List<SentenceWithTags> {
        val sentences = sentenceDao.getAllSentences()
        if (sentences.isEmpty()) return emptyList()
        return attachTagsToSentences(sentences)
    }

    // descending
    suspend fun loadSentencesBatch(offset: Int, limit: Int): List<SentenceWithTags> {
        val sentences = sentenceDao.getSentencesBatch(offset, limit)
        if (sentences.isEmpty()) return emptyList()

//        Log.d("repository", "loading batch: ${sentences.size} (offset: $offset)")

        return attachTagsToSentences(sentences)
    }

    // ✅ Add count method
    suspend fun getTotalSentenceCount(): Int {
        return sentenceDao.getSentenceCount()
    }

    suspend fun getSentenceWithTags(sentenceId: Long): SentenceWithTags? {
        val sentence = sentenceDao.getSentence(sentenceId) ?: return null
        val tags = sentenceTagDao.getTagsForSentence(sentenceId)
        return SentenceWithTags(sentence = sentence, tags = tags)
    }

    // ============================================================
    // SENTENCE TAGS - ✅ FIXED: All use Set where appropriate
    // ============================================================

    suspend fun getTagIdsForSentence(sentenceId: Long): Set<Long> {
        return sentenceTagDao.getTagIdsForSentence(sentenceId).toSet()  // ✅ List → Set
    }

    suspend fun getTagsForSentences(sentenceIds: List<Long>): Map<Long, List<Tag>> {
        if (sentenceIds.isEmpty()) return emptyMap()
        val results = sentenceTagDao.getTagsForSentences(sentenceIds)
        return results.groupBy { it.sentenceId }
            .mapValues { (_, details) ->
                details.map {
                    Tag(
                        id = it.tagId,
                        name = it.tagName,
                        color = it.tagColor
                    )
                }
            }
    }

    /**
     * ✅ FIXED: Accepts Set<Long> for tag IDs
     */
    suspend fun setTagsForSentence(sentenceId: Long, newTagIds: Set<Long>) {
        val currentTags = sentenceTagDao.getTagsForSentence(sentenceId)
        val currentTagIds = currentTags.map { it.id }.toSet()

        val tagsToRemove = currentTagIds - newTagIds  // ✅ Set operation
        val tagsToAdd = newTagIds - currentTagIds      // ✅ Set operation

        if (tagsToRemove.isNotEmpty()) {
            sentenceTagDao.removeTagFromSentencesBatch(sentenceId, tagsToRemove.toList())
        }

        if (tagsToAdd.isNotEmpty()) {
            val sentenceTags = tagsToAdd.map { SentenceTag(sentenceId, it) }
            sentenceTagDao.addTagsToSentences(sentenceTags)
        }
    }

    suspend fun addTagToSentence(sentenceId: Long, tagId: Long) {
        sentenceTagDao.addTagToSentence(SentenceTag(sentenceId, tagId))
    }

    suspend fun removeTagFromSentence(sentenceId: Long, tagId: Long) {
        sentenceTagDao.removeTagFromSentence(sentenceId, tagId)
    }

    suspend fun removeAllTagsFromSentence(sentenceId: Long) {
        sentenceTagDao.removeAllTagsFromSentence(sentenceId)
    }

    suspend fun addTagToSentences(tagId: Long, sentenceIds: List<Long>) {
        if (sentenceIds.isEmpty()) return
        val sentenceTags = sentenceIds.map { SentenceTag(it, tagId) }
        sentenceTagDao.addTagsToSentences(sentenceTags)
    }

    suspend fun removeTagFromSentences(tagId: Long, sentenceIds: List<Long>) {
        if (sentenceIds.isEmpty()) return
        sentenceTagDao.removeTagFromSentences(tagId, sentenceIds)
    }

    suspend fun removeAllTagsFromSentences(sentenceIds: List<Long>) {
        if (sentenceIds.isEmpty()) return
        sentenceTagDao.removeAllTagsFromSentences(sentenceIds)
    }

    /**
     * ✅ FIXED: Uses Set<Long> for addTagIds and removeTagIds
     */
    suspend fun bulkSetTagsForSentences(
        sentenceIds: List<Long>,
        addTagIds: Set<Long> = emptySet(),
        removeTagIds: Set<Long> = emptySet()
    ) {
        if (sentenceIds.isEmpty()) return
        if (addTagIds.isEmpty() && removeTagIds.isEmpty()) return

        sentenceTagDao.bulkUpdateTagsForSentences(
            sentenceIds = sentenceIds,
            addTagIds = addTagIds,
            removeTagIds = removeTagIds
        )
    }

    // ============================================================
    // TAG CRUD
    // ============================================================

    suspend fun insertDefaultTag() = tagDao.insertDefaultTag()

    suspend fun getDefaultTag(): Tag? {
        return tagDao.getDefaultTag()
    }

    suspend fun createTag(name: String, color: Int = DEFAULT_TAG_COLOR): Long {
        return tagDao.insertTag(Tag(name = name, color = color))
    }

    suspend fun updateTag(tag: Tag) {
        tagDao.updateTag(tag)
    }

    suspend fun deleteTag(tagId: Long) {
        tagDao.deleteTag(tagId)
    }

    suspend fun getTagById(tagId: Long): Tag? {
        return tagDao.getTagById(tagId)
    }

    suspend fun getTagByName(name: String): Tag? {
        return tagDao.getTagByName(name)
    }

    suspend fun searchTags(query: String): List<Tag> {
        return tagDao.searchTags(query)
    }

    // ============================================================
    // GET SENTENCES BY TAG(S) - FILTERING
    // ============================================================

    suspend fun getSentencesByTag(tagId: Long): List<CardRetypeSentence> {
        return sentenceTagDao.getSentencesByTag(tagId)
    }

    suspend fun getUnsuspendedSentencesByTag(tagId: Long): List<CardRetypeSentence> {
        return sentenceTagDao.getUnsuspendedSentencesByTag(tagId)
    }

    suspend fun getSentencesByTags(tagIds: List<Long>): List<CardRetypeSentence> {
        if (tagIds.isEmpty()) {
            return sentenceDao.getAllSentences()
        }
        return sentenceTagDao.getUnsuspendedSentencesByTags(tagIds, tagIds.size)
    }

    suspend fun getUnsuspendedSentencesByTags(tagIds: List<Long>): List<CardRetypeSentence> {
        if (tagIds.isEmpty()) {
            return sentenceDao.getActiveSentences()
        }
        return sentenceTagDao.getUnsuspendedSentencesByTags(tagIds, tagIds.size)
    }

    // ============================================================
    // ALARM TASK - RANDOM SENTENCE
    // ============================================================

    suspend fun getRandomSentenceForTask(tagId: Long? = null): CardRetypeSentence? {
        return if (tagId != null) {
            sentenceTagDao.getRandomUnsuspendedSentenceByTag(tagId)
        } else {
            sentenceDao.getRandomActiveSentence()
        }
    }

    // ============================================================
    // BULK METADATA OPERATIONS - ViewModel handles data!
    // ============================================================

    suspend fun saveSentences(sentences: List<CardRetypeSentence>) {
        if (sentences.isEmpty()) return
        sentenceDao.updateSentences(sentences)
    }

    suspend fun saveSentence(sentence: CardRetypeSentence) {
        sentenceDao.updateSentence(sentence)
    }

    // ============================================================
    // PRIVATE HELPERS
    // ============================================================

    private fun createMetadata(): String {
        val json = JSONObject()
        json.put("createdAt", System.currentTimeMillis())
        json.put("reviewsCount", 0)
        return json.toString()
    }

    private suspend fun attachTagsToSentences(
        sentences: List<CardRetypeSentence>
    ): List<SentenceWithTags> {
        val tagsMap = getTagsForSentences(sentences.map { it.id })
        return sentences.map { sentence ->
            SentenceWithTags(
                sentence = sentence,
                tags = tagsMap[sentence.id] ?: emptyList()
            )
        }
    }

    /////==============================================
    // CARD RETYPE RESOLVER METHODS ===================
    /////==============================================

    // In CardVaultRepository
//    suspend fun getTagFilteredSentenceIds(
//        includeTagIds: Set<Long>?,
//        excludeTagIds: Set<Long>?
//    ): List<Long>? {
//        if (includeTagIds.isNullOrEmpty() && excludeTagIds.isNullOrEmpty()) {
//            return null
//        }
//
//        // If only exclude tags provided
//        if (includeTagIds.isNullOrEmpty()) {
//            return sentenceTagDao.getSentenceIdsExcludingTags(excludeTagIds?.toList() ?: emptyList())
//        }
//
//        // If only include tags provided
//        if (excludeTagIds.isNullOrEmpty()) {
//            return sentenceTagDao.getSentenceIdsWithAllTags(includeTagIds.toList(), includeTagIds.size)
//        }
//
//        // Both include and exclude provided
//        return sentenceTagDao.getSentenceIdsWithIncludeExcludeTags(
//            includeTagIds = includeTagIds.toList(),
//            includeTagCount = includeTagIds.size,
//            excludeTagIds = excludeTagIds.toList()
//        )
//    }


    /**
     * Get sentence IDs that have ANY of the specified tags (OR logic)
     * Used for EXCLUDED tags
     */
    suspend fun getSentenceIdsWithAnyTags(tagIds: List<Long>): List<Long> {
        return if (tagIds.isEmpty()) {
            emptyList()
        } else {
            sentenceTagDao.getSentenceIdsWithAnyTags(tagIds)
        }
    }

    /**
     * Get sentence IDs that have ALL of the specified tags (AND logic)
     * Used for INCLUDED tags
     */
    suspend fun getSentenceIdsWithAllTags(
        tagIds: List<Long>,
        tagCount: Int
    ): List<Long> {
        return if (tagIds.isEmpty()) {
            emptyList()
        } else {
            sentenceTagDao.getSentenceIdsWithAllTags(tagIds, tagCount)
        }
    }





    // In CardVaultRepository

    // ===== NEW CARDS =====
    suspend fun findRandomNewCardFromIds(
        includedIds: List<Long>?,
        excludedIds: List<Long>?,
        cooldownThreshold: Long
    ): CardRetypeSentence? {
        return when {
            // No filters at all
            includedIds == null && excludedIds == null ->
                sentenceDao.findRandomNewCard(cooldownThreshold)

            // Only exclude filter
            includedIds == null && excludedIds != null -> {
                if (excludedIds.isEmpty()) {
                    sentenceDao.findRandomNewCard(cooldownThreshold)
                } else {
                    sentenceDao.findRandomNewCardExcludingIds(excludedIds, cooldownThreshold)
                }
            }

            // Only include filter
            includedIds != null && excludedIds == null -> {
                if (includedIds.isEmpty()) {
                    null  // No cards match include filter
                } else {
                    sentenceDao.findRandomNewCardFromIds(includedIds, cooldownThreshold)
                }
            }

            // Both include and exclude
            else -> {
                if (includedIds!!.isEmpty()) {
                    null  // No cards match include filter
                } else {
                    val eligibleIds = includedIds.filterNot { it in (excludedIds ?: emptyList()) }
                    if (eligibleIds.isNotEmpty()) {
                        sentenceDao.findRandomNewCardFromIds(eligibleIds, cooldownThreshold)
                    } else {
                        null  // All included cards are excluded
                    }
                }
            }
        }
    }

    // ===== LEARNING CARDS =====
    suspend fun findRandomLearningCardFromIds(
        includedIds: List<Long>?,
        excludedIds: List<Long>?,
        cooldownThreshold: Long
    ): CardRetypeSentence? {
        return when {
            includedIds == null && excludedIds == null ->
                sentenceDao.findRandomLearningCard(cooldownThreshold)

            includedIds == null && excludedIds != null -> {
                if (excludedIds.isEmpty()) {
                    sentenceDao.findRandomLearningCard(cooldownThreshold)
                } else {
                    sentenceDao.findRandomLearningCardExcludingIds(excludedIds, cooldownThreshold)
                }
            }

            includedIds != null && excludedIds == null -> {
                if (includedIds.isEmpty()) {
                    null
                } else {
                    sentenceDao.findRandomLearningCardFromIds(includedIds, cooldownThreshold)
                }
            }

            else -> {
                if (includedIds!!.isEmpty()) {
                    null
                } else {
                    val eligibleIds = includedIds.filterNot { it in (excludedIds ?: emptyList()) }
                    if (eligibleIds.isNotEmpty()) {
                        sentenceDao.findRandomLearningCardFromIds(eligibleIds, cooldownThreshold)
                    } else {
                        null
                    }
                }
            }
        }
    }

    // ===== MATURING CARDS =====
    suspend fun findRandomMaturingCardFromIds(
        includedIds: List<Long>?,
        excludedIds: List<Long>?,
        cooldownThreshold: Long
    ): CardRetypeSentence? {
        return when {
            includedIds == null && excludedIds == null ->
                sentenceDao.findRandomMaturingCard(cooldownThreshold)

            includedIds == null && excludedIds != null -> {
                if (excludedIds.isEmpty()) {
                    sentenceDao.findRandomMaturingCard(cooldownThreshold)
                } else {
                    sentenceDao.findRandomMaturingCardExcludingIds(excludedIds, cooldownThreshold)
                }
            }

            includedIds != null && excludedIds == null -> {
                if (includedIds.isEmpty()) {
                    null
                } else {
                    sentenceDao.findRandomMaturingCardFromIds(includedIds, cooldownThreshold)
                }
            }

            else -> {
                if (includedIds!!.isEmpty()) {
                    null
                } else {
                    val eligibleIds = includedIds.filterNot { it in (excludedIds ?: emptyList()) }
                    if (eligibleIds.isNotEmpty()) {
                        sentenceDao.findRandomMaturingCardFromIds(eligibleIds, cooldownThreshold)
                    } else {
                        null
                    }
                }
            }
        }
    }

    // ===== OLD CARDS =====
    suspend fun findRandomOldCardFromIds(
        includedIds: List<Long>?,
        excludedIds: List<Long>?,
        cooldownThreshold: Long
    ): CardRetypeSentence? {
        return when {
            includedIds == null && excludedIds == null ->
                sentenceDao.findRandomOldCard(cooldownThreshold)

            includedIds == null && excludedIds != null -> {
                if (excludedIds.isEmpty()) {
                    sentenceDao.findRandomOldCard(cooldownThreshold)
                } else {
                    sentenceDao.findRandomOldCardExcludingIds(excludedIds, cooldownThreshold)
                }
            }

            includedIds != null && excludedIds == null -> {
                if (includedIds.isEmpty()) {
                    null
                } else {
                    sentenceDao.findRandomOldCardFromIds(includedIds, cooldownThreshold)
                }
            }

            else -> {
                if (includedIds!!.isEmpty()) {
                    null
                } else {
                    val eligibleIds = includedIds.filterNot { it in (excludedIds ?: emptyList()) }
                    if (eligibleIds.isNotEmpty()) {
                        sentenceDao.findRandomOldCardFromIds(eligibleIds, cooldownThreshold)
                    } else {
                        null
                    }
                }
            }
        }
    }







    // ===== LOAD TAGS FOR CARD =====
    suspend fun getTagsForSentence(sentenceId: Long): List<Tag> {
        return sentenceTagDao.getTagsForSentence(sentenceId)
    }

    /////==============================================
    // CARD RETYPE RESOLVER METHODS ===================
    /////==============================================

    /**
     * Update review data for a sentence
     */
    suspend fun recordReview(
        sentenceId: Long,
        reviewText: String,
        reviewCount: Int,
        lastReviewed: Long
    ) {
        sentenceDao.updateReview(
            sentenceId = sentenceId,
            reviewText = reviewText,
            reviewCount = reviewCount,
            lastReviewed = lastReviewed
        )
    }
}