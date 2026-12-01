package mob.alarm.solupp.features.common.`data`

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
import kotlin.collections.List
import kotlin.collections.MutableList
import kotlin.collections.mutableListOf
import kotlin.reflect.KClass

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class DateItemDao_Impl(
  __db: RoomDatabase,
) : DateItemDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfDateItem: EntityInsertAdapter<DateItem>
  init {
    this.__db = __db
    this.__insertAdapterOfDateItem = object : EntityInsertAdapter<DateItem>() {
      protected override fun createQuery(): String = "INSERT OR ABORT INTO `date_items` (`id`,`dateSetId`,`timestamp`) VALUES (nullif(?, 0),?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: DateItem) {
        statement.bindLong(1, entity.id)
        statement.bindLong(2, entity.dateSetId)
        statement.bindLong(3, entity.timestamp)
      }
    }
  }

  public override suspend fun insert(item: DateItem): Long = performSuspending(__db, false, true) { _connection ->
    val _result: Long = __insertAdapterOfDateItem.insertAndReturnId(_connection, item)
    _result
  }

  public override suspend fun getItemsForSet(dateSetId: Int): List<DateItem> {
    val _sql: String = "SELECT * FROM date_items WHERE dateSetId = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, dateSetId.toLong())
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfDateSetId: Int = getColumnIndexOrThrow(_stmt, "dateSetId")
        val _columnIndexOfTimestamp: Int = getColumnIndexOrThrow(_stmt, "timestamp")
        val _result: MutableList<DateItem> = mutableListOf()
        while (_stmt.step()) {
          val _item: DateItem
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpDateSetId: Long
          _tmpDateSetId = _stmt.getLong(_columnIndexOfDateSetId)
          val _tmpTimestamp: Long
          _tmpTimestamp = _stmt.getLong(_columnIndexOfTimestamp)
          _item = DateItem(_tmpId,_tmpDateSetId,_tmpTimestamp)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteItemsForSet(dateSetId: Int) {
    val _sql: String = "DELETE FROM date_items WHERE dateSetId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, dateSetId.toLong())
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteById(id: Int) {
    val _sql: String = "DELETE FROM date_items WHERE id = ?"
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
