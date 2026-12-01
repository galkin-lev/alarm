package mob.alarm.solupp.features.card_vault.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow


@Dao
interface CardRetypeSentenceDao {


    // ===== INCREMENTAL LOADING =====

    @Query(
        """
        SELECT * FROM card_retype_sentences 
        ORDER BY id DESC 
        LIMIT :limit OFFSET :offset
    """
    )
    suspend fun getSentencesPaginated(limit: Int, offset: Int): List<CardRetypeSentence>

    @Query("SELECT COUNT(*) FROM card_retype_sentences")
    suspend fun getTotalCount(): Int


    // ===== CRUD =====


    @Insert
    suspend fun insertSentence(sentence: CardRetypeSentence): Long

    @Insert
    suspend fun insertSentences(sentences: List<CardRetypeSentence>): List<Long>

    @Update
    suspend fun updateSentence(sentence: CardRetypeSentence)

    @Query("UPDATE card_retype_sentences SET content = :newContent WHERE id = :id")
    suspend fun patchContent(id: Long, newContent: String)


    @Update
    suspend fun updateSentences(sentences: List<CardRetypeSentence>)

    // ===== READ =====

    @Query("SELECT * FROM card_retype_sentences WHERE suspended = 0 ORDER BY RANDOM() LIMIT 1")
    suspend fun getRandomActiveSentence(): CardRetypeSentence?

    @Query("SELECT * FROM card_retype_sentences WHERE suspended = 0 ORDER BY RANDOM()")
    suspend fun getActiveSentencesRandom(): List<CardRetypeSentence>

    @Query("SELECT * FROM card_retype_sentences WHERE suspended = 0")
    suspend fun getActiveSentences(): List<CardRetypeSentence>

    @Query("SELECT * FROM card_retype_sentences WHERE suspended = 0")
    fun getActiveSentencesFlow(): Flow<List<CardRetypeSentence>>

    @Query("SELECT * FROM card_retype_sentences")
    suspend fun getAllSentences(): List<CardRetypeSentence>


    @Query("SELECT * FROM card_retype_sentences ORDER BY id DESC LIMIT :limit OFFSET :offset")
    suspend fun getSentencesBatch(offset: Int, limit: Int): List<CardRetypeSentence>
    // ✅ Add count query
    @Query("SELECT COUNT(*) FROM card_retype_sentences")
    suspend fun getSentenceCount(): Int


    @Query("SELECT * FROM card_retype_sentences")
    fun getAllSentencesFlow(): Flow<List<CardRetypeSentence>>

    @Query("SELECT * FROM card_retype_sentences WHERE id = :id")
    suspend fun getSentence(id: Long): CardRetypeSentence?

    @Query("SELECT COUNT(*) FROM card_retype_sentences WHERE suspended = 0")
    suspend fun getActiveCount(): Int


    // ===== UPDATE STATUS =====

    @Query("UPDATE card_retype_sentences SET suspended = 1 WHERE id = :id")
    suspend fun suspendSentence(id: Long)

    @Query("UPDATE card_retype_sentences SET suspended = 0 WHERE id = :id")
    suspend fun unsuspendSentence(id: Long)

    @Query("UPDATE card_retype_sentences SET suspended = 1")
    suspend fun suspendAllSentences()

    @Query("UPDATE card_retype_sentences SET suspended = 0")
    suspend fun unsuspendAllSentences()

    // ===== DELETE =====

    @Query("DELETE FROM card_retype_sentences WHERE id = :id")
    suspend fun deleteSentence(id: Long)

    @Query("DELETE FROM card_retype_sentences WHERE suspended = 1")
    suspend fun deleteSuspendedSentences()

    @Query("DELETE FROM card_retype_sentences")
    suspend fun deleteAllSentences()


    // tags related
    // ===== SINGLE OPERATIONS =====

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addTagToSentence(sentenceTag: SentenceTag)

