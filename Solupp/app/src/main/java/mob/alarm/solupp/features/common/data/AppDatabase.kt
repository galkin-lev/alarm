package mob.alarm.solupp.features.common.data

// AppDatabase.kt
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import android.content.Context
import mob.alarm.solupp.features.card_vault.data.CardRetypeSentence
import mob.alarm.solupp.features.card_vault.data.CardRetypeSentenceDao
import mob.alarm.solupp.features.card_vault.data.SentenceTag
import mob.alarm.solupp.features.card_vault.data.SentenceTagDao
import mob.alarm.solupp.features.card_vault.data.Tag
import mob.alarm.solupp.features.card_vault.data.TagDao
import mob.alarm.solupp.features.common.alarm_tasks.data.TaskConfigDao

@Database(
    entities = [
        Alarm::class,
        AlarmSound::class,
        DateSet::class,
        DateItem::class,
        TaskConfig::class,
        CardRetypeSentence::class,
        Tag::class,
        SentenceTag::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(RoomConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun alarmDao(): AlarmDao
    abstract fun alarmSoundDao(): AlarmSoundDao
    abstract fun dateSetDao(): DateSetDao
    abstract fun dateItemDao(): DateItemDao

    abstract fun taskConfigDao(): TaskConfigDao  // Renamed from errandDao

    abstract fun cardRetypeSentenceDao(): CardRetypeSentenceDao

    abstract fun tagDao(): TagDao

    abstract fun sentenceTagDao(): SentenceTagDao




    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "alarm_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
