package mob.alarm.solupp.features.settings.backup

import android.content.ContentResolver
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import mob.alarm.solupp.features.common.data.AppDatabase
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class BackupManager(
    private val contentResolver: ContentResolver,
    private val database: AppDatabase,
    private val cardBackupRepo: CardVaultBackupRepository,
    private val cacheDir: File
) {

    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

    // ============================================================
    // Constants
    // ============================================================

    object Format {
        const val CURRENT_FORMAT_VERSION = 1
        val SUPPORTED_FORMAT_VERSIONS = setOf(1)
        const val MANIFEST_ENTRY = "backup.json"
        const val CREATED_BY = "solupp-android"

        const val SECTION_CARDS = "cards"
        // reserved: const val SECTION_AUDIO = "audio"
    }

    // ============================================================
    // Public data types
    // ============================================================

    enum class ImportMode { REPLACE, MERGE }

    data class SectionChoice(
        val key: String,
        val selected: Boolean
    )

    data class SectionInfo(
        val key: String,
        val label: String,
        val tableCounts: Map<String, Int>,
        val totalRows: Int
    )

    sealed class InspectResult {
        data class Ok(
            val info: BackupInfo
        ) : InspectResult()

        data class Invalid(
            val reason: String
        ) : InspectResult()
    }

    data class BackupInfo(
        val formatVersion: Int,
        val appVersion: String,
        val dbSchemaVersion: Int,
        val createdAt: Long,
        val sections: List<SectionInfo>,
        val compatible: Boolean,
        val incompatibilityReason: String? = null
    )

    sealed class ExportResult {
        data object Success : ExportResult()
        data class Failure(val message: String) : ExportResult()
    }

    sealed class ImportResult {
        data class Success(val summary: List<SectionImportSummary>) : ImportResult()
        data class Failure(val message: String) : ImportResult()
    }

    data class SectionImportSummary(
        val key: String,
        val mode: ImportMode,
        val added: Int,
        val skipped: Int,
        val linksAdded: Int
    )

    // ============================================================
    // INSPECT — read only backup.json, validate, describe sections
    // ============================================================

    suspend fun inspect(uri: Uri): InspectResult = withContext(Dispatchers.IO) {
        val manifest = readManifest(uri)
            ?: return@withContext InspectResult.Invalid("Not a valid backup: ${Format.MANIFEST_ENTRY} missing or unreadable")

        if (manifest.formatVersion !in Format.SUPPORTED_FORMAT_VERSIONS) {
            return@withContext InspectResult.Invalid(
                "Unsupported backup format (v${manifest.formatVersion})"
            )
        }


        val liveSchema = database.openHelper.readableDatabase.version
        val compatible = manifest.dbSchemaVersion == liveSchema
        val reason = if (!compatible) {
            "Backup schema v${manifest.dbSchemaVersion} does not match app schema v$liveSchema"
        } else null

        val sections = manifest.sections.map { (key, s) ->
            SectionInfo(
                key = key,
                label = labelFor(key),
                tableCounts = s.counts,
                totalRows = s.counts.values.sum()
            )
        }

        InspectResult.Ok(
            BackupInfo(
                formatVersion = manifest.formatVersion,
                appVersion = manifest.appVersion,
                dbSchemaVersion = manifest.dbSchemaVersion,
                createdAt = manifest.createdAt,
                sections = sections,
                compatible = compatible,
                incompatibilityReason = reason
            )
        )
    }

    // ============================================================
    // EXPORT — build temp db per selected section, zip with backup.json
    // ============================================================

    suspend fun export(
        targetUri: Uri,
        selectedSections: Set<String>
    ): ExportResult = withContext(Dispatchers.IO) {
        val workDir = File(cacheDir, "export_${System.currentTimeMillis()}").apply { mkdirs() }
        val tempFiles = mutableMapOf<String, File>()

        try {
            val sectionManifests = mutableMapOf<String, ManifestSection>()

            if (Format.SECTION_CARDS in selectedSections) {
                val dbFile = File(workDir, "cards.db")
                cardBackupRepo.exportTo(dbFile)
                tempFiles[Format.SECTION_CARDS] = dbFile

                val counts = readSectionCounts(dbFile)
                sectionManifests[Format.SECTION_CARDS] = ManifestSection(
                    file = "cards.db",
                    version = 1,
                    tables = listOf("card_retype_sentences", "tags", "sentence_tags"),
                    counts = counts,
                    bytes = dbFile.length()
                )
            }

            if (sectionManifests.isEmpty()) {
                return@withContext ExportResult.Failure("No sections selected")
            }

            val manifest = BackupManifest(
                formatVersion = Format.CURRENT_FORMAT_VERSION,
                appVersion = appVersionName(),
                dbSchemaVersion = database.openHelper.readableDatabase.version,
                createdAt = System.currentTimeMillis(),
                sections = sectionManifests
            )

            contentResolver.openOutputStream(targetUri)?.use { out ->
                ZipOutputStream(out.buffered()).use { zip ->
                    // backup.json FIRST so inspect() can stop early
                    zip.putNextEntry(ZipEntry(Format.MANIFEST_ENTRY))
                    zip.write(json.encodeToString(BackupManifest.serializer(), manifest).toByteArray())
                    zip.closeEntry()

                    for ((_, file) in tempFiles) {
                        zip.putNextEntry(ZipEntry(file.name))
                        file.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
                }
            } ?: return@withContext ExportResult.Failure("Could not open target file for writing")

            ExportResult.Success
        } catch (t: Throwable) {
            ExportResult.Failure(t.message ?: "Export failed")
        } finally {
            workDir.deleteRecursively()
        }
    }

    // ============================================================
    // IMPORT — extract only selected sections, dispatch to repositories
    // ============================================================

    suspend fun import(
        sourceUri: Uri,
        selectedSections: Set<String>,
        mode: ImportMode
    ): ImportResult = withContext(Dispatchers.IO) {
        val manifest = readManifest(sourceUri)
            ?: return@withContext ImportResult.Failure("Not a valid backup: ${Format.MANIFEST_ENTRY} missing")

        if (manifest.formatVersion !in Format.SUPPORTED_FORMAT_VERSIONS) {
            return@withContext ImportResult.Failure("Unsupported backup format v${manifest.formatVersion}")
        }

        val liveSchema = database.openHelper.readableDatabase.version
        if (manifest.dbSchemaVersion != liveSchema) {
            return@withContext ImportResult.Failure(
                "Schema mismatch: backup v${manifest.dbSchemaVersion}, app v$liveSchema"
            )
        }

        val sectionsToImport = selectedSections.intersect(manifest.sections.keys)
        if (sectionsToImport.isEmpty()) {
            return@withContext ImportResult.Failure("No compatible sections selected")
        }

        val workDir = File(cacheDir, "import_${System.currentTimeMillis()}").apply { mkdirs() }
        val summaries = mutableListOf<SectionImportSummary>()

        try {
            // Extract only the selected sections' db files
            val extracted = extractSections(sourceUri, manifest, sectionsToImport, workDir)

            for (key in sectionsToImport) {
                val dbFile = extracted[key]
                    ?: return@withContext ImportResult.Failure("Section '$key' missing from archive")

                when (key) {
                    Format.SECTION_CARDS -> {
                        val r = cardBackupRepo.importFrom(
                            dbFile,
                            when (mode) {
                                ImportMode.REPLACE -> CardVaultBackupRepository.ImportMode.REPLACE
                                ImportMode.MERGE   -> CardVaultBackupRepository.ImportMode.MERGE
                            }
                        )
                        summaries += SectionImportSummary(
                            key = key,
                            mode = mode,
                            added = r.sentencesAdded + r.tagsAdded,
                            skipped = r.sentencesSkipped + r.tagsSkipped,
                            linksAdded = r.linksAdded
                        )
                    }
                    // later:
                    // Format.SECTION_AUDIO -> audioBackupRepo.importFrom(...)
                    else -> {
                        // Unknown section — skip silently (forward compatibility)
                    }
                }
            }

            ImportResult.Success(summaries)
        } catch (t: Throwable) {
            ImportResult.Failure(t.message ?: "Import failed")
        } finally {
            workDir.deleteRecursively()
        }
    }

    // ============================================================
    // Helpers
    // ============================================================

    private fun readManifest(uri: Uri): BackupManifest? {
        return try {
            contentResolver.openInputStream(uri)?.use { input ->
                ZipInputStream(input.buffered()).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        if (entry.name == Format.MANIFEST_ENTRY) {
                            val text = zip.readBytes().decodeToString()
                            return json.decodeFromString(BackupManifest.serializer(), text)
                        }
                        zip.closeEntry()
                        entry = zip.nextEntry
                    }
                }
            }
            null
        } catch (t: Throwable) {
            null
        }
    }

    private fun extractSections(
        uri: Uri,
        manifest: BackupManifest,
        keys: Set<String>,
        workDir: File
    ): Map<String, File> {
        val result = mutableMapOf<String, File>()
        val wanted = keys.mapNotNull { key ->
            manifest.sections[key]?.let { key to it.file }
        }.toMap()

        contentResolver.openInputStream(uri)?.use { input ->
            ZipInputStream(input.buffered()).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    val key = wanted.entries.firstOrNull { it.value == entry.name }?.key
                    if (key != null && !result.containsKey(key)) {
                        val target = File(workDir, entry.name.substringAfterLast('/'))
                        target.outputStream().use { out -> zip.copyTo(out) }
                        result[key] = target
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
        }
        return result
    }

    private fun readSectionCounts(dbFile: File): Map<String, Int> {
        val counts = mutableMapOf<String, Int>()
        android.database.sqlite.SQLiteDatabase.openDatabase(
            dbFile.absolutePath, null,
            android.database.sqlite.SQLiteDatabase.OPEN_READONLY
        ).use { db ->
            for (table in listOf("card_retype_sentences", "tags", "sentence_tags")) {
                db.rawQuery("SELECT COUNT(*) FROM $table", null).use { c ->
                    if (c.moveToFirst()) counts[table] = c.getInt(0)
                }
            }
        }
        return counts
    }

    private fun labelFor(key: String): String = when (key) {
        Format.SECTION_CARDS -> "Cards"
        // Format.SECTION_AUDIO -> "Audio"
        else -> key
    }

    private fun appVersionName(): String = try {
        contentResolver.openInputStream(Uri.EMPTY) // dummy to trigger a NullPointer guard; replace with real context
        "unknown"
    } catch (t: Throwable) {
        "unknown"
    }
}




