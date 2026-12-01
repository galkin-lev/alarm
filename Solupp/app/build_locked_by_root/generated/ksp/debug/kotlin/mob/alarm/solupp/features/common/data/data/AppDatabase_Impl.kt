package mob.alarm.solupp.features.common.`data`.`data`

import androidx.room.InvalidationTracker
import androidx.room.RoomOpenDelegate
import androidx.room.migration.AutoMigrationSpec
import androidx.room.migration.Migration
import androidx.room.util.TableInfo
import androidx.room.util.TableInfo.Companion.read
import androidx.room.util.dropFtsSyncTriggers
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import javax.`annotation`.processing.Generated
import kotlin.Lazy
import kotlin.String
import kotlin.Suppress
import kotlin.collections.List
import kotlin.collections.Map
import kotlin.collections.MutableList
import kotlin.collections.MutableMap
import kotlin.collections.MutableSet
import kotlin.collections.Set
import kotlin.collections.mutableListOf
import kotlin.collections.mutableMapOf
import kotlin.collections.mutableSetOf
import kotlin.reflect.KClass
import mob.alarm.solupp.features.common.`data`.AlarmDao
import mob.alarm.solupp.features.common.`data`.AlarmDao_Impl
import mob.alarm.solupp.features.common.`data`.AlarmSoundDao
import mob.alarm.solupp.features.common.`data`.AlarmSoundDao_Impl
import mob.alarm.solupp.features.common.`data`.CardRetypeSentenceDao
import mob.alarm.solupp.features.common.`data`.CardRetypeSentenceDao_Impl
import mob.alarm.solupp.features.common.`data`.DateItemDao
import mob.alarm.solupp.features.common.`data`.DateItemDao_Impl
import mob.alarm.solupp.features.common.`data`.DateSetDao
import mob.alarm.solupp.features.common.`data`.DateSetDao_Impl
import mob.alarm.solupp.features.common.`data`.SentenceTagDao
import mob.alarm.solupp.features.common.`data`.SentenceTagDao_Impl
import mob.alarm.solupp.features.common.`data`.TagDao
import mob.alarm.solupp.features.common.`data`.TagDao_Impl
import mob.alarm.solupp.features.common.`data`.TaskConfigDao
import mob.alarm.solupp.features.common.`data`.TaskConfigDao_Impl

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class AppDatabase_Impl : AppDatabase() {
  private val _alarmDao: Lazy<AlarmDao> = lazy {
    AlarmDao_Impl(this)
  }

  private val _alarmSoundDao: Lazy<AlarmSoundDao> = lazy {
    AlarmSoundDao_Impl(this)
  }

  private val _dateSetDao: Lazy<DateSetDao> = lazy {
    DateSetDao_Impl(this)
  }

  private val _dateItemDao: Lazy<DateItemDao> = lazy {
    DateItemDao_Impl(this)
  }

  private val _taskConfigDao: Lazy<TaskConfigDao> = lazy {
    TaskConfigDao_Impl(this)
  }

  private val _cardRetypeSentenceDao: Lazy<CardRetypeSentenceDao> = lazy {
    CardRetypeSentenceDao_Impl(this)
  }

  private val _tagDao: Lazy<TagDao> = lazy {
    TagDao_Impl(this)
  }

  private val _sentenceTagDao: Lazy<SentenceTagDao> = lazy {
    SentenceTagDao_Impl(this)
  }

  protected override fun createOpenDelegate(): RoomOpenDelegate {
    val _openDelegate: RoomOpenDelegate = object : RoomOpenDelegate(1, "3ae24b17a25202f6cdbb31dfc45d23cb", "591718917564fb7b5b24f1ed91a049a8") {
      public override fun createAllTables(connection: SQLiteConnection) {
        connection.execSQL("CREATE TABLE IF NOT EXISTS `alarms` (`id` INTEGER PRIMARY KEY AUTOINCREMENT, `time` INTEGER NOT NULL, `days` INTEGER NOT NULL, `tasks` INTEGER NOT NULL, `habit` INTEGER NOT NULL, `datesId` INTEGER, `volumePT` REAL NOT NULL, `volumePO` REAL NOT NULL, `vibro` INTEGER NOT NULL, `fadeIn` REAL NOT NULL, `snoozeDuration` INTEGER NOT NULL, `snoozeCount` INTEGER NOT NULL, `wakeUpCheck` INTEGER NOT NULL, `label` TEXT, `noRepeat` TEXT, `enabled` INTEGER NOT NULL, `skipUntilTimestamp` INTEGER)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `alarm_sounds` (`alarmId` INTEGER NOT NULL, `uri` TEXT NOT NULL, `daysPT` INTEGER NOT NULL, `daysPO` INTEGER NOT NULL, PRIMARY KEY(`alarmId`, `uri`), FOREIGN KEY(`alarmId`) REFERENCES `alarms`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `date_sets` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `date_items` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `dateSetId` INTEGER NOT NULL, `timestamp` INTEGER NOT NULL, FOREIGN KEY(`dateSetId`) REFERENCES `date_sets`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `task_configs` (`taskId` INTEGER NOT NULL, `configJson` TEXT NOT NULL, PRIMARY KEY(`taskId`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `card_retype_sentences` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `content` TEXT NOT NULL, `suspended` INTEGER NOT NULL, `metadata_json` TEXT NOT NULL)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `tags` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `color` INTEGER NOT NULL)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `sentence_tags` (`sentenceId` INTEGER NOT NULL, `tagId` INTEGER NOT NULL, PRIMARY KEY(`sentenceId`, `tagId`), FOREIGN KEY(`sentenceId`) REFERENCES `card_retype_sentences`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`tagId`) REFERENCES `tags`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        connection.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
        connection.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '3ae24b17a25202f6cdbb31dfc45d23cb')")
      }

      public override fun dropAllTables(connection: SQLiteConnection) {
        connection.execSQL("DROP TABLE IF EXISTS `alarms`")
        connection.execSQL("DROP TABLE IF EXISTS `alarm_sounds`")
        connection.execSQL("DROP TABLE IF EXISTS `date_sets`")
        connection.execSQL("DROP TABLE IF EXISTS `date_items`")
        connection.execSQL("DROP TABLE IF EXISTS `task_configs`")
        connection.execSQL("DROP TABLE IF EXISTS `card_retype_sentences`")
        connection.execSQL("DROP TABLE IF EXISTS `tags`")
        connection.execSQL("DROP TABLE IF EXISTS `sentence_tags`")
      }

      public override fun onCreate(connection: SQLiteConnection) {
      }

      public override fun onOpen(connection: SQLiteConnection) {
        connection.execSQL("PRAGMA foreign_keys = ON")
        internalInitInvalidationTracker(connection)
      }

      public override fun onPreMigrate(connection: SQLiteConnection) {
        dropFtsSyncTriggers(connection)
      }

      public override fun onPostMigrate(connection: SQLiteConnection) {
      }

      public override fun onValidateSchema(connection: SQLiteConnection): RoomOpenDelegate.ValidationResult {
        val _columnsAlarms: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsAlarms.put("id", TableInfo.Column("id", "INTEGER", false, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAlarms.put("time", TableInfo.Column("time", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAlarms.put("days", TableInfo.Column("days", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAlarms.put("tasks", TableInfo.Column("tasks", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAlarms.put("habit", TableInfo.Column("habit", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAlarms.put("datesId", TableInfo.Column("datesId", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAlarms.put("volumePT", TableInfo.Column("volumePT", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAlarms.put("volumePO", TableInfo.Column("volumePO", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAlarms.put("vibro", TableInfo.Column("vibro", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAlarms.put("fadeIn", TableInfo.Column("fadeIn", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAlarms.put("snoozeDuration", TableInfo.Column("snoozeDuration", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAlarms.put("snoozeCount", TableInfo.Column("snoozeCount", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAlarms.put("wakeUpCheck", TableInfo.Column("wakeUpCheck", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAlarms.put("label", TableInfo.Column("label", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAlarms.put("noRepeat", TableInfo.Column("noRepeat", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAlarms.put("enabled", TableInfo.Column("enabled", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAlarms.put("skipUntilTimestamp", TableInfo.Column("skipUntilTimestamp", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysAlarms: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesAlarms: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoAlarms: TableInfo = TableInfo("alarms", _columnsAlarms, _foreignKeysAlarms, _indicesAlarms)
        val _existingAlarms: TableInfo = read(connection, "alarms")
        if (!_infoAlarms.equals(_existingAlarms)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |alarms(mob.alarm.solupp.features.common.data.Alarm).
              | Expected:
              |""".trimMargin() + _infoAlarms + """
              |
              | Found:
              |""".trimMargin() + _existingAlarms)
        }
        val _columnsAlarmSounds: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsAlarmSounds.put("alarmId", TableInfo.Column("alarmId", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAlarmSounds.put("uri", TableInfo.Column("uri", "TEXT", true, 2, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAlarmSounds.put("daysPT", TableInfo.Column("daysPT", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAlarmSounds.put("daysPO", TableInfo.Column("daysPO", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysAlarmSounds: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        _foreignKeysAlarmSounds.add(TableInfo.ForeignKey("alarms", "CASCADE", "NO ACTION", listOf("alarmId"), listOf("id")))
        val _indicesAlarmSounds: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoAlarmSounds: TableInfo = TableInfo("alarm_sounds", _columnsAlarmSounds, _foreignKeysAlarmSounds, _indicesAlarmSounds)
        val _existingAlarmSounds: TableInfo = read(connection, "alarm_sounds")
        if (!_infoAlarmSounds.equals(_existingAlarmSounds)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |alarm_sounds(mob.alarm.solupp.features.common.data.AlarmSound).
              | Expected:
              |""".trimMargin() + _infoAlarmSounds + """
              |
              | Found:
              |""".trimMargin() + _existingAlarmSounds)
        }
        val _columnsDateSets: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsDateSets.put("id", TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysDateSets: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesDateSets: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoDateSets: TableInfo = TableInfo("date_sets", _columnsDateSets, _foreignKeysDateSets, _indicesDateSets)
        val _existingDateSets: TableInfo = read(connection, "date_sets")
        if (!_infoDateSets.equals(_existingDateSets)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |date_sets(mob.alarm.solupp.features.common.data.DateSet).
              | Expected:
              |""".trimMargin() + _infoDateSets + """
              |
              | Found:
              |""".trimMargin() + _existingDateSets)
        }
        val _columnsDateItems: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsDateItems.put("id", TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDateItems.put("dateSetId", TableInfo.Column("dateSetId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDateItems.put("timestamp", TableInfo.Column("timestamp", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysDateItems: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        _foreignKeysDateItems.add(TableInfo.ForeignKey("date_sets", "CASCADE", "NO ACTION", listOf("dateSetId"), listOf("id")))
        val _indicesDateItems: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoDateItems: TableInfo = TableInfo("date_items", _columnsDateItems, _foreignKeysDateItems, _indicesDateItems)
        val _existingDateItems: TableInfo = read(connection, "date_items")
        if (!_infoDateItems.equals(_existingDateItems)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |date_items(mob.alarm.solupp.features.common.data.DateItem).
              | Expected:
              |""".trimMargin() + _infoDateItems + """
              |
              | Found:
              |""".trimMargin() + _existingDateItems)
        }
        val _columnsTaskConfigs: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsTaskConfigs.put("taskId", TableInfo.Column("taskId", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsTaskConfigs.put("configJson", TableInfo.Column("configJson", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysTaskConfigs: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesTaskConfigs: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoTaskConfigs: TableInfo = TableInfo("task_configs", _columnsTaskConfigs, _foreignKeysTaskConfigs, _indicesTaskConfigs)
        val _existingTaskConfigs: TableInfo = read(connection, "task_configs")
        if (!_infoTaskConfigs.equals(_existingTaskConfigs)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |task_configs(mob.alarm.solupp.features.common.data.TaskConfig).
              | Expected:
              |""".trimMargin() + _infoTaskConfigs + """
              |
              | Found:
              |""".trimMargin() + _existingTaskConfigs)
        }
        val _columnsCardRetypeSentences: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsCardRetypeSentences.put("id", TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCardRetypeSentences.put("content", TableInfo.Column("content", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCardRetypeSentences.put("suspended", TableInfo.Column("suspended", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCardRetypeSentences.put("metadata_json", TableInfo.Column("metadata_json", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysCardRetypeSentences: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesCardRetypeSentences: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoCardRetypeSentences: TableInfo = TableInfo("card_retype_sentences", _columnsCardRetypeSentences, _foreignKeysCardRetypeSentences, _indicesCardRetypeSentences)
        val _existingCardRetypeSentences: TableInfo = read(connection, "card_retype_sentences")
        if (!_infoCardRetypeSentences.equals(_existingCardRetypeSentences)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |card_retype_sentences(mob.alarm.solupp.features.common.data.CardRetypeSentence).
              | Expected:
              |""".trimMargin() + _infoCardRetypeSentences + """
              |
              | Found:
              |""".trimMargin() + _existingCardRetypeSentences)
        }
        val _columnsTags: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsTags.put("id", TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsTags.put("name", TableInfo.Column("name", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsTags.put("color", TableInfo.Column("color", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysTags: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesTags: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoTags: TableInfo = TableInfo("tags", _columnsTags, _foreignKeysTags, _indicesTags)
        val _existingTags: TableInfo = read(connection, "tags")
        if (!_infoTags.equals(_existingTags)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |tags(mob.alarm.solupp.features.common.data.Tag).
              | Expected:
              |""".trimMargin() + _infoTags + """
              |
              | Found:
              |""".trimMargin() + _existingTags)
        }
        val _columnsSentenceTags: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsSentenceTags.put("sentenceId", TableInfo.Column("sentenceId", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSentenceTags.put("tagId", TableInfo.Column("tagId", "INTEGER", true, 2, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysSentenceTags: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        _foreignKeysSentenceTags.add(TableInfo.ForeignKey("card_retype_sentences", "CASCADE", "NO ACTION", listOf("sentenceId"), listOf("id")))
        _foreignKeysSentenceTags.add(TableInfo.ForeignKey("tags", "CASCADE", "NO ACTION", listOf("tagId"), listOf("id")))
        val _indicesSentenceTags: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoSentenceTags: TableInfo = TableInfo("sentence_tags", _columnsSentenceTags, _foreignKeysSentenceTags, _indicesSentenceTags)
        val _existingSentenceTags: TableInfo = read(connection, "sentence_tags")
        if (!_infoSentenceTags.equals(_existingSentenceTags)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |sentence_tags(mob.alarm.solupp.features.common.data.SentenceTag).
              | Expected:
              |""".trimMargin() + _infoSentenceTags + """
              |
              | Found:
              |""".trimMargin() + _existingSentenceTags)
        }
        return RoomOpenDelegate.ValidationResult(true, null)
      }
    }
    return _openDelegate
  }

  protected override fun createInvalidationTracker(): InvalidationTracker {
    val _shadowTablesMap: MutableMap<String, String> = mutableMapOf()
    val _viewTables: MutableMap<String, Set<String>> = mutableMapOf()
    return InvalidationTracker(this, _shadowTablesMap, _viewTables, "alarms", "alarm_sounds", "date_sets", "date_items", "task_configs", "card_retype_sentences", "tags", "sentence_tags")
  }

  public override fun clearAllTables() {
    super.performClear(true, "alarms", "alarm_sounds", "date_sets", "date_items", "task_configs", "card_retype_sentences", "tags", "sentence_tags")
  }

  protected override fun getRequiredTypeConverterClasses(): Map<KClass<*>, List<KClass<*>>> {
    val _typeConvertersMap: MutableMap<KClass<*>, List<KClass<*>>> = mutableMapOf()
    _typeConvertersMap.put(AlarmDao::class, AlarmDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(AlarmSoundDao::class, AlarmSoundDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(DateSetDao::class, DateSetDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(DateItemDao::class, DateItemDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(TaskConfigDao::class, TaskConfigDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(CardRetypeSentenceDao::class, CardRetypeSentenceDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(TagDao::class, TagDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(SentenceTagDao::class, SentenceTagDao_Impl.getRequiredConverters())
    return _typeConvertersMap
  }

  public override fun getRequiredAutoMigrationSpecClasses(): Set<KClass<out AutoMigrationSpec>> {
    val _autoMigrationSpecsSet: MutableSet<KClass<out AutoMigrationSpec>> = mutableSetOf()
    return _autoMigrationSpecsSet
  }

  public override fun createAutoMigrations(autoMigrationSpecs: Map<KClass<out AutoMigrationSpec>, AutoMigrationSpec>): List<Migration> {
    val _autoMigrations: MutableList<Migration> = mutableListOf()
    return _autoMigrations
  }

  public override fun alarmDao(): AlarmDao = _alarmDao.value

  public override fun alarmSoundDao(): AlarmSoundDao = _alarmSoundDao.value

  public override fun dateSetDao(): DateSetDao = _dateSetDao.value

  public override fun dateItemDao(): DateItemDao = _dateItemDao.value

  public override fun taskConfigDao(): TaskConfigDao = _taskConfigDao.value

  public override fun cardRetypeSentenceDao(): CardRetypeSentenceDao = _cardRetypeSentenceDao.value

  public override fun tagDao(): TagDao = _tagDao.value

  public override fun sentenceTagDao(): SentenceTagDao = _sentenceTagDao.value
}