    @Query("DELETE FROM sentence_tags WHERE sentenceId = :sentenceId AND tagId = :tagId")
    suspend fun removeTagFromSentence(sentenceId: Long, tagId: Long)

    // ===== BULK OPERATIONS =====

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addTagsToSentence(sentenceTags: List<SentenceTag>)

    @Query("DELETE FROM sentence_tags WHERE sentenceId = :sentenceId")
    suspend fun removeAllTagsFromSentence(sentenceId: Long)

    @Query("DELETE FROM sentence_tags WHERE tagId = :tagId")
    suspend fun removeAllSentencesFromTag(tagId: Long)

    // ===== GET BY SENTENCE =====

    @Query(
        """
        SELECT t.* FROM tags t
        JOIN sentence_tags st ON t.id = st.tagId
        WHERE st.sentenceId = :sentenceId
        ORDER BY t.name ASC
    """
    )
    suspend fun getTagsForSentence(sentenceId: Long): List<Tag>

    // ===== GET BY TAG =====

    @Query(
        """
        SELECT s.* FROM card_retype_sentences s
        JOIN sentence_tags st ON s.id = st.sentenceId
        WHERE st.tagId = :tagId
        ORDER BY s.id DESC
    """
    )
    suspend fun getSentencesByTag(tagId: Long): List<CardRetypeSentence>

    @Query(
        """
        SELECT s.* FROM card_retype_sentences s
        JOIN sentence_tags st ON s.id = st.sentenceId
        WHERE st.tagId = :tagId AND s.suspended = 0
        ORDER BY s.id DESC
    """
    )
    suspend fun getUnsuspendedSentencesByTag(tagId: Long): List<CardRetypeSentence>

    @Query(
        """
        SELECT s.* FROM card_retype_sentences s
        JOIN sentence_tags st ON s.id = st.sentenceId
        WHERE st.tagId = :tagId AND s.suspended = 0
        ORDER BY RANDOM()
        LIMIT 1
    """
    )
    suspend fun getRandomUnsuspendedSentenceByTag(tagId: Long): CardRetypeSentence?

    // ===== BATCH FETCH (for UI optimization) =====

    @Query(
        """
        SELECT 
            st.sentenceId,
            t.id as tagId,
            t.name as tagName,
            t.color as tagColor
        FROM sentence_tags st
        JOIN tags t ON st.tagId = t.id
        WHERE st.sentenceId IN (:sentenceIds)
        ORDER BY t.name ASC
    """
    )
    suspend fun getTagsForSentences(sentenceIds: List<Long>): List<SentenceTagWithDetails>

    // ===== MULTI-TAG FILTERING (AND logic) =====

    @Query(
        """
        SELECT s.* FROM card_retype_sentences s
        WHERE s.suspended = 0
        AND (
            SELECT COUNT(DISTINCT st.tagId)
            FROM sentence_tags st
            WHERE st.sentenceId = s.id
            AND st.tagId IN (:tagIds)
        ) = :tagCount
        ORDER BY s.id DESC
    """
    )
    suspend fun getUnsuspendedSentencesByTags(
        tagIds: List<Long>,
        tagCount: Int
    ): List<CardRetypeSentence>

    // ===== COUNT =====

    @Query("SELECT COUNT(*) FROM sentence_tags WHERE tagId = :tagId")
    suspend fun getSentenceCountForTag(tagId: Long): Int

    @Query("SELECT COUNT(*) FROM sentence_tags WHERE sentenceId = :sentenceId")
    suspend fun getTagCountForSentence(sentenceId: Long): Int


