package org.example.verhaltensbeobachtung

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import kotlin.concurrent.thread

class BehaviorTimerService : Service() {

    companion object {
        const val EXTRA_START_TS = "start_ts"
        const val CHANNEL_ID = "entry_timer"
        const val NOTIFICATION_ID = 1

        @Volatile
        var startTimestamp: Long = 0L

        @Volatile
        var isRunning: Boolean = false
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startTimestamp = intent?.getLongExtra(EXTRA_START_TS, System.currentTimeMillis())
            ?: System.currentTimeMillis()
        isRunning = true

        createChannel()
        startForeground(NOTIFICATION_ID, buildNotification(0))

        thread {
            while (isRunning) {
                try {
                    Thread.sleep(1000)
                } catch (_: InterruptedException) {
                    break
                }
                val secs = ((System.currentTimeMillis() - startTimestamp) / 1000).toInt()
                if (secs % 30 == 0) {
                    getSystemService(NotificationManager::class.java)
                        .notify(NOTIFICATION_ID, buildNotification(secs))
                }
            }
        }
        return START_STICKY
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.channel_name),
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(secs: Int): Notification {
        val text = if (secs >= 1800) {
            getString(R.string.long_duration_hint)
        } else {
            getString(R.string.entry_running, secs / 60)
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, TimerActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.entry_running_title))
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_timer)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    override fun onDestroy() {
        isRunning = false
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
