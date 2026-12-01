package mob.alarm.solupp.features.common.`data`

import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.appendPlaceholders
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import javax.`annotation`.processing.Generated
import kotlin.Int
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
public class TaskConfigDao_Impl(
  __db: RoomDatabase,
) : TaskConfigDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfTaskConfig: EntityInsertAdapter<TaskConfig>
  init {
    this.__db = __db
    this.__insertAdapterOfTaskConfig = object : EntityInsertAdapter<TaskConfig>() {
      protected override fun createQuery(): String = "INSERT OR REPLACE INTO `task_configs` (`taskId`,`configJson`) VALUES (?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: TaskConfig) {
        statement.bindLong(1, entity.taskId.toLong())
        statement.bindText(2, entity.configJson)
      }
    }
  }

  public override suspend fun insertConfig(config: TaskConfig): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfTaskConfig.insert(_connection, config)
  }

  public override suspend fun insertConfigs(configs: List<TaskConfig>): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfTaskConfig.insert(_connection, configs)
  }

  public override suspend fun getConfig(taskId: Int): TaskConfig? {
    val _sql: String = "SELECT * FROM task_configs WHERE taskId = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, taskId.toLong())
        val _columnIndexOfTaskId: Int = getColumnIndexOrThrow(_stmt, "taskId")
        val _columnIndexOfConfigJson: Int = getColumnIndexOrThrow(_stmt, "configJson")
        val _result: TaskConfig?
        if (_stmt.step()) {
          val _tmpTaskId: Int
          _tmpTaskId = _stmt.getLong(_columnIndexOfTaskId).toInt()
          val _tmpConfigJson: String
          _tmpConfigJson = _stmt.getText(_columnIndexOfConfigJson)
          _result = TaskConfig(_tmpTaskId,_tmpConfigJson)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getConfigs(taskIds: List<Int>): List<TaskConfig> {
    val _stringBuilder: StringBuilder = StringBuilder()
    _stringBuilder.append("SELECT * FROM task_configs WHERE taskId IN (")
    val _inputSize: Int = taskIds.size
    appendPlaceholders(_stringBuilder, _inputSize)
    _stringBuilder.append(")")
    val _sql: String = _stringBuilder.toString()
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        for (_item: Int in taskIds) {
          _stmt.bindLong(_argIndex, _item.toLong())
          _argIndex++
        }
        val _columnIndexOfTaskId: Int = getColumnIndexOrThrow(_stmt, "taskId")
        val _columnIndexOfConfigJson: Int = getColumnIndexOrThrow(_stmt, "configJson")
        val _result: MutableList<TaskConfig> = mutableListOf()
        while (_stmt.step()) {
          val _item_1: TaskConfig
          val _tmpTaskId: Int
          _tmpTaskId = _stmt.getLong(_columnIndexOfTaskId).toInt()
          val _tmpConfigJson: String
          _tmpConfigJson = _stmt.getText(_columnIndexOfConfigJson)
          _item_1 = TaskConfig(_tmpTaskId,_tmpConfigJson)
          _result.add(_item_1)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getAllConfigs(): List<TaskConfig> {
    val _sql: String = "SELECT * FROM task_configs"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfTaskId: Int = getColumnIndexOrThrow(_stmt, "taskId")
        val _columnIndexOfConfigJson: Int = getColumnIndexOrThrow(_stmt, "configJson")
        val _result: MutableList<TaskConfig> = mutableListOf()
        while (_stmt.step()) {
          val _item: TaskConfig
          val _tmpTaskId: Int
          _tmpTaskId = _stmt.getLong(_columnIndexOfTaskId).toInt()
          val _tmpConfigJson: String
          _tmpConfigJson = _stmt.getText(_columnIndexOfConfigJson)
          _item = TaskConfig(_tmpTaskId,_tmpConfigJson)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun getAllConfigsFlow(): Flow<List<TaskConfig>> {
    val _sql: String = "SELECT * FROM task_configs"
    return createFlow(__db, false, arrayOf("task_configs")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfTaskId: Int = getColumnIndexOrThrow(_stmt, "taskId")
        val _columnIndexOfConfigJson: Int = getColumnIndexOrThrow(_stmt, "configJson")
        val _result: MutableList<TaskConfig> = mutableListOf()
        while (_stmt.step()) {
          val _item: TaskConfig
          val _tmpTaskId: Int
          _tmpTaskId = _stmt.getLong(_columnIndexOfTaskId).toInt()
          val _tmpConfigJson: String
          _tmpConfigJson = _stmt.getText(_columnIndexOfConfigJson)
          _item = TaskConfig(_tmpTaskId,_tmpConfigJson)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteConfig(taskId: Int) {
    val _sql: String = "DELETE FROM task_configs WHERE taskId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, taskId.toLong())
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteAllConfigs() {
    val _sql: String = "DELETE FROM task_configs"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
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
