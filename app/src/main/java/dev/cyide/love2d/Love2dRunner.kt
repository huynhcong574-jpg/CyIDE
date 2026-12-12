package dev.cyide.love2d

import android.app.Activity
import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
import dev.cyide.love2d.logs.LoveLogsState
import dev.cyide.utils.showToast
import org.love2d.android.GameActivity
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object Love {
    const val ACTION_LOG_LINE = "com.rk.love.ACTION_LOG_LINE"
    const val ACTION_PID_MAP = "com.rk.love.ACTION_PID_MAP"

    private var initialized = false

    fun init(application: Application) {
        if (initialized) return
        initialized = true

        val filter = IntentFilter().apply {
            addAction(ACTION_LOG_LINE)
            addAction(ACTION_PID_MAP)
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                intent ?: return
                val gamePath = intent.getStringExtra("gamePath") ?: return
                when (intent.action) {
                    ACTION_PID_MAP -> {
                        val pid = intent.getIntExtra("pid", -1)
                        if (pid > 0) LoveLogsState.pidMap[gamePath] = pid
                    }
                    ACTION_LOG_LINE -> {
                        val lines = intent.getStringArrayListExtra("lines") ?: return
                        LoveLogsState.append(gamePath, lines)
                    }
                }
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.registerReceiver(application, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            application.registerReceiver(receiver, filter)
        }
    }
}

object Love2dRunner {
    fun runLoveFile(activity: Activity, loveFile: File) {
        LoveLogsState.clear(loveFile.absolutePath)
        val intent = Intent(activity, GameActivity::class.java).apply {
            data = Uri.fromFile(loveFile)
        }
        activity.startActivity(intent)
    }

    fun runProject(activity: Activity, projectDir: File) {
        val mainLua = File(projectDir, "main.lua")
        if (!mainLua.isFile) {
            activity.showToast("main.lua not found in ${projectDir.name}")
            return
        }
        val orientation = ProjectConf.readOrientation(projectDir)
        val cacheLove = File(activity.cacheDir, "${projectDir.name}.love")
        zipDirectory(projectDir, cacheLove)

        LoveLogsState.clear(cacheLove.absolutePath)
        val intent = Intent(activity, GameActivity::class.java).apply {
            data = Uri.fromFile(cacheLove)
            putExtra(GameActivity.EXTRA_SCREEN_ORIENTATION, orientation.androidOrientation)
        }
        activity.startActivity(intent)
    }

    fun zipDirectory(sourceDir: File, targetZip: File) {
        targetZip.parentFile?.mkdirs()
        ZipOutputStream(BufferedOutputStream(FileOutputStream(targetZip))).use { zos ->
            val baseLen = sourceDir.absolutePath.length + 1
            sourceDir.walkTopDown()
                .filter { it.isFile && !it.name.startsWith(".") }
                .forEach { file ->
                    val entryName = file.absolutePath.substring(baseLen).replace(File.separatorChar, '/')
                    zos.putNextEntry(ZipEntry(entryName))
                    BufferedInputStream(FileInputStream(file)).use { it.copyTo(zos) }
                    zos.closeEntry()
                }
        }
    }
}
