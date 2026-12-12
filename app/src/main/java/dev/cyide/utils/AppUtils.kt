package dev.cyide.utils

import android.app.Application
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import java.io.File

object ApplicationContext {
    lateinit var app: Application
        private set

    fun init(application: Application) {
        app = application
    }

    val projectsDir: File
        get() = File(app.filesDir, "projects").apply { mkdirs() }
}

private val mainHandler = Handler(Looper.getMainLooper())

fun Context.showToast(message: String, duration: Int = Toast.LENGTH_SHORT) {
    if (Looper.myLooper() == Looper.getMainLooper()) {
        Toast.makeText(this, message, duration).show()
    } else {
        mainHandler.post { Toast.makeText(this, message, duration).show() }
    }
}

fun copyAssetFolder(context: Context, assetPath: String, destDir: File) {
    val assetManager = context.assets
    val entries = assetManager.list(assetPath) ?: return
    if (entries.isEmpty()) {
        destDir.parentFile?.mkdirs()
        assetManager.open(assetPath).use { input ->
            destDir.outputStream().use { output -> input.copyTo(output) }
        }
    } else {
        destDir.mkdirs()
        for (entry in entries) {
            val childAsset = if (assetPath.isEmpty()) entry else "$assetPath/$entry"
            copyAssetFolder(context, childAsset, File(destDir, entry))
        }
    }
}
