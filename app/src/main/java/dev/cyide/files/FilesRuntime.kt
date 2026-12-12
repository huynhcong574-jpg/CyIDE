package dev.cyide.files

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.webkit.WebView
import dev.cyide.files.provider.ThemeManager

/**
 * Process-level setup for the integrated file manager.
 *
 * Originally this was the file manager's own `Application` subclass. CyIDE has a single
 * `Application` ([dev.cyide.App]), which now calls into this object.
 */
object FilesRuntime {
    const val CHANNEL_TRANSFER = "cyide_transfer_channel"
    const val CHANNEL_MEDIA = "cyide_media_channel"

    /** Call from `Application.attachBaseContext` (multi-process WebView safety). */
    fun attach(app: Application) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val processName = Application.getProcessName()
            if (app.packageName != processName && !processName.isNullOrBlank()) {
                runCatching { WebView.setDataDirectorySuffix(processName.replace(':', '_')) }
            }
        }
    }

    /** Call from `Application.onCreate`. */
    fun init(app: Application) {
        val nonProxy = System.getProperty("http.nonProxyHosts", "") ?: ""
        if (!nonProxy.contains("127.0.0.1")) {
            val updated = if (nonProxy.isEmpty()) "127.0.0.1" else "127.0.0.1|$nonProxy"
            System.setProperty("http.nonProxyHosts", updated)
        }
        createNotificationChannels(app)
        ThemeManager.applySavedTheme(app)
    }

    private fun createNotificationChannels(app: Application) {
        val manager = app.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_TRANSFER, "File Transfer & Web Share", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Notifications for active HTTP Web Share and FTP services"
            }
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_MEDIA, "Media Playback", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Notifications for background audio playback"
            }
        )
    }
}
