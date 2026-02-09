package com.focusapp.service

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationManagerCompat
import com.focusapp.data.model.AppMode
import com.focusapp.data.repository.PreferencesRepository
import com.focusapp.util.NotificationHelper
import com.focusapp.util.SoundHelper
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first

class TimerService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var timerJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private lateinit var preferencesRepository: PreferencesRepository

    private var currentMode: AppMode = AppMode.FOCUS
    private var totalMinutes: Int = 0
    private var remainingMinutes: Int = 0

    companion object {
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
        const val EXTRA_MODE = "EXTRA_MODE"
        const val EXTRA_MINUTES = "EXTRA_MINUTES"

        const val BROADCAST_TIMER_UPDATE = "com.focusapp.TIMER_UPDATE"
        const val BROADCAST_TIMER_FINISHED = "com.focusapp.TIMER_FINISHED"
        const val EXTRA_REMAINING_MINUTES = "EXTRA_REMAINING_MINUTES"
    }

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = PreferencesRepository(this)
        NotificationHelper.createNotificationChannel(this)
        acquireWakeLock()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val mode = intent.getSerializableExtra(EXTRA_MODE) as? AppMode ?: AppMode.FOCUS
                val minutes = intent.getIntExtra(EXTRA_MINUTES, 25)
                startTimer(mode, minutes)
            }
            ACTION_STOP -> {
                stopTimer()
            }
        }
        return START_STICKY
    }

    private fun startTimer(mode: AppMode, minutes: Int) {
        currentMode = mode
        totalMinutes = minutes
        remainingMinutes = minutes

        // Запускаем foreground service
        val notification = NotificationHelper.createTimerNotification(this, mode, remainingMinutes)
        startForeground(NotificationHelper.NOTIFICATION_ID, notification)

        // Уведомляем AppBlockingService о начале блокировки
        sendBroadcast(Intent("com.focusapp.START_BLOCKING").apply {
            putExtra("MODE", mode.name)
        })

        // Запускаем таймер
        timerJob?.cancel()
        timerJob = serviceScope.launch {
            while (remainingMinutes > 0) {
                delay(60_000) // 1 минута
                remainingMinutes--

                updateNotification()
                broadcastTimerUpdate()

                if (remainingMinutes <= 0) {
                    onTimerFinished()
                }
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        releaseWakeLock()

        // Останавливаем блокировку
        sendBroadcast(Intent("com.focusapp.STOP_BLOCKING"))

        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun updateNotification() {
        val notification = NotificationHelper.createTimerNotification(this, currentMode, remainingMinutes)
        NotificationManagerCompat.from(this).notify(NotificationHelper.NOTIFICATION_ID, notification)
    }

    private fun broadcastTimerUpdate() {
        sendBroadcast(Intent(BROADCAST_TIMER_UPDATE).apply {
            putExtra(EXTRA_REMAINING_MINUTES, remainingMinutes)
        })
    }

    private fun onTimerFinished() {
        serviceScope.launch {
            val soundEnabled = preferencesRepository.isSoundEnabled().first()
            SoundHelper.playCompletionSound(this@TimerService, soundEnabled)

            // Уведомляем UI о завершении
            sendBroadcast(Intent(BROADCAST_TIMER_FINISHED))

            delay(1000)
            stopTimer()
        }
    }

    private fun acquireWakeLock() {
        val powerManager = getSystemService(POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "FocusApp::TimerWakeLock"
        ).apply {
            acquire(3 * 60 * 60 * 1000L) // 3 часа максимум
        }
    }

    private fun releaseWakeLock() {
        wakeLock?.let {
            if (it.isHeld) {
                it.release()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        timerJob?.cancel()
        serviceScope.cancel()
        releaseWakeLock()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}