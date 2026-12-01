package mob.alarm.solupp.features.common.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import kotlin.Int

@Dao
interface AlarmDao {
    // ===== CRUD =====

    @Insert
    suspend fun insert(alarm: Alarm): Long

    @Query(
        """
        INSERT OR REPLACE INTO alarms (
            id, time, days, tasks, habit, datesId, 
            volumePT, volumePO, vibro, fadeIn, snoozeDuration, snoozeCount, wakeUpCheck, 
            label, noRepeat, enabled, skipUntilTimestamp
        ) VALUES (
            0, :time, :days, :tasks, :habit, NULL,  
            :volumePT, :volumePO, :vibro, :fadeIn, :snoozeDuration, :snoozeCount, :wakeUpCheck,
            :label, NULL, 1, NULL
        )
        """
    )
    suspend fun insertDefaultAlarm(
        time: Int = 390,
        days: Int = 0,
        tasks: Int = 0b00000000,
        habit: Int = 0,
        volumePT: Float = 0.9f,
        volumePO: Float = 0.2f,
        vibro: Int = 0,
        fadeIn: Float = 40f,
        snoozeDuration: Int = 25,
        snoozeCount: Int = -1,
        wakeUpCheck: Int = 10,
        label: String = ""
    )

    @Query(
        """
        INSERT OR REPLACE INTO alarms (
            id, time, days, tasks, habit, datesId, 
            volumePT, volumePO, vibro, fadeIn, snoozeDuration, snoozeCount, wakeUpCheck, 
            label, noRepeat, enabled, skipUntilTimestamp
        ) VALUES (
            1, :time, :days, :tasks, :habit, NULL,  
            :volumePT, :volumePO, :vibro, :fadeIn, :snoozeDuration, :snoozeCount, :wakeUpCheck,
            :label, NULL, 0, NULL
        )
        """
    )
    suspend fun insertInitialAlarm(
        time: Int = 600,
        days: Int = 0,
        tasks: Int = 0b00000000,
        habit: Int = 0,
        volumePT: Float = 1f,
        volumePO: Float = 0f,
        vibro: Int = 0,
        fadeIn: Float = 20f,
        snoozeDuration: Int = 25,
        snoozeCount: Int = -1,
        wakeUpCheck: Int = 0,
        label: String = "default",
//        enabled: Boolean = false
    )



    @Query("UPDATE alarms SET datesId = :datesId WHERE id = :alarmId")
    suspend fun updateDatesId(alarmId: Long, datesId: Long)

    @Update
    suspend fun update(alarm: Alarm)

    @Delete
    suspend fun delete(alarm: Alarm)

    @Query("DELETE FROM alarms WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE alarms SET enabled = :enabled WHERE id = :id")
    suspend fun updateEnabled(id: Long, enabled: Boolean)

    // ===== SKIP ONCE METHODS =====

    @Query("UPDATE alarms SET skipUntilTimestamp = :timestamp WHERE id = :id")
    suspend fun setSkipUntil(id: Long, timestamp: Long)

    @Query("UPDATE alarms SET skipUntilTimestamp = NULL WHERE id = :id")
    suspend fun clearSkipUntil(id: Long)

    // ===== READ =====

    //    @Query("SELECT * FROM alarms ORDER BY time ASC")
//    fun getAll(): Flow<List<Alarm>>
    @Query("SELECT * FROM alarms WHERE id != 0")
    fun getAll(): Flow<List<Alarm>>


    @Query("SELECT * FROM alarms WHERE id = :id")
    suspend fun getById(id: Long): Alarm?

    @Query("SELECT * FROM alarms WHERE id = 0")
    suspend fun getDefault(): Alarm?

    // ===== Get alarms for a specific day (respecting skipUntilTimestamp) =====


    @Query(
        """
    SELECT id, time, days, tasks, habit, datesId, volumePT, volumePO, 
           vibro, fadeIn, snoozeDuration, snoozeCount, wakeUpCheck, 
           label, noRepeat, enabled, skipUntilTimestamp,
           0 as sort_order 
    FROM alarms 
    WHERE enabled = 1 
    AND (days & :dayMask) != 0
    AND (skipUntilTimestamp IS NULL OR skipUntilTimestamp < :currentTimestamp)
    AND id != :alarmId
    
    UNION  -- Removes duplicates automatically
    
    SELECT id, time, days, tasks, habit, datesId, volumePT, volumePO, 
           vibro, fadeIn, snoozeDuration, snoozeCount, wakeUpCheck, 
           label, noRepeat, enabled, skipUntilTimestamp,
           1 as sort_order 
    FROM alarms 
    WHERE id = :alarmId 
    AND enabled = 1
    
    ORDER BY sort_order DESC, time ASC, id DESC
"""
    )
    suspend fun getAlarmForDayCombined(
        alarmId: Long,
        dayMask: Int,
        currentTimestamp: Long
    ): List<Alarm>

//    @Query("""
//    SELECT * FROM alarms
//    WHERE enabled = 1
//    AND (days & :dayMask) != 0
//    AND (skipUntilTimestamp IS NULL OR skipUntilTimestamp < :currentTimestamp)
//    ORDER BY time ASC, id DESC
//""")
//    fun getEnabledForDay(dayMask: Int, currentTimestamp: Long): Flow<List<Alarm>>

    @Query(
        """
    SELECT * FROM alarms 
    WHERE enabled = 1 
    AND (days = 0 OR (days & :dayMask) != 0)
    AND (skipUntilTimestamp IS NULL OR skipUntilTimestamp < :currentTimestamp)
    ORDER BY time ASC, id DESC
"""
    )
    fun getEnabledForDay(dayMask: Int, currentTimestamp: Long): Flow<List<Alarm>>

    @Query(
        """
        SELECT * FROM alarms 
        WHERE enabled = 1 
        AND (days & :dayMask) != 0
        AND (skipUntilTimestamp IS NULL OR skipUntilTimestamp < :currentTimestamp)
        AND time >= :timeOfDay
        ORDER BY time ASC
        LIMIT 1
    """
    )
    suspend fun getNext(
        dayMask: Int,
        timeOfDay: Int,      // Current time in minutes from midnight
        currentTimestamp: Long // Current system time in milliseconds
    ): Alarm?

    // ===== TASK-SPECIFIC QUERIES =====

    /**
     * Get all alarms that have a specific task enabled
     */
    @Query("SELECT * FROM alarms WHERE (tasks & :taskBitmask) != 0 AND enabled = 1")
    suspend fun getAlarmsWithTask(taskBitmask: Int): List<Alarm>

    /**
     * Get all enabled alarms that have a specific task enabled
     */
    @Query("SELECT * FROM alarms WHERE (tasks & :taskBitmask) != 0 AND enabled = 1 ORDER BY time ASC")
    fun getEnabledAlarmsWithTaskFlow(taskBitmask: Int): Flow<List<Alarm>>

    /**
     * Get enabled alarms for a specific day that have a specific task enabled
     */
    @Query(
        """
        SELECT * FROM alarms 
        WHERE enabled = 1 
        AND (days & :dayMask) != 0
        AND (tasks & :taskBitmask) != 0
        AND (skipUntilTimestamp IS NULL OR skipUntilTimestamp < :currentTimestamp)
        ORDER BY time ASC
    """
    )
    fun getEnabledForDayWithTask(
        dayMask: Int,
        taskBitmask: Int,
        currentTimestamp: Long
    ): Flow<List<Alarm>>
}

@Dao
interface AlarmSoundDao {
    // ===== WRITE =====
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(alarmSound: AlarmSound)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(alarmSounds: List<AlarmSound>)

    @Delete
    suspend fun delete(alarmSound: AlarmSound)

    @Query("DELETE FROM alarm_sounds WHERE alarmId = :alarmId")
    suspend fun deleteAllForAlarm(alarmId: Long)

    @Query("DELETE FROM alarm_sounds WHERE alarmId = :alarmId AND uri = :uri")
    suspend fun deleteForAlarm(alarmId: Long, uri: String)

    @Query(
        """
        UPDATE alarm_sounds 
        SET daysPT = :daysPT 
        WHERE alarmId = :alarmId AND uri = :uri
    """
    )
    suspend fun updateSoundDaysPT(alarmId: Long, uri: String, daysPT: Int)

    @Query(
        """
        UPDATE alarm_sounds 
        SET daysPO = :daysPO 
        WHERE alarmId = :alarmId AND uri = :uri
    """
    )
    suspend fun updateSoundDaysPO(alarmId: Long, uri: String, daysPO: Int)

    // ===== READ =====

    @Query("SELECT uri FROM alarm_sounds")
    suspend fun getAllSoundUris(): List<String>

    @Query("SELECT * FROM alarm_sounds WHERE alarmId = :alarmId")
    fun getAlarmSoundEntries(alarmId: Long): Flow<List<AlarmSound>>

    @Query("SELECT * FROM alarm_sounds WHERE alarmId = :alarmId AND (daysPT & :dayMask) != 0")
    fun getPTSoundsForAlarmOnDay(alarmId: Long, dayMask: Int): Flow<List<AlarmSound>>

    @Query("SELECT * FROM alarm_sounds WHERE alarmId = :alarmId AND (daysPO & :dayMask) != 0")
    fun getPOSoundsForAlarmOnDay(alarmId: Long, dayMask: Int): Flow<List<AlarmSound>>


    // MAIN SOUNDS FETCHING METHODS
    @Query(
        """
    SELECT uri FROM alarm_sounds 
    WHERE alarmId = :alarmId 
    AND (daysPO & :dayMask) != 0
"""
    )
    fun getPOSoundsUriForAlarmOnDay(alarmId: Long, dayMask: Int): Flow<List<String>>

    @Query(
        """
    SELECT uri FROM alarm_sounds 
    WHERE alarmId = :alarmId 
    AND (daysPT & :dayMask) != 0
"""
    )
    fun getPTSoundsUriForAlarmOnDay(alarmId: Long, dayMask: Int): Flow<List<String>>

    @Query("SELECT * FROM alarm_sounds WHERE alarmId = :alarmId")
    suspend fun getAlarmSoundEntriesSync(alarmId: Long): List<AlarmSound>

    @Query("SELECT COUNT(*) FROM alarm_sounds WHERE uri = :uri")
    suspend fun countByUri(uri: String): Int
}

@Dao
interface DateSetDao {
    @Insert
    suspend fun insertDateSet(dateSet: DateSet): Long

    @Delete
    suspend fun deleteDateSet(dateSet: DateSet)

    @Query("SELECT * FROM date_sets WHERE id = :id")
    suspend fun getDateSet(id: Int): DateSet?

    @Query("DELETE FROM date_sets WHERE id = :id")
    suspend fun deleteById(id: Int)
}

@Dao
interface DateItemDao {
    @Insert
    suspend fun insert(item: DateItem): Long

    @Query("SELECT * FROM date_items WHERE dateSetId = :dateSetId")
    suspend fun getItemsForSet(dateSetId: Long): List<DateItem>

    @Query("DELETE FROM date_items WHERE dateSetId = :dateSetId")
    suspend fun deleteItemsForSet(dateSetId: Long)

    @Query("DELETE FROM date_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT timestamp FROM date_items WHERE dateSetId = :dateSetId ORDER BY timestamp ASC")
    suspend fun getTimestampsSortedAsc(dateSetId: Long): List<Long>

}


//@Dao
//interface TaskConfigDao {
//
//    // ===== CRUD =====
//
//    @Insert(onConflict = OnConflictStrategy.REPLACE)
//    suspend fun insertConfig(config: TaskConfig)
//
//    @Insert(onConflict = OnConflictStrategy.REPLACE)
//    suspend fun insertConfigs(configs: List<TaskConfig>)
//
//    @Query("SELECT * FROM task_configs WHERE taskId = :taskId")
//    suspend fun getConfig(taskId: Int): TaskConfig?
//
//    @Query("SELECT * FROM task_configs WHERE taskId IN (:taskIds)")
//    suspend fun getConfigs(taskIds: List<Int>): List<TaskConfig>
//
//    @Query("SELECT * FROM task_configs")
//    suspend fun getAllConfigs(): List<TaskConfig>
//
//    @Query("SELECT * FROM task_configs")
//    fun getAllConfigsFlow(): Flow<List<TaskConfig>>
//
//    @Query("DELETE FROM task_configs WHERE taskId = :taskId")
//    suspend fun deleteConfig(taskId: Int)
//
//    @Query("DELETE FROM task_configs")
//    suspend fun deleteAllConfigs()
//}

