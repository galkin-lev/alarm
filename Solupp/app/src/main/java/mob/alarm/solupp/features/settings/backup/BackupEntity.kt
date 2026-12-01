package mob.alarm.solupp.features.settings.backup


import kotlinx.serialization.Serializable

@Serializable
data class BackupManifest(
    val formatVersion: Int,
    val appVersion: String,
    val dbSchemaVersion: Int,
    val createdAt: Long,
    val sections: Map<String, ManifestSection>
)

@Serializable
data class ManifestSection(
    val file: String,
    val version: Int,
    val tables: List<String>,
    val counts: Map<String, Int> = emptyMap(),
    val bytes: Long? = null,
    val sha256: String? = null
)