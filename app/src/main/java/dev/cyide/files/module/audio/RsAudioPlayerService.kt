package dev.cyide.files.module.audio

import android.app.Notification
import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import dev.cyide.files.FilesRuntime

class RsAudioPlayerService : Service() {

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val title = intent?.getStringExtra("title") ?: "Playing Audio"
        val notification: Notification = NotificationCompat.Builder(this, FilesRuntime.CHANNEL_MEDIA)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("RS Audio Player")
            .setContentText(title)
            .setOngoing(true)
            .build()
        startForeground(1002, notification)
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
