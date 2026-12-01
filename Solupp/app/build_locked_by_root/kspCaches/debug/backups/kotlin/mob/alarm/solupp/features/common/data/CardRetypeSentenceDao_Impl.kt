package mob.alarm.solupp.features.common.`data`

import androidx.room.EntityDeleteOrUpdateAdapter
import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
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
import kotlinx.coroutines.flow.Flow

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class CardRetypeSentenceDao_Impl(
  __db: RoomDatabase,
) : CardRetypeSentenceDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfCardRetypeSentence: EntityInsertAdapter<CardRetypeSentence>

  private val __insertAdapterOfSentenceTag: EntityInsertAdapter<SentenceTag>

  private val __updateAdapterOfCardRetypeSentence: EntityDeleteOrUpdateAdapter<CardRetypeSentence>
  init {
    this.__db = __db
    this.__insertAdapterOfCardRetypeSentence = object : EntityInsertAdapter<CardRetypeSentence>() {
      protected override fun createQuery(): String = "INSERT OR ABORT INTO `card_retype_sentences` (`id`,`content`,`suspended`,`metadata_json`) VALUES (nullif(?, 0),?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: CardRetypeSentence) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.content)
        val _tmp: Int = if (entity.suspended) 1 else 0
        statement.bindLong(3, _tmp.toLong())
        statement.bindText(4, entity.metadataJson)
      }
    }
    this.__insertAdapterOfSentenceTag = object : EntityInsertAdapter<SentenceTag>() {
      protected override fun createQuery(): String = "INSERT OR IGNORE INTO `sentence_tags` (`sentenceId`,`tagId`) VALUES (?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: SentenceTag) {
        statement.bindLong(1, entity.sentenceId)
        statement.bindLong(2, entity.tagId)
      }
    }
    this.__updateAdapterOfCardRetypeSentence = object : EntityDeleteOrUpdateAdapter<CardRetypeSentence>() {
      protected override fun createQuery(): String = "UPDATE OR ABORT `card_retype_sentences` SET `id` = ?,`content` = ?,`suspended` = ?,`metadata_json` = ? WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: CardRetypeSentence) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.content)
        val _tmp: Int = if (entity.suspended) 1 else 0
        statement.bindLong(3, _tmp.toLong())
        statement.bindText(4, entity.metadataJson)
        statement.bindLong(5, entity.id)
      }
    }
  }

  public override suspend fun insertSentence(sentence: CardRetypeSentence): Long = performSuspending(__db, false, true) { _connection ->
    val _result: Long = __insertAdapterOfCardRetypeSentence.insertAndReturnId(_connection, sentence)
    _result
  }

  public override suspend fun insertSentences(sentences: List<CardRetypeSentence>): List<Long> = performSuspending(__db, false, true) { _connection ->
    val _result: List<Long> = __insertAdapterOfCardRetypeSentence.insertAndReturnIdsList(_connection, sentences)
    _result
  }

  public override suspend fun addTagToSentence(sentenceTag: SentenceTag): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfSentenceTag.insert(_connection, sentenceTag)
  }

  public override suspend fun addTagsToSentence(sentenceTags: List<SentenceTag>): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfSentenceTag.insert(_connection, sentenceTags)
  }

  public override suspend fun updateSentence(sentence: CardRetypeSentence): Unit = performSuspending(__db, false, true) { _connection ->
    __updateAdapterOfCardRetypeSentence.handle(_connection, sentence)
  }

  public override suspend fun updateSentences(sentences: List<CardRetypeSentence>): Unit = performSuspending(__db, false, true) { _connection ->
    __updateAdapterOfCardRetypeSentence.handleMultiple(_connection, sentences)
  }

  public override suspend fun getRandomActiveSentence(): CardRetypeSentence? {
    val _sql: String = "SELECT * FROM card_retype_sentences WHERE suspended = 0 ORDER BY RANDOM() LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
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

  public override suspend fun getActiveSentencesRandom(): List<CardRetypeSentence> {
    val _sql: String = "SELECT * FROM card_retype_sentences WHERE suspended = 0 ORDER BY RANDOM()"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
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

  public override suspend fun getActiveSentences(): List<CardRetypeSentence> {
    val _sql: String = "SELECT * FROM card_retype_sentences WHERE suspended = 0"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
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

  public override fun getActiveSentencesFlow(): Flow<List<CardRetypeSentence>> {
    val _sql: String = "SELECT * FROM card_retype_sentences WHERE suspended = 0"
    return createFlow(__db, false, arrayOf("card_retype_sentences")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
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

  public override suspend fun getAllSentences(): List<CardRetypeSentence> {
    val _sql: String = "SELECT * FROM card_retype_sentences"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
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

  public override fun getAllSentencesFlow(): Flow<List<CardRetypeSentence>> {
    val _sql: String = "SELECT * FROM card_retype_sentences"
    return createFlow(__db, false, arrayOf("card_retype_sentences")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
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

  public override suspend fun getSentence(id: Long): CardRetypeSentence? {
    val _sql: String = "SELECT * FROM card_retype_sentences WHERE id = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, id)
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

  public override suspend fun getActiveCount(): Int {
    val _sql: String = "SELECT COUNT(*) FROM card_retype_sentences WHERE suspended = 0"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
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

  public override suspend fun getTotalCount(): Int {
    val _sql: String = "SELECT COUNT(*) FROM card_retype_sentences"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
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

  public override suspend fun suspendSentence(id: Long) {
    val _sql: String = "UPDATE card_retype_sentences SET suspended = 1 WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, id)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun unsuspendSentence(id: Long) {
    val _sql: String = "UPDATE card_retype_sentences SET suspended = 0 WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, id)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun suspendAllSentences() {
    val _sql: String = "UPDATE card_retype_sentences SET suspended = 1"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun unsuspendAllSentences() {
    val _sql: String = "UPDATE card_retype_sentences SET suspended = 0"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteSentence(id: Long) {
    val _sql: String = "DELETE FROM card_retype_sentences WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, id)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteSuspendedSentences() {
    val _sql: String = "DELETE FROM card_retype_sentences WHERE suspended = 1"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteAllSentences() {
    val _sql: String = "DELETE FROM card_retype_sentences"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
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
