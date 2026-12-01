package mob.alarm.solupp.features.common.`data`

import androidx.room.EntityDeleteOrUpdateAdapter
import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import javax.`annotation`.processing.Generated
import kotlin.Boolean
import kotlin.Float
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.Suppress
import kotlin.Unit
import kotlin.collections.List
import kotlin.collections.MutableList
import kotlin.collections.mutableListOf
import kotlin.reflect.KClass
import kotlinx.coroutines.flow.Flow

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class AlarmDao_Impl(
  __db: RoomDatabase,
) : AlarmDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfAlarm: EntityInsertAdapter<Alarm>

  private val __deleteAdapterOfAlarm: EntityDeleteOrUpdateAdapter<Alarm>

  private val __updateAdapterOfAlarm: EntityDeleteOrUpdateAdapter<Alarm>
  init {
    this.__db = __db
    this.__insertAdapterOfAlarm = object : EntityInsertAdapter<Alarm>() {
      protected override fun createQuery(): String = "INSERT OR ABORT INTO `alarms` (`id`,`time`,`days`,`tasks`,`habit`,`datesId`,`volumePT`,`volumePO`,`vibro`,`fadeIn`,`snoozeDuration`,`snoozeCount`,`wakeUpCheck`,`label`,`noRepeat`,`enabled`,`skipUntilTimestamp`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: Alarm) {
        val _tmpId: Long? = entity.id
        if (_tmpId == null) {
          statement.bindNull(1)
        } else {
          statement.bindLong(1, _tmpId)
        }
        statement.bindLong(2, entity.time.toLong())
        statement.bindLong(3, entity.days.toLong())
        statement.bindLong(4, entity.tasks.toLong())
        statement.bindLong(5, entity.habit.toLong())
        val _tmpDatesId: Long? = entity.datesId
        if (_tmpDatesId == null) {
          statement.bindNull(6)
        } else {
          statement.bindLong(6, _tmpDatesId)
        }
        statement.bindDouble(7, entity.volumePT.toDouble())
        statement.bindDouble(8, entity.volumePO.toDouble())
        statement.bindLong(9, entity.vibro.toLong())
        statement.bindDouble(10, entity.fadeIn.toDouble())
        statement.bindLong(11, entity.snoozeDuration.toLong())
        statement.bindLong(12, entity.snoozeCount.toLong())
        statement.bindLong(13, entity.wakeUpCheck.toLong())
        val _tmpLabel: String? = entity.label
        if (_tmpLabel == null) {
          statement.bindNull(14)
        } else {
          statement.bindText(14, _tmpLabel)
        }
        val _tmpNoRepeat: String? = entity.noRepeat
        if (_tmpNoRepeat == null) {
          statement.bindNull(15)
        } else {
          statement.bindText(15, _tmpNoRepeat)
        }
        val _tmp: Int = if (entity.enabled) 1 else 0
        statement.bindLong(16, _tmp.toLong())
        val _tmpSkipUntilTimestamp: Long? = entity.skipUntilTimestamp
        if (_tmpSkipUntilTimestamp == null) {
          statement.bindNull(17)
        } else {
          statement.bindLong(17, _tmpSkipUntilTimestamp)
        }
      }
    }
    this.__deleteAdapterOfAlarm = object : EntityDeleteOrUpdateAdapter<Alarm>() {
      protected override fun createQuery(): String = "DELETE FROM `alarms` WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: Alarm) {
        val _tmpId: Long? = entity.id
        if (_tmpId == null) {
          statement.bindNull(1)
        } else {
          statement.bindLong(1, _tmpId)
        }
      }
    }
    this.__updateAdapterOfAlarm = object : EntityDeleteOrUpdateAdapter<Alarm>() {
      protected override fun createQuery(): String = "UPDATE OR ABORT `alarms` SET `id` = ?,`time` = ?,`days` = ?,`tasks` = ?,`habit` = ?,`datesId` = ?,`volumePT` = ?,`volumePO` = ?,`vibro` = ?,`fadeIn` = ?,`snoozeDuration` = ?,`snoozeCount` = ?,`wakeUpCheck` = ?,`label` = ?,`noRepeat` = ?,`enabled` = ?,`skipUntilTimestamp` = ? WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: Alarm) {
        val _tmpId: Long? = entity.id
        if (_tmpId == null) {
          statement.bindNull(1)
        } else {
          statement.bindLong(1, _tmpId)
        }
        statement.bindLong(2, entity.time.toLong())
        statement.bindLong(3, entity.days.toLong())
        statement.bindLong(4, entity.tasks.toLong())
        statement.bindLong(5, entity.habit.toLong())
        val _tmpDatesId: Long? = entity.datesId
        if (_tmpDatesId == null) {
          statement.bindNull(6)
        } else {
          statement.bindLong(6, _tmpDatesId)
        }
        statement.bindDouble(7, entity.volumePT.toDouble())
        statement.bindDouble(8, entity.volumePO.toDouble())
        statement.bindLong(9, entity.vibro.toLong())
        statement.bindDouble(10, entity.fadeIn.toDouble())
        statement.bindLong(11, entity.snoozeDuration.toLong())
        statement.bindLong(12, entity.snoozeCount.toLong())
        statement.bindLong(13, entity.wakeUpCheck.toLong())
        val _tmpLabel: String? = entity.label
        if (_tmpLabel == null) {
          statement.bindNull(14)
        } else {
          statement.bindText(14, _tmpLabel)
        }
        val _tmpNoRepeat: String? = entity.noRepeat
        if (_tmpNoRepeat == null) {
          statement.bindNull(15)
        } else {
          statement.bindText(15, _tmpNoRepeat)
        }
        val _tmp: Int = if (entity.enabled) 1 else 0
        statement.bindLong(16, _tmp.toLong())
        val _tmpSkipUntilTimestamp: Long? = entity.skipUntilTimestamp
        if (_tmpSkipUntilTimestamp == null) {
          statement.bindNull(17)
        } else {
          statement.bindLong(17, _tmpSkipUntilTimestamp)
        }
        val _tmpId_1: Long? = entity.id
        if (_tmpId_1 == null) {
          statement.bindNull(18)
        } else {
          statement.bindLong(18, _tmpId_1)
        }
      }
    }
  }

  public override suspend fun insert(alarm: Alarm): Long = performSuspending(__db, false, true) { _connection ->
    val _result: Long = __insertAdapterOfAlarm.insertAndReturnId(_connection, alarm)
    _result
  }

  public override suspend fun delete(alarm: Alarm): Unit = performSuspending(__db, false, true) { _connection ->
    __deleteAdapterOfAlarm.handle(_connection, alarm)
  }

  public override suspend fun update(alarm: Alarm): Unit = performSuspending(__db, false, true) { _connection ->
    __updateAdapterOfAlarm.handle(_connection, alarm)
  }

  public override fun getAll(): Flow<List<Alarm>> {
    val _sql: String = "SELECT * FROM alarms ORDER BY time ASC"
    return createFlow(__db, false, arrayOf("alarms")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfTime: Int = getColumnIndexOrThrow(_stmt, "time")
        val _columnIndexOfDays: Int = getColumnIndexOrThrow(_stmt, "days")
        val _columnIndexOfTasks: Int = getColumnIndexOrThrow(_stmt, "tasks")
        val _columnIndexOfHabit: Int = getColumnIndexOrThrow(_stmt, "habit")
        val _columnIndexOfDatesId: Int = getColumnIndexOrThrow(_stmt, "datesId")
        val _columnIndexOfVolumePT: Int = getColumnIndexOrThrow(_stmt, "volumePT")
        val _columnIndexOfVolumePO: Int = getColumnIndexOrThrow(_stmt, "volumePO")
        val _columnIndexOfVibro: Int = getColumnIndexOrThrow(_stmt, "vibro")
        val _columnIndexOfFadeIn: Int = getColumnIndexOrThrow(_stmt, "fadeIn")
        val _columnIndexOfSnoozeDuration: Int = getColumnIndexOrThrow(_stmt, "snoozeDuration")
        val _columnIndexOfSnoozeCount: Int = getColumnIndexOrThrow(_stmt, "snoozeCount")
        val _columnIndexOfWakeUpCheck: Int = getColumnIndexOrThrow(_stmt, "wakeUpCheck")
        val _columnIndexOfLabel: Int = getColumnIndexOrThrow(_stmt, "label")
        val _columnIndexOfNoRepeat: Int = getColumnIndexOrThrow(_stmt, "noRepeat")
        val _columnIndexOfEnabled: Int = getColumnIndexOrThrow(_stmt, "enabled")
        val _columnIndexOfSkipUntilTimestamp: Int = getColumnIndexOrThrow(_stmt, "skipUntilTimestamp")
        val _result: MutableList<Alarm> = mutableListOf()
        while (_stmt.step()) {
          val _item: Alarm
          val _tmpId: Long?
          if (_stmt.isNull(_columnIndexOfId)) {
            _tmpId = null
          } else {
            _tmpId = _stmt.getLong(_columnIndexOfId)
          }
          val _tmpTime: Int
          _tmpTime = _stmt.getLong(_columnIndexOfTime).toInt()
          val _tmpDays: Int
          _tmpDays = _stmt.getLong(_columnIndexOfDays).toInt()
          val _tmpTasks: Int
          _tmpTasks = _stmt.getLong(_columnIndexOfTasks).toInt()
          val _tmpHabit: Int
          _tmpHabit = _stmt.getLong(_columnIndexOfHabit).toInt()
          val _tmpDatesId: Long?
          if (_stmt.isNull(_columnIndexOfDatesId)) {
            _tmpDatesId = null
          } else {
            _tmpDatesId = _stmt.getLong(_columnIndexOfDatesId)
          }
          val _tmpVolumePT: Float
          _tmpVolumePT = _stmt.getDouble(_columnIndexOfVolumePT).toFloat()
          val _tmpVolumePO: Float
          _tmpVolumePO = _stmt.getDouble(_columnIndexOfVolumePO).toFloat()
          val _tmpVibro: Int
          _tmpVibro = _stmt.getLong(_columnIndexOfVibro).toInt()
          val _tmpFadeIn: Float
          _tmpFadeIn = _stmt.getDouble(_columnIndexOfFadeIn).toFloat()
          val _tmpSnoozeDuration: Int
          _tmpSnoozeDuration = _stmt.getLong(_columnIndexOfSnoozeDuration).toInt()
          val _tmpSnoozeCount: Int
          _tmpSnoozeCount = _stmt.getLong(_columnIndexOfSnoozeCount).toInt()
          val _tmpWakeUpCheck: Int
          _tmpWakeUpCheck = _stmt.getLong(_columnIndexOfWakeUpCheck).toInt()
          val _tmpLabel: String?
          if (_stmt.isNull(_columnIndexOfLabel)) {
            _tmpLabel = null
          } else {
            _tmpLabel = _stmt.getText(_columnIndexOfLabel)
          }
          val _tmpNoRepeat: String?
          if (_stmt.isNull(_columnIndexOfNoRepeat)) {
            _tmpNoRepeat = null
          } else {
            _tmpNoRepeat = _stmt.getText(_columnIndexOfNoRepeat)
          }
          val _tmpEnabled: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfEnabled).toInt()
          _tmpEnabled = _tmp != 0
          val _tmpSkipUntilTimestamp: Long?
          if (_stmt.isNull(_columnIndexOfSkipUntilTimestamp)) {
            _tmpSkipUntilTimestamp = null
          } else {
            _tmpSkipUntilTimestamp = _stmt.getLong(_columnIndexOfSkipUntilTimestamp)
          }
          _item = Alarm(_tmpId,_tmpTime,_tmpDays,_tmpTasks,_tmpHabit,_tmpDatesId,_tmpVolumePT,_tmpVolumePO,_tmpVibro,_tmpFadeIn,_tmpSnoozeDuration,_tmpSnoozeCount,_tmpWakeUpCheck,_tmpLabel,_tmpNoRepeat,_tmpEnabled,_tmpSkipUntilTimestamp)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getById(id: Long): Alarm? {
    val _sql: String = "SELECT * FROM alarms WHERE id = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, id)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfTime: Int = getColumnIndexOrThrow(_stmt, "time")
        val _columnIndexOfDays: Int = getColumnIndexOrThrow(_stmt, "days")
        val _columnIndexOfTasks: Int = getColumnIndexOrThrow(_stmt, "tasks")
        val _columnIndexOfHabit: Int = getColumnIndexOrThrow(_stmt, "habit")
        val _columnIndexOfDatesId: Int = getColumnIndexOrThrow(_stmt, "datesId")
        val _columnIndexOfVolumePT: Int = getColumnIndexOrThrow(_stmt, "volumePT")
        val _columnIndexOfVolumePO: Int = getColumnIndexOrThrow(_stmt, "volumePO")
        val _columnIndexOfVibro: Int = getColumnIndexOrThrow(_stmt, "vibro")
        val _columnIndexOfFadeIn: Int = getColumnIndexOrThrow(_stmt, "fadeIn")
        val _columnIndexOfSnoozeDuration: Int = getColumnIndexOrThrow(_stmt, "snoozeDuration")
        val _columnIndexOfSnoozeCount: Int = getColumnIndexOrThrow(_stmt, "snoozeCount")
        val _columnIndexOfWakeUpCheck: Int = getColumnIndexOrThrow(_stmt, "wakeUpCheck")
        val _columnIndexOfLabel: Int = getColumnIndexOrThrow(_stmt, "label")
        val _columnIndexOfNoRepeat: Int = getColumnIndexOrThrow(_stmt, "noRepeat")
        val _columnIndexOfEnabled: Int = getColumnIndexOrThrow(_stmt, "enabled")
        val _columnIndexOfSkipUntilTimestamp: Int = getColumnIndexOrThrow(_stmt, "skipUntilTimestamp")
        val _result: Alarm?
        if (_stmt.step()) {
          val _tmpId: Long?
          if (_stmt.isNull(_columnIndexOfId)) {
            _tmpId = null
          } else {
            _tmpId = _stmt.getLong(_columnIndexOfId)
          }
          val _tmpTime: Int
          _tmpTime = _stmt.getLong(_columnIndexOfTime).toInt()
          val _tmpDays: Int
          _tmpDays = _stmt.getLong(_columnIndexOfDays).toInt()
          val _tmpTasks: Int
          _tmpTasks = _stmt.getLong(_columnIndexOfTasks).toInt()
          val _tmpHabit: Int
          _tmpHabit = _stmt.getLong(_columnIndexOfHabit).toInt()
          val _tmpDatesId: Long?
          if (_stmt.isNull(_columnIndexOfDatesId)) {
            _tmpDatesId = null
          } else {
            _tmpDatesId = _stmt.getLong(_columnIndexOfDatesId)
          }
          val _tmpVolumePT: Float
          _tmpVolumePT = _stmt.getDouble(_columnIndexOfVolumePT).toFloat()
          val _tmpVolumePO: Float
          _tmpVolumePO = _stmt.getDouble(_columnIndexOfVolumePO).toFloat()
          val _tmpVibro: Int
          _tmpVibro = _stmt.getLong(_columnIndexOfVibro).toInt()
          val _tmpFadeIn: Float
          _tmpFadeIn = _stmt.getDouble(_columnIndexOfFadeIn).toFloat()
          val _tmpSnoozeDuration: Int
          _tmpSnoozeDuration = _stmt.getLong(_columnIndexOfSnoozeDuration).toInt()
          val _tmpSnoozeCount: Int
          _tmpSnoozeCount = _stmt.getLong(_columnIndexOfSnoozeCount).toInt()
          val _tmpWakeUpCheck: Int
          _tmpWakeUpCheck = _stmt.getLong(_columnIndexOfWakeUpCheck).toInt()
          val _tmpLabel: String?
          if (_stmt.isNull(_columnIndexOfLabel)) {
            _tmpLabel = null
          } else {
            _tmpLabel = _stmt.getText(_columnIndexOfLabel)
          }
          val _tmpNoRepeat: String?
          if (_stmt.isNull(_columnIndexOfNoRepeat)) {
            _tmpNoRepeat = null
          } else {
            _tmpNoRepeat = _stmt.getText(_columnIndexOfNoRepeat)
          }
          val _tmpEnabled: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfEnabled).toInt()
          _tmpEnabled = _tmp != 0
          val _tmpSkipUntilTimestamp: Long?
          if (_stmt.isNull(_columnIndexOfSkipUntilTimestamp)) {
            _tmpSkipUntilTimestamp = null
          } else {
            _tmpSkipUntilTimestamp = _stmt.getLong(_columnIndexOfSkipUntilTimestamp)
          }
          _result = Alarm(_tmpId,_tmpTime,_tmpDays,_tmpTasks,_tmpHabit,_tmpDatesId,_tmpVolumePT,_tmpVolumePO,_tmpVibro,_tmpFadeIn,_tmpSnoozeDuration,_tmpSnoozeCount,_tmpWakeUpCheck,_tmpLabel,_tmpNoRepeat,_tmpEnabled,_tmpSkipUntilTimestamp)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getDefault(): Alarm? {
    val _sql: String = "SELECT * FROM alarms WHERE id = 0"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfTime: Int = getColumnIndexOrThrow(_stmt, "time")
        val _columnIndexOfDays: Int = getColumnIndexOrThrow(_stmt, "days")
        val _columnIndexOfTasks: Int = getColumnIndexOrThrow(_stmt, "tasks")
        val _columnIndexOfHabit: Int = getColumnIndexOrThrow(_stmt, "habit")
        val _columnIndexOfDatesId: Int = getColumnIndexOrThrow(_stmt, "datesId")
        val _columnIndexOfVolumePT: Int = getColumnIndexOrThrow(_stmt, "volumePT")
        val _columnIndexOfVolumePO: Int = getColumnIndexOrThrow(_stmt, "volumePO")
        val _columnIndexOfVibro: Int = getColumnIndexOrThrow(_stmt, "vibro")
        val _columnIndexOfFadeIn: Int = getColumnIndexOrThrow(_stmt, "fadeIn")
        val _columnIndexOfSnoozeDuration: Int = getColumnIndexOrThrow(_stmt, "snoozeDuration")
        val _columnIndexOfSnoozeCount: Int = getColumnIndexOrThrow(_stmt, "snoozeCount")
        val _columnIndexOfWakeUpCheck: Int = getColumnIndexOrThrow(_stmt, "wakeUpCheck")
        val _columnIndexOfLabel: Int = getColumnIndexOrThrow(_stmt, "label")
        val _columnIndexOfNoRepeat: Int = getColumnIndexOrThrow(_stmt, "noRepeat")
        val _columnIndexOfEnabled: Int = getColumnIndexOrThrow(_stmt, "enabled")
        val _columnIndexOfSkipUntilTimestamp: Int = getColumnIndexOrThrow(_stmt, "skipUntilTimestamp")
        val _result: Alarm?
        if (_stmt.step()) {
          val _tmpId: Long?
          if (_stmt.isNull(_columnIndexOfId)) {
            _tmpId = null
          } else {
            _tmpId = _stmt.getLong(_columnIndexOfId)
          }
          val _tmpTime: Int
          _tmpTime = _stmt.getLong(_columnIndexOfTime).toInt()
          val _tmpDays: Int
          _tmpDays = _stmt.getLong(_columnIndexOfDays).toInt()
          val _tmpTasks: Int
          _tmpTasks = _stmt.getLong(_columnIndexOfTasks).toInt()
          val _tmpHabit: Int
          _tmpHabit = _stmt.getLong(_columnIndexOfHabit).toInt()
          val _tmpDatesId: Long?
          if (_stmt.isNull(_columnIndexOfDatesId)) {
            _tmpDatesId = null
          } else {
            _tmpDatesId = _stmt.getLong(_columnIndexOfDatesId)
          }
          val _tmpVolumePT: Float
          _tmpVolumePT = _stmt.getDouble(_columnIndexOfVolumePT).toFloat()
          val _tmpVolumePO: Float
          _tmpVolumePO = _stmt.getDouble(_columnIndexOfVolumePO).toFloat()
          val _tmpVibro: Int
          _tmpVibro = _stmt.getLong(_columnIndexOfVibro).toInt()
          val _tmpFadeIn: Float
          _tmpFadeIn = _stmt.getDouble(_columnIndexOfFadeIn).toFloat()
          val _tmpSnoozeDuration: Int
          _tmpSnoozeDuration = _stmt.getLong(_columnIndexOfSnoozeDuration).toInt()
          val _tmpSnoozeCount: Int
          _tmpSnoozeCount = _stmt.getLong(_columnIndexOfSnoozeCount).toInt()
          val _tmpWakeUpCheck: Int
          _tmpWakeUpCheck = _stmt.getLong(_columnIndexOfWakeUpCheck).toInt()
          val _tmpLabel: String?
          if (_stmt.isNull(_columnIndexOfLabel)) {
            _tmpLabel = null
          } else {
            _tmpLabel = _stmt.getText(_columnIndexOfLabel)
          }
          val _tmpNoRepeat: String?
          if (_stmt.isNull(_columnIndexOfNoRepeat)) {
            _tmpNoRepeat = null
          } else {
            _tmpNoRepeat = _stmt.getText(_columnIndexOfNoRepeat)
          }
          val _tmpEnabled: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfEnabled).toInt()
          _tmpEnabled = _tmp != 0
          val _tmpSkipUntilTimestamp: Long?
          if (_stmt.isNull(_columnIndexOfSkipUntilTimestamp)) {
            _tmpSkipUntilTimestamp = null
          } else {
            _tmpSkipUntilTimestamp = _stmt.getLong(_columnIndexOfSkipUntilTimestamp)
          }
          _result = Alarm(_tmpId,_tmpTime,_tmpDays,_tmpTasks,_tmpHabit,_tmpDatesId,_tmpVolumePT,_tmpVolumePO,_tmpVibro,_tmpFadeIn,_tmpSnoozeDuration,_tmpSnoozeCount,_tmpWakeUpCheck,_tmpLabel,_tmpNoRepeat,_tmpEnabled,_tmpSkipUntilTimestamp)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun getEnabledForDay(dayMask: Int, currentTimestamp: Long): Flow<List<Alarm>> {
    val _sql: String = """
        |
        |        SELECT * FROM alarms 
        |        WHERE enabled = 1 
        |        AND (days & ?) != 0
        |        AND (skipUntilTimestamp IS NULL OR skipUntilTimestamp < ?)
        |        ORDER BY time ASC
        |    
        """.trimMargin()
    return createFlow(__db, false, arrayOf("alarms")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, dayMask.toLong())
        _argIndex = 2
        _stmt.bindLong(_argIndex, currentTimestamp)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfTime: Int = getColumnIndexOrThrow(_stmt, "time")
        val _columnIndexOfDays: Int = getColumnIndexOrThrow(_stmt, "days")
        val _columnIndexOfTasks: Int = getColumnIndexOrThrow(_stmt, "tasks")
        val _columnIndexOfHabit: Int = getColumnIndexOrThrow(_stmt, "habit")
        val _columnIndexOfDatesId: Int = getColumnIndexOrThrow(_stmt, "datesId")
        val _columnIndexOfVolumePT: Int = getColumnIndexOrThrow(_stmt, "volumePT")
        val _columnIndexOfVolumePO: Int = getColumnIndexOrThrow(_stmt, "volumePO")
        val _columnIndexOfVibro: Int = getColumnIndexOrThrow(_stmt, "vibro")
        val _columnIndexOfFadeIn: Int = getColumnIndexOrThrow(_stmt, "fadeIn")
        val _columnIndexOfSnoozeDuration: Int = getColumnIndexOrThrow(_stmt, "snoozeDuration")
        val _columnIndexOfSnoozeCount: Int = getColumnIndexOrThrow(_stmt, "snoozeCount")
        val _columnIndexOfWakeUpCheck: Int = getColumnIndexOrThrow(_stmt, "wakeUpCheck")
        val _columnIndexOfLabel: Int = getColumnIndexOrThrow(_stmt, "label")
        val _columnIndexOfNoRepeat: Int = getColumnIndexOrThrow(_stmt, "noRepeat")
        val _columnIndexOfEnabled: Int = getColumnIndexOrThrow(_stmt, "enabled")
        val _columnIndexOfSkipUntilTimestamp: Int = getColumnIndexOrThrow(_stmt, "skipUntilTimestamp")
        val _result: MutableList<Alarm> = mutableListOf()
        while (_stmt.step()) {
          val _item: Alarm
          val _tmpId: Long?
          if (_stmt.isNull(_columnIndexOfId)) {
            _tmpId = null
          } else {
            _tmpId = _stmt.getLong(_columnIndexOfId)
          }
          val _tmpTime: Int
          _tmpTime = _stmt.getLong(_columnIndexOfTime).toInt()
          val _tmpDays: Int
          _tmpDays = _stmt.getLong(_columnIndexOfDays).toInt()
          val _tmpTasks: Int
          _tmpTasks = _stmt.getLong(_columnIndexOfTasks).toInt()
          val _tmpHabit: Int
          _tmpHabit = _stmt.getLong(_columnIndexOfHabit).toInt()
          val _tmpDatesId: Long?
          if (_stmt.isNull(_columnIndexOfDatesId)) {
            _tmpDatesId = null
          } else {
            _tmpDatesId = _stmt.getLong(_columnIndexOfDatesId)
          }
          val _tmpVolumePT: Float
          _tmpVolumePT = _stmt.getDouble(_columnIndexOfVolumePT).toFloat()
          val _tmpVolumePO: Float
          _tmpVolumePO = _stmt.getDouble(_columnIndexOfVolumePO).toFloat()
          val _tmpVibro: Int
          _tmpVibro = _stmt.getLong(_columnIndexOfVibro).toInt()
          val _tmpFadeIn: Float
          _tmpFadeIn = _stmt.getDouble(_columnIndexOfFadeIn).toFloat()
          val _tmpSnoozeDuration: Int
          _tmpSnoozeDuration = _stmt.getLong(_columnIndexOfSnoozeDuration).toInt()
          val _tmpSnoozeCount: Int
          _tmpSnoozeCount = _stmt.getLong(_columnIndexOfSnoozeCount).toInt()
          val _tmpWakeUpCheck: Int
          _tmpWakeUpCheck = _stmt.getLong(_columnIndexOfWakeUpCheck).toInt()
          val _tmpLabel: String?
          if (_stmt.isNull(_columnIndexOfLabel)) {
            _tmpLabel = null
          } else {
            _tmpLabel = _stmt.getText(_columnIndexOfLabel)
          }
          val _tmpNoRepeat: String?
          if (_stmt.isNull(_columnIndexOfNoRepeat)) {
            _tmpNoRepeat = null
          } else {
            _tmpNoRepeat = _stmt.getText(_columnIndexOfNoRepeat)
          }
          val _tmpEnabled: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfEnabled).toInt()
          _tmpEnabled = _tmp != 0
          val _tmpSkipUntilTimestamp: Long?
          if (_stmt.isNull(_columnIndexOfSkipUntilTimestamp)) {
            _tmpSkipUntilTimestamp = null
          } else {
            _tmpSkipUntilTimestamp = _stmt.getLong(_columnIndexOfSkipUntilTimestamp)
          }
          _item = Alarm(_tmpId,_tmpTime,_tmpDays,_tmpTasks,_tmpHabit,_tmpDatesId,_tmpVolumePT,_tmpVolumePO,_tmpVibro,_tmpFadeIn,_tmpSnoozeDuration,_tmpSnoozeCount,_tmpWakeUpCheck,_tmpLabel,_tmpNoRepeat,_tmpEnabled,_tmpSkipUntilTimestamp)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getNext(
    dayMask: Int,
    timeOfDay: Int,
    currentTimestamp: Long,
  ): Alarm? {
    val _sql: String = """
        |
        |        SELECT * FROM alarms 
        |        WHERE enabled = 1 
        |        AND (days & ?) != 0
        |        AND (skipUntilTimestamp IS NULL OR skipUntilTimestamp < ?)
        |        AND time >= ?
        |        ORDER BY time ASC
        |        LIMIT 1
        |    
        """.trimMargin()
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, dayMask.toLong())
        _argIndex = 2
        _stmt.bindLong(_argIndex, currentTimestamp)
        _argIndex = 3
        _stmt.bindLong(_argIndex, timeOfDay.toLong())
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfTime: Int = getColumnIndexOrThrow(_stmt, "time")
        val _columnIndexOfDays: Int = getColumnIndexOrThrow(_stmt, "days")
        val _columnIndexOfTasks: Int = getColumnIndexOrThrow(_stmt, "tasks")
        val _columnIndexOfHabit: Int = getColumnIndexOrThrow(_stmt, "habit")
        val _columnIndexOfDatesId: Int = getColumnIndexOrThrow(_stmt, "datesId")
        val _columnIndexOfVolumePT: Int = getColumnIndexOrThrow(_stmt, "volumePT")
        val _columnIndexOfVolumePO: Int = getColumnIndexOrThrow(_stmt, "volumePO")
        val _columnIndexOfVibro: Int = getColumnIndexOrThrow(_stmt, "vibro")
        val _columnIndexOfFadeIn: Int = getColumnIndexOrThrow(_stmt, "fadeIn")
        val _columnIndexOfSnoozeDuration: Int = getColumnIndexOrThrow(_stmt, "snoozeDuration")
        val _columnIndexOfSnoozeCount: Int = getColumnIndexOrThrow(_stmt, "snoozeCount")
        val _columnIndexOfWakeUpCheck: Int = getColumnIndexOrThrow(_stmt, "wakeUpCheck")
        val _columnIndexOfLabel: Int = getColumnIndexOrThrow(_stmt, "label")
        val _columnIndexOfNoRepeat: Int = getColumnIndexOrThrow(_stmt, "noRepeat")
        val _columnIndexOfEnabled: Int = getColumnIndexOrThrow(_stmt, "enabled")
        val _columnIndexOfSkipUntilTimestamp: Int = getColumnIndexOrThrow(_stmt, "skipUntilTimestamp")
        val _result: Alarm?
        if (_stmt.step()) {
          val _tmpId: Long?
          if (_stmt.isNull(_columnIndexOfId)) {
            _tmpId = null
          } else {
            _tmpId = _stmt.getLong(_columnIndexOfId)
          }
          val _tmpTime: Int
          _tmpTime = _stmt.getLong(_columnIndexOfTime).toInt()
          val _tmpDays: Int
          _tmpDays = _stmt.getLong(_columnIndexOfDays).toInt()
          val _tmpTasks: Int
          _tmpTasks = _stmt.getLong(_columnIndexOfTasks).toInt()
          val _tmpHabit: Int
          _tmpHabit = _stmt.getLong(_columnIndexOfHabit).toInt()
          val _tmpDatesId: Long?
          if (_stmt.isNull(_columnIndexOfDatesId)) {
            _tmpDatesId = null
          } else {
            _tmpDatesId = _stmt.getLong(_columnIndexOfDatesId)
          }
          val _tmpVolumePT: Float
          _tmpVolumePT = _stmt.getDouble(_columnIndexOfVolumePT).toFloat()
          val _tmpVolumePO: Float
          _tmpVolumePO = _stmt.getDouble(_columnIndexOfVolumePO).toFloat()
          val _tmpVibro: Int
          _tmpVibro = _stmt.getLong(_columnIndexOfVibro).toInt()
          val _tmpFadeIn: Float
          _tmpFadeIn = _stmt.getDouble(_columnIndexOfFadeIn).toFloat()
          val _tmpSnoozeDuration: Int
          _tmpSnoozeDuration = _stmt.getLong(_columnIndexOfSnoozeDuration).toInt()
          val _tmpSnoozeCount: Int
          _tmpSnoozeCount = _stmt.getLong(_columnIndexOfSnoozeCount).toInt()
          val _tmpWakeUpCheck: Int
          _tmpWakeUpCheck = _stmt.getLong(_columnIndexOfWakeUpCheck).toInt()
          val _tmpLabel: String?
          if (_stmt.isNull(_columnIndexOfLabel)) {
            _tmpLabel = null
          } else {
            _tmpLabel = _stmt.getText(_columnIndexOfLabel)
          }
          val _tmpNoRepeat: String?
          if (_stmt.isNull(_columnIndexOfNoRepeat)) {
            _tmpNoRepeat = null
          } else {
            _tmpNoRepeat = _stmt.getText(_columnIndexOfNoRepeat)
          }
          val _tmpEnabled: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfEnabled).toInt()
          _tmpEnabled = _tmp != 0
          val _tmpSkipUntilTimestamp: Long?
          if (_stmt.isNull(_columnIndexOfSkipUntilTimestamp)) {
            _tmpSkipUntilTimestamp = null
          } else {
            _tmpSkipUntilTimestamp = _stmt.getLong(_columnIndexOfSkipUntilTimestamp)
          }
          _result = Alarm(_tmpId,_tmpTime,_tmpDays,_tmpTasks,_tmpHabit,_tmpDatesId,_tmpVolumePT,_tmpVolumePO,_tmpVibro,_tmpFadeIn,_tmpSnoozeDuration,_tmpSnoozeCount,_tmpWakeUpCheck,_tmpLabel,_tmpNoRepeat,_tmpEnabled,_tmpSkipUntilTimestamp)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getAlarmsWithTask(taskBitmask: Int): List<Alarm> {
    val _sql: String = "SELECT * FROM alarms WHERE (tasks & ?) != 0 AND enabled = 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, taskBitmask.toLong())
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfTime: Int = getColumnIndexOrThrow(_stmt, "time")
        val _columnIndexOfDays: Int = getColumnIndexOrThrow(_stmt, "days")
        val _columnIndexOfTasks: Int = getColumnIndexOrThrow(_stmt, "tasks")
        val _columnIndexOfHabit: Int = getColumnIndexOrThrow(_stmt, "habit")
        val _columnIndexOfDatesId: Int = getColumnIndexOrThrow(_stmt, "datesId")
        val _columnIndexOfVolumePT: Int = getColumnIndexOrThrow(_stmt, "volumePT")
        val _columnIndexOfVolumePO: Int = getColumnIndexOrThrow(_stmt, "volumePO")
        val _columnIndexOfVibro: Int = getColumnIndexOrThrow(_stmt, "vibro")
        val _columnIndexOfFadeIn: Int = getColumnIndexOrThrow(_stmt, "fadeIn")
        val _columnIndexOfSnoozeDuration: Int = getColumnIndexOrThrow(_stmt, "snoozeDuration")
        val _columnIndexOfSnoozeCount: Int = getColumnIndexOrThrow(_stmt, "snoozeCount")
        val _columnIndexOfWakeUpCheck: Int = getColumnIndexOrThrow(_stmt, "wakeUpCheck")
        val _columnIndexOfLabel: Int = getColumnIndexOrThrow(_stmt, "label")
        val _columnIndexOfNoRepeat: Int = getColumnIndexOrThrow(_stmt, "noRepeat")
        val _columnIndexOfEnabled: Int = getColumnIndexOrThrow(_stmt, "enabled")
        val _columnIndexOfSkipUntilTimestamp: Int = getColumnIndexOrThrow(_stmt, "skipUntilTimestamp")
        val _result: MutableList<Alarm> = mutableListOf()
        while (_stmt.step()) {
          val _item: Alarm
          val _tmpId: Long?
          if (_stmt.isNull(_columnIndexOfId)) {
            _tmpId = null
          } else {
            _tmpId = _stmt.getLong(_columnIndexOfId)
          }
          val _tmpTime: Int
          _tmpTime = _stmt.getLong(_columnIndexOfTime).toInt()
          val _tmpDays: Int
          _tmpDays = _stmt.getLong(_columnIndexOfDays).toInt()
          val _tmpTasks: Int
          _tmpTasks = _stmt.getLong(_columnIndexOfTasks).toInt()
          val _tmpHabit: Int
          _tmpHabit = _stmt.getLong(_columnIndexOfHabit).toInt()
          val _tmpDatesId: Long?
          if (_stmt.isNull(_columnIndexOfDatesId)) {
            _tmpDatesId = null
          } else {
            _tmpDatesId = _stmt.getLong(_columnIndexOfDatesId)
          }
          val _tmpVolumePT: Float
          _tmpVolumePT = _stmt.getDouble(_columnIndexOfVolumePT).toFloat()
          val _tmpVolumePO: Float
          _tmpVolumePO = _stmt.getDouble(_columnIndexOfVolumePO).toFloat()
          val _tmpVibro: Int
          _tmpVibro = _stmt.getLong(_columnIndexOfVibro).toInt()
          val _tmpFadeIn: Float
          _tmpFadeIn = _stmt.getDouble(_columnIndexOfFadeIn).toFloat()
          val _tmpSnoozeDuration: Int
          _tmpSnoozeDuration = _stmt.getLong(_columnIndexOfSnoozeDuration).toInt()
          val _tmpSnoozeCount: Int
          _tmpSnoozeCount = _stmt.getLong(_columnIndexOfSnoozeCount).toInt()
          val _tmpWakeUpCheck: Int
          _tmpWakeUpCheck = _stmt.getLong(_columnIndexOfWakeUpCheck).toInt()
          val _tmpLabel: String?
          if (_stmt.isNull(_columnIndexOfLabel)) {
            _tmpLabel = null
          } else {
            _tmpLabel = _stmt.getText(_columnIndexOfLabel)
          }
          val _tmpNoRepeat: String?
          if (_stmt.isNull(_columnIndexOfNoRepeat)) {
            _tmpNoRepeat = null
          } else {
            _tmpNoRepeat = _stmt.getText(_columnIndexOfNoRepeat)
          }
          val _tmpEnabled: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfEnabled).toInt()
          _tmpEnabled = _tmp != 0
          val _tmpSkipUntilTimestamp: Long?
          if (_stmt.isNull(_columnIndexOfSkipUntilTimestamp)) {
            _tmpSkipUntilTimestamp = null
          } else {
            _tmpSkipUntilTimestamp = _stmt.getLong(_columnIndexOfSkipUntilTimestamp)
          }
          _item = Alarm(_tmpId,_tmpTime,_tmpDays,_tmpTasks,_tmpHabit,_tmpDatesId,_tmpVolumePT,_tmpVolumePO,_tmpVibro,_tmpFadeIn,_tmpSnoozeDuration,_tmpSnoozeCount,_tmpWakeUpCheck,_tmpLabel,_tmpNoRepeat,_tmpEnabled,_tmpSkipUntilTimestamp)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun getEnabledAlarmsWithTaskFlow(taskBitmask: Int): Flow<List<Alarm>> {
    val _sql: String = "SELECT * FROM alarms WHERE (tasks & ?) != 0 AND enabled = 1 ORDER BY time ASC"
    return createFlow(__db, false, arrayOf("alarms")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, taskBitmask.toLong())
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfTime: Int = getColumnIndexOrThrow(_stmt, "time")
        val _columnIndexOfDays: Int = getColumnIndexOrThrow(_stmt, "days")
        val _columnIndexOfTasks: Int = getColumnIndexOrThrow(_stmt, "tasks")
        val _columnIndexOfHabit: Int = getColumnIndexOrThrow(_stmt, "habit")
        val _columnIndexOfDatesId: Int = getColumnIndexOrThrow(_stmt, "datesId")
        val _columnIndexOfVolumePT: Int = getColumnIndexOrThrow(_stmt, "volumePT")
        val _columnIndexOfVolumePO: Int = getColumnIndexOrThrow(_stmt, "volumePO")
        val _columnIndexOfVibro: Int = getColumnIndexOrThrow(_stmt, "vibro")
        val _columnIndexOfFadeIn: Int = getColumnIndexOrThrow(_stmt, "fadeIn")
        val _columnIndexOfSnoozeDuration: Int = getColumnIndexOrThrow(_stmt, "snoozeDuration")
        val _columnIndexOfSnoozeCount: Int = getColumnIndexOrThrow(_stmt, "snoozeCount")
        val _columnIndexOfWakeUpCheck: Int = getColumnIndexOrThrow(_stmt, "wakeUpCheck")
        val _columnIndexOfLabel: Int = getColumnIndexOrThrow(_stmt, "label")
        val _columnIndexOfNoRepeat: Int = getColumnIndexOrThrow(_stmt, "noRepeat")
        val _columnIndexOfEnabled: Int = getColumnIndexOrThrow(_stmt, "enabled")
        val _columnIndexOfSkipUntilTimestamp: Int = getColumnIndexOrThrow(_stmt, "skipUntilTimestamp")
        val _result: MutableList<Alarm> = mutableListOf()
        while (_stmt.step()) {
          val _item: Alarm
          val _tmpId: Long?
          if (_stmt.isNull(_columnIndexOfId)) {
            _tmpId = null
          } else {
            _tmpId = _stmt.getLong(_columnIndexOfId)
          }
          val _tmpTime: Int
          _tmpTime = _stmt.getLong(_columnIndexOfTime).toInt()
          val _tmpDays: Int
          _tmpDays = _stmt.getLong(_columnIndexOfDays).toInt()
          val _tmpTasks: Int
          _tmpTasks = _stmt.getLong(_columnIndexOfTasks).toInt()
          val _tmpHabit: Int
          _tmpHabit = _stmt.getLong(_columnIndexOfHabit).toInt()
          val _tmpDatesId: Long?
          if (_stmt.isNull(_columnIndexOfDatesId)) {
            _tmpDatesId = null
          } else {
            _tmpDatesId = _stmt.getLong(_columnIndexOfDatesId)
          }
          val _tmpVolumePT: Float
          _tmpVolumePT = _stmt.getDouble(_columnIndexOfVolumePT).toFloat()
          val _tmpVolumePO: Float
          _tmpVolumePO = _stmt.getDouble(_columnIndexOfVolumePO).toFloat()
          val _tmpVibro: Int
          _tmpVibro = _stmt.getLong(_columnIndexOfVibro).toInt()
          val _tmpFadeIn: Float
          _tmpFadeIn = _stmt.getDouble(_columnIndexOfFadeIn).toFloat()
          val _tmpSnoozeDuration: Int
          _tmpSnoozeDuration = _stmt.getLong(_columnIndexOfSnoozeDuration).toInt()
          val _tmpSnoozeCount: Int
          _tmpSnoozeCount = _stmt.getLong(_columnIndexOfSnoozeCount).toInt()
          val _tmpWakeUpCheck: Int
          _tmpWakeUpCheck = _stmt.getLong(_columnIndexOfWakeUpCheck).toInt()
          val _tmpLabel: String?
          if (_stmt.isNull(_columnIndexOfLabel)) {
            _tmpLabel = null
          } else {
            _tmpLabel = _stmt.getText(_columnIndexOfLabel)
          }
          val _tmpNoRepeat: String?
          if (_stmt.isNull(_columnIndexOfNoRepeat)) {
            _tmpNoRepeat = null
          } else {
            _tmpNoRepeat = _stmt.getText(_columnIndexOfNoRepeat)
          }
          val _tmpEnabled: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfEnabled).toInt()
          _tmpEnabled = _tmp != 0
          val _tmpSkipUntilTimestamp: Long?
          if (_stmt.isNull(_columnIndexOfSkipUntilTimestamp)) {
            _tmpSkipUntilTimestamp = null
          } else {
            _tmpSkipUntilTimestamp = _stmt.getLong(_columnIndexOfSkipUntilTimestamp)
          }
          _item = Alarm(_tmpId,_tmpTime,_tmpDays,_tmpTasks,_tmpHabit,_tmpDatesId,_tmpVolumePT,_tmpVolumePO,_tmpVibro,_tmpFadeIn,_tmpSnoozeDuration,_tmpSnoozeCount,_tmpWakeUpCheck,_tmpLabel,_tmpNoRepeat,_tmpEnabled,_tmpSkipUntilTimestamp)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun getEnabledForDayWithTask(
    dayMask: Int,
    taskBitmask: Int,
    currentTimestamp: Long,
  ): Flow<List<Alarm>> {
    val _sql: String = """
        |
        |        SELECT * FROM alarms 
        |        WHERE enabled = 1 
        |        AND (days & ?) != 0
        |        AND (tasks & ?) != 0
        |        AND (skipUntilTimestamp IS NULL OR skipUntilTimestamp < ?)
        |        ORDER BY time ASC
        |    
        """.trimMargin()
    return createFlow(__db, false, arrayOf("alarms")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, dayMask.toLong())
        _argIndex = 2
        _stmt.bindLong(_argIndex, taskBitmask.toLong())
        _argIndex = 3
        _stmt.bindLong(_argIndex, currentTimestamp)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfTime: Int = getColumnIndexOrThrow(_stmt, "time")
        val _columnIndexOfDays: Int = getColumnIndexOrThrow(_stmt, "days")
        val _columnIndexOfTasks: Int = getColumnIndexOrThrow(_stmt, "tasks")
        val _columnIndexOfHabit: Int = getColumnIndexOrThrow(_stmt, "habit")
        val _columnIndexOfDatesId: Int = getColumnIndexOrThrow(_stmt, "datesId")
        val _columnIndexOfVolumePT: Int = getColumnIndexOrThrow(_stmt, "volumePT")
        val _columnIndexOfVolumePO: Int = getColumnIndexOrThrow(_stmt, "volumePO")
        val _columnIndexOfVibro: Int = getColumnIndexOrThrow(_stmt, "vibro")
        val _columnIndexOfFadeIn: Int = getColumnIndexOrThrow(_stmt, "fadeIn")
        val _columnIndexOfSnoozeDuration: Int = getColumnIndexOrThrow(_stmt, "snoozeDuration")
        val _columnIndexOfSnoozeCount: Int = getColumnIndexOrThrow(_stmt, "snoozeCount")
        val _columnIndexOfWakeUpCheck: Int = getColumnIndexOrThrow(_stmt, "wakeUpCheck")
        val _columnIndexOfLabel: Int = getColumnIndexOrThrow(_stmt, "label")
        val _columnIndexOfNoRepeat: Int = getColumnIndexOrThrow(_stmt, "noRepeat")
        val _columnIndexOfEnabled: Int = getColumnIndexOrThrow(_stmt, "enabled")
        val _columnIndexOfSkipUntilTimestamp: Int = getColumnIndexOrThrow(_stmt, "skipUntilTimestamp")
        val _result: MutableList<Alarm> = mutableListOf()
        while (_stmt.step()) {
          val _item: Alarm
          val _tmpId: Long?
          if (_stmt.isNull(_columnIndexOfId)) {
            _tmpId = null
          } else {
            _tmpId = _stmt.getLong(_columnIndexOfId)
          }
          val _tmpTime: Int
          _tmpTime = _stmt.getLong(_columnIndexOfTime).toInt()
          val _tmpDays: Int
          _tmpDays = _stmt.getLong(_columnIndexOfDays).toInt()
          val _tmpTasks: Int
          _tmpTasks = _stmt.getLong(_columnIndexOfTasks).toInt()
          val _tmpHabit: Int
          _tmpHabit = _stmt.getLong(_columnIndexOfHabit).toInt()
          val _tmpDatesId: Long?
          if (_stmt.isNull(_columnIndexOfDatesId)) {
            _tmpDatesId = null
          } else {
            _tmpDatesId = _stmt.getLong(_columnIndexOfDatesId)
          }
          val _tmpVolumePT: Float
          _tmpVolumePT = _stmt.getDouble(_columnIndexOfVolumePT).toFloat()
          val _tmpVolumePO: Float
          _tmpVolumePO = _stmt.getDouble(_columnIndexOfVolumePO).toFloat()
          val _tmpVibro: Int
          _tmpVibro = _stmt.getLong(_columnIndexOfVibro).toInt()
          val _tmpFadeIn: Float
          _tmpFadeIn = _stmt.getDouble(_columnIndexOfFadeIn).toFloat()
          val _tmpSnoozeDuration: Int
          _tmpSnoozeDuration = _stmt.getLong(_columnIndexOfSnoozeDuration).toInt()
          val _tmpSnoozeCount: Int
          _tmpSnoozeCount = _stmt.getLong(_columnIndexOfSnoozeCount).toInt()
          val _tmpWakeUpCheck: Int
          _tmpWakeUpCheck = _stmt.getLong(_columnIndexOfWakeUpCheck).toInt()
          val _tmpLabel: String?
          if (_stmt.isNull(_columnIndexOfLabel)) {
            _tmpLabel = null
          } else {
            _tmpLabel = _stmt.getText(_columnIndexOfLabel)
          }
          val _tmpNoRepeat: String?
          if (_stmt.isNull(_columnIndexOfNoRepeat)) {
            _tmpNoRepeat = null
          } else {
            _tmpNoRepeat = _stmt.getText(_columnIndexOfNoRepeat)
          }
          val _tmpEnabled: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfEnabled).toInt()
          _tmpEnabled = _tmp != 0
          val _tmpSkipUntilTimestamp: Long?
          if (_stmt.isNull(_columnIndexOfSkipUntilTimestamp)) {
            _tmpSkipUntilTimestamp = null
          } else {
            _tmpSkipUntilTimestamp = _stmt.getLong(_columnIndexOfSkipUntilTimestamp)
          }
          _item = Alarm(_tmpId,_tmpTime,_tmpDays,_tmpTasks,_tmpHabit,_tmpDatesId,_tmpVolumePT,_tmpVolumePO,_tmpVibro,_tmpFadeIn,_tmpSnoozeDuration,_tmpSnoozeCount,_tmpWakeUpCheck,_tmpLabel,_tmpNoRepeat,_tmpEnabled,_tmpSkipUntilTimestamp)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun insertDefaultAlarm(
    time: Int,
    days: Int,
    tasks: Int,
    habit: Int,
    volumePT: Float,
    volumePO: Float,
    vibro: Int,
    fadeIn: Float,
    snoozeDuration: Int,
    snoozeCount: Int,
    wakeUpCheck: Int,
    label: String,
  ) {
    val _sql: String = """
        |
        |        INSERT OR REPLACE INTO alarms (
        |            id, time, days, tasks, habit, datesId, 
        |            volumePT, volumePO, vibro, fadeIn, snoozeDuration, snoozeCount, wakeUpCheck, 
        |            label, noRepeat, enabled, skipUntilTimestamp
        |        ) VALUES (
        |            0, ?, ?, ?, ?, NULL,  
        |            ?, ?, ?, ?, ?, ?, ?,
        |            ?, NULL, 1, NULL
        |        )
        |        
        """.trimMargin()
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, time.toLong())
        _argIndex = 2
        _stmt.bindLong(_argIndex, days.toLong())
        _argIndex = 3
        _stmt.bindLong(_argIndex, tasks.toLong())
        _argIndex = 4
        _stmt.bindLong(_argIndex, habit.toLong())
        _argIndex = 5
        _stmt.bindDouble(_argIndex, volumePT.toDouble())
        _argIndex = 6
        _stmt.bindDouble(_argIndex, volumePO.toDouble())
        _argIndex = 7
        _stmt.bindLong(_argIndex, vibro.toLong())
        _argIndex = 8
        _stmt.bindDouble(_argIndex, fadeIn.toDouble())
        _argIndex = 9
        _stmt.bindLong(_argIndex, snoozeDuration.toLong())
        _argIndex = 10
        _stmt.bindLong(_argIndex, snoozeCount.toLong())
        _argIndex = 11
        _stmt.bindLong(_argIndex, wakeUpCheck.toLong())
        _argIndex = 12
        _stmt.bindText(_argIndex, label)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun updateDatesId(alarmId: Long, datesId: Long) {
    val _sql: String = "UPDATE alarms SET datesId = ? WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, datesId)
        _argIndex = 2
        _stmt.bindLong(_argIndex, alarmId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteById(id: Long) {
    val _sql: String = "DELETE FROM alarms WHERE id = ?"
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

  public override suspend fun updateEnabled(id: Long, enabled: Boolean) {
    val _sql: String = "UPDATE alarms SET enabled = ? WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        val _tmp: Int = if (enabled) 1 else 0
        _stmt.bindLong(_argIndex, _tmp.toLong())
        _argIndex = 2
        _stmt.bindLong(_argIndex, id)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun setSkipUntil(id: Long, timestamp: Long) {
    val _sql: String = "UPDATE alarms SET skipUntilTimestamp = ? WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, timestamp)
        _argIndex = 2
        _stmt.bindLong(_argIndex, id)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearSkipUntil(id: Long) {
    val _sql: String = "UPDATE alarms SET skipUntilTimestamp = NULL WHERE id = ?"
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

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}
