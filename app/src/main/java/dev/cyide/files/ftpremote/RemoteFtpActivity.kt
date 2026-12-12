package dev.cyide.files.ftpremote

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dev.cyide.files.provider.LocalFileOperations
import com.jcraft.jsch.ChannelSftp
import com.jcraft.jsch.JSch
import dev.cyide.app.databinding.ActivityRemoteFtpBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.apache.commons.net.ftp.FTPClient
import java.util.Vector

class RemoteFtpActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRemoteFtpBinding

    data class RemoteEntry(val name: String, val size: Long, val isDir: Boolean)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRemoteFtpBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.title = "Remote FTP / SFTP"
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.recyclerRemote.layoutManager = LinearLayoutManager(this)

        binding.cbSftp.setOnCheckedChangeListener { _, isChecked ->
            if (binding.etPort.text.toString() == "21" && isChecked) {
                binding.etPort.setText("22")
            } else if (binding.etPort.text.toString() == "22" && !isChecked) {
                binding.etPort.setText("21")
            }
        }

        binding.btnConnect.setOnClickListener {
            val host = binding.etHost.text.toString().trim()
            val port = binding.etPort.text.toString().toIntOrNull() ?: if (binding.cbSftp.isChecked) 22 else 21
            val user = binding.etUser.text.toString().trim().ifEmpty { "anonymous" }
            val pass = binding.etPass.text.toString()
            val useSftp = binding.cbSftp.isChecked

            if (host.isEmpty()) {
                Toast.makeText(this, "Enter host", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            binding.btnConnect.isEnabled = false
            lifecycleScope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        if (useSftp) listSftp(host, port, user, pass) else listFtp(host, port, user, pass)
                    }
                }
                binding.btnConnect.isEnabled = true
                result.onSuccess { entries ->
                    binding.recyclerRemote.adapter = RemoteAdapter(entries)
                    Toast.makeText(this@RemoteFtpActivity, "Loaded ${entries.size} entries", Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    Toast.makeText(this@RemoteFtpActivity, "Connection error: ${err.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun listFtp(host: String, port: Int, user: String, pass: String): List<RemoteEntry> {
        val client = FTPClient()
        try {
            client.connectTimeout = 10_000
            client.connect(host, port)
            if (!client.login(user, pass)) {
                throw IllegalStateException("FTP login failed: ${client.replyString}")
            }
            client.enterLocalPassiveMode()
            return client.listFiles().map { f ->
                RemoteEntry(f.name, f.size, f.isDirectory)
            }
        } finally {
            runCatching {
                if (client.isConnected) {
                    client.logout()
                    client.disconnect()
                }
            }
        }
    }

    private fun listSftp(host: String, port: Int, user: String, pass: String): List<RemoteEntry> {
        val jsch = JSch()
        val session = jsch.getSession(user, host, port)
        session.setPassword(pass)
        session.setConfig("StrictHostKeyChecking", "no")
        session.connect(10_000)
        val channel = session.openChannel("sftp") as ChannelSftp
        try {
            channel.connect(10_000)
            @Suppress("UNCHECKED_CAST")
            val entries = channel.ls(".") as Vector<ChannelSftp.LsEntry>
            return entries.map { e ->
                RemoteEntry(e.filename, e.attrs.size, e.attrs.isDir)
            }
        } finally {
            runCatching { channel.disconnect() }
            runCatching { session.disconnect() }
        }
    }

    private class RemoteAdapter(private val items: List<RemoteEntry>) :
        RecyclerView.Adapter<RemoteAdapter.VH>() {
        class VH(val view: View) : RecyclerView.ViewHolder(view) {
            val title: TextView = view.findViewById(android.R.id.text1)
            val sub: TextView = view.findViewById(android.R.id.text2)
        }
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
            VH(LayoutInflater.from(parent.context).inflate(android.R.layout.simple_list_item_2, parent, false))
        override fun getItemCount(): Int = items.size
        override fun onBindViewHolder(holder: VH, position: Int) {
            val e = items[position]
            holder.title.text = e.name
            holder.sub.text = if (e.isDir) "Directory" else LocalFileOperations.formatSize(e.size)
        }
    }
}
