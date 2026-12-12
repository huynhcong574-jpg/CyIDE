package dev.cyide.files.ftpremote

import android.app.Service
import android.content.Intent
import android.os.IBinder

class RemoteFtpService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null
}
