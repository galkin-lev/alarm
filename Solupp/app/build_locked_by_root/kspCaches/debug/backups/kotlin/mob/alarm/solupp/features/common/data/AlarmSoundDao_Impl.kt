package mob.alarm.solupp.features.common.`data`

import androidx.room.EntityDeleteOrUpdateAdapter
import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import javax.`annotation`.processing.Generated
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
public class AlarmSoundDao_Impl(
  __db: RoomDatabase,
) : AlarmSoundDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfAlarmSound: EntityInsertAdapter<AlarmSound>

  private val __deleteAdapterOfAlarmSound: EntityDeleteOrUpdateAdapter<AlarmSound>
  init {
    this.__db = __db
    this.__insertAdapterOfAlarmSound = object : EntityInsertAdapter<AlarmSound>() {
      protected override fun createQuery(): String = "INSERT OR REPLACE INTO `alarm_sounds` (`alarmId`,`uri`,`daysPT`,`daysPO`) VALUES (?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: AlarmSound) {
        statement.bindLong(1, entity.alarmId)
        statement.bindText(2, entity.uri)
        statement.bindLong(3, entity.daysPT.toLong())
        statement.bindLong(4, entity.daysPO.toLong())
      }
    }
    this.__deleteAdapterOfAlarmSound = object : EntityDeleteOrUpdateAdapter<AlarmSound>() {
      protected override fun createQuery(): String = "DELETE FROM `alarm_sounds` WHERE `alarmId` = ? AND `uri` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: AlarmSound) {
        statement.bindLong(1, entity.alarmId)
        statement.bindText(2, entity.uri)
      }
    }
  }

  public override suspend fun insert(alarmSound: AlarmSound): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfAlarmSound.insert(_connection, alarmSound)
  }

  public override suspend fun insertAll(alarmSounds: List<AlarmSound>): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfAlarmSound.insert(_connection, alarmSounds)
  }

  public override suspend fun delete(alarmSound: AlarmSound): Unit = performSuspending(__db, false, true) { _connection ->
    __deleteAdapterOfAlarmSound.handle(_connection, alarmSound)
  }

  public override fun getAlarmSoundEntries(alarmId: Long): Flow<List<AlarmSound>> {
    val _sql: String = "SELECT * FROM alarm_sounds WHERE alarmId = ?"
    return createFlow(__db, false, arrayOf("alarm_sounds")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, alarmId)
        val _columnIndexOfAlarmId: Int = getColumnIndexOrThrow(_stmt, "alarmId")
        val _columnIndexOfUri: Int = getColumnIndexOrThrow(_stmt, "uri")
        val _columnIndexOfDaysPT: Int = getColumnIndexOrThrow(_stmt, "daysPT")
        val _columnIndexOfDaysPO: Int = getColumnIndexOrThrow(_stmt, "daysPO")
        val _result: MutableList<AlarmSound> = mutableListOf()
        while (_stmt.step()) {
          val _item: AlarmSound
          val _tmpAlarmId: Long
          _tmpAlarmId = _stmt.getLong(_columnIndexOfAlarmId)
          val _tmpUri: String
          _tmpUri = _stmt.getText(_columnIndexOfUri)
          val _tmpDaysPT: Int
          _tmpDaysPT = _stmt.getLong(_columnIndexOfDaysPT).toInt()
          val _tmpDaysPO: Int
          _tmpDaysPO = _stmt.getLong(_columnIndexOfDaysPO).toInt()
          _item = AlarmSound(_tmpAlarmId,_tmpUri,_tmpDaysPT,_tmpDaysPO)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun getPTSoundsForAlarmOnDay(alarmId: Long, dayMask: Int): Flow<List<AlarmSound>> {
    val _sql: String = "SELECT * FROM alarm_sounds WHERE alarmId = ? AND (daysPT & ?) != 0"
    return createFlow(__db, false, arrayOf("alarm_sounds")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, alarmId)
        _argIndex = 2
        _stmt.bindLong(_argIndex, dayMask.toLong())
        val _columnIndexOfAlarmId: Int = getColumnIndexOrThrow(_stmt, "alarmId")
        val _columnIndexOfUri: Int = getColumnIndexOrThrow(_stmt, "uri")
        val _columnIndexOfDaysPT: Int = getColumnIndexOrThrow(_stmt, "daysPT")
        val _columnIndexOfDaysPO: Int = getColumnIndexOrThrow(_stmt, "daysPO")
        val _result: MutableList<AlarmSound> = mutableListOf()
        while (_stmt.step()) {
          val _item: AlarmSound
          val _tmpAlarmId: Long
          _tmpAlarmId = _stmt.getLong(_columnIndexOfAlarmId)
          val _tmpUri: String
          _tmpUri = _stmt.getText(_columnIndexOfUri)
          val _tmpDaysPT: Int
          _tmpDaysPT = _stmt.getLong(_columnIndexOfDaysPT).toInt()
          val _tmpDaysPO: Int
          _tmpDaysPO = _stmt.getLong(_columnIndexOfDaysPO).toInt()
          _item = AlarmSound(_tmpAlarmId,_tmpUri,_tmpDaysPT,_tmpDaysPO)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun getPOSoundsForAlarmOnDay(alarmId: Long, dayMask: Int): Flow<List<AlarmSound>> {
    val _sql: String = "SELECT * FROM alarm_sounds WHERE alarmId = ? AND (daysPO & ?) != 0"
    return createFlow(__db, false, arrayOf("alarm_sounds")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, alarmId)
        _argIndex = 2
        _stmt.bindLong(_argIndex, dayMask.toLong())
        val _columnIndexOfAlarmId: Int = getColumnIndexOrThrow(_stmt, "alarmId")
        val _columnIndexOfUri: Int = getColumnIndexOrThrow(_stmt, "uri")
        val _columnIndexOfDaysPT: Int = getColumnIndexOrThrow(_stmt, "daysPT")
        val _columnIndexOfDaysPO: Int = getColumnIndexOrThrow(_stmt, "daysPO")
        val _result: MutableList<AlarmSound> = mutableListOf()
        while (_stmt.step()) {
          val _item: AlarmSound
          val _tmpAlarmId: Long
          _tmpAlarmId = _stmt.getLong(_columnIndexOfAlarmId)
          val _tmpUri: String
          _tmpUri = _stmt.getText(_columnIndexOfUri)
          val _tmpDaysPT: Int
          _tmpDaysPT = _stmt.getLong(_columnIndexOfDaysPT).toInt()
          val _tmpDaysPO: Int
          _tmpDaysPO = _stmt.getLong(_columnIndexOfDaysPO).toInt()
          _item = AlarmSound(_tmpAlarmId,_tmpUri,_tmpDaysPT,_tmpDaysPO)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getAlarmSoundEntriesSync(alarmId: Long): List<AlarmSound> {
    val _sql: String = "SELECT * FROM alarm_sounds WHERE alarmId = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, alarmId)
        val _columnIndexOfAlarmId: Int = getColumnIndexOrThrow(_stmt, "alarmId")
        val _columnIndexOfUri: Int = getColumnIndexOrThrow(_stmt, "uri")
        val _columnIndexOfDaysPT: Int = getColumnIndexOrThrow(_stmt, "daysPT")
        val _columnIndexOfDaysPO: Int = getColumnIndexOrThrow(_stmt, "daysPO")
        val _result: MutableList<AlarmSound> = mutableListOf()
        while (_stmt.step()) {
          val _item: AlarmSound
          val _tmpAlarmId: Long
          _tmpAlarmId = _stmt.getLong(_columnIndexOfAlarmId)
          val _tmpUri: String
          _tmpUri = _stmt.getText(_columnIndexOfUri)
          val _tmpDaysPT: Int
          _tmpDaysPT = _stmt.getLong(_columnIndexOfDaysPT).toInt()
          val _tmpDaysPO: Int
          _tmpDaysPO = _stmt.getLong(_columnIndexOfDaysPO).toInt()
          _item = AlarmSound(_tmpAlarmId,_tmpUri,_tmpDaysPT,_tmpDaysPO)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun countByUri(uri: String): Int {
    val _sql: String = "SELECT COUNT(*) FROM alarm_sounds WHERE uri = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, uri)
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

  public override suspend fun deleteAllForAlarm(alarmId: Long) {
    val _sql: String = "DELETE FROM alarm_sounds WHERE alarmId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, alarmId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteForAlarm(alarmId: Long, uri: String) {
    val _sql: String = "DELETE FROM alarm_sounds WHERE alarmId = ? AND uri = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, alarmId)
        _argIndex = 2
        _stmt.bindText(_argIndex, uri)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun updateSoundDaysPT(
    alarmId: Long,
    uri: String,
    daysPT: Int,
  ) {
    val _sql: String = """
        |
        |        UPDATE alarm_sounds 
        |        SET daysPT = ? 
        |        WHERE alarmId = ? AND uri = ?
        |    
        """.trimMargin()
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, daysPT.toLong())
        _argIndex = 2
        _stmt.bindLong(_argIndex, alarmId)
        _argIndex = 3
        _stmt.bindText(_argIndex, uri)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun updateSoundDaysPO(
    alarmId: Long,
    uri: String,
    daysPO: Int,
  ) {
    val _sql: String = """
        |
        |        UPDATE alarm_sounds 
        |        SET daysPO = ? 
        |        WHERE alarmId = ? AND uri = ?
        |    
        """.trimMargin()
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, daysPO.toLong())
        _argIndex = 2
        _stmt.bindLong(_argIndex, alarmId)
        _argIndex = 3
        _stmt.bindText(_argIndex, uri)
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
