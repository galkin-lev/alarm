package mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.components.alarmTopRow

import java.text.SimpleDateFormat
import java.util.*


/**
 * Returns the timestamp of the soonest alarm that will ring
 */
fun getSoonestAlarmTimestamp(
    alarmTime: Int,
    alarmDays: Int,
    selectedDates: List<Long> = emptyList(),
    currentTime: Long = System.currentTimeMillis()
): Long? {
    val hasDates = selectedDates.isNotEmpty()
    val hasDays = AlarmDays.isAnyDaySelected(alarmDays)

    // Get soonest date timestamp (if any)
    val soonestDate = if (hasDates) {
        selectedDates.filter { it > currentTime }.minOrNull()
    } else null

    // Get soonest recurring timestamp
    // If no days selected AND no dates, treat as ALL days
    // If no days selected AND dates selected, only use dates (no recurring)
    val soonestRecurring = if (hasDays || (!hasDays && !hasDates)) {
        getRecurringTimestamp(alarmTime, alarmDays, currentTime)
    } else null

    // Compare and return the soonest
    return listOfNotNull(soonestDate, soonestRecurring).minOrNull()
}

/**
 * Returns the timestamp of the second soonest alarm that will ring.
 */
fun getSecondSoonestAlarmTimestamp(
    alarmTime: Int,                     // minutes since midnight, e.g. 510 for 8:30
    alarmDays: Int,                     // bitmask or representation of selected weekdays
    selectedDates: List<Long> = emptyList(),
    currentTime: Long = System.currentTimeMillis()
): Long? {
    val hasDates = selectedDates.isNotEmpty()
    val hasDays = AlarmDays.isAnyDaySelected(alarmDays)

    // ---------------------------------------------------------------
    // 1. No days AND no dates -> treat as ALL days selected
    // ---------------------------------------------------------------
// Case 1: No days selected AND no dates selected
// Case 1: No days selected AND no dates selected (or all days selected)
// Treat as ALL days selected
    if ((!hasDays && !hasDates) || alarmDays == AlarmDays.ALL_DAYS) {
        val alarmHour = alarmTime / 60
        val alarmMinute = alarmTime % 60

        val cal = Calendar.getInstance().apply { timeInMillis = currentTime }

        // Build today's alarm timestamp
        cal.set(Calendar.HOUR_OF_DAY, alarmHour)
        cal.set(Calendar.MINUTE, alarmMinute)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)

        val todayAlarm = cal.timeInMillis

        return if (currentTime >= todayAlarm) {
            // Alarm has already passed today (e.g., current 13:30, alarm 13:25)
            // First alarm: tomorrow, Second soonest: day after tomorrow
            todayAlarm + 2 * 24 * 60 * 60 * 1000L  // Day after tomorrow
        } else {
            // Alarm hasn't passed yet today
            // First alarm: today, Second soonest: tomorrow
            todayAlarm + 24 * 60 * 60 * 1000L  // Tomorrow
        }
    }// ---------------------------------------------------------------
    // 2. No days AND only one date -> 0L
    // ---------------------------------------------------------------
    if (!hasDays && hasDates && selectedDates.size == 1) {
        return 0L
    }

    // ---------------------------------------------------------------
    // 3. No days AND multiple dates -> second future date
    // ---------------------------------------------------------------
    if (!hasDays && hasDates && selectedDates.size > 1) {
        val futureDates = selectedDates.filter { it > currentTime }.sorted()
        return if (futureDates.size >= 2) futureDates[1] else null
    }

    // ---------------------------------------------------------------
    // 4. Exactly ONE day selected AND no dates
    //    (calculate directly to guarantee the correct equality behaviour)
    // ---------------------------------------------------------------
    // Case 4: Exactly ONE day selected AND no dates
    if (hasDays && !hasDates && AlarmDays.getSelectedDays(alarmDays).size == 1) {
        val selectedDayChar = AlarmDays.getSelectedDays(alarmDays).first()

        // Map day chars to Calendar day constants
        val dayToCalendarMap = mapOf(
            'M' to Calendar.MONDAY, 'T' to Calendar.TUESDAY,
            'W' to Calendar.WEDNESDAY, 'R' to Calendar.THURSDAY,
            'F' to Calendar.FRIDAY, 'S' to Calendar.SATURDAY,
            'U' to Calendar.SUNDAY
        )

        val targetDay = dayToCalendarMap[selectedDayChar] ?: return null
        val cal = Calendar.getInstance().apply { timeInMillis = currentTime }
        val currentDay = cal.get(Calendar.DAY_OF_WEEK)

        // Calculate this week's occurrence
        cal.set(Calendar.DAY_OF_WEEK, targetDay)
        cal.set(Calendar.HOUR_OF_DAY, alarmTime / 60)
        cal.set(Calendar.MINUTE, alarmTime % 60)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)

        // Calendar.set(DAY_OF_WEEK) may set to next week if the day has passed
        // We need to ensure we're looking at the correct "this week" occurrence
        if (cal.timeInMillis <= currentTime - 24 * 60 * 60 * 1000L) {
            // If it set to a past date (more than a day ago), add 7 days to get this week
            cal.add(Calendar.DAY_OF_YEAR, 7)
        }

        val thisWeekAlarm = cal.timeInMillis

        // Now determine the second soonest based on whether this week's alarm has passed
        return if (currentTime > thisWeekAlarm) {
            // This week's alarm has passed
            // First alarm: next week, Second alarm: week after next
            thisWeekAlarm + 14 * 24 * 60 * 60 * 1000L  // 14 days from this week
        } else {
            // This week's alarm hasn't passed
            // First alarm: this week, Second alarm: next week
            thisWeekAlarm + 7 * 24 * 60 * 60 * 1000L  // 7 days from this week
        }
    }

    // ---------------------------------------------------------------
    // 5. All other cases (multiple days selected, or days + dates)
    //    Collect the first two recurring alarms + all future dates,
    //    sort them, and return the second element.
    // ---------------------------------------------------------------
    val dateTimestamps = selectedDates.filter { it > currentTime }.sorted()

    // Collect up to two recurring timestamps (requires a corrected getRecurringTimestamp)
    val recurringTimestamps = mutableListOf<Long>()
    var base = currentTime
    repeat(2) {
        val next = getRecurringTimestamp(alarmTime, alarmDays, base) ?: return@repeat
        recurringTimestamps.add(next)
        base = next + 1000
    }

    val allTimestamps = (dateTimestamps + recurringTimestamps).sorted()
    return if (allTimestamps.size >= 2) allTimestamps[1] else null
}


/**
 * Get the timestamp of the next recurring alarm occurrence
 * If no days selected, it means ALL days are selected
 */
private fun getRecurringTimestamp(
    alarmTime: Int,
    alarmDays: Int,
    currentTime: Long
): Long? {
    val calendar = Calendar.getInstance().apply { timeInMillis = currentTime }
    val currentMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
    val currentDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)

    // Check if any days are selected
    val hasDays = AlarmDays.isAnyDaySelected(alarmDays)

    // If no days selected, ALL days are selected
    val selectedDays = if (hasDays) {
        AlarmDays.getSelectedDays(alarmDays)
    } else {
        // All days - return all 7 days
        listOf('M', 'T', 'W', 'R', 'F', 'S', 'U')
    }

    var daysToAdd = 0
    var found = false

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
            if (selectedDays.contains(dayChar)) {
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