    // In CardRetypeSentenceDao.kt

//    @Query("""
//    UPDATE card_retype_sentences
//    SET metadata_json = json_set(metadata_json, '$.reviewsCount', :count)
//    WHERE id IN (:sentenceIds)
//""")
//    suspend fun bulkSetReviewCount(sentenceIds: List<Long>, count: Int): Int
//
//    @Query("""
//    UPDATE card_retype_sentences
//    SET metadata_json = json_set(
//        metadata_json,
//        '$.reviewsCount',
//        json_extract(metadata_json, '$.reviewsCount') + 1
//    )
//    WHERE id IN (:sentenceIds)
//""")
//    suspend fun bulkIncrementReviewCount(sentenceIds: List<Long>): Int

//
//    @Query("""
//    UPDATE card_retype_sentences
//    SET metadata_json = :newMetadata
//    WHERE id IN (:sentenceIds)
//""")
//    suspend fun updateMetadata(
//        sentenceIds: List<Long>,
//        newMetadata: String
//    )


    @Query(
        """
        UPDATE card_retype_sentences 
        SET review_count = review_count + 1,
            last_reviewed = :timestamp
        WHERE id = :sentenceId
    """
    )
    suspend fun incrementReviewCount(sentenceId: Long, timestamp: Long = System.currentTimeMillis())

    @Query(
        """
        UPDATE card_retype_sentences 
        SET review_count = :count,
            last_reviewed = :timestamp
        WHERE id = :sentenceId
    """
    )
    suspend fun setReviewCount(
        sentenceId: Long,
        count: Int,
        timestamp: Long = System.currentTimeMillis()
    )

    // ===== ✅ Helper to check if a sentence has been reviewed =====

    @Query("SELECT last_reviewed > 0 FROM card_retype_sentences WHERE id = :sentenceId")
    suspend fun hasBeenReviewed(sentenceId: Long): Boolean

    // ===== ✅ Get sentences sorted by last reviewed =====

    @Query("SELECT * FROM card_retype_sentences WHERE suspended = 0 ORDER BY last_reviewed ASC")
    suspend fun getActiveSentencesByLastReviewedAsc(): List<CardRetypeSentence>

    @Query("SELECT * FROM card_retype_sentences WHERE suspended = 0 ORDER BY last_reviewed DESC")
    suspend fun getActiveSentencesByLastReviewedDesc(): List<CardRetypeSentence>

    //////////===========================================================
    // CARD RETYPE RESOLVER - review fetch queries  START ===============
    //////////===========================================================


    // ===== GET ALL ACTIVE SENTENCE IDs (for no filter case) =====
    @Query("SELECT id FROM card_retype_sentences WHERE suspended = 0")
    suspend fun getActiveSentenceIds(): List<Long>

    // In SentenceDao





    // ===== NEW CARDS (review_count = 0) =====

    // 1. No filters
    @Query("""
    SELECT * FROM card_retype_sentences
    WHERE suspended = 0
    AND review_count = 0
    AND created_at <= :cooldownThreshold  
    ORDER BY RANDOM()
    LIMIT 1
""")
    suspend fun findRandomNewCard(
        cooldownThreshold: Long
    ): CardRetypeSentence?

    // 2. Only exclude (no include)
    @Query("""
    SELECT * FROM card_retype_sentences
    WHERE suspended = 0
    AND review_count = 0
    AND created_at <= :cooldownThreshold  
    AND id NOT IN (:excludedIds)
    ORDER BY RANDOM()
    LIMIT 1
""")
    suspend fun findRandomNewCardExcludingIds(
        excludedIds: List<Long>,
        cooldownThreshold: Long
    ): CardRetypeSentence?

    // 3. Include (with or without exclude) - takes eligibleIds
    @Query("""
    SELECT * FROM card_retype_sentences
    WHERE suspended = 0
    AND review_count = 0
    AND created_at <= :cooldownThreshold  
    AND id IN (:eligibleIds)
    ORDER BY RANDOM()
    LIMIT 1
""")
    suspend fun findRandomNewCardFromIds(
        eligibleIds: List<Long>,
        cooldownThreshold: Long
    ): CardRetypeSentence?


// ===== LEARNING CARDS (review_count = 1-2) =====

