package io.github.realtannervoltage.android.node

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager as SystemNotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import io.github.realtannervoltage.shared.node.NodeEngine
import io.github.realtannervoltage.shared.node.loadNodeSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.File

/**
 * Keeps the broadcaster node alive while the app is in the background by
 * holding a foreground service notification.
 */
class BroadcastNodeService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Broadcast status",
            SystemNotificationManager.IMPORTANCE_LOW,
        )
        getSystemService(SystemNotificationManager::class.java).createNotificationChannel(channel)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            NodeEngine.stop()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        startForeground(NOTIFICATION_ID, buildNotification("Starting broadcaster..."))

        scope.launch {
            NodeEngine.status.collect { status ->
                val text = when (status) {
                    is NodeEngine.Status.Idle -> "Broadcaster stopped"
                    is NodeEngine.Status.Starting -> "Starting broadcaster..."
                    is NodeEngine.Status.Running -> {
                        val who = status.gamertag?.let { " ($it)" } ?: ""
                        "Broadcasting as$who to ${loadNodeSettings(File(filesDir, "")).remoteAddress}"
                    }
                    is NodeEngine.Status.Failed -> "Failed: ${status.message}"
                }
                getSystemService(SystemNotificationManager::class.java)
                    .notify(NOTIFICATION_ID, buildNotification(text))
            }
        }

        return START_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun buildNotification(text: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, io.github.realtannervoltage.android.MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, BroadcastNodeService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("OpenTogether broadcaster")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentIntent(openIntent)
            .addAction(Notification.Action.Builder(null, "Stop", stopIntent).build())
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "opentogether_node"
        private const val NOTIFICATION_ID = 1
        private const val ACTION_STOP = "io.github.realtannervoltage.android.node.STOP"

        fun start(context: Context) {
            context.startForegroundService(Intent(context, BroadcastNodeService::class.java))
        }

        fun stop(context: Context) {
            context.startService(
                Intent(context, BroadcastNodeService::class.java).setAction(ACTION_STOP),
            )
        }
    }
}
