package mob.alarm.solupp.features.settings.data

// core/repository/AppearanceRepository.kt

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import mob.alarm.solupp.core.ui.theme.model.ThemeMode
import java.io.File

class AppearanceRepository(private val dataStore: AppDataStore) {
    val appearanceFlow: Flow<AppState> = dataStore.appPreferencesFlow

    suspend fun updateAppearance(
        themeMode: ThemeMode? = null,
        selectedPresetId: String? = null,
        surfaceOpacity: Float? = null,
        gradient: Boolean? = null,
        alarmImg: String? = null,
        alarmImgList: List<String>? = null
    ) {
        dataStore.updateAppPreferences(themeMode, selectedPresetId, surfaceOpacity, gradient, alarmImg, alarmImgList)
    }



    // Expose Context safely via the DataStore or inject it separately if needed

    private val context: Context = dataStore.context
    suspend fun deleteAlarmImage(fileName: String) {
        withContext(Dispatchers.IO) { // Always do I/O on IO dispatcher
            try {
                val file = File(context.filesDir, fileName)
                if (file.exists()) {
                    file.delete()
                    // Optional: Also remove from DataStore list if needed here
                    // But usually ViewModel handles the list update logic
                }
            } catch (e: Exception) {
                Log.e("AppearanceRepository", "Error deleting file: $fileName", e)
            }
        }
    }
}