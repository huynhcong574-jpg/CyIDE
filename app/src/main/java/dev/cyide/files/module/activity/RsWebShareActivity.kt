package dev.cyide.files.module.activity

import android.content.Intent
import android.os.Bundle
import android.os.Environment
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import dev.cyide.files.openapi.FileHttpForegroundService
import dev.cyide.app.databinding.ActivityWebShareBinding
import java.net.Inet4Address
import java.net.NetworkInterface

class RsWebShareActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWebShareBinding
    private var rootPath: String = Environment.getExternalStorageDirectory().absolutePath

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWebShareBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.title = "Web Share (HTTP)"
        binding.toolbar.setNavigationOnClickListener { finish() }

        rootPath = intent.getStringExtra(EXTRA_ROOT_PATH) ?: rootPath
        binding.tvRootDir.text = "Shared folder: $rootPath"
        refreshUi()

        binding.btnToggleServer.setOnClickListener {
            if (FileHttpForegroundService.isRunning) {
                startService(
                    Intent(this, FileHttpForegroundService::class.java)
                        .setAction(FileHttpForegroundService.ACTION_STOP)
                )
            } else {
                val intent = Intent(this, FileHttpForegroundService::class.java)
                    .putExtra(FileHttpForegroundService.EXTRA_ROOT_PATH, rootPath)
                ContextCompat.startForegroundService(this, intent)
            }
            binding.root.postDelayed({ refreshUi() }, 250)
        }
    }

    private fun refreshUi() {
        val active = FileHttpForegroundService.isRunning
        binding.tvStatus.text = if (active) "HTTP Web Share Running" else "HTTP Web Share Stopped"
        binding.tvUrl.text = if (active) "http://${getLocalIpAddress()}:${FileHttpForegroundService.PORT}" else ""
        binding.btnToggleServer.text = if (active) "Stop Web Share" else "Start Web Share"
    }

    private fun getLocalIpAddress(): String {
        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val intf = interfaces.nextElement()
                val addrs = intf.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (!addr.isLoopbackAddress && addr is Inet4Address) {
                        return addr.hostAddress ?: "127.0.0.1"
                    }
                }
            }
        }
        return "127.0.0.1"
    }

    companion object {
        const val EXTRA_ROOT_PATH = "extra_root_path"
    }
}