    @Query("""
    SELECT * FROM card_retype_sentences
    WHERE suspended = 0
    AND review_count IN (1, 2)
    AND last_reviewed <= :cooldownThreshold  
    ORDER BY RANDOM()
    LIMIT 1
""")
    suspend fun findRandomLearningCard(
        cooldownThreshold: Long
    ): CardRetypeSentence?

    @Query("""
    SELECT * FROM card_retype_sentences
    WHERE suspended = 0
    AND review_count IN (1, 2)
    AND last_reviewed <= :cooldownThreshold  
    AND id NOT IN (:excludedIds)
    ORDER BY RANDOM()
    LIMIT 1
""")
    suspend fun findRandomLearningCardExcludingIds(
        excludedIds: List<Long>,
        cooldownThreshold: Long
    ): CardRetypeSentence?

    @Query("""
    SELECT * FROM card_retype_sentences
    WHERE suspended = 0
    AND review_count IN (1, 2)
    AND last_reviewed <= :cooldownThreshold  
    AND id IN (:eligibleIds)
    ORDER BY RANDOM()
    LIMIT 1
""")
    suspend fun findRandomLearningCardFromIds(
        eligibleIds: List<Long>,
        cooldownThreshold: Long
    ): CardRetypeSentence?


// ===== MATURING CARDS (review_count = 3-5) =====

    @Query("""
    SELECT * FROM card_retype_sentences
    WHERE suspended = 0
    AND review_count IN (3, 4, 5)
    AND last_reviewed <= :cooldownThreshold
    ORDER BY RANDOM()
    LIMIT 1
""")
    suspend fun findRandomMaturingCard(
        cooldownThreshold: Long
    ): CardRetypeSentence?

    @Query("""
    SELECT * FROM card_retype_sentences
    WHERE suspended = 0
    AND review_count IN (3, 4, 5)
    AND last_reviewed <= :cooldownThreshold
    AND id NOT IN (:excludedIds)
    ORDER BY RANDOM()
    LIMIT 1
""")
    suspend fun findRandomMaturingCardExcludingIds(
        excludedIds: List<Long>,
        cooldownThreshold: Long
    ): CardRetypeSentence?

    @Query("""
    SELECT * FROM card_retype_sentences
    WHERE suspended = 0
    AND review_count IN (3, 4, 5)
    AND last_reviewed <= :cooldownThreshold
    AND id IN (:eligibleIds)
    ORDER BY RANDOM()
    LIMIT 1
""")
    suspend fun findRandomMaturingCardFromIds(
        eligibleIds: List<Long>,
        cooldownThreshold: Long
    ): CardRetypeSentence?


// ===== OLD CARDS (review_count >= 6) =====

    @Query("""
    SELECT * FROM card_retype_sentences
    WHERE suspended = 0
    AND review_count >= 6
    AND last_reviewed <= :cooldownThreshold
    ORDER BY RANDOM()
    LIMIT 1
""")
    suspend fun findRandomOldCard(
        cooldownThreshold: Long
    ): CardRetypeSentence?

    @Query("""
    SELECT * FROM card_retype_sentences
    WHERE suspended = 0
    AND review_count >= 6
    AND last_reviewed <= :cooldownThreshold
    AND id NOT IN (:excludedIds)
    ORDER BY RANDOM()
    LIMIT 1
""")
    suspend fun findRandomOldCardExcludingIds(
        excludedIds: List<Long>,
        cooldownThreshold: Long
    ): CardRetypeSentence?

    @Query("""
    SELECT * FROM card_retype_sentences
    WHERE suspended = 0
    AND review_count >= 6
    AND last_reviewed <= :cooldownThreshold
    AND id IN (:eligibleIds)
    ORDER BY RANDOM()
    LIMIT 1
""")
    suspend fun findRandomOldCardFromIds(
        eligibleIds: List<Long>,
        cooldownThreshold: Long
    ): CardRetypeSentence?











    //////////===========================================================
    // CARD RETYPE RESOLVER - review fetch queries  END =================
    //////////===========================================================

    /**
     * Update a sentence's review data in a single query
     * Uses data already available in ViewModel - no SELECT needed!
     */
    @Query("""
        UPDATE card_retype_sentences 
        SET 
            review = :reviewText,
            review_count = :reviewCount,
            last_reviewed = :lastReviewed
        WHERE id = :sentenceId
    """)
    suspend fun updateReview(
        sentenceId: Long,
        reviewText: String,
        reviewCount: Int,
        lastReviewed: Long
    )



    //backup
    @Query("SELECT id, content FROM card_retype_sentences")
    suspend fun getAllContentIdPairs(): List<ContentIdPair>
}


//@Dao
//interface SentenceReviewDao {
//
//    @Insert(onConflict = OnConflictStrategy.REPLACE)
//    suspend fun upsertReview(review: SentenceReview)
//
//    @Query("SELECT review_text FROM sentence_reviews WHERE sentence_id = :sentenceId")
//    suspend fun getReview(sentenceId: Long): String?
//
//    @Query("SELECT * FROM sentence_reviews WHERE sentence_id = :sentenceId")
//    suspend fun getReviewEntity(sentenceId: Long): SentenceReview?
//
//    @Query("SELECT sentence_id, review_text FROM sentence_reviews WHERE sentence_id IN (:sentenceIds)")
//    suspend fun getReviewsForSentences(sentenceIds: List<Long>): Map<Long, String>
//
//    @Query("DELETE FROM sentence_reviews WHERE sentence_id = :sentenceId")
//    suspend fun deleteReview(sentenceId: Long)
//
//    @Query("DELETE FROM sentence_reviews WHERE sentence_id IN (:sentenceIds)")
//    suspend fun deleteReviews(sentenceIds: List<Long>)
//
//    @Query("SELECT COUNT(*) FROM sentence_reviews WHERE sentence_id = :sentenceId")
//    suspend fun hasReview(sentenceId: Long): Int
//}


@Dao
interface TagDao {

    // ===== CRUD =====

    @Insert
    suspend fun insertTag(tag: Tag): Long

    @Update
    suspend fun updateTag(tag: Tag)

    @Query("DELETE FROM tags WHERE id = :tagId")
    suspend fun deleteTag(tagId: Long)

    // ===== READ =====

    @Query("SELECT * FROM tags ORDER BY id DESC")
    suspend fun getAllTags(): List<Tag>



    @Query("SELECT * FROM tags ORDER BY id DESC")
    fun getAllTagsFlow(): Flow<List<Tag>>

    @Query("SELECT * FROM tags WHERE id = :tagId")
    suspend fun getTagById(tagId: Long): Tag?

    @Query("SELECT * FROM tags WHERE name = :name")
    suspend fun getTagByName(name: String): Tag?

    @Query("SELECT * FROM tags WHERE name LIKE '%' || :query || '%' ORDER BY name ASC")
    suspend fun searchTags(query: String): List<Tag>

    @Query(
        """
        INSERT OR REPLACE INTO tags (
            id, name, color
        ) VALUES (
            0, :name, :color
        )
        """
    )
    suspend fun insertDefaultTag(
        name: String = "card retype",
        color: Int = DEFAULT_TAG_COLOR
    )

    @Query("SELECT * FROM tags WHERE id = 0")
    suspend fun getDefaultTag(): Tag?


    //backup
    @Insert
    suspend fun insertTags(tags: List<Tag>): List<Long>

    @Query("DELETE FROM tags")
    suspend fun deleteAllTags()

    @Query("SELECT id, name FROM tags")
    suspend fun getAllNameIdPairs(): List<NameIdPair>

}


@Dao
interface SentenceTagDao {


    // ===== BATCH TAG LOADING (EFFICIENT) =====

    @Query(
        """
        SELECT 
            st.sentenceId,
            t.id as tagId,
            t.name as tagName,
            t.color as tagColor
        FROM sentence_tags st
        JOIN tags t ON st.tagId = t.id
        WHERE st.sentenceId IN (:sentenceIds)
        ORDER BY t.name ASC
    """
    )
    suspend fun getTagsForSentences(sentenceIds: List<Long>): List<SentenceTagWithDetails>


    // ===== SINGLE OPERATIONS =====


    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addTagToSentence(sentenceTag: SentenceTag)

    @Query("DELETE FROM sentence_tags WHERE sentenceId = :sentenceId AND tagId = :tagId")
    suspend fun removeTagFromSentence(sentenceId: Long, tagId: Long)

    @Query("DELETE FROM sentence_tags WHERE sentenceId = :sentenceId")
    suspend fun removeAllTagsFromSentence(sentenceId: Long)  // ✅ ADD THIS

    // ===== BULK OPERATIONS =====

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addTagsToSentences(sentenceTags: List<SentenceTag>)

    @Query(
        """
        DELETE FROM sentence_tags 
        WHERE sentenceId = :sentenceId 
        AND tagId IN (:tagIds)
    """
    )
    suspend fun removeTagFromSentencesBatch(sentenceId: Long, tagIds: List<Long>)

    @Query(
        """
        DELETE FROM sentence_tags 
        WHERE sentenceId IN (:sentenceIds)
    """
    )
    suspend fun removeAllTagsFromSentences(sentenceIds: List<Long>)

    @Query(
        """
        DELETE FROM sentence_tags 
        WHERE tagId = :tagId 
        AND sentenceId IN (:sentenceIds)
    """
    )
    suspend fun removeTagFromSentences(tagId: Long, sentenceIds: List<Long>)


    @Query(
        """
        INSERT OR IGNORE INTO sentence_tags (sentenceId, tagId)
        SELECT s.id, t.id
        FROM (
            SELECT * FROM card_retype_sentences 
            WHERE id IN (:sentenceIds)
        ) s
        CROSS JOIN (
            SELECT * FROM tags 
            WHERE id IN (:addTagIds)
        ) t
    """
    )
    suspend fun bulkAddTagsToSentences(
        sentenceIds: List<Long>,
        addTagIds: Set<Long>
    )

    @Query(
        """
        DELETE FROM sentence_tags 
        WHERE sentenceId IN (:sentenceIds) 
        AND tagId IN (:removeTagIds)
    """
    )
    suspend fun bulkRemoveTagsFromSentences(
        sentenceIds: List<Long>,
        removeTagIds: Set<Long>
    )

    /**
     * Combined super operation - adds and removes tags in a single transaction
     * Note: This doesn't use @Transaction because the operations are separate queries.
     * The caller should wrap this in a transaction if needed.
     */
    suspend fun bulkUpdateTagsForSentences(
        sentenceIds: List<Long>,
        addTagIds: Set<Long> = emptySet(),
        removeTagIds: Set<Long> = emptySet()
    ) {
        if (sentenceIds.isEmpty()) return

        // Add tags if any
        if (addTagIds.isNotEmpty()) {
            bulkAddTagsToSentences(sentenceIds, addTagIds)
        }

        // Remove tags if any
        if (removeTagIds.isNotEmpty()) {
            bulkRemoveTagsFromSentences(sentenceIds, removeTagIds)
        }
    }


    // ===== GET BY SENTENCE =====


    @Query("SELECT tagId FROM sentence_tags WHERE sentenceId = :sentenceId")
    suspend fun getTagIdsForSentence(sentenceId: Long): List<Long>

    @Query(
        """
        SELECT t.* FROM tags t
        JOIN sentence_tags st ON t.id = st.tagId
        WHERE st.sentenceId = :sentenceId
        ORDER BY t.name ASC
    """
    )
    suspend fun getTagsForSentence(sentenceId: Long): List<Tag>

    // ===== GET BY TAG =====

    @Query(
        """
        SELECT s.* FROM card_retype_sentences s
        JOIN sentence_tags st ON s.id = st.sentenceId
        WHERE st.tagId = :tagId
        ORDER BY s.id DESC
    """
    )
    suspend fun getSentencesByTag(tagId: Long): List<CardRetypeSentence>

    @Query(
        """
        SELECT s.* FROM card_retype_sentences s
        JOIN sentence_tags st ON s.id = st.sentenceId
        WHERE st.tagId = :tagId AND s.suspended = 0
        ORDER BY s.id DESC
    """
    )
    suspend fun getUnsuspendedSentencesByTag(tagId: Long): List<CardRetypeSentence>

    @Query(
        """
        SELECT s.* FROM card_retype_sentences s
        JOIN sentence_tags st ON s.id = st.sentenceId
        WHERE st.tagId = :tagId AND s.suspended = 0
        ORDER BY RANDOM()
        LIMIT 1
    """
    )
    suspend fun getRandomUnsuspendedSentenceByTag(tagId: Long): CardRetypeSentence?

    // ===== BATCH FETCH (for UI optimization) =====

//    @Query("""
//        SELECT
//            st.sentenceId,
//            t.id as tagId,
//            t.name as tagName,
//            t.color as tagColor
//        FROM sentence_tags st
//        JOIN tags t ON st.tagId = t.id
//        WHERE st.sentenceId IN (:sentenceIds)
//        ORDER BY t.name ASC
//    """)
//    suspend fun getTagsForSentences(sentenceIds: List<Long>): List<SentenceTagWithDetails>

    // ===== MULTI-TAG FILTERING (AND logic) =====

    @Query(
        """
        SELECT s.* FROM card_retype_sentences s
        WHERE s.suspended = 0
        AND (
            SELECT COUNT(DISTINCT st.tagId)
            FROM sentence_tags st
            WHERE st.sentenceId = s.id
            AND st.tagId IN (:tagIds)
        ) = :tagCount
        ORDER BY s.id DESC
    """
    )
    suspend fun getUnsuspendedSentencesByTags(
        tagIds: List<Long>,
        tagCount: Int
    ): List<CardRetypeSentence>

    // ===== COUNT =====

    @Query("SELECT COUNT(*) FROM sentence_tags WHERE tagId = :tagId")
    suspend fun getSentenceCountForTag(tagId: Long): Int

    @Query("SELECT COUNT(*) FROM sentence_tags WHERE sentenceId = :sentenceId")
    suspend fun getTagCountForSentence(sentenceId: Long): Int


    /////==============================================
    // CARD RETYPE RESOLVER METHODS ===================
    /////==============================================


    /**
     * Get sentence IDs that have ANY of the specified tags (OR logic)
     * Used for EXCLUDED tags - we want to exclude sentences that have ANY excluded tag
     */
    @Query("SELECT DISTINCT sentenceId FROM sentence_tags WHERE tagId IN (:tagIds)")
    suspend fun getSentenceIdsWithAnyTags(tagIds: List<Long>): List<Long>

    /**
     * Get sentence IDs that have ALL of the specified tags (AND logic)
     * Used for INCLUDED tags - we want sentences that have ALL included tags
     */
    @Query(
        """
    SELECT sentenceId 
    FROM sentence_tags
    WHERE tagId IN (:tagIds)
    GROUP BY sentenceId
    HAVING COUNT(DISTINCT tagId) = :tagCount
    """
    )
    suspend fun getSentenceIdsWithAllTags(
        tagIds: List<Long>,
        tagCount: Int
    ): List<Long>

    /////==============================================
    // CARD RETYPE RESOLVER METHODS ===================
    /////==============================================

    // on review method

    //backup
    @Query("DELETE FROM sentence_tags")
    suspend fun deleteAllSentenceTags()

}
// ============================================================
// HELPER DATA CLASS
// ============================================================

data class SentenceTagWithDetails(
    val sentenceId: Long,
    val tagId: Long,
    val tagName: String,
    val tagColor: Int
)

//helper for backup
data class ContentIdPair(val id: Long, val content: String)
data class NameIdPair(val id: Long, val name: String)
