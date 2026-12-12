package dev.cyide.files.module.activity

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
import dev.cyide.files.compress.ArchiveItem
import dev.cyide.files.compress.ArchiveManager
import dev.cyide.files.provider.LocalFileOperations
import dev.cyide.app.databinding.ActivityListViewerBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class RsZipActivity : AppCompatActivity() {

    private lateinit var binding: ActivityListViewerBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityListViewerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val path = intent.getStringExtra(EXTRA_ARCHIVE_PATH)
        if (path.isNullOrBlank()) {
            finish()
            return
        }
        val archiveFile = File(path)
        binding.toolbar.title = archiveFile.name
        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.bottomBar.visibility = View.VISIBLE
        binding.btnPrimaryAction.text = "Extract All Here"

        binding.progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            val entries = withContext(Dispatchers.IO) { ArchiveManager.listEntries(archiveFile) }
            binding.progressBar.visibility = View.GONE
            binding.tvHeader.visibility = View.VISIBLE
            binding.tvHeader.text = "${entries.size} entries · ${LocalFileOperations.formatSize(archiveFile.length())}"
            binding.recyclerView.adapter = ArchiveAdapter(entries)
        }

        binding.btnPrimaryAction.setOnClickListener {
            val outDir = File(archiveFile.parentFile, archiveFile.nameWithoutExtension)
            binding.progressBar.visibility = View.VISIBLE
            binding.btnPrimaryAction.isEnabled = false
            lifecycleScope.launch {
                val ok = withContext(Dispatchers.IO) { ArchiveManager.extractAll(archiveFile, outDir) }
                binding.progressBar.visibility = View.GONE
                binding.btnPrimaryAction.isEnabled = true
                Toast.makeText(
                    this@RsZipActivity,
                    if (ok) "Extracted to ${outDir.name}" else "Extraction failed",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private class ArchiveAdapter(private val items: List<ArchiveItem>) :
        RecyclerView.Adapter<ArchiveAdapter.VH>() {

        class VH(val view: View) : RecyclerView.ViewHolder(view) {
            val title: TextView = view.findViewById(android.R.id.text1)
            val sub: TextView = view.findViewById(android.R.id.text2)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context)
                .inflate(android.R.layout.simple_list_item_2, parent, false)
            return VH(v)
        }

        override fun getItemCount(): Int = items.size

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            holder.title.text = item.name
            holder.sub.text = if (item.isDirectory) "Directory" else LocalFileOperations.formatSize(item.size)
        }
    }

    companion object {
        const val EXTRA_ARCHIVE_PATH = "extra_archive_path"
    }
}
