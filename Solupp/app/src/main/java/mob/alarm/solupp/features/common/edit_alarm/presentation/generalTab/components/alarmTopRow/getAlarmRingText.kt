





package mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.components.alarmTopRow

import java.text.SimpleDateFormat
import java.util.*

/**
 * Get the display text for when an alarm will ring.
 *
 * @param alarmTime Time in minutes (0-1439)
 * @param alarmDays Bitmask of selected days (0-127)
 * @param selectedDates List of specific date timestamps
 * @param currentTime Current time in milliseconds
 * @param nextRingTimestamp Optional pre-calculated next ring timestamp.
 *        If provided, this will be used directly instead of calculating from alarmTime/alarmDays/selectedDates.
 * @return Display text like "in 2h 30min", "in 3d [25 dec]", "now", or "no upcoming"
 */
fun getAlarmRingText(
    alarmTime: Int,
    alarmDays: Int,
    selectedDates: List<Long> = emptyList(),
    currentTime: Long = System.currentTimeMillis(),
    nextRingTimestamp: Long? = null
): String {
    // ✅ If we have a pre-calculated timestamp, use it directly
    if (nextRingTimestamp != null) {
        return formatTimestampToAlarmText(nextRingTimestamp, currentTime)
    }

    // Otherwise calculate from the alarm data
    val calendar = Calendar.getInstance().apply { timeInMillis = currentTime }
    val currentMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
    val currentDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)

    val hasDates = selectedDates.isNotEmpty()
    val hasDays = AlarmDays.isAnyDaySelected(alarmDays)

    // ✅ If we have both dates AND days, compare them to find the soonest
    if (hasDates && hasDays) {
        return getCombinedAlarmText(alarmTime, alarmDays, selectedDates, currentTime)
    }

    // ✅ Only dates
    if (hasDates) {
        return getDateAlarmText(alarmTime, selectedDates, currentTime)
    }

    // ✅ Only days (recurring) or no days selected
    return getRecurringAlarmText(alarmTime, alarmDays, currentTime)
}

/**
 * Format a timestamp to the same text format used by getRecurringAlarmText and getDateAlarmText
 * Examples:
 * - "in 2d 5h [6 sep]"
 * - "in 5h 30min"
 * - "in [25 dec]"
 * - "now"
 * - "no upcoming" (if timestamp is null)
 */
fun formatTimestampToAlarmText(
    timestamp: Long?,
    currentTime: Long = System.currentTimeMillis()
): String {
    // ✅ Handle null timestamp
    if (timestamp == null) {
        return "no upcoming"
    }

    // ✅ Handle past or current time
    if (timestamp <= currentTime) {
        return "now"
    }

    val diffMillis = timestamp - currentTime
    val diffMinutes = diffMillis / (60 * 1000)
    val diffHours = diffMinutes / 60
    val diffDays = diffHours / 24
    val remainingHours = diffHours % 24
    val remainingMinutes = diffMinutes % 60

    // Format date as [d mmm]
    val dateFormat = SimpleDateFormat("MMM d", Locale.getDefault())
    val dateStr = "[${dateFormat.format(Date(timestamp)).lowercase()}]"

    return when {
        diffDays == 0L -> {
            if (remainingHours == 0L && remainingMinutes == 0L) {
                "now"
            } else {
                val timeParts = buildString {
                    if (remainingHours > 0) append("${remainingHours}h ")
                    if (remainingMinutes > 0) append("${remainingMinutes}min")
                }.trim()
                "in $timeParts"
            }
        }
        else -> {
            val timeParts = buildString {
                if (diffDays > 0) append("${diffDays}d ")
                if (remainingHours > 0) append("${remainingHours}h ")
            }.trim()
            if (timeParts.isEmpty()) {
                "in $dateStr"
            } else {
                "in $timeParts $dateStr"
            }
        }
    }
}

/**
 * Get text for alarm with both dates AND days - compare to find the soonest
 */
private fun getCombinedAlarmText(
    alarmTime: Int,
    alarmDays: Int,
    selectedDates: List<Long>,
    currentTime: Long
): String {
    // Get the soonest date from selected dates
    val soonestDate = selectedDates
        .filter { it > currentTime }
        .sorted()
        .firstOrNull()

    // Get the soonest recurring occurrence
    val recurringTime = getRecurringTimestamp(alarmTime, alarmDays, currentTime)

    // If no dates and no recurring, return empty
    if (soonestDate == null && recurringTime == null) {
        return "no upcoming"
    }

    // If only one exists, use it
    if (soonestDate == null) {
        return getRecurringAlarmText(alarmTime, alarmDays, currentTime)
    }
    if (recurringTime == null) {
        return getDateAlarmText(alarmTime, selectedDates, currentTime)
    }

    // ✅ Compare both and use the soonest
    return if (soonestDate <= recurringTime) {
        getDateAlarmText(alarmTime, selectedDates, currentTime)
    } else {
        getRecurringAlarmText(alarmTime, alarmDays, currentTime)
    }
}

/**
 * Get the timestamp of the next recurring alarm occurrence
 */
private fun getRecurringTimestamp(
    alarmTime: Int,
    alarmDays: Int,
    currentTime: Long
): Long? {
    val calendar = Calendar.getInstance().apply { timeInMillis = currentTime }
    val currentMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
    val currentDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)

    var daysToAdd = 0
    var found = false
    val selectedDays = AlarmDays.getSelectedDays(alarmDays)

    // Check for same day later
    if (alarmTime > currentMinutes && selectedDays.contains(getDayChar(currentDayOfWeek))) {
        daysToAdd = 0
        found = true
    }

    // If not found, check next days
    if (!found) {
        for (i in 1..7) {
            val checkDay = (currentDayOfWeek + i - 1) % 7 + 1
            val dayChar = getDayChar(checkDay)
            if (AlarmDays.hasDay(alarmDays, dayChar)) {
                daysToAdd = i
                found = true
                break
            }
        }
    }

    if (!found) {
        return null
    }

    val targetCalendar = calendar.clone() as Calendar
    targetCalendar.add(Calendar.DAY_OF_YEAR, daysToAdd)
    targetCalendar.set(Calendar.HOUR_OF_DAY, alarmTime / 60)
    targetCalendar.set(Calendar.MINUTE, alarmTime % 60)
    targetCalendar.set(Calendar.SECOND, 0)
    targetCalendar.set(Calendar.MILLISECOND, 0)

    if (targetCalendar.timeInMillis <= currentTime) {
        targetCalendar.add(Calendar.DAY_OF_YEAR, 7)
    }

    return targetCalendar.timeInMillis
}

/**
 * Get text for date-based alarm (one-time or specific dates)
 */
private fun getDateAlarmText(
    alarmTime: Int,
    selectedDates: List<Long>,
    currentTime: Long
): String {
    val soonestDate = selectedDates
        .filter { it > currentTime }
        .sorted()
        .firstOrNull()

    if (soonestDate == null) {
        return "no upcoming"
    }

    val diffMillis = soonestDate - currentTime
    val diffMinutes = diffMillis / (60 * 1000)
    val diffHours = diffMinutes / 60
    val diffDays = diffHours / 24
    val remainingHours = diffHours % 24
    val remainingMinutes = diffMinutes % 60

    val dateFormat = SimpleDateFormat("MMM d", Locale.getDefault())
    val dateStr = dateFormat.format(Date(soonestDate)).lowercase()

    return when {
        diffDays == 0L -> {
            if (remainingHours == 0L && remainingMinutes == 0L) {
                "now"
            } else {
                val timeParts = buildString {
                    if (remainingHours > 0) append("${remainingHours}h ")
                    if (remainingMinutes > 0) append("${remainingMinutes}min")
                }.trim()
                "in $timeParts"
            }
        }
        else -> {
            val timeParts = buildString {
                if (diffDays > 0) append("${diffDays}d ")
                if (remainingHours > 0) append("${remainingHours}h ")
            }.trim()
            if (timeParts.isEmpty()) {
                "in $dateStr"
            } else {
                "in $timeParts [$dateStr]"
            }
        }
    }
}

/**
 * Get text for recurring alarm (days of week)
 */
private fun getRecurringAlarmText(
    alarmTime: Int,
    alarmDays: Int,
    currentTime: Long
): String {
    val calendar = Calendar.getInstance().apply { timeInMillis = currentTime }
    val currentMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
    val currentDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)

    var daysToAdd = 0
    var found = false
    val selectedDays = AlarmDays.getSelectedDays(alarmDays)

    // If no days selected, ring tomorrow
    if (selectedDays.isEmpty()) {
        daysToAdd = if (alarmTime > currentMinutes) 0 else 1
        found = true
    } else {
        // Check for same day later
        if (alarmTime > currentMinutes && selectedDays.contains(getDayChar(currentDayOfWeek))) {
            daysToAdd = 0
            found = true
        }

        if (!found) {
            for (i in 1..7) {
                val checkDay = (currentDayOfWeek + i - 1) % 7 + 1
                val dayChar = getDayChar(checkDay)
                if (AlarmDays.hasDay(alarmDays, dayChar)) {
                    daysToAdd = i
                    found = true
                    break
                }
            }
        }
    }

    if (!found) {
        // No days selected - ring tomorrow at alarm time
        daysToAdd = if (alarmTime > currentMinutes) 0 else 1
        found = true
    }

    val targetCalendar = calendar.clone() as Calendar
    targetCalendar.add(Calendar.DAY_OF_YEAR, daysToAdd)
    targetCalendar.set(Calendar.HOUR_OF_DAY, alarmTime / 60)
    targetCalendar.set(Calendar.MINUTE, alarmTime % 60)
    targetCalendar.set(Calendar.SECOND, 0)
    targetCalendar.set(Calendar.MILLISECOND, 0)

    if (targetCalendar.timeInMillis <= currentTime) {
        targetCalendar.add(Calendar.DAY_OF_YEAR, 1)
    }

    val diffMillis = targetCalendar.timeInMillis - currentTime
    val diffMinutes = diffMillis / (60 * 1000)
    val diffHours = diffMinutes / 60
    val diffDays = diffHours / 24
    val remainingHours = diffHours % 24
    val remainingMinutes = diffMinutes % 60

    val dateFormat = SimpleDateFormat("MMM d", Locale.getDefault())
    val dateStr = dateFormat.format(targetCalendar.time).lowercase()

    return when {
        diffDays == 0L -> {
            if (remainingHours == 0L && remainingMinutes == 0L) {
                "now"
            } else {
                val timeParts = buildString {
                    if (remainingHours > 0) append("${remainingHours}h ")
                    if (remainingMinutes > 0) append("${remainingMinutes}min")
                }.trim()
                "in $timeParts"
            }
        }
        else -> {
            val timeParts = buildString {
                if (diffDays > 0) append("${diffDays}d ")
                if (remainingHours > 0) append("${remainingHours}h ")
            }.trim()
            if (timeParts.isEmpty()) {
                "in $dateStr"
            } else {
                "in $timeParts [$dateStr]"
            }
        }
    }
}

private fun getDayChar(dayOfWeek: Int): Char = when (dayOfWeek) {
    Calendar.MONDAY -> 'M'
    Calendar.TUESDAY -> 'T'
    Calendar.WEDNESDAY -> 'W'
    Calendar.THURSDAY -> 'R'
    Calendar.FRIDAY -> 'F'
    Calendar.SATURDAY -> 'S'
    Calendar.SUNDAY -> 'U'
    else -> 'M'
}





















//package mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.components.alarmTopRow
//
//import java.text.SimpleDateFormat
//import java.util.*
//
//fun getAlarmRingText(
//    alarmTime: Int,
//    alarmDays: Int,
//    selectedDates: List<Long> = emptyList(),
//    currentTime: Long = System.currentTimeMillis(),
//): String {
//    val calendar = Calendar.getInstance().apply { timeInMillis = currentTime }
//    val currentMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
//    val currentDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
//
//
//    val hasDates = selectedDates.isNotEmpty()
//    val hasDays = AlarmDays.isAnyDaySelected(alarmDays)
//
//
//    // ✅ If we have both dates AND days, compare them to find the soonest
//    if (hasDates && hasDays) {
//        return getCombinedAlarmText(alarmTime, alarmDays, selectedDates, currentTime)
//    }
//
//    // ✅ Only dates
//    if (hasDates) {
//        return getDateAlarmText(alarmTime, selectedDates, currentTime)
//    }
//
//    // ✅ Only days (recurring)
////    if (hasDays) {
//    return getRecurringAlarmText(alarmTime, alarmDays, currentTime)
////    }
//
////    return "no upcoming"
//}
//
///**
// * Format a timestamp to the same text format used by getRecurringAlarmText and getDateAlarmText
// * Examples:
// * - "in 2d 5h [6 sep]"
// * - "in 5h 30min"
// * - "in [25 dec]"
// * - "now"
// */
//fun formatTimestampToAlarmText(
//    timestamp: Long,
//    currentTime: Long = System.currentTimeMillis()
//): String {
//    if (timestamp <= currentTime) {
//        return "now"
//    }
//
//    val diffMillis = timestamp - currentTime
//    val diffMinutes = diffMillis / (60 * 1000)
//    val diffHours = diffMinutes / 60
//    val diffDays = diffHours / 24
//    val remainingHours = diffHours % 24
//    val remainingMinutes = diffMinutes % 60
//
//    // Format date as [d mmm]
//    val dateFormat = SimpleDateFormat("d MMM", Locale.getDefault())
//    val dateStr = "[${dateFormat.format(Date(timestamp)).lowercase()}]"
//
//    return when {
//        diffDays == 0L -> {
//            if (remainingHours == 0L && remainingMinutes == 0L) {
//                "now"
//            } else {
//                val timeParts = buildString {
//                    if (remainingHours > 0) append("${remainingHours}h ")
//                    if (remainingMinutes > 0) append("${remainingMinutes}min")
//                }.trim()
//                "in $timeParts"
//            }
//        }
//        else -> {
//            val timeParts = buildString {
//                if (diffDays > 0) append("${diffDays}d ")
//                if (remainingHours > 0) append("${remainingHours}h ")
//            }.trim()
//            if (timeParts.isEmpty()) {
//                "in $dateStr"
//            } else {
//                "in $timeParts [$dateStr]"
//            }
//        }
//    }
//}
//
//
//
///**
// * Get text for alarm with both dates AND days - compare to find the soonest
// */
// private fun getCombinedAlarmText(
//    alarmTime: Int,
//    alarmDays: Int,
//    selectedDates: List<Long>,
//    currentTime: Long
//): String {
//    // Get the soonest date from selected dates
//    val soonestDate = selectedDates
//        .filter { it > currentTime }
//        .sorted()
//        .firstOrNull()
//
//    // Get the soonest recurring occurrence
//    val recurringTime = getRecurringTimestamp(alarmTime, alarmDays, currentTime)
//
//    // If no dates and no recurring, return empty
//    if (soonestDate == null && recurringTime == null) {
//        return "no upcoming"
//    }
//
//    // If only one exists, use it
//    if (soonestDate == null) {
//        return getRecurringAlarmText(alarmTime, alarmDays, currentTime)
//    }
//    if (recurringTime == null) {
//        return getDateAlarmText(alarmTime, selectedDates, currentTime)
//    }
//
//    // ✅ Compare both and use the soonest
//    return if (soonestDate <= recurringTime) {
//        getDateAlarmText(alarmTime, selectedDates, currentTime)
//    } else {
//        getRecurringAlarmText(alarmTime, alarmDays, currentTime)
//    }
//}
//
///**
// * Get the timestamp of the next recurring alarm occurrence
// */
// private fun getRecurringTimestamp(
//    alarmTime: Int,
//    alarmDays: Int,
//    currentTime: Long
//): Long? {
//    val calendar = Calendar.getInstance().apply { timeInMillis = currentTime }
//    val currentMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
//    val currentDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
//
//    var daysToAdd = 0
//    var found = false
//    val selectedDays = AlarmDays.getSelectedDays(alarmDays)
//
//    // Check for same day later
//    if (alarmTime > currentMinutes && selectedDays.contains(getDayChar(currentDayOfWeek))) {
//        daysToAdd = 0
//        found = true
//    }
//
//    // If not found, check next days
//    if (!found) {
//        for (i in 1..7) {
//            val checkDay = (currentDayOfWeek + i - 1) % 7 + 1
//            val dayChar = getDayChar(checkDay)
//            if (AlarmDays.hasDay(alarmDays, dayChar)) {
//                daysToAdd = i
//                found = true
//                break
//            }
//        }
//    }
//
//    if (!found) {
//        return null
//    }
//
//    val targetCalendar = calendar.clone() as Calendar
//    targetCalendar.add(Calendar.DAY_OF_YEAR, daysToAdd)
//    targetCalendar.set(Calendar.HOUR_OF_DAY, alarmTime / 60)
//    targetCalendar.set(Calendar.MINUTE, alarmTime % 60)
//    targetCalendar.set(Calendar.SECOND, 0)
//    targetCalendar.set(Calendar.MILLISECOND, 0)
//
//    if (targetCalendar.timeInMillis <= currentTime) {
//        targetCalendar.add(Calendar.DAY_OF_YEAR, 7)
//    }
//
//    return targetCalendar.timeInMillis
//}
//
///**
// * Get text for date-based alarm (one-time or specific dates)
// */
// private fun getDateAlarmText(
//    alarmTime: Int,
//    selectedDates: List<Long>,
//    currentTime: Long
//): String {
//    val soonestDate = selectedDates
//        .filter { it > currentTime }
//        .sorted()
//        .firstOrNull()
//
//    if (soonestDate == null) {
//        return "no upcoming"
//    }
//
//    val diffMillis = soonestDate - currentTime
//    val diffMinutes = diffMillis / (60 * 1000)
//    val diffHours = diffMinutes / 60
//    val diffDays = diffHours / 24
//    val remainingHours = diffHours % 24
//    val remainingMinutes = diffMinutes % 60
//
//    val dateFormat = SimpleDateFormat("MMM d", Locale.getDefault())
//    val dateStr = dateFormat.format(Date(soonestDate)).lowercase()
//
//    return when {
//        diffDays == 0L -> {
//            if (remainingHours == 0L && remainingMinutes == 0L) {
//                "now"
//            } else {
//                val timeParts = buildString {
//                    if (remainingHours > 0) append("${remainingHours}h ")
//                    if (remainingMinutes > 0) append("${remainingMinutes}min")
//                }.trim()
//                "in $timeParts"
//            }
//        }
//        else -> {
//            val timeParts = buildString {
//                if (diffDays > 0) append("${diffDays}d ")
//                if (remainingHours > 0) append("${remainingHours}h ")
//            }.trim()
//            if (timeParts.isEmpty()) {
//                "in $dateStr"
//            } else {
//                "in $timeParts [$dateStr]"
//            }
//        }
//    }
//}
//
///**
// * Get text for recurring alarm (days of week)
// */
//private fun getRecurringAlarmText(
//    alarmTime: Int,
//    alarmDays: Int,
//    currentTime: Long
//): String {
//    val calendar = Calendar.getInstance().apply { timeInMillis = currentTime }
//    val currentMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
//    val currentDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
//
//    var daysToAdd = 0
//    var found = false
//    val selectedDays = AlarmDays.getSelectedDays(alarmDays)
//
//    if (alarmTime > currentMinutes && selectedDays.contains(getDayChar(currentDayOfWeek))) {
//        daysToAdd = 0
//        found = true
//    }
//
//    if (!found) {
//        for (i in 1..7) {
//            val checkDay = (currentDayOfWeek + i - 1) % 7 + 1
//            val dayChar = getDayChar(checkDay)
//            if (AlarmDays.hasDay(alarmDays, dayChar)) {
//                daysToAdd = i
//                found = true
//                break
//            }
//        }
//    }
//
//    if (!found) {
//        // No days selected - ring tomorrow at alarm time
//        daysToAdd = if (alarmTime > currentMinutes) 0 else 1
//        found = true
//    }
//
//    val targetCalendar = calendar.clone() as Calendar
//    targetCalendar.add(Calendar.DAY_OF_YEAR, daysToAdd)
//    targetCalendar.set(Calendar.HOUR_OF_DAY, alarmTime / 60)
//    targetCalendar.set(Calendar.MINUTE, alarmTime % 60)
//    targetCalendar.set(Calendar.SECOND, 0)
//    targetCalendar.set(Calendar.MILLISECOND, 0)
//
//    if (targetCalendar.timeInMillis <= currentTime) {
//        targetCalendar.add(Calendar.DAY_OF_YEAR, 1)
//    }
//
//    val diffMillis = targetCalendar.timeInMillis - currentTime
//    val diffMinutes = diffMillis / (60 * 1000)
//    val diffHours = diffMinutes / 60
//    val diffDays = diffHours / 24
//    val remainingHours = diffHours % 24
//    val remainingMinutes = diffMinutes % 60
//
//    val dateFormat = SimpleDateFormat("MMM d", Locale.getDefault())
//    val dateStr = dateFormat.format(targetCalendar.time).lowercase()
//
//    return when {
//        diffDays == 0L -> {
//            if (remainingHours == 0L && remainingMinutes == 0L) {
//                "now"
//            } else {
//                val timeParts = buildString {
//                    if (remainingHours > 0) append("${remainingHours}h ")
//                    if (remainingMinutes > 0) append("${remainingMinutes}min")
//                }.trim()
//                "in $timeParts"
//            }
//        }
//        else -> {
//            val timeParts = buildString {
//                if (diffDays > 0) append("${diffDays}d ")
//                if (remainingHours > 0) append("${remainingHours}h ")
//            }.trim()
//            if (timeParts.isEmpty()) {
//                "in $dateStr"
//            } else {
//                "in $timeParts [$dateStr]"
//            }
//        }
//    }
//}
//
//private fun getDayChar(dayOfWeek: Int): Char = when (dayOfWeek) {
//    Calendar.MONDAY -> 'M'
//    Calendar.TUESDAY -> 'T'
//    Calendar.WEDNESDAY -> 'W'
//    Calendar.THURSDAY -> 'R'
//    Calendar.FRIDAY -> 'F'
//    Calendar.SATURDAY -> 'S'
//    Calendar.SUNDAY -> 'U'
//    else -> 'M'
//}