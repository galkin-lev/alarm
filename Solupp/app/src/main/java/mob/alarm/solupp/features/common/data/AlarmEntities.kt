package mob.alarm.solupp.features.common.data

// Alarm.kt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import kotlin.math.abs
import kotlin.random.Random
import kotlin.random.nextUInt

@Entity(tableName = "alarms")
data class Alarm(
    @PrimaryKey(autoGenerate = true)
    val id: Long? = 0L,
    val time: Int = 380, // minutes from midnight +
    val days: Int = AlarmDays.DEFAULT, // +
    val tasks: Int = 0b00000000,
    val habit: Int = 0b00000000, // 0 = not a habit alarm, same bitmask as days!  - next 7 values (Monday to Sunday) tells whether user missed alarm on specific day of the week or not (refreshes every week, no saving
    val datesId: Long? = null, // FK to date_sets table (set alarm on some days with calendar (also works with weekly alarms)
    val volumePT: Float = 1f, //
    val volumePO: Float = 0.2f,//
    val vibro: Int = 0, // 0-255//
    val fadeIn: Float = 40f,//
    val snoozeDuration: Int = 25,// -
    val snoozeCount: Int = -1, // -
    val wakeUpCheck: Int = 10, // -
    val label: String? = null, // mainly for a one-time event alarm (with specified date) so user can write what is the alarm for and not forget)
    val noRepeat: String? = null, // URI for a last song (so it doesn't play one and the same song every day when several songs are available)
    val enabled: Boolean = true,
    val skipUntilTimestamp: Long? = null // NEW: Skip alarm until this timestamp
)


@Entity(
    tableName = "alarm_sounds",
    foreignKeys = [
        ForeignKey(
            entity = Alarm::class,
            parentColumns = ["id"],
            childColumns = ["alarmId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    primaryKeys = ["alarmId", "uri"]
)
@Stable
data class AlarmSound(
    val alarmId: Long,
    val uri: String,
    val daysPT: Int = AlarmDays.DEFAULT,
    val daysPO: Int = AlarmDays.DEFAULT
)


@JvmField
val launchToken: Int = abs(Random.nextInt())

@Stable
data class AlarmSoundWithMetadata(
    val alarmSound: AlarmSound,  // directly refers to the added alarmSound -> not a copy
    val title: String,
    val duration: Int,
    val albumArtPath: String?
) {
    val gradientIndex: Int = (abs(alarmSound.uri.hashCode() xor launchToken) and 0x1F) % 20
}



@Entity(tableName = "date_sets")
data class DateSet(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L
)
@Entity(
    tableName = "date_items",
    foreignKeys = [
        ForeignKey(
            entity = DateSet::class,
            parentColumns = ["id"],
            childColumns = ["dateSetId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class DateItem(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val dateSetId: Long,
    val timestamp: Long // Unix timestamp
)


@Entity(tableName = "task_configs")
data class TaskConfig(
    @PrimaryKey
    val taskId: Int, // 1, 2, 3, 4  - CardRetype is taskId=2
    val configJson: String // JSON with task-specific settings
)





