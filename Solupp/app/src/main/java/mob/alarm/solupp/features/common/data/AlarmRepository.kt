// AlarmRepository.kt
package mob.alarm.solupp.features.common.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import mob.alarm.solupp.features.alarm.helpers.TimeHelper
import mob.alarm.solupp.features.card_vault.data.CardRetypeSentence
import mob.alarm.solupp.features.card_vault.data.Tag

class AlarmRepository(
    private val alarmDao: AlarmDao,
    private val alarmSoundDao: AlarmSoundDao,
    private val dateSetDao: DateSetDao,
    private val dateItemDao: DateItemDao,
) {

    // ============================================================
    // ALARM CRUD
    // ============================================================

    suspend fun getDefaultAlarm(): Alarm? = withContext(Dispatchers.IO) {
        alarmDao.getDefault()
    }

    suspend fun insertDefaultAlarm() = withContext(Dispatchers.IO) {
        alarmDao.insertDefaultAlarm()
        alarmDao.insertInitialAlarm()
    }

    fun getAllAlarms(): Flow<List<Alarm>> = alarmDao.getAll()

    suspend fun getAlarmById(id: Long): Alarm? = withContext(Dispatchers.IO) {
        alarmDao.getById(id)
    }

    suspend fun insertAlarm(alarm: Alarm): Long = withContext(Dispatchers.IO) {
        alarmDao.insert(alarm)
    }

    suspend fun updateAlarm(alarm: Alarm) = withContext(Dispatchers.IO) {
        alarmDao.update(alarm)
    }

    suspend fun deleteAlarmById(id: Long) = withContext(Dispatchers.IO) {
        alarmDao.deleteById(id)
    }

    suspend fun updateAlarmEnabled(id: Long, enabled: Boolean) = withContext(Dispatchers.IO) {
        alarmDao.updateEnabled(id, enabled)
    }

    // ============================================================
    // SKIP ONCE METHODS
    // ============================================================

//    suspend fun unskipAlarm(alarmId: Long) = withContext(Dispatchers.IO) {
//        alarmDao.clearSkipUntil(alarmId)
//    }
//
//    suspend fun isAlarmSkipped(alarmId: Long): Boolean = withContext(Dispatchers.IO) {
//        val alarm = getAlarmById(alarmId) ?: return@withContext false
//        val now = System.currentTimeMillis()
//        return@withContext alarm.skipUntilTimestamp != null && alarm.skipUntilTimestamp!! > now
//    }
//
//    suspend fun getSkipUntilTimestamp(alarmId: Long): Long? = withContext(Dispatchers.IO) {
//        return@withContext getAlarmById(alarmId)?.skipUntilTimestamp
//    }

    // ============================================================
    // HELPER: Calculate Next Occurrence
    // ============================================================

//    private fun getDayBit(dayOfWeek: Int): Int {
//        return when (dayOfWeek) {
//            java.util.Calendar.MONDAY -> 0b1000000    // 64
//            java.util.Calendar.TUESDAY -> 0b0100000   // 32
//            java.util.Calendar.WEDNESDAY -> 0b0010000 // 16
//            java.util.Calendar.THURSDAY -> 0b0001000  // 8
//            java.util.Calendar.FRIDAY -> 0b0000100    // 4
//            java.util.Calendar.SATURDAY -> 0b0000010  // 2
//            java.util.Calendar.SUNDAY -> 0b0000001    // 1
//            else -> 0
//        }
//    }

    // ============================================================
    // QUERY BY DAY (Updated to respect skipUntilTimestamp)
    // ============================================================

//    fun getEnabledAlarmsForDay(dayMask: Int): Flow<List<Alarm>> {
//        val currentTimestamp = System.currentTimeMillis()
//        return alarmDao.getEnabledForDay(dayMask, currentTimestamp)
//    }
//
//    fun getEnabledAlarmsForToday(): Flow<List<Alarm>> {
//        val todayMask = TimeHelper.getTodayDayMask()
//        val currentTimestamp = System.currentTimeMillis()
//        return alarmDao.getEnabledForDay(todayMask, currentTimestamp)
//    }

    /**
     * Get alarms with smart midnight handling
     * @param alarmId Optional - if provided, includes specific alarm in results
     */
    fun getAlarms(
        alarmId: Long? = null
    ): Flow<List<Alarm>> {
        val dayMask = TimeHelper.getSmartDayMask(thresholdMinutes = 30)
        val currentTimestamp = System.currentTimeMillis()

        return if (alarmId != null) {
            flow {
                val result = alarmDao.getAlarmForDayCombined(
                    alarmId = alarmId,
                    dayMask = dayMask,
                    currentTimestamp = currentTimestamp
                )
                emit(result)
            }
        } else {
            alarmDao.getEnabledForDay(dayMask, currentTimestamp)
        }
    }



    suspend fun getNextAlarm(dayMask: Int, currentTime: Int): Alarm? = withContext(Dispatchers.IO) {
        val currentTimestamp = System.currentTimeMillis()
        return@withContext alarmDao.getNext(dayMask, currentTime, currentTimestamp)
    }

    // ============================================================
    // ALARM SOUNDS
    // ============================================================

    fun getAlarmSoundEntries(alarmId: Long): Flow<List<AlarmSound>> =
        alarmSoundDao.getAlarmSoundEntries(alarmId)

    suspend fun getAlarmSoundEntriesSync(alarmId: Long): List<AlarmSound> = withContext(Dispatchers.IO) {
        alarmSoundDao.getAlarmSoundEntriesSync(alarmId)
    }

//    fun getPTSoundsForAlarmOnDay(alarmId: Long, dayMask: Int): Flow<List<AlarmSound>> =
//        alarmSoundDao.getPTSoundsForAlarmOnDay(alarmId, dayMask)
//
//    fun getPOSoundsForAlarmOnDay(alarmId: Long, dayMask: Int): Flow<List<AlarmSound>> =
//        alarmSoundDao.getPOSoundsForAlarmOnDay(alarmId, dayMask)
//
//    fun getPTSoundsForAlarmToday(alarmId: Long): Flow<List<AlarmSound>> {
//        val todayMask = TimeHelper.getTodayDayMask()
//        return alarmSoundDao.getPTSoundsForAlarmOnDay(alarmId, todayMask)
//    }
//
//    fun getPOSoundsForAlarmToday(alarmId: Long): Flow<List<AlarmSound>> {
//        val todayMask = TimeHelper.getTodayDayMask()
//        return alarmSoundDao.getPOSoundsForAlarmOnDay(alarmId, todayMask)
//    }

    fun getPOSoundsUriForAlarmToday(alarmId: Long): Flow<List<String>> {
        val todayMask = TimeHelper.getTodayDayMask()
        return alarmSoundDao.getPOSoundsUriForAlarmOnDay(alarmId, todayMask)
    }

    fun getPTSoundsUriForAlarmToday(alarmId: Long): Flow<List<String>> {
        val todayMask = TimeHelper.getTodayDayMask()
        return alarmSoundDao.getPTSoundsUriForAlarmOnDay(alarmId, todayMask)
    }

//    suspend fun addSoundToAlarm(
//        alarmId: Long,
//        uri: String,
//        daysPT: Int = AlarmDays.DEFAULT,
//        daysPO: Int = AlarmDays.DEFAULT
//    ) = withContext(Dispatchers.IO) {
//        alarmSoundDao.insert(AlarmSound(alarmId = alarmId, uri = uri, daysPT = daysPT, daysPO = daysPO))
//    }

    suspend fun addSoundsToAlarm(alarmId: Long, sounds: List<String>) = withContext(Dispatchers.IO) {
        val alarmSounds: List<AlarmSound> = sounds.map { uri ->
            AlarmSound(alarmId = alarmId, uri = uri, daysPT = 0b0000000, daysPO = 0b0000000)
        }
        alarmSoundDao.insertAll(alarmSounds)
    }

    suspend fun removeSoundFromAlarm(alarmId: Long, uri: String) = withContext(Dispatchers.IO) {
        alarmSoundDao.deleteForAlarm(alarmId, uri)
    }

    suspend fun clearSoundsForAlarm(alarmId: Long) = withContext(Dispatchers.IO) {
        alarmSoundDao.deleteAllForAlarm(alarmId)
    }

    suspend fun updateSoundDaysPT(alarmId: Long, uri: String, days: Int) = withContext(Dispatchers.IO) {
        alarmSoundDao.updateSoundDaysPT(alarmId, uri, days)
    }

    suspend fun updateSoundDaysPO(alarmId: Long, uri: String, days: Int) = withContext(Dispatchers.IO) {
        alarmSoundDao.updateSoundDaysPO(alarmId, uri, days)
    }

//    suspend fun deleteAllSoundsForAlarm(alarmId: Long) = withContext(Dispatchers.IO) {
//        alarmSoundDao.deleteAllForAlarm(alarmId)
//    }

    suspend fun countByUri(uri: String): Int = withContext(Dispatchers.IO) {
        alarmSoundDao.countByUri(uri)
    }

    // ============================================================
    // COPY ALARM
    // ============================================================

//    suspend fun copyAlarm(sourceAlarmId: Long): Long = withContext(Dispatchers.IO) {
//        val sourceAlarm = getAlarmById(sourceAlarmId) ?: return@withContext -1
//        val sourceSounds = getAlarmSoundEntriesSync(sourceAlarmId)
//
//        val newAlarm = sourceAlarm.copy(
//            id = 0,
//            enabled = true,
//            label = "",
//            datesId = null,
//            skipUntilTimestamp = null
//        )
//
//        val newAlarmId = insertAlarm(newAlarm)
//
//        sourceSounds.forEach { sound ->
//            alarmSoundDao.insert(
//                AlarmSound(
//                    alarmId = newAlarmId,
//                    uri = sound.uri,
//                    daysPT = sound.daysPT,
//                    daysPO = sound.daysPO
//                )
//            )
//        }
//
//        return@withContext newAlarmId
//    }

//    suspend fun copyDefaultAlarmToNew(
//        time: Int? = null,
//        days: Int? = null,
//        label: String? = null
//    ): Long = withContext(Dispatchers.IO) {
//        val defaultAlarm = getDefaultAlarm() ?: run {
//            resetDefaultAlarm()
//            return@run getDefaultAlarm() ?: return@withContext -1
//        }
//
//        val defaultSounds = getAlarmSoundEntriesSync(0)
//
//        val newAlarm = Alarm(
//            time = time ?: defaultAlarm.time,
//            days = days ?: defaultAlarm.days,
//            tasks = defaultAlarm.tasks,
//            habit = defaultAlarm.habit,
//            volumePT = defaultAlarm.volumePT,
//            volumePO = defaultAlarm.volumePO,
//            vibro = defaultAlarm.vibro,
//            fadeIn = defaultAlarm.fadeIn,
//            snoozeDuration = defaultAlarm.snoozeDuration,
//            snoozeCount = defaultAlarm.snoozeCount,
//            wakeUpCheck = defaultAlarm.wakeUpCheck,
//            label = label ?: "",
//            noRepeat = defaultAlarm.noRepeat,
//            enabled = true,
//            datesId = null,
//            skipUntilTimestamp = null
//        )
//
//        val newAlarmId = insertAlarm(newAlarm)
//
//        defaultSounds.forEach { sound ->
//            alarmSoundDao.insert(
//                AlarmSound(
//                    alarmId = newAlarmId,
//                    uri = sound.uri,
//                    daysPT = sound.daysPT,
//                    daysPO = sound.daysPO
//                )
//            )
//        }
//
//        return@withContext newAlarmId
//    }

    suspend fun resetDefaultAlarm() = withContext(Dispatchers.IO) {
        val default = getDefaultAlarm()
        if (default != null) {
            updateAlarm(
                default.copy(
                    time = 380,
                    days = AlarmDays.DEFAULT,
                    tasks = 0b00000000,
                    habit = 0b00000000,
                    volumePT = 0.9f,
                    volumePO = 0.2f,
                    vibro = 0,
                    fadeIn = 40f,
                    snoozeDuration = 25,
                    snoozeCount = -1,
                    wakeUpCheck = 10,
                    label = "",
                    enabled = true,
                    datesId = null,
                    noRepeat = null,
                    skipUntilTimestamp = null
                )
            )
        } else {
            insertAlarm(Alarm(time = 420))
        }
    }

//    suspend fun createFullAlarm(
//        time: Int,
//        days: Int = AlarmDays.DEFAULT,
//        tasks: Int = 0b10000000,
//        habit: Int = 0b00000000,
//        timestamps: List<Long> = emptyList(),
//        volumePT: Float = 1f,
//        volumePO: Float = 0.125f,
//        vibro: Int = 0,
//        fadeIn: Float = 110f,
//        snoozeDuration: Int = 25,
//        snoozeCount: Int = 1,
//        wakeUpCheck: Int = 5,
//        label: String? = null,
//        noRepeat: String? = null,
//        enabled: Boolean = true,
//        sounds: List<String> = emptyList()
//    ): Long = withContext(Dispatchers.IO) {
//        var datesId: Long? = null
//        if (timestamps.isNotEmpty()) {
//            datesId = createDateSet(timestamps)
//        }
//
//        val alarm = Alarm(
//            time = time,
//            days = days,
//            tasks = tasks,
//            habit = habit,
//            datesId = datesId,
//            volumePT = volumePT,
//            volumePO = volumePO,
//            vibro = vibro,
//            fadeIn = fadeIn,
//            snoozeDuration = snoozeDuration,
//            snoozeCount = snoozeCount,
//            wakeUpCheck = wakeUpCheck,
//            label = label,
//            noRepeat = noRepeat,
//            enabled = enabled,
//            skipUntilTimestamp = null
//        )
//
//        val alarmId = insertAlarm(alarm)
//
//        if (sounds.isNotEmpty()) {
//            addSoundsToAlarm(alarmId, sounds)
//        }
//
//        return@withContext alarmId
//    }

    // ============================================================
    // DATE SETS
    // ============================================================

    suspend fun updateAlarmDatesId(alarmId: Long, datesId: Long) = withContext(Dispatchers.IO) {
        alarmDao.updateDatesId(alarmId, datesId)
    }

    suspend fun createDateSet(timestamps: List<Long>): Long = withContext(Dispatchers.IO) {
        val dateSetId = dateSetDao.insertDateSet(DateSet())
        timestamps.forEach { timestamp ->
            dateItemDao.insert(DateItem(dateSetId = dateSetId, timestamp = timestamp))
        }
        return@withContext dateSetId
    }

    suspend fun updateDateSet(dateSetId: Long, timestamps: List<Long>) = withContext(Dispatchers.IO) {
        dateItemDao.deleteItemsForSet(dateSetId)
        timestamps.forEach { timestamp ->
            dateItemDao.insert(DateItem(dateSetId = dateSetId.toLong(), timestamp = timestamp))
        }
    }

    suspend fun getDateItems(dateSetId: Long): List<DateItem> = withContext(Dispatchers.IO) {
        dateItemDao.getItemsForSet(dateSetId)
    }

    suspend fun deleteDateSet(dateSetId: Long) = withContext(Dispatchers.IO) {
        dateItemDao.deleteItemsForSet(dateSetId)
    }

    suspend fun getAllSelectedDates(dateSetId: Long): List<Long> = withContext(Dispatchers.IO) {
        dateItemDao.getTimestampsSortedAsc(dateSetId)
    }

    // ============================================================
    // FOR ALARM RINGING
    // ============================================================

//    suspend fun getPTSoundsForRingingAlarm(alarmId: Long): List<AlarmSound> = withContext(Dispatchers.IO) {
//        val todayMask = TimeHelper.getTodayDayMask()
//        return@withContext alarmSoundDao.getPTSoundsForAlarmOnDay(alarmId, todayMask).firstOrNull() ?: emptyList()
//    }
//
//    suspend fun getPOSoundsForRingingAlarm(alarmId: Long): List<AlarmSound> = withContext(Dispatchers.IO) {
//        val todayMask = TimeHelper.getTodayDayMask()
//        return@withContext alarmSoundDao.getPOSoundsForAlarmOnDay(alarmId, todayMask).firstOrNull() ?: emptyList()
//    }
//
//    suspend fun getTodayAlarms(): List<Alarm> = withContext(Dispatchers.IO) {
//        val todayMask = TimeHelper.getTodayDayMask()
//        val currentTime = System.currentTimeMillis()
//        return@withContext alarmDao.getEnabledForDay(todayMask, currentTime).firstOrNull() ?: emptyList()
//    }
}

// ============================================================
// DATA CLASSES
// ============================================================



//data class SentenceWithTagIdsRaw(
//    val sentence: CardRetypeSentence?,
//    val tagIds: List<Long> = emptyList()
//)

