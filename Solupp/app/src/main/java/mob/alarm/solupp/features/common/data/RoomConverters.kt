package mob.alarm.solupp.features.common.data

import androidx.room.TypeConverter

class RoomConverters {
    @TypeConverter
    fun fromSetToString(set: Set<Long>?): String? {
        return set?.joinToString(",")
    }

    @TypeConverter
    fun fromStringToSet(value: String?): Set<Long> {
        if (value.isNullOrEmpty()) return emptySet()
        return value.split(",")
            .mapNotNull { it.trim().toLongOrNull() }
            .toSet()
    }
}
