package com.example.voice

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R

class SonaVoiceForegroundService : Service() {

    private var isPaused = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val coordinator = SonaRuntimeCoordinator.getInstance(applicationContext)
        when (intent?.action) {
            ACTION_STOP -> {
                coordinator.markServiceRunning(false)
                coordinator.stopAllVoiceActivity()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }

            ACTION_TOGGLE_PAUSE -> {
                isPaused = !isPaused
                if (isPaused) {
                    coordinator.stopAllVoiceActivity()
                } else {
                    coordinator.startVoiceListening(fromBackground = true)
                }
                updateNotification(coordinator)
            }

            else -> {
                isPaused = false
                val notification = buildNotification()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
                coordinator.markServiceRunning(true)
                coordinator.startVoiceListening(fromBackground = true)
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        val coordinator = SonaRuntimeCoordinator.getInstance(applicationContext)
        coordinator.markServiceRunning(false)
        super.onDestroy()
    }

    private fun updateNotification(coordinator: SonaRuntimeCoordinator) {
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIFICATION_ID, buildNotification())
        coordinator.markServiceRunning(true)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_desc)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val toggleIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, SonaVoiceForegroundService::class.java).apply {
                action = ACTION_TOGGLE_PAUSE
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, SonaVoiceForegroundService::class.java).apply {
                action = ACTION_STOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val title = if (isPaused) "Sona AI Paused" else "Sona AI Listening Hands-Free"
        val body = if (isPaused) {
            "Tap Resume to listen for voice commands"
        } else {
            "Running in background • Ready like Alexa & Siri"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(
                0,
                if (isPaused) "Resume" else "Pause",
                toggleIntent
            )
            .addAction(
                0,
                "Stop",
                stopIntent
            )
            .build()
    }

    companion object {
        const val CHANNEL_ID = "sona_background_voice_channel"
        const val NOTIFICATION_ID = 7071
        const val ACTION_START = "com.example.action.START_SONA_VOICE"
        const val ACTION_STOP = "com.example.action.STOP_SONA_VOICE"
        const val ACTION_TOGGLE_PAUSE = "com.example.action.TOGGLE_PAUSE_SONA"
    }
}
