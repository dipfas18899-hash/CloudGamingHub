package com.cloudgaminghub.app.feature.streaming

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.cloudgaminghub.app.MainActivity
import com.cloudgaminghub.app.R

/**
 * Foreground service keeping cloud session telemetry and optional MediaProjection
 * Audio-to-Haptics synthesis alive. Uses pure white monochrome silhouette icon
 * @drawable/ic_stat_cloud_gaming with accent tint #FFFF4042.
 */
class StreamingForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START, ACTION_UPDATE -> {
                val gameTitle = intent.getStringExtra(EXTRA_GAME_TITLE) ?: "Cloud Stream Active"
                val statsLine = intent.getStringExtra(EXTRA_STATS_LINE) ?: "Audio-to-Haptics & telemetry active"
                val includeProjection = intent.getBooleanExtra(EXTRA_INCLUDE_PROJECTION, false)
                val notification = buildNotification(gameTitle, statsLine)

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val fgType = if (includeProjection) {
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION or ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    } else {
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    }
                    startForeground(NOTIFICATION_ID, notification, fgType)
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
            }
        }
        return START_STICKY
    }

    private fun buildNotification(title: String, body: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, StreamingForegroundService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_cloud_gaming)
            .setColor(0xFFFF4042.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(openIntent)
            .addAction(R.drawable.ic_stat_cloud_gaming, "Stop", stopIntent)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "cgh_stream_channel"
        const val NOTIFICATION_ID = 1042
        const val ACTION_START = "com.cloudgaminghub.app.action.STREAM_START"
        const val ACTION_UPDATE = "com.cloudgaminghub.app.action.STREAM_UPDATE"
        const val ACTION_STOP = "com.cloudgaminghub.app.action.STREAM_STOP"
        const val EXTRA_GAME_TITLE = "extra_game_title"
        const val EXTRA_STATS_LINE = "extra_stats_line"
        const val EXTRA_INCLUDE_PROJECTION = "extra_include_projection"

        fun start(context: Context, title: String, includeProjection: Boolean = false) {
            val intent = Intent(context, StreamingForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_GAME_TITLE, title)
                putExtra(EXTRA_INCLUDE_PROJECTION, includeProjection)
            }
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, StreamingForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
