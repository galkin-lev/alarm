package mob.alarm.solupp.features.alarm.dispatcher.services

import android.annotation.SuppressLint
import android.app.*
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.util.Log
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.firstOrNull
import mob.alarm.solupp.R
import mob.alarm.solupp.core.audio.AudioPlayer
import mob.alarm.solupp.features.alarm.dispatcher.AlarmReceiver
import mob.alarm.solupp.features.alarm.dispatcher.AlarmScheduler
import mob.alarm.solupp.features.common.data.AlarmRepository
import org.koin.android.ext.android.inject
import kotlin.time.Duration.Companion.milliseconds

class Phase1ForegroundService : Service() {

    private val alarmRepository: AlarmRepository by inject()
    private val audioPlayer: AudioPlayer by inject()

    private var burstJob: Job? = null
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private var alarmId: Long = -1
    private var volumePO: Float = 0.4f
    private var burstCount = 0
    private var isServiceRunning = false

    companion object {
        const val CHANNEL_ID = "phase1_gentle_alarm"
        const val NOTIFICATION_ID = 1001
        private const val MAX_BURSTS = 6  // ✅ Fixed to 6
        private const val SILENCE_DURATION_MS = 150_000L  // 2.5 minutes
        private const val BURST_DURATION_MS = 50_000L    // 50 seconds
        private const val SOUND_FETCH_TIMEOUT = 5000L
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Sollupp Phase One Alarm",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Phase One gentle alarm with gradual volume increase"
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setShowBadge(true)
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    @SuppressLint("ForegroundServiceType")
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        alarmId = intent?.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1) ?: -1
        volumePO = intent?.getFloatExtra(AlarmScheduler.EXTRA_VOLUME_PO, 0.4f) ?: 0.4f

        if (alarmId == -1L) {
            Log.e("Phase1Service", "❌ No alarm ID provided")
            stopSelf()
            return START_NOT_STICKY
        }

        Log.d("Phase1Service", "🚀 Starting Phase 1 for alarm: $alarmId, volume: $volumePO")

        startForeground(NOTIFICATION_ID, buildNotification(0))
        isServiceRunning = true
        startPhase1()

        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        Log.d("Phase1Service", "🛑 Destroying Phase 1 service")
        isServiceRunning = false
        audioPlayer.stop()
        burstJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startPhase1() {
        burstJob = serviceScope.launch {
            try {
                // ✅ Try Phase 1 sounds first, fallback to Phase 2
                val sounds = fetchAudioUrisFromDatabase(alarmId)

                if (sounds == null || sounds.isEmpty()) {
                    Log.e("Phase1Service", "❌ No sounds found for alarm $alarmId")
                    stopForeground(true)
                    stopSelf()
                    return@launch
                }

                val uriStrings = sounds.map { it.toString() }
                Log.d("Phase1Service", "🎵 Found ${uriStrings.size} sounds for Phase 1")

                for (i in 1..MAX_BURSTS) {
                    if (!isServiceRunning) {
                        Log.d("Phase1Service", "⏹️ Service stopped, breaking burst loop")
                        break
                    }

                    burstCount = i
                    Log.d("Phase1Service", "🔊 Burst $i/$MAX_BURSTS starting")

                    // ✅ Update notification to show current burst number
                    updateNotification(burstCount)

                    try {
                        // ✅ Calculate MINIMUM volume - volumePO should be at least 0.05 (5%)
                        val minVolume = 0.005f
                        val actualVolume = if (volumePO < minVolume) minVolume else volumePO
                        Log.d("Phase1Service", "📊 Using volume: $actualVolume (original: $volumePO)")

                        // ✅ Play the 50-second burst with looping
                        audioPlayer.playPhaseOneIteration(
                            uris = uriStrings,
                            targetVolume = actualVolume,  // ✅ Use corrected volume
                            useAlarmStream = true,
                            onCompletion = {
                                Log.d("Phase1Service", "✅ Burst $i complete")
                            }
                        )

                        // ✅ Wait for the burst to complete (50 seconds)
                        delay(BURST_DURATION_MS + 1000L) // Extra 1s buffer

                    } catch (e: Exception) {
                        Log.e("Phase1Service", "❌ Audio burst $i failed", e)
                        // Don't stop the service on one failure - try next burst
                        continue
                    }

                    // ✅ If this was the last burst, stop the service
                    if (i == MAX_BURSTS) {
                        Log.d("Phase1Service", "🏁 All $MAX_BURSTS bursts complete")
                        stopForeground(true)
                        stopSelf()
                        return@launch
                    }

                    // ✅ Silence period - NO notification update here
                    Log.d("Phase1Service", "⏸️ Silence period: ${SILENCE_DURATION_MS/1000}s before next burst")
                    delay(SILENCE_DURATION_MS)
                }

            } catch (e: Exception) {
                Log.e("Phase1Service", "❌ Phase 1 service error", e)
            } finally {
                // Ensure service stops if loop exits unexpectedly
                if (isServiceRunning) {
                    stopForeground(true)
                    stopSelf()
                }
            }
        }
    }

    private fun updateNotification(burst: Int) {
        try {
            val notification = buildNotification(burst)
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.notify(NOTIFICATION_ID, notification)
        } catch (e: Exception) {
            Log.e("Phase1Service", "Error updating notification", e)
        }
    }

    @SuppressLint("RemoteViewLayout")
    private fun buildNotification(currentBurst: Int): Notification {
        val remoteViews = RemoteViews(packageName, R.layout.notification_compact).apply {
            // ✅ Update the text
            val statusText = "⏱\uFE0E SOLUPP PHASE ONE ALARM • $currentBurst/$MAX_BURSTS"
            setTextViewText(R.id.phase_counter_text, statusText)

            // ✅ Set click listeners on custom buttons
            val snoozeIntent = createPhase1SnoozePendingIntent(alarmId)
            val dismissIntent = createPhase1DismissPendingIntent(alarmId)

            setOnClickPendingIntent(R.id.snooze_button, snoozeIntent)
            setOnClickPendingIntent(R.id.dismiss_button, dismissIntent)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Phase One Alarm")
            .setContentText("$currentBurst/$MAX_BURSTS")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCustomContentView(remoteViews)
            .setCustomBigContentView(remoteViews)
            .setStyle(null)
            .setShowWhen(false)
            .setUsesChronometer(false)
            .setColor(android.graphics.Color.parseColor("#1A237E"))
            .build()
    }

    private fun createPhase1SnoozePendingIntent(alarmId: Long): PendingIntent {
        val intent = Intent(this, AlarmReceiver::class.java).apply {
            action = AlarmScheduler.ACTION_PHASE_1_SNOOZE
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmScheduler.EXTRA_SNOOZE_COUNTER, 0)
        }
        return PendingIntent.getBroadcast(
            this,
            (alarmId * 1000 + 1).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createPhase1DismissPendingIntent(alarmId: Long): PendingIntent {
        val intent = Intent(this, AlarmReceiver::class.java).apply {
            action = AlarmScheduler.ACTION_PHASE_1_DISMISS
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
        }
        return PendingIntent.getBroadcast(
            this,
            (alarmId * 1000 + 2).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private suspend fun fetchAudioUrisFromDatabase(alarmId: Long): List<Uri>? {
        return withContext(Dispatchers.IO) {
            try {
                // ✅ Try Phase 1 sounds first
                var uriStrings = withTimeoutOrNull(SOUND_FETCH_TIMEOUT.milliseconds) {
                    alarmRepository.getPOSoundsUriForAlarmToday(alarmId)
                        .firstOrNull()
                }

                // ✅ If no Phase 1, try Phase 2
                if (uriStrings.isNullOrEmpty()) {
                    Log.d("Phase1Service", "No Phase 1 sounds, trying Phase 2 sounds")

                    null
//                    uriStrings = withTimeoutOrNull(SOUND_FETCH_TIMEOUT.milliseconds) {
//                        alarmRepository.getPTSoundsUriForAlarmToday(alarmId)
//                            .firstOrNull()
//                    }
                }

                if (uriStrings.isNullOrEmpty()) {
                    Log.w("Phase1Service", "No sounds found for alarm $alarmId")
                    return@withContext null
                }

                Log.d("Phase1Service", "✅ Found ${uriStrings.size} sounds")

                val validUris = uriStrings.mapNotNull { uriString ->
                    try {
                        Uri.parse(uriString)
                    } catch (e: Exception) {
                        Log.w("Phase1Service", "Invalid URI: $uriString", e)
                        null
                    }
                }

                if (validUris.isEmpty()) {
                    Log.w("Phase1Service", "No valid URIs found")
                    return@withContext null
                }

                validUris
            } catch (e: Exception) {
                Log.e("Phase1Service", "Failed to fetch audio URIs", e)
                null
            }
        }
    }

    private fun getDefaultAlarmUri(): Uri? {
        return try {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        } catch (e: Exception) {
            null
        }
    }
}