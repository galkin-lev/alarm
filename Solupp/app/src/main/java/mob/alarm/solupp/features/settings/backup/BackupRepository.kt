package mob.alarm.solupp.features.settings.backup

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import mob.alarm.solupp.features.card_vault.data.CardRetypeSentence
import mob.alarm.solupp.features.card_vault.data.CardRetypeSentenceDao
import mob.alarm.solupp.features.card_vault.data.SentenceTag
import mob.alarm.solupp.features.card_vault.data.SentenceTagDao
import mob.alarm.solupp.features.card_vault.data.Tag
import mob.alarm.solupp.features.card_vault.data.TagDao
import mob.alarm.solupp.features.common.data.AppDatabase
import java.io.File





class CardVaultBackupRepository(
    private val database: AppDatabase,
    private val sentenceDao: CardRetypeSentenceDao,
    private val tagDao: TagDao,
    private val sentenceTagDao: SentenceTagDao
) {

    enum class ImportMode { REPLACE, MERGE }

    data class ImportResult(
        val sentencesAdded: Int,
        val sentencesSkipped: Int,
        val tagsAdded: Int,
        val tagsSkipped: Int,
        val linksAdded: Int
    )

    // ============================================================
    // EXPORT — write a standalone cards.db with the three card tables
    // ============================================================

    suspend fun exportTo(targetFile: File) = withContext(Dispatchers.IO) {
        if (targetFile.exists()) targetFile.delete()

        val backupDb: SQLiteDatabase = SQLiteDatabase.openOrCreateDatabase(targetFile, null)
        try {
            backupDb.execSQL("""
                CREATE TABLE card_retype_sentences (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    content TEXT NOT NULL,
                    suspended INTEGER NOT NULL,
                    created_at INTEGER NOT NULL,
                    review_count INTEGER NOT NULL,
                    last_reviewed INTEGER NOT NULL,
                    review TEXT NOT NULL
                )
            """.trimIndent())
            backupDb.execSQL("""
                CREATE TABLE tags (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL,
                    color INTEGER NOT NULL
                )
            """.trimIndent())
            backupDb.execSQL("""
                CREATE TABLE sentence_tags (
                    sentenceId INTEGER NOT NULL,
                    tagId INTEGER NOT NULL,
                    PRIMARY KEY(sentenceId, tagId)
                )
            """.trimIndent())

            val live: SupportSQLiteDatabase = database.openHelper.writableDatabase

            copyTable(live, backupDb, "card_retype_sentences",
                "id, content, suspended, created_at, review_count, last_reviewed, review")
            copyTable(live, backupDb, "tags", "id, name, color")
            copyTable(live, backupDb, "sentence_tags", "sentenceId, tagId")
        } finally {
            backupDb.close()
        }
    }

    private fun copyTable(
        live: SupportSQLiteDatabase,
        backup: SQLiteDatabase,
        table: String,
        columns: String
    ) {
        val placeholders = columns.split(",").joinToString(",") { "?" }
        val sql = "INSERT INTO $table ($columns) VALUES ($placeholders)"

        backup.beginTransaction()
        try {
            live.query("SELECT $columns FROM $table").use { c: Cursor ->
                while (c.moveToNext()) {
                    val args: Array<Any?> = Array(c.columnCount) { i ->
                        when (c.getType(i)) {
                            Cursor.FIELD_TYPE_INTEGER -> c.getLong(i)
                            Cursor.FIELD_TYPE_FLOAT   -> c.getDouble(i)
                            Cursor.FIELD_TYPE_NULL    -> null
                            else                      -> c.getString(i)
                        }
                    }
                    backup.execSQL(sql, args)
                }
            }
            backup.setTransactionSuccessful()
        } finally {
            backup.endTransaction()
        }
    }

    // ============================================================
    // IMPORT
    // ============================================================

    suspend fun importFrom(backupFile: File, mode: ImportMode): ImportResult =
        withContext(Dispatchers.IO) {
            val live: SupportSQLiteDatabase = database.openHelper.writableDatabase
            live.execSQL("PRAGMA wal_checkpoint(TRUNCATE)")
            live.execSQL("ATTACH DATABASE ? AS backup", arrayOf(backupFile.absolutePath))
            try {
                // Read all backup rows first — cursors close before any write.
                val backupSentences = readBackupSentences(live)
                val backupTags      = readBackupTags(live)
                val backupLinks     = readBackupLinks(live)

                database.withTransaction {
                    when (mode) {
                        ImportMode.REPLACE -> doReplace(backupSentences, backupTags, backupLinks)
                        ImportMode.MERGE   -> doMerge(backupSentences, backupTags, backupLinks)
                    }
                }
            } finally {
                live.execSQL("DETACH DATABASE backup")
            }
        }

    // ---------- Read helpers (cursor fully consumed before returning) ----------

    private fun readBackupSentences(live: SupportSQLiteDatabase): List<Pair<Long, CardRetypeSentence>> {
        val out = mutableListOf<Pair<Long, CardRetypeSentence>>()
        live.query("""
            SELECT id, content, suspended, created_at, review_count, last_reviewed, review
            FROM backup.card_retype_sentences
        """.trimIndent()).use { c ->
            while (c.moveToNext()) {
                out += c.getLong(0) to CardRetypeSentence(
                    id = 0L,
                    content = c.getString(1),
                    suspended = c.getInt(2) != 0,
                    createdAt = c.getLong(3),
                    reviewCount = c.getInt(4),
                    lastReviewed = c.getLong(5),
                    review = c.getString(6)
                )
            }
        }
        return out
    }

    private fun readBackupTags(live: SupportSQLiteDatabase): List<Pair<Long, Tag>> {
        val out = mutableListOf<Pair<Long, Tag>>()
        live.query("SELECT id, name, color FROM backup.tags").use { c ->
            while (c.moveToNext()) {
                out += c.getLong(0) to Tag(id = 0L, name = c.getString(1), color = c.getInt(2))
            }
        }
        return out
    }

    private fun readBackupLinks(live: SupportSQLiteDatabase): List<Pair<Long, Long>> {
        val out = mutableListOf<Pair<Long, Long>>()
        live.query("SELECT sentenceId, tagId FROM backup.sentence_tags").use { c ->
            while (c.moveToNext()) out += c.getLong(0) to c.getLong(1)
        }
        return out
    }

    // ---------- Replace ----------

    private suspend fun doReplace(
        backupSentences: List<Pair<Long, CardRetypeSentence>>,
        backupTags: List<Pair<Long, Tag>>,
        backupLinks: List<Pair<Long, Long>>
    ): ImportResult {
        sentenceTagDao.deleteAllSentenceTags()
        sentenceDao.deleteAllSentences()
        tagDao.deleteAllTags()

        val sentenceMap = HashMap<Long, Long>()
        if (backupSentences.isNotEmpty()) {
            val newIds = sentenceDao.insertSentences(backupSentences.map { it.second })
            backupSentences.forEachIndexed { i, (oldId, _) -> sentenceMap[oldId] = newIds[i] }
        }

        val tagMap = HashMap<Long, Long>()
        if (backupTags.isNotEmpty()) {
            val newIds = tagDao.insertTags(backupTags.map { it.second })
            backupTags.forEachIndexed { i, (oldId, _) -> tagMap[oldId] = newIds[i] }
        }

        val links = backupLinks.mapNotNull { (sid, tid) ->
            val ns = sentenceMap[sid] ?: return@mapNotNull null
            val nt = tagMap[tid] ?: return@mapNotNull null
            SentenceTag(ns, nt)
        }
        if (links.isNotEmpty()) sentenceTagDao.addTagsToSentences(links)

        return ImportResult(
            sentencesAdded = sentenceMap.size,
            sentencesSkipped = 0,
            tagsAdded = tagMap.size,
            tagsSkipped = 0,
            linksAdded = links.size
        )
    }

    // ---------- Merge ----------

    private suspend fun doMerge(
        backupSentences: List<Pair<Long, CardRetypeSentence>>,
        backupTags: List<Pair<Long, Tag>>,
        backupLinks: List<Pair<Long, Long>>
    ): ImportResult {
        val existingContent = sentenceDao.getAllContentIdPairs()
            .associate { it.content to it.id }.toMutableMap()
        val existingNames = tagDao.getAllNameIdPairs()
            .associate { it.name to it.id }.toMutableMap()

        // Sentences
        val sentenceMap = HashMap<Long, Long>()
        var sentencesAdded = 0
        var sentencesSkipped = 0

        val newSentences = mutableListOf<CardRetypeSentence>()
        val newSentenceOldIds = mutableListOf<Long>()
        for ((oldId, s) in backupSentences) {
            val existing = existingContent[s.content]
            if (existing != null) {
                sentenceMap[oldId] = existing
                sentencesSkipped++
            } else {
                newSentences += s
                newSentenceOldIds += oldId
            }
        }
        if (newSentences.isNotEmpty()) {
            val newIds = sentenceDao.insertSentences(newSentences)
            newSentenceOldIds.forEachIndexed { i, oldId ->
                sentenceMap[oldId] = newIds[i]
                sentencesAdded++
                existingContent[newSentences[i].content] = newIds[i]
            }
        }

        // Tags
        val tagMap = HashMap<Long, Long>()
        var tagsAdded = 0
        var tagsSkipped = 0

        val newTags = mutableListOf<Tag>()
        val newTagOldIds = mutableListOf<Long>()
        for ((oldId, t) in backupTags) {
            val existing = existingNames[t.name]
            if (existing != null) {
                tagMap[oldId] = existing
                tagsSkipped++
            } else {
                newTags += t
                newTagOldIds += oldId
            }
        }
        if (newTags.isNotEmpty()) {
            val newIds = tagDao.insertTags(newTags)
            newTagOldIds.forEachIndexed { i, oldId ->
                tagMap[oldId] = newIds[i]
                tagsAdded++
                existingNames[newTags[i].name] = newIds[i]
            }
        }

        // Links
        val links = backupLinks.mapNotNull { (sid, tid) ->
            val ns = sentenceMap[sid] ?: return@mapNotNull null
            val nt = tagMap[tid] ?: return@mapNotNull null
            SentenceTag(ns, nt)
        }
        if (links.isNotEmpty()) sentenceTagDao.addTagsToSentences(links)

        return ImportResult(sentencesAdded, sentencesSkipped, tagsAdded, tagsSkipped, links.size)
    }
}