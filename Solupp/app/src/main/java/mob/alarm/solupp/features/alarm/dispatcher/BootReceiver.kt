package mob.alarm.solupp.features.alarm.dispatcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.firstOrNull
import mob.alarm.solupp.features.common.data.AlarmRepository
import org.koin.core.context.GlobalContext
import kotlin.math.min

class BootReceiver : BroadcastReceiver() {



    companion object {
        private const val TAG = "BootReceiver"
        private const val MAX_ATTEMPTS = 10
        private const val MAX_DELAY_MS = 2000L
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        Log.e(TAG, "🚨🚨🚨 BOOT RECEIVER CALLED! ACTION: ${intent.action}")


        val action = intent.action ?: return

        when (action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_TIMEZONE_CHANGED -> {
                Log.i(TAG, "📱 Handling event: $action")
                scope.launch {
                    handleBootEvent()
                }
            }
            // ✅ REMOVED ACTION_TIME_SET - not needed!
        }
    }

    private suspend fun handleBootEvent() {
        try {
            Log.d(TAG, "🔄 Starting boot alarm scheduling...")

            val repository = getRepositoryWithRetry()
            val scheduler = getSchedulerWithRetry()

            if (repository == null || scheduler == null) {
                Log.e(TAG, "❌ Failed to get dependencies after $MAX_ATTEMPTS attempts")
                return
            }

            Log.d(TAG, "✅ Dependencies acquired")

            // Get ALL alarms from database
            val allAlarms = repository.getAllAlarms().firstOrNull() ?: emptyList()
            val enabledAlarms = allAlarms.filter { it.enabled }

            Log.d(TAG, "📊 Found ${allAlarms.size} total alarms, ${enabledAlarms.size} enabled")

            // ✅ ALWAYS CLEAR REGISTRY (don't trust stale data!)
            Log.d(TAG, "🗑️ Cleared alarm registry")

            // ✅ REMOVE CANCELLATION - nothing to cancel on boot!

            if (enabledAlarms.isEmpty()) {
                Log.d(TAG, "ℹ️ No enabled alarms to schedule")
                return
            }

            // ✅ RESCHEDULE EVERY enabled alarm WITHOUT CANCELLING
            var successCount = 0
            for (alarm in enabledAlarms) {
                try {
                    val alarmId = alarm.id ?: continue

                    val dates = if (alarm.datesId != null) {
                        try {
                            repository.getDateItems(alarm.datesId!!).map { it.timestamp }
                        } catch (e: Exception) {
                            Log.e(TAG, "Error fetching dates for alarm $alarmId", e)
                            emptyList()
                        }
                    } else {
                        emptyList()
                    }

                    // ✅ Use new function - NO cancellation
                    scheduler.scheduleAllWithoutCancel(alarm, dates)
                    successCount++
                    Log.d(TAG, "  ✅ Scheduled alarm $alarmId")

                } catch (e: Exception) {
                    Log.e(TAG, "❌ Failed to schedule alarm ${alarm.id}", e)
                }
            }

            scheduler.clearAllRegistry()


            Log.d(TAG, "✅ Boot scheduling complete - Scheduled $successCount/${enabledAlarms.size} alarms")

        } catch (e: Exception) {
            Log.e(TAG, "❌ Error during boot alarm scheduling", e)
        }
    }
    private suspend fun getRepositoryWithRetry(): AlarmRepository? {
        var attempt = 0

        while (attempt < MAX_ATTEMPTS) {
            try {
                val koin = GlobalContext.getOrNull()
                if (koin != null) {
                    val repo = koin.getOrNull<AlarmRepository>()
                    if (repo != null) {
                        Log.d(TAG, "✅ Repository found on attempt ${attempt + 1}")
                        return repo
                    }
                }
            } catch (e: Exception) {
                // Koin not ready yet
            }

            val delayMs = min(100L * (1L shl attempt.coerceAtMost(5)), MAX_DELAY_MS)
            Log.d(TAG, "⏳ Waiting ${delayMs}ms before retry (attempt ${attempt + 1}/$MAX_ATTEMPTS)")
            delay(delayMs)
            attempt++
        }

        return null
    }

    private suspend fun getSchedulerWithRetry(): AlarmScheduler? {
        var attempt = 0

        while (attempt < MAX_ATTEMPTS) {
            try {
                val koin = GlobalContext.getOrNull()
                if (koin != null) {
                    val scheduler = koin.getOrNull<AlarmScheduler>()
                    if (scheduler != null) {
                        Log.d(TAG, "✅ Scheduler found on attempt ${attempt + 1}")
                        return scheduler
                    }
                }
            } catch (e: Exception) {
                // Koin not ready yet
            }

            val delayMs = min(100L * (1L shl attempt.coerceAtMost(5)), MAX_DELAY_MS)
            Log.d(TAG, "⏳ Waiting ${delayMs}ms before retry (attempt ${attempt + 1}/$MAX_ATTEMPTS)")
            delay(delayMs)
            attempt++
        }

        return null
    }
}