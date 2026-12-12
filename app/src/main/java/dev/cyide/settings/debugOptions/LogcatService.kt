package dev.cyide.settings.debugOptions

import android.app.Service
import android.content.Intent
import android.os.IBinder

class LogcatService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null
}
