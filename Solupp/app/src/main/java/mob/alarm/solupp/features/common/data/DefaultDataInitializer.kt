package mob.alarm.solupp.features.common.data

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mob.alarm.solupp.features.alarm.dispatcher.AlarmScheduler
import mob.alarm.solupp.features.card_vault.data.CardVaultRepository
import mob.alarm.solupp.features.common.alarm_tasks.data.TaskRepository

class DefaultDataInitializer(
    private val alarmRepository: AlarmRepository,
    private val cardVaultRepository: CardVaultRepository,
    private val taskRepository: TaskRepository,
    private val alarmScheduler: AlarmScheduler
) {
    companion object {
        private const val TAG = "DefaultDataInitializer"
    }

    suspend fun initialize() {
        Log.d(TAG, "🔄 Starting default data initialization...")

        // Initialize default data
        initializeDefaultData()

        // Run alarm reconciliation to ensure scheduled alarms match database
//        runAlarmReconciliation()
    }

    /**
     * Initialize default data if needed
     */
    private suspend fun initializeDefaultData() {
        Log.d(TAG, "📊 Checking default data...")

        val defaultAlarm = alarmRepository.getDefaultAlarm()
        val defaultTag = cardVaultRepository.getDefaultTag()

        when {
            defaultAlarm != null && defaultTag != null -> {
                Log.d(TAG, "✅ Default data already exists")
            }
            defaultAlarm == null && defaultTag == null -> {
                Log.d(TAG, "📝 Creating default alarm and tag...")
                alarmRepository.insertDefaultAlarm()
                cardVaultRepository.insertDefaultTag()
                taskRepository.ensureDefaultConfigsExist()
            }
            defaultAlarm == null -> {
                Log.d(TAG, "📝 Creating default alarm...")
                alarmRepository.insertDefaultAlarm()
            }
            else -> {
                Log.d(TAG, "📝 Creating default tag...")
                cardVaultRepository.insertDefaultTag()
            }
        }
    }

    /**
     * Run alarm reconciliation to ensure scheduled alarms match database state
     */
//    private suspend fun runAlarmReconciliation() {
//        try {
//            // Run on IO dispatcher for database operations
//            withContext(Dispatchers.IO) {
//                Log.d(TAG, "🔍 Running alarm reconciliation...")
//                alarmScheduler.reconcileAlarms(alarmRepository)
//                Log.d(TAG, "✅ Alarm reconciliation complete")
//            }
//        } catch (e: Exception) {
//            Log.e(TAG, "❌ Error during alarm reconciliation", e)
//        }
//    }  // -> boot receiver
}