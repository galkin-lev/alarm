package mob.alarm.solupp.features.card_vault.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import org.json.JSONObject




@Entity(tableName = "card_retype_sentences")
data class CardRetypeSentence(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    @ColumnInfo(name = "content")
    val content: String,

    @ColumnInfo(name = "suspended")
    val suspended: Boolean = false,

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "review_count")
    val reviewCount: Int = 0,

    @ColumnInfo(name = "last_reviewed")
    val lastReviewed: Long = 0L,  // ✅ 0L = never reviewed

    @ColumnInfo(name = "review")
    val review: String = ""
)







const val DEFAULT_TAG_COLOR = 0xFF9E9E9E.toInt()  // Material Gray 500

@Entity(tableName = "tags")
data class Tag(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val color: Int = DEFAULT_TAG_COLOR
)

@Entity(
    tableName = "sentence_tags",
    primaryKeys = ["sentenceId", "tagId"],
    foreignKeys = [
        ForeignKey(
            entity = CardRetypeSentence::class,
            parentColumns = ["id"],
            childColumns = ["sentenceId"],
            onDelete = ForeignKey.CASCADE  // sentence_tag will be deleted on sentence deletion
        ),
        ForeignKey(
            entity = Tag::class,
            parentColumns = ["id"],
            childColumns = ["tagId"],
            onDelete = ForeignKey.CASCADE  //  NO_ACTION = keep tags (cannot be deleted unless there are no references)
        )
    ]
)
data class SentenceTag(
    val sentenceId: Long,
    val tagId: Long
)



// ============================================================
// DATA CLASSES
// ============================================================
//
data class SentenceWithTags(
    val sentence: CardRetypeSentence,
    val tags: List<Tag> = emptyList()
)
//
data class SentenceWithTagIdsRaw(
    val sentence: CardRetypeSentence?,
    val tagIds: Set<Long> = emptySet()
)
//




//@Entity(
//    tableName = "sentence_reviews",
//    foreignKeys = [
//        ForeignKey(
//            entity = CardRetypeSentence::class,
//            parentColumns = ["id"],
//            childColumns = ["sentence_id"],
//            onDelete = ForeignKey.CASCADE  // ✅ Auto-delete review when sentence is deleted
//        )
//    ]
//)
//data class SentenceReview(
//    @PrimaryKey
//    @ColumnInfo(name = "sentence_id")
//    val sentenceId: Long,
//
//    @ColumnInfo(name = "review_text")
//    val reviewText: String
//)
//