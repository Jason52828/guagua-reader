package com.guagua.reader.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.guagua.reader.R

class ReaderNotificationManager(private val context: Context) {

    companion object {
        private const val CHANNEL_ID = "reader_channel"
        const val NOTIFICATION_ID = 1001

        const val ACTION_PAUSE = "action_pause"
        const val ACTION_PLAY = "action_play"
        const val ACTION_STOP = "action_stop"
    }

    private val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.notification_channel_description)
                setShowBadge(false)
            }

            notificationManager.createNotificationChannel(channel)
        }
    }

    fun createPlayingNotification(
        content: String,
        currentPosition: Int
    ): Notification {
        val pauseIntent = createServiceIntent(ACTION_PAUSE)
        val pausePendingIntent = PendingIntent.getService(
            context,
            0,
            pauseIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = createServiceIntent(ACTION_STOP)
        val stopPendingIntent = PendingIntent.getService(
            context,
            0,
            stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle(context.getString(R.string.reader_notification_title))
            .setContentText(content.take(50) + if (content.length > 50) "..." else "")
            .setSmallIcon(R.drawable.ic_notification)
            .addAction(R.drawable.ic_pause, "暂停", pausePendingIntent)
            .addAction(R.drawable.ic_stop, "停止", stopPendingIntent)
            .setOngoing(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
    }

    fun createPausedNotification(content: String): Notification {
        val playIntent = createServiceIntent(ACTION_PLAY)
        val playPendingIntent = PendingIntent.getService(
            context,
            0,
            playIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = createServiceIntent(ACTION_STOP)
        val stopPendingIntent = PendingIntent.getService(
            context,
            0,
            stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle("已暂停")
            .setContentText(content.take(50) + if (content.length > 50) "..." else "")
            .setSmallIcon(R.drawable.ic_notification)
            .addAction(R.drawable.ic_play, "继续", playPendingIntent)
            .addAction(R.drawable.ic_stop, "停止", stopPendingIntent)
            .setOngoing(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
    }

    private fun createServiceIntent(action: String): Intent {
        return Intent(context, ReaderService::class.java).apply {
            this.action = action
        }
    }

    fun showNotification(notification: Notification) {
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    fun cancelNotification() {
        notificationManager.cancel(NOTIFICATION_ID)
    }
}
