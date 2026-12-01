package mob.alarm.solupp.features.alarm.helpers

object TaskType {
    // Bitmask values (matching your Alarm.tasks)
    const val LIGHT_LOCK = 0b10000000  // 128
    const val MATH = 0b01000000        // 64
    const val CARD_RETYPE = 0b00100000 // 32
    const val OPEN_APP = 0b00010000    // 16

    // Task IDs (for TaskConfig table)
    const val TASK_ID_LIGHT_LOCK = 1
    const val TASK_ID_MATH = 2
    const val TASK_ID_CARD_RETYPE = 3
    const val TASK_ID_OPEN_APP = 4

    // Map taskId to bitmask
    fun toBitmask(taskId: Int): Int {
        return when (taskId) {
            TASK_ID_LIGHT_LOCK -> LIGHT_LOCK
            TASK_ID_MATH -> MATH
            TASK_ID_CARD_RETYPE -> CARD_RETYPE
            TASK_ID_OPEN_APP -> OPEN_APP
            else -> 0
        }
    }

    // Map bitmask to taskId
    fun toTaskId(bitmask: Int): Int {
        return when (bitmask) {
            LIGHT_LOCK -> TASK_ID_LIGHT_LOCK
            MATH -> TASK_ID_MATH
            CARD_RETYPE -> TASK_ID_CARD_RETYPE
            OPEN_APP -> TASK_ID_OPEN_APP
            else -> 0
        }
    }

    // Get all task IDs
    fun getAllTaskIds(): List<Int> = listOf(
        TASK_ID_LIGHT_LOCK,
        TASK_ID_MATH,
        TASK_ID_CARD_RETYPE,
        TASK_ID_OPEN_APP
    )

    // Get all bitmasks
    fun getAllBitmasks(): List<Int> = listOf(
        LIGHT_LOCK,
        MATH,
        CARD_RETYPE,
        OPEN_APP
    )

    // Get enabled task IDs from bitmask
    fun getEnabledTaskIds(tasksBitmask: Int): List<Int> {
        return getAllBitmasks()
            .filter { (tasksBitmask and it) != 0 }
            .map { toTaskId(it) }
    }

    // Check if a task is enabled
    fun isEnabled(tasksBitmask: Int, taskBitmask: Int): Boolean {
        return (tasksBitmask and taskBitmask) != 0
    }
}