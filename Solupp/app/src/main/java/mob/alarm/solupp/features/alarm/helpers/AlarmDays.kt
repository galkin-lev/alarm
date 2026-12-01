import java.util.Calendar

// AlarmDays.kt
object AlarmDays {



    const val M = 0b0000001
    const val T = 0b0000010
    const val W = 0b0000100
    const val R = 0b0001000
    const val F = 0b0010000
    const val S = 0b0100000
    const val U = 0b1000000

    const val DEFAULT = 0b0000000
    const val ALL_DAYS = M or T or W or R or F or S or U

    // Map day chars to their bitmask
    private val dayMaskMap = mapOf(
        'M' to M, 'T' to T, 'W' to W, 'R' to R,
        'F' to F, 'S' to S, 'U' to U
    )

    // List of all day chars in display order
    val daysList = listOf('M', 'T', 'W', 'R', 'F', 'S', 'U')

    // 3-letter abbreviations matching daysList order
    val daysAbbr = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    fun getDayAbbreviation(dayChar: Char): String {
        val index = daysList.indexOf(dayChar)
        return if (index != -1) daysAbbr[index] else dayChar.toString()
    }

    fun hasDay(days: Int, day: Char): Boolean {
        val mask = dayMaskMap[day] ?: return false
        return days and mask != 0
    }

    fun addDay(days: Int, day: Char): Int {
        val mask = dayMaskMap[day] ?: return days
        return days or mask
    }

    fun removeDay(days: Int, day: Char): Int {
        val mask = dayMaskMap[day] ?: return days
        return days and mask.inv()
    }

    fun toggleDay(days: Int, day: Char): Int {
        val mask = dayMaskMap[day] ?: return days
        return days xor mask  // XOR toggles the bit!
    }

    // Utility: Check if any day is selected
    fun hasAnyDay(days: Int): Boolean = days != DEFAULT

    // Utility: Get count of selected days
    fun countDays(days: Int): Int = Integer.bitCount(days)

    // Utility: Get list of selected day chars
    fun getSelectedDays(days: Int): List<Char> {
        return daysList.filter { hasDay(days, it) }
    }

    fun getTodayBitmask(): Int {
        val dayOfWeek = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        return when (dayOfWeek) {
            Calendar.MONDAY    -> M
            Calendar.TUESDAY   -> T
            Calendar.WEDNESDAY -> W
            Calendar.THURSDAY  -> R
            Calendar.FRIDAY    -> F
            Calendar.SATURDAY  -> S
            Calendar.SUNDAY    -> U
            else -> DEFAULT
        }
    }




    // Bit positions - Enabled is FIRST (bit 7)
    const val ENABLED   = 1 shl 7  // 0b10000000 (128)



    fun isAnyDaySelected(days: Int): Boolean =
        (days and ALL_DAYS) != 0

    fun markCompletedTasks(alarmTasks: Int, completedTasks: Int): Int {
        return alarmTasks and completedTasks
    }


}