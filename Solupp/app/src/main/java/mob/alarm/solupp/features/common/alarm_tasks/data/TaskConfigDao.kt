// TaskConfigDao.kt
package mob.alarm.solupp.features.common.alarm_tasks.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import mob.alarm.solupp.features.common.data.TaskConfig

@Dao
interface TaskConfigDao {
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConfig(config: TaskConfig)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConfigs(configs: List<TaskConfig>)
    
    @Query("SELECT * FROM task_configs WHERE taskId = :taskId")
    suspend fun getConfig(taskId: Int): TaskConfig?
    
    @Query("SELECT * FROM task_configs WHERE taskId IN (:taskIds)")
    suspend fun getConfigs(taskIds: List<Int>): List<TaskConfig>
    
    @Query("SELECT * FROM task_configs")
    suspend fun getAllConfigs(): List<TaskConfig>
    
    @Query("DELETE FROM task_configs WHERE taskId = :taskId")
    suspend fun deleteConfig(taskId: Int)
    
    @Query("DELETE FROM task_configs")
    suspend fun deleteAllConfigs()
    
    // Optional: Observe config changes with Flow
    @Query("SELECT * FROM task_configs WHERE taskId = :taskId")
    fun observeConfig(taskId: Int): Flow<TaskConfig?>
}