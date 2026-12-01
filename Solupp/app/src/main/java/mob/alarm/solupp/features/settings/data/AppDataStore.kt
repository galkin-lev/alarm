package mob.alarm.solupp.features.settings.data

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import mob.alarm.solupp.core.ui.theme.model.ThemeMode
import java.util.Calendar
import kotlin.random.Random

private val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(name = "app_prefs")

class AppDataStore(val context: Context) {

    companion object {

        // Appearance
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SELECTED_PRESET = stringPreferencesKey("selected_preset")
        val SURFACE_OPACITY = floatPreferencesKey("surface_opacity")
        val GRADIENT = booleanPreferencesKey("gradient")
        val ALARM_IMG = stringPreferencesKey("alarm_img")
        val ALARM_IMG_LIST = stringPreferencesKey("alarm_img_list")

        // general settings for composition local
        val APP_MODIFICATIONS_MODE = booleanPreferencesKey("app_modifications_mode")
        val ADD_NEW_TO_DEFAULT = booleanPreferencesKey("add_new_to_default")

        // tasks - skip/reroll
        val SKIP_REROLL = doublePreferencesKey("skip_reroll") // to skip and reroll tasks - config value   //skip consumes 1.0 , reroll 0.5
        val SKIP_REROLL_WEEKLY = doublePreferencesKey("skip_reroll_WEEKLY") // resets weekly to ^ value
        val SKIP_REROLL_LAST_RESET = longPreferencesKey("skip_reroll_last_reset")  // always last Sunday 00:00

        val LAST_INCREMENT_DATE = longPreferencesKey("last_increment_date")

    }

    private val json = Json { ignoreUnknownKeys = true }

    // --- READ: Full Appearance State --- // now app preferences flow
    val appPreferencesFlow: Flow<AppState> = context.appDataStore.data
        .distinctUntilChanged()
        .map { prefs ->
            val state = AppState(
                themeMode = prefs[THEME_MODE]?.toThemeMode() ?: ThemeMode.AMOLED,
                selectedPresetId = prefs[SELECTED_PRESET] ?: "cherry",
                surfaceOpacity = prefs[SURFACE_OPACITY] ?: 0.75f,
                gradient = prefs[GRADIENT] ?: false,
                alarmImg = prefs[ALARM_IMG] ?: "",
                alarmImgList = prefs[ALARM_IMG_LIST]?.let {
                    try {
                        json.decodeFromString<List<String>>(it)
                    } catch (e: Exception) {
                        emptyList()
                    }
                } ?: emptyList(),


                appModificationsMode = prefs[APP_MODIFICATIONS_MODE] ?: false,
                addNewToDefault = prefs[ADD_NEW_TO_DEFAULT] ?: true,
                skipReroll = prefs[SKIP_REROLL_WEEKLY] ?: 2.0
            )
            state
        }
        .distinctUntilChanged()

    // SKIP REROLL ================================================

    suspend fun initSkipReroll(): Double { // basically a weekly reroll


        context.appDataStore.edit { prefs ->

            if (!prefs.contains(SKIP_REROLL)) {
                prefs[SKIP_REROLL] = 2.0  // Config (max points)
            }

            if (!prefs.contains(SKIP_REROLL_WEEKLY)) {
                prefs[SKIP_REROLL_WEEKLY] = 2.0  // Current points
            }

            if (!prefs.contains(SKIP_REROLL_LAST_RESET)) {
                prefs[SKIP_REROLL_LAST_RESET] = System.currentTimeMillis()
            }

        }


        val prefs = context.appDataStore.data.first()



        // Fetch all three values in one read
        val configValue = prefs[SKIP_REROLL] ?: 2.0
        val currentPoints = prefs[SKIP_REROLL_WEEKLY] ?: 2.0
        val lastReset = prefs[SKIP_REROLL_LAST_RESET] ?: 0L

        val lastSunday = getLastSundayMidnight()

        // If it's a new week (lastReset < lastSunday)
        if (lastReset < lastSunday && currentPoints < configValue) {
            context.appDataStore.edit { prefs ->
                prefs[SKIP_REROLL_WEEKLY] = configValue
                prefs[SKIP_REROLL_LAST_RESET] = lastSunday
            }
            return configValue
        }

        return currentPoints
    }




    fun getSkipRerollPoints(): Flow<Double> {
        return context.appDataStore.data
            .map { prefs -> prefs[SKIP_REROLL_WEEKLY] ?: 2.0 }
            .distinctUntilChanged()
    }

    private fun getLastSundayMidnight(): Long {
        val calendar = Calendar.getInstance()

        val today = calendar.get(Calendar.DAY_OF_WEEK)

        val daysToSubtract = if (today == Calendar.SUNDAY) 7 else today - 1

        calendar.add(Calendar.DAY_OF_YEAR, -daysToSubtract)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)

        return calendar.timeInMillis
    }

    private suspend fun canIncrementToday(): Boolean {
        val prefs = context.appDataStore.data.first()
        val lastIncrementDate = prefs[LAST_INCREMENT_DATE] ?: 0L
        val today = getTodayMidnight()
        return lastIncrementDate < today
    }
    private fun getTodayMidnight(): Long {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    // config setter
    suspend fun setSkipReroll(value: Double) {
        Log.d("set skip", "value : ${value}")
        context.appDataStore.edit { prefs ->
            prefs[SKIP_REROLL] = value
            prefs[SKIP_REROLL_WEEKLY] = value

        }
    }

    suspend fun skipRerollRandomIncrement(): Boolean {
        if (!canIncrementToday()) return false

        context.appDataStore.edit { prefs ->
            val current = prefs[SKIP_REROLL_WEEKLY] ?: 0.0
            val increment = getRandomIncrement()
            prefs[SKIP_REROLL_WEEKLY] = current + increment
            prefs[LAST_INCREMENT_DATE] = getTodayMidnight() // Just set this
        }
        return true
    }

    fun getRandomIncrement(): Double {
        val random = Random(System.currentTimeMillis())
        val roll = random.nextDouble()

        return when {
            roll > 0.5612263 -> 0.0
            roll > 0.1293951 -> 0.5
            roll > 0.0293957 -> 1.5
            roll > 0.0093956 -> 4.0
            roll > 0.0052287 -> 20.0
            else -> 0.0
        }
    }


    suspend fun skip(currentSkipReroll: Double){
        context.appDataStore.edit { prefs ->
            prefs[SKIP_REROLL_WEEKLY] = currentSkipReroll - 1.0
        }
    }
    suspend fun reroll(currentSkipReroll: Double){
        context.appDataStore.edit { prefs ->
            prefs[SKIP_REROLL_WEEKLY] = currentSkipReroll - 0.5
        }
    }


    // ============================================================


    // NEW INDIVIDUAL GETTERS
    fun getAppModificationsMode(): Flow<Boolean> = context.appDataStore.data
        .map { prefs -> prefs[APP_MODIFICATIONS_MODE] ?: false }
        .distinctUntilChanged()

    suspend fun getAppModificationsModeSync(): Boolean {
        val permission = context.appDataStore.data
            .map { prefs -> prefs[APP_MODIFICATIONS_MODE] ?: false }.first()
        return try {
            permission
        } catch (e: Exception) {
            false
        }
    }

    fun getAddNewToDefault(): Flow<Boolean> = context.appDataStore.data
        .map { prefs -> prefs[ADD_NEW_TO_DEFAULT] ?: false }
        .distinctUntilChanged()


    suspend fun getAlarmImgList(): List<String> {
        val preferences = context.appDataStore.data.first()
        val json = preferences[ALARM_IMG_LIST] ?: "[]"
        return try {
            Json.decodeFromString(json)
        } catch (e: Exception) {
            emptyList()
        }
    }


    // INDIVIDUAL SETTERS
    suspend fun setAppModificationsMode(enabled: Boolean) {
        context.appDataStore.edit { prefs ->
            prefs[APP_MODIFICATIONS_MODE] = enabled
        }
    }

    suspend fun setAddNewToDefault(enabled: Boolean) {
        context.appDataStore.edit { prefs ->
            prefs[ADD_NEW_TO_DEFAULT] = enabled
        }
    }

    // --- BULK UPDATE: Existing + New Keys ---
    suspend fun updateAppPreferences(
        themeMode: ThemeMode? = null,
        selectedPresetId: String? = null,
        surfaceOpacity: Float? = null,
        gradient: Boolean? = null,
        alarmImg: String? = null,
        alarmImgList: List<String>? = null,
        appModificationsMode: Boolean? = null,  // General keys
        addNewToDefault: Boolean? = null,       // General keys
        skipReroll: Double? = null        // General keys
    ) {
        Log.d("AppearanceDatastore", "update START: themeMode=$themeMode")
        context.appDataStore.edit { prefs ->
            themeMode?.let { prefs[THEME_MODE] = it.name }
            selectedPresetId?.let { prefs[SELECTED_PRESET] = it }
            surfaceOpacity?.let { prefs[SURFACE_OPACITY] = it }
            gradient?.let { prefs[GRADIENT] = it }
            alarmImg?.let { prefs[ALARM_IMG] = it }
            alarmImgList?.let { prefs[ALARM_IMG_LIST] = json.encodeToString(it) }
            appModificationsMode?.let { prefs[APP_MODIFICATIONS_MODE] = it } // General keys
            addNewToDefault?.let { prefs[ADD_NEW_TO_DEFAULT] = it }          // General keys
            skipReroll?.let { prefs[SKIP_REROLL] = it }          // General keys
        }
    }


}

// --- Helpers ---
private fun String.toThemeMode(): ThemeMode {
    return try {
        ThemeMode.valueOf(this)
    } catch (e: Exception) {
        ThemeMode.AMOLED
    }
}

// --- Updated AppearanceState --- // now app state
data class AppState(
    val themeMode: ThemeMode = ThemeMode.AMOLED,
    val selectedPresetId: String = "cherry",
    val surfaceOpacity: Float = 0.75f,
    val gradient: Boolean = false,
    val alarmImg: String = "",
    val alarmImgList: List<String> = emptyList(),
    val appModificationsMode: Boolean = false,  //General keys
    val addNewToDefault: Boolean = true,        //General keys
    val skipReroll: Double = 2.0        //General keys
    ,
    val isLoading: Boolean = true  // ✅ ADD THIS

)