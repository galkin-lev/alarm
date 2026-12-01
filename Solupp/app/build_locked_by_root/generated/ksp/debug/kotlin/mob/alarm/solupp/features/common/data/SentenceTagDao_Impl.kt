package mob.alarm.solupp.features.common.`data`

import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.util.appendPlaceholders
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import javax.`annotation`.processing.Generated
import kotlin.Boolean
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.Suppress
import kotlin.Unit
import kotlin.collections.List
import kotlin.collections.MutableList
import kotlin.collections.mutableListOf
import kotlin.reflect.KClass
import kotlin.text.StringBuilder

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class SentenceTagDao_Impl(
  __db: RoomDatabase,
) : SentenceTagDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfSentenceTag: EntityInsertAdapter<SentenceTag>
  init {
    this.__db = __db
    this.__insertAdapterOfSentenceTag = object : EntityInsertAdapter<SentenceTag>() {
      protected override fun createQuery(): String = "INSERT OR IGNORE INTO `sentence_tags` (`sentenceId`,`tagId`) VALUES (?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: SentenceTag) {
        statement.bindLong(1, entity.sentenceId)
        statement.bindLong(2, entity.tagId)
      }
    }
  }

  public override suspend fun addTagToSentence(sentenceTag: SentenceTag): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfSentenceTag.insert(_connection, sentenceTag)
  }

  public override suspend fun addTagsToSentence(sentenceTags: List<SentenceTag>): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfSentenceTag.insert(_connection, sentenceTags)
  }

  public override suspend fun getTagsForSentence(sentenceId: Long): List<Tag> {
    val _sql: String = """
        |
        |        SELECT t.* FROM tags t
        |        JOIN sentence_tags st ON t.id = st.tagId
        |        WHERE st.sentenceId = ?
        |        ORDER BY t.name ASC
        |    
        """.trimMargin()
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, sentenceId)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfName: Int = getColumnIndexOrThrow(_stmt, "name")
        val _columnIndexOfColor: Int = getColumnIndexOrThrow(_stmt, "color")
        val _result: MutableList<Tag> = mutableListOf()
        while (_stmt.step()) {
          val _item: Tag
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpName: String
          _tmpName = _stmt.getText(_columnIndexOfName)
          val _tmpColor: Int
          _tmpColor = _stmt.getLong(_columnIndexOfColor).toInt()
          _item = Tag(_tmpId,_tmpName,_tmpColor)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getSentencesByTag(tagId: Long): List<CardRetypeSentence> {
    val _sql: String = """
        |
        |        SELECT s.* FROM card_retype_sentences s
        |        JOIN sentence_tags st ON s.id = st.sentenceId
        |        WHERE st.tagId = ?
        |        ORDER BY s.id DESC
        |    
        """.trimMargin()
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, tagId)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfContent: Int = getColumnIndexOrThrow(_stmt, "content")
        val _columnIndexOfSuspended: Int = getColumnIndexOrThrow(_stmt, "suspended")
        val _columnIndexOfMetadataJson: Int = getColumnIndexOrThrow(_stmt, "metadata_json")
        val _result: MutableList<CardRetypeSentence> = mutableListOf()
        while (_stmt.step()) {
          val _item: CardRetypeSentence
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpContent: String
          _tmpContent = _stmt.getText(_columnIndexOfContent)
          val _tmpSuspended: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfSuspended).toInt()
          _tmpSuspended = _tmp != 0
          val _tmpMetadataJson: String
          _tmpMetadataJson = _stmt.getText(_columnIndexOfMetadataJson)
          _item = CardRetypeSentence(_tmpId,_tmpContent,_tmpSuspended,_tmpMetadataJson)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getUnsuspendedSentencesByTag(tagId: Long): List<CardRetypeSentence> {
    val _sql: String = """
        |
        |        SELECT s.* FROM card_retype_sentences s
        |        JOIN sentence_tags st ON s.id = st.sentenceId
        |        WHERE st.tagId = ? AND s.suspended = 0
        |        ORDER BY s.id DESC
        |    
        """.trimMargin()
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, tagId)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfContent: Int = getColumnIndexOrThrow(_stmt, "content")
        val _columnIndexOfSuspended: Int = getColumnIndexOrThrow(_stmt, "suspended")
        val _columnIndexOfMetadataJson: Int = getColumnIndexOrThrow(_stmt, "metadata_json")
        val _result: MutableList<CardRetypeSentence> = mutableListOf()
        while (_stmt.step()) {
          val _item: CardRetypeSentence
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpContent: String
          _tmpContent = _stmt.getText(_columnIndexOfContent)
          val _tmpSuspended: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfSuspended).toInt()
          _tmpSuspended = _tmp != 0
          val _tmpMetadataJson: String
          _tmpMetadataJson = _stmt.getText(_columnIndexOfMetadataJson)
          _item = CardRetypeSentence(_tmpId,_tmpContent,_tmpSuspended,_tmpMetadataJson)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getRandomUnsuspendedSentenceByTag(tagId: Long): CardRetypeSentence? {
    val _sql: String = """
        |
        |        SELECT s.* FROM card_retype_sentences s
        |        JOIN sentence_tags st ON s.id = st.sentenceId
        |        WHERE st.tagId = ? AND s.suspended = 0
        |        ORDER BY RANDOM()
        |        LIMIT 1
        |    
        """.trimMargin()
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, tagId)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfContent: Int = getColumnIndexOrThrow(_stmt, "content")
        val _columnIndexOfSuspended: Int = getColumnIndexOrThrow(_stmt, "suspended")
        val _columnIndexOfMetadataJson: Int = getColumnIndexOrThrow(_stmt, "metadata_json")
        val _result: CardRetypeSentence?
        if (_stmt.step()) {
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpContent: String
          _tmpContent = _stmt.getText(_columnIndexOfContent)
          val _tmpSuspended: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfSuspended).toInt()
          _tmpSuspended = _tmp != 0
          val _tmpMetadataJson: String
          _tmpMetadataJson = _stmt.getText(_columnIndexOfMetadataJson)
          _result = CardRetypeSentence(_tmpId,_tmpContent,_tmpSuspended,_tmpMetadataJson)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getTagsForSentences(sentenceIds: List<Long>): List<SentenceTagWithDetails> {
    val _stringBuilder: StringBuilder = StringBuilder()
    _stringBuilder.append("""
        |
        |""".trimMargin())
    _stringBuilder.append("        SELECT ")
    _stringBuilder.append("""
        |
        |""".trimMargin())
    _stringBuilder.append("            st.sentenceId,")
    _stringBuilder.append("""
        |
        |""".trimMargin())
    _stringBuilder.append("            t.id as tagId,")
    _stringBuilder.append("""
        |
        |""".trimMargin())
    _stringBuilder.append("            t.name as tagName,")
    _stringBuilder.append("""
        |
        |""".trimMargin())
    _stringBuilder.append("            t.color as tagColor")
    _stringBuilder.append("""
        |
        |""".trimMargin())
    _stringBuilder.append("        FROM sentence_tags st")
    _stringBuilder.append("""
        |
        |""".trimMargin())
    _stringBuilder.append("        JOIN tags t ON st.tagId = t.id")
    _stringBuilder.append("""
        |
        |""".trimMargin())
    _stringBuilder.append("        WHERE st.sentenceId IN (")
    val _inputSize: Int = sentenceIds.size
    appendPlaceholders(_stringBuilder, _inputSize)
    _stringBuilder.append(")")
    _stringBuilder.append("""
        |
        |""".trimMargin())
    _stringBuilder.append("        ORDER BY t.name ASC")
    _stringBuilder.append("""
        |
        |""".trimMargin())
    _stringBuilder.append("    ")
    val _sql: String = _stringBuilder.toString()
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        for (_item: Long in sentenceIds) {
          _stmt.bindLong(_argIndex, _item)
          _argIndex++
        }
        val _columnIndexOfSentenceId: Int = 0
        val _columnIndexOfTagId: Int = 1
        val _columnIndexOfTagName: Int = 2
        val _columnIndexOfTagColor: Int = 3
        val _result: MutableList<SentenceTagWithDetails> = mutableListOf()
        while (_stmt.step()) {
          val _item_1: SentenceTagWithDetails
          val _tmpSentenceId: Long
          _tmpSentenceId = _stmt.getLong(_columnIndexOfSentenceId)
          val _tmpTagId: Long
          _tmpTagId = _stmt.getLong(_columnIndexOfTagId)
          val _tmpTagName: String
          _tmpTagName = _stmt.getText(_columnIndexOfTagName)
          val _tmpTagColor: Int
          _tmpTagColor = _stmt.getLong(_columnIndexOfTagColor).toInt()
          _item_1 = SentenceTagWithDetails(_tmpSentenceId,_tmpTagId,_tmpTagName,_tmpTagColor)
          _result.add(_item_1)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getUnsuspendedSentencesByTags(tagIds: List<Long>, tagCount: Int): List<CardRetypeSentence> {
    val _stringBuilder: StringBuilder = StringBuilder()
    _stringBuilder.append("""
        |
        |""".trimMargin())
    _stringBuilder.append("        SELECT s.* FROM card_retype_sentences s")
    _stringBuilder.append("""
        |
        |""".trimMargin())
    _stringBuilder.append("        WHERE s.suspended = 0")
    _stringBuilder.append("""
        |
        |""".trimMargin())
    _stringBuilder.append("        AND (")
    _stringBuilder.append("""
        |
        |""".trimMargin())
    _stringBuilder.append("            SELECT COUNT(DISTINCT st.tagId)")
    _stringBuilder.append("""
        |
        |""".trimMargin())
    _stringBuilder.append("            FROM sentence_tags st")
    _stringBuilder.append("""
        |
        |""".trimMargin())
    _stringBuilder.append("            WHERE st.sentenceId = s.id")
    _stringBuilder.append("""
        |
        |""".trimMargin())
    _stringBuilder.append("            AND st.tagId IN (")
    val _inputSize: Int = tagIds.size
    appendPlaceholders(_stringBuilder, _inputSize)
    _stringBuilder.append(")")
    _stringBuilder.append("""
        |
        |""".trimMargin())
    _stringBuilder.append("        ) = ")
    _stringBuilder.append("?")
    _stringBuilder.append("""
        |
        |""".trimMargin())
    _stringBuilder.append("        ORDER BY s.id DESC")
    _stringBuilder.append("""
        |
        |""".trimMargin())
    _stringBuilder.append("    ")
    val _sql: String = _stringBuilder.toString()
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        for (_item: Long in tagIds) {
          _stmt.bindLong(_argIndex, _item)
          _argIndex++
        }
        _argIndex = 1 + _inputSize
        _stmt.bindLong(_argIndex, tagCount.toLong())
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfContent: Int = getColumnIndexOrThrow(_stmt, "content")
        val _columnIndexOfSuspended: Int = getColumnIndexOrThrow(_stmt, "suspended")
        val _columnIndexOfMetadataJson: Int = getColumnIndexOrThrow(_stmt, "metadata_json")
        val _result: MutableList<CardRetypeSentence> = mutableListOf()
        while (_stmt.step()) {
          val _item_1: CardRetypeSentence
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpContent: String
          _tmpContent = _stmt.getText(_columnIndexOfContent)
          val _tmpSuspended: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfSuspended).toInt()
          _tmpSuspended = _tmp != 0
          val _tmpMetadataJson: String
          _tmpMetadataJson = _stmt.getText(_columnIndexOfMetadataJson)
          _item_1 = CardRetypeSentence(_tmpId,_tmpContent,_tmpSuspended,_tmpMetadataJson)
          _result.add(_item_1)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getSentenceCountForTag(tagId: Long): Int {
    val _sql: String = "SELECT COUNT(*) FROM sentence_tags WHERE tagId = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, tagId)
        val _result: Int
        if (_stmt.step()) {
          val _tmp: Int
          _tmp = _stmt.getLong(0).toInt()
          _result = _tmp
        } else {
          _result = 0
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getTagCountForSentence(sentenceId: Long): Int {
    val _sql: String = "SELECT COUNT(*) FROM sentence_tags WHERE sentenceId = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, sentenceId)
        val _result: Int
        if (_stmt.step()) {
          val _tmp: Int
          _tmp = _stmt.getLong(0).toInt()
          _result = _tmp
        } else {
          _result = 0
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun removeTagFromSentence(sentenceId: Long, tagId: Long) {
    val _sql: String = "DELETE FROM sentence_tags WHERE sentenceId = ? AND tagId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, sentenceId)
        _argIndex = 2
        _stmt.bindLong(_argIndex, tagId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun removeAllTagsFromSentence(sentenceId: Long) {
    val _sql: String = "DELETE FROM sentence_tags WHERE sentenceId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, sentenceId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun removeAllSentencesFromTag(tagId: Long) {
    val _sql: String = "DELETE FROM sentence_tags WHERE tagId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, tagId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}
