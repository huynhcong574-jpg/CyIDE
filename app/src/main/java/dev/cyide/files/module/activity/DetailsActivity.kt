package dev.cyide.files.module.activity

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dev.cyide.files.provider.LocalFileOperations
import dev.cyide.app.databinding.ActivityListViewerBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
import java.util.zip.CRC32

class DetailsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityListViewerBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityListViewerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val path = intent.getStringExtra(EXTRA_FILE_PATH) ?: run { finish(); return }
        val file = File(path)
        binding.toolbar.title = file.name
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.progressBar.visibility = View.VISIBLE

        lifecycleScope.launch {
            val rows = withContext(Dispatchers.IO) { computeDetails(file) }
            binding.progressBar.visibility = View.GONE
            binding.recyclerView.adapter = DetailAdapter(rows)
        }
    }

    private fun computeDetails(file: File): List<Pair<String, String>> {
        val list = mutableListOf(
            "Name" to file.name,
            "Path" to file.absolutePath,
            "Type" to if (file.isDirectory) "Directory" else LocalFileOperations.guessMimeType(file.name),
            "Size" to if (file.isDirectory) "${file.list()?.size ?: 0} items" else "${LocalFileOperations.formatSize(file.length())} (${file.length()} bytes)",
            "Modified" to LocalFileOperations.formatDate(file.lastModified()),
            "Permissions" to buildString {
                append(if (file.canRead()) "r" else "-")
                append(if (file.canWrite()) "w" else "-")
                append(if (file.canExecute()) "x" else "-")
            }
        )
        if (file.isFile) {
            runCatching {
                val md5 = MessageDigest.getInstance("MD5")
                val sha1 = MessageDigest.getInstance("SHA-1")
                val sha256 = MessageDigest.getInstance("SHA-256")
                val crc = CRC32()
                val buf = ByteArray(64 * 1024)
                FileInputStream(file).use { fis ->
                    var read = fis.read(buf)
                    while (read > 0) {
                        md5.update(buf, 0, read)
                        sha1.update(buf, 0, read)
                        sha256.update(buf, 0, read)
                        crc.update(buf, 0, read)
                        read = fis.read(buf)
                    }
                }
                list.add("MD5" to md5.digest().toHex())
                list.add("SHA-1" to sha1.digest().toHex())
                list.add("SHA-256" to sha256.digest().toHex())
                list.add("CRC32" to crc.value.toString(16).uppercase().padStart(8, '0'))
            }
        }
        return list
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private class DetailAdapter(private val items: List<Pair<String, String>>) :
        RecyclerView.Adapter<DetailAdapter.VH>() {
        class VH(val view: View) : RecyclerView.ViewHolder(view) {
            val title: TextView = view.findViewById(android.R.id.text1)
            val sub: TextView = view.findViewById(android.R.id.text2)
        }
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
            VH(LayoutInflater.from(parent.context).inflate(android.R.layout.simple_list_item_2, parent, false))
        override fun getItemCount(): Int = items.size
        override fun onBindViewHolder(holder: VH, position: Int) {
            holder.title.text = items[position].first
            holder.sub.text = items[position].second
        }
    }

    companion object {
        const val EXTRA_FILE_PATH = "extra_file_path"
    }
}
