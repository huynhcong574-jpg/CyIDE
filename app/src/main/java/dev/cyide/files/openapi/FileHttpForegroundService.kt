package dev.cyide.files.openapi

import android.app.Notification
import android.app.Service
import android.content.Intent
import android.os.Environment
import android.os.IBinder
import androidx.core.app.NotificationCompat
import dev.cyide.files.FilesRuntime
import dev.cyide.files.provider.LocalFileOperations
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.concurrent.Executors

class FileHttpForegroundService : Service() {

    private var serverSocket: ServerSocket? = null
    @Volatile
    private var running = false
    private val pool = Executors.newCachedThreadPool()
    private var rootDir: File = Environment.getExternalStorageDirectory()

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopServer()
            stopSelf()
            return START_NOT_STICKY
        }

        val rootPath = intent?.getStringExtra(EXTRA_ROOT_PATH)
        if (!rootPath.isNullOrBlank()) {
            rootDir = File(rootPath)
        }

        val notification: Notification = NotificationCompat.Builder(this, FilesRuntime.CHANNEL_TRANSFER)
            .setSmallIcon(android.R.drawable.stat_sys_upload)
            .setContentTitle("RS Web Share Active")
            .setContentText("Serving ${rootDir.name} on port $PORT")
            .setOngoing(true)
            .build()
        startForeground(1001, notification)

        if (!running) {
            startServer()
        }
        return START_STICKY
    }

    private fun startServer() {
        running = true
        isRunning = true
        pool.execute {
            runCatching {
                val ss = ServerSocket(PORT)
                serverSocket = ss
                while (running && !ss.isClosed) {
                    val client = ss.accept()
                    pool.execute { handleClient(client) }
                }
            }
        }
    }

    private fun handleClient(socket: Socket) {
        socket.use { s ->
            val reader = BufferedReader(InputStreamReader(s.getInputStream()))
            val requestLine = reader.readLine() ?: return
            val parts = requestLine.split(" ")
            if (parts.size < 2) return
            val rawPath = parts[1].substringBefore("?")
            val query = parts[1].substringAfter("?", "")
            val out = s.getOutputStream()

            when {
                rawPath == "/download" -> {
                    val fileParam = query.split("&").firstOrNull { it.startsWith("path=") }
                        ?.substringAfter("path=")
                        ?.let { URLDecoder.decode(it, "UTF-8") }
                    val target = fileParam?.let { File(it) }
                    if (target != null && target.exists() && target.isFile) {
                        sendFile(out, target)
                    } else {
                        sendText(out, 404, "text/plain", "File not found")
                    }
                }
                else -> {
                    val dirParam = query.split("&").firstOrNull { it.startsWith("dir=") }
                        ?.substringAfter("dir=")
                        ?.let { URLDecoder.decode(it, "UTF-8") }
                    val dir = dirParam?.let { File(it) }?.takeIf { it.exists() && it.isDirectory } ?: rootDir
                    sendDirectoryHtml(out, dir)
                }
            }
        }
    }

    private fun sendDirectoryHtml(out: OutputStream, dir: File) {
        val sb = StringBuilder()
        sb.append("<!DOCTYPE html><html><head><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'>")
        sb.append("<title>RS Web Share - ${dir.name}</title>")
        sb.append("<style>body{font-family:sans-serif;margin:20px;background:#f5f7fa;color:#222}a{color:#1e88e5;text-decoration:none}li{padding:8px 0;border-bottom:1px solid #e0e3e7}</style>")
        sb.append("</head><body><h2>RS File Manager · ${dir.absolutePath}</h2><ul>")
        dir.parentFile?.let { parent ->
            val enc = URLEncoder.encode(parent.absolutePath, "UTF-8")
            sb.append("<li><a href='/?dir=$enc'>📁 .. (Parent)</a></li>")
        }
        val children = dir.listFiles()?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() })) ?: emptyList()
        for (f in children) {
            val enc = URLEncoder.encode(f.absolutePath, "UTF-8")
            if (f.isDirectory) {
                sb.append("<li><a href='/?dir=$enc'>📁 ${f.name}</a></li>")
            } else {
                sb.append("<li><a href='/download?path=$enc'>📄 ${f.name}</a> (${LocalFileOperations.formatSize(f.length())})</li>")
            }
        }
        sb.append("</ul></body></html>")
        sendText(out, 200, "text/html; charset=utf-8", sb.toString())
    }

    private fun sendText(out: OutputStream, code: Int, contentType: String, body: String) {
        val bytes = body.toByteArray(Charsets.UTF_8)
        val headers = "HTTP/1.1 $code OK\r\nContent-Type: $contentType\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n"
        out.write(headers.toByteArray(Charsets.UTF_8))
        out.write(bytes)
        out.flush()
    }

    private fun sendFile(out: OutputStream, file: File) {
        val headers = "HTTP/1.1 200 OK\r\nContent-Type: application/octet-stream\r\nContent-Disposition: attachment; filename=\"${file.name}\"\r\nContent-Length: ${file.length()}\r\nConnection: close\r\n\r\n"
        out.write(headers.toByteArray(Charsets.UTF_8))
        FileInputStream(file).use { it.copyTo(out, bufferSize = 64 * 1024) }
        out.flush()
    }

    private fun stopServer() {
        running = false
        isRunning = false
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    override fun onDestroy() {
        stopServer()
        pool.shutdownNow()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val PORT = 8088
        const val ACTION_STOP = "dev.cyide.files.STOP_WEB_SHARE"
        const val EXTRA_ROOT_PATH = "extra_root_path"

        @Volatile
        var isRunning: Boolean = false
            private set
    }
}
