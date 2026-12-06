package com.example

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.example.data.Z
import com.example.service.BackgroundPollingEngine

class OtpForegroundService : Service() {

    private var wakeLock: PowerManager.WakeLock? = null
    @Volatile
    private var currentStatusText: String = "Live OTP & Automation monitor running"

    override fun onCreate() {
        super.onCreate()
        val appCtx = applicationContext
        Thread {
            com.example.data.IntegrityGuard.verifyOrCrash(appCtx)
        }.start()
        createServiceChannel()
        BackgroundPollingEngine.ensureChannels(this)
        BackgroundPollingEngine.ensureNoticesPolling(this)
        refreshWakeLock()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        BackgroundPollingEngine.ensureNoticesPolling(this)
        refreshWakeLock()

        val newStatus = intent?.getStringExtra(EXTRA_SERVICE_STATUS)?.trim()
        if (!newStatus.isNullOrEmpty()) {
            currentStatusText = newStatus
        }

        val tapIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            tapIntent,
            PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle("${Z.APP_TITLE} Active")
            .setContentText(currentStatusText)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .build()

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (_: Throwable) {
            try {
                startForeground(NOTIFICATION_ID, notification)
            } catch (_: Throwable) {}
        }
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        BackgroundPollingEngine.ensureNoticesPolling(this)
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        releaseWakeLock()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun refreshWakeLock() {
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            if (wakeLock == null) {
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "${packageName}:RcBgSyncWakeLock").apply {
                    setReferenceCounted(false)
                }
            }
            wakeLock?.let { wl ->
                wl.acquire(60 * 60 * 1000L)
            }
        } catch (_: Throwable) {}
    }

    private fun releaseWakeLock() {
        try {
            wakeLock?.let { wl ->
                if (wl.isHeld) wl.release()
            }
        } catch (_: Throwable) {}
    }

    private fun createServiceChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "RC Background Service",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    companion object {
        private const val CHANNEL_ID = "rc_bg_service_channel"
        private const val NOTIFICATION_ID = 1001
        const val EXTRA_SERVICE_STATUS = "extra_service_status"

        fun ensureRunning(context: Context, statusText: String? = null) {
            try {
                val intent = Intent(context, OtpForegroundService::class.java).apply {
                    if (!statusText.isNullOrBlank()) {
                        putExtra(EXTRA_SERVICE_STATUS, statusText)
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (_: Throwable) {}
        }
    }
}
