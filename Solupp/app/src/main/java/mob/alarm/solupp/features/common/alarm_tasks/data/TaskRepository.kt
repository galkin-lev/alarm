package mob.alarm.solupp.features.common.alarm_tasks.data

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import mob.alarm.solupp.features.common.data.TaskConfig
import kotlin.collections.map

class TaskRepository(
    private val taskConfigDao: TaskConfigDao
) {

    private val json = Json {
        encodeDefaults = true
        prettyPrint = false
        ignoreUnknownKeys = true
    }

    // ============ INITIALIZATION ============

    suspend fun ensureDefaultConfigsExist() {
        val allTaskIds = listOf(0, 1, 2, 3)

        allTaskIds.forEach { taskId ->
            val exists = taskConfigDao.getConfig(taskId) != null
            if (!exists) {
                val defaultJson = getDefaultConfigJson(taskId)
                taskConfigDao.insertConfig(TaskConfig(taskId, defaultJson))
            }
        }
    }



    private fun getDefaultConfigJson(taskId: Int): String = when (taskId) {
        0 -> json.encodeToString(LightLockConfig())
        1 -> json.encodeToString(MathConfig())
        2 -> json.encodeToString(CardRetypeConfig())
        3 -> json.encodeToString(OpenAppConfig())
        else -> throw IllegalArgumentException("Unknown task ID: $taskId")
    }

    // ============ CONFIG RETRIEVAL ============

    suspend fun getConfigs(taskIds: Set<TaskId>): Map<TaskId, String> {
        val intIds = taskIds.map { it.id }
        val configs = taskConfigDao.getConfigs(intIds)

        return configs.associate { config ->
            TaskId.fromId(config.taskId) to config.configJson
        }
    }

    suspend fun getConfig(taskId: TaskId): String? {
        return taskConfigDao.getConfig(taskId.id)?.configJson
    }

    // ============ CONFIG SAVING ============

    suspend fun saveConfig(taskId: TaskId, configJson: String) {
        taskConfigDao.insertConfig(TaskConfig(taskId.id, configJson))
    }

    suspend fun saveAllConfigs(taskConfigs: List<TaskConfig>){
        taskConfigDao.insertConfigs(taskConfigs)
    }

    suspend fun saveConfig(taskId: Int, configJson: String) {
        taskConfigDao.insertConfig(TaskConfig(taskId, configJson))
    }

    // ============ CONFIG RESET ============

    suspend fun resetConfig(taskId: TaskId): String {
        val defaultJson = getDefaultConfigJson(taskId.id)
        taskConfigDao.insertConfig(TaskConfig(taskId.id, defaultJson))
        return defaultJson
    }

    suspend fun resetConfig(taskId: Int): String {
        val defaultJson = getDefaultConfigJson(taskId)
        taskConfigDao.insertConfig(TaskConfig(taskId, defaultJson))
        return defaultJson
    }
}

//enum class TaskId(val id: Int, val bit: Int) {
//    LIGHT_LOCK(0, 0),
//    MATH(1, 1),
//    CARD_RETYPE(2, 2),
//    OPEN_APP(3, 3);
//
//    companion object {
//        fun fromBitmask(mask: Int): Set<TaskId> =
//            entries.filter { (mask and (1 shl it.bit)) != 0 }.toSet()
//
//        fun fromId(id: Int): TaskId =
//            entries.first { it.id == id }
//    }
//}


enum class TaskId(val id: Int, val bitmask: Int) {
    LIGHT_LOCK(0, 0b00000001),    // 1
    MATH(1, 0b00000010),          // 2
    CARD_RETYPE(2, 0b00000100),   // 4
    OPEN_APP(3, 0b00001000);      // 8

    companion object {
        fun fromBitmask(mask: Int): Set<TaskId> =
            entries.filter { (mask and it.bitmask) != 0 }.toSet()

        fun fromBitmaskToList(mask: Int): List<TaskId> =
            entries.filter { (mask and it.bitmask) != 0 }

        fun fromId(id: Int): TaskId =
            entries.first { it.id == id }

        fun isTaskSelected(mask: Int, taskId: TaskId): Boolean =
            (mask and taskId.bitmask) != 0

        fun isTaskCompleted(uncompletedMask: Int, taskId: TaskId): Boolean =
            (uncompletedMask and taskId.bitmask) == 0

        fun isTaskActive(uncompletedMask: Int, taskId: TaskId): Boolean =
            (uncompletedMask and taskId.bitmask) != 0

        fun isOnlyOpenAppSelected(mask: Int): Boolean {
            return (mask and 0b00000111) == 0
        }
    }
}