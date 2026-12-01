package mob.alarm.solupp.features.common.`data`

import androidx.room.EntityDeleteOrUpdateAdapter
import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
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
import kotlin.reflect.KClass

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class DateSetDao_Impl(
  __db: RoomDatabase,
) : DateSetDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfDateSet: EntityInsertAdapter<DateSet>

  private val __deleteAdapterOfDateSet: EntityDeleteOrUpdateAdapter<DateSet>
  init {
    this.__db = __db
    this.__insertAdapterOfDateSet = object : EntityInsertAdapter<DateSet>() {
      protected override fun createQuery(): String = "INSERT OR ABORT INTO `date_sets` (`id`) VALUES (nullif(?, 0))"

      protected override fun bind(statement: SQLiteStatement, entity: DateSet) {
        statement.bindLong(1, entity.id)
      }
    }
    this.__deleteAdapterOfDateSet = object : EntityDeleteOrUpdateAdapter<DateSet>() {
      protected override fun createQuery(): String = "DELETE FROM `date_sets` WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: DateSet) {
        statement.bindLong(1, entity.id)
      }
    }
  }

  public override suspend fun insertDateSet(dateSet: DateSet): Long = performSuspending(__db, false, true) { _connection ->
    val _result: Long = __insertAdapterOfDateSet.insertAndReturnId(_connection, dateSet)
    _result
  }

  public override suspend fun deleteDateSet(dateSet: DateSet): Unit = performSuspending(__db, false, true) { _connection ->
    __deleteAdapterOfDateSet.handle(_connection, dateSet)
  }

  public override suspend fun getDateSet(id: Int): DateSet? {
    val _sql: String = "SELECT * FROM date_sets WHERE id = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, id.toLong())
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _result: DateSet?
        if (_stmt.step()) {
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          _result = DateSet(_tmpId)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteById(id: Int) {
    val _sql: String = "DELETE FROM date_sets WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, id.toLong())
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
