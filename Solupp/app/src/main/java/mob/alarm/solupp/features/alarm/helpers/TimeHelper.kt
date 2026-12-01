package mob.alarm.solupp.features.alarm.helpers

// TimeHelper.kt
object TimeHelper {
    fun toMinutes(hour: Int, minute: Int): Int = hour * 60 + minute

    fun toHour(time: Int): Int = time / 60

    fun toMinute(time: Int): Int = time % 60

    fun toString(time: Int): String =
        String.format("%02d:%02d", toHour(time), toMinute(time))

    fun fromString(time: String): Int {
        val parts = time.split(":")
        return toMinutes(parts[0].toInt(), parts[1].toInt())
    }

    fun now(): Int {
        val calendar = java.util.Calendar.getInstance()
        return toMinutes(
            calendar.get(java.util.Calendar.HOUR_OF_DAY),
            calendar.get(java.util.Calendar.MINUTE)
        )
    }

    fun getTodayDayMask(): Int {
        val dayOfWeek = java.util.Calendar.getInstance()
            .get(java.util.Calendar.DAY_OF_WEEK)
        return when (dayOfWeek) {
            java.util.Calendar.MONDAY -> AlarmDays.M
            java.util.Calendar.TUESDAY -> AlarmDays.T
            java.util.Calendar.WEDNESDAY -> AlarmDays.W
            java.util.Calendar.THURSDAY -> AlarmDays.R
            java.util.Calendar.FRIDAY -> AlarmDays.F
            java.util.Calendar.SATURDAY -> AlarmDays.S
            java.util.Calendar.SUNDAY -> AlarmDays.U
            else -> 0
        }
    }


    /**
     * Get tomorrow's day mask
     */
    fun getTomorrowDayMask(): Int {
        val dayOfWeek = java.util.Calendar.getInstance()
            .apply { add(java.util.Calendar.DAY_OF_YEAR, 1) }
            .get(java.util.Calendar.DAY_OF_WEEK)

        return when (dayOfWeek) {
            java.util.Calendar.MONDAY -> AlarmDays.M
            java.util.Calendar.TUESDAY -> AlarmDays.T
            java.util.Calendar.WEDNESDAY -> AlarmDays.W
            java.util.Calendar.THURSDAY -> AlarmDays.R
            java.util.Calendar.FRIDAY -> AlarmDays.F
            java.util.Calendar.SATURDAY -> AlarmDays.S
            java.util.Calendar.SUNDAY -> AlarmDays.U
            else -> 0
        }
    }

    /**
     * Check if we're near midnight
     */
    fun isNearMidnight(thresholdMinutes: Int = 30): Boolean {
        val currentTime = now()
        val minutesToMidnight = 24 * 60 - currentTime
        return minutesToMidnight <= thresholdMinutes
    }

    /**
     * Get smart mask (includes tomorrow if near midnight)
     */
    fun getSmartDayMask(thresholdMinutes: Int = 30): Int {
        return if (isNearMidnight(thresholdMinutes)) {
            getTodayDayMask() or getTomorrowDayMask()
        } else {
            getTodayDayMask()
        }
    }
}