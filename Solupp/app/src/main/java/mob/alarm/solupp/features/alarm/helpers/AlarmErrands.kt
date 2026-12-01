package mob.alarm.solupp.features.alarm.helpers

// AlarmErrands.kt
object AlarmErrands {
    const val ENABLED = 1 shl 7  // 0b10000000 (128)
    const val TASK1 = 1 shl 6    // 0b01000000 (64)
    const val TASK2 = 1 shl 5    // 0b00100000 (32)
    const val TASK3 = 1 shl 4    // 0b00010000 (16)
    const val TASK4 = 1 shl 3    // 0b00001000 (8)
    const val TASK5 = 1 shl 2    // 0b00000100 (4)
    const val TASK6 = 1 shl 1    // 0b00000010 (2)
    const val TASK7 = 1 shl 0    // 0b00000001 (1)

    const val DEFAULT = ENABLED  // 0b10000000 - enabled, no tasks

    fun isEnabled(errands: Int): Boolean = (errands and ENABLED) != 0

    fun setEnabled(errands: Int, enabled: Boolean): Int =
        if (enabled) errands or ENABLED else errands and ENABLED.inv()

    fun hasTask(errands: Int, taskIndex: Int): Boolean {
        require(taskIndex in 1..7)
        val bit = when (taskIndex) {
            1 -> TASK1; 2 -> TASK2; 3 -> TASK3; 4 -> TASK4
            5 -> TASK5; 6 -> TASK6; 7 -> TASK7
            else -> 0
        }
        return (errands and bit) != 0
    }

    fun setTask(errands: Int, taskIndex: Int, enabled: Boolean): Int {
        require(taskIndex in 1..7)
        val bit = when (taskIndex) {
            1 -> TASK1; 2 -> TASK2; 3 -> TASK3; 4 -> TASK4
            5 -> TASK5; 6 -> TASK6; 7 -> TASK7
            else -> 0
        }
        return if (enabled) errands or bit else errands and bit.inv()
    }
}