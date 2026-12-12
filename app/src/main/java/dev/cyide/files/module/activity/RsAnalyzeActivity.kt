package dev.cyide.files.module.activity

import android.os.Bundle
import android.os.Environment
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
import java.util.Locale

class RsAnalyzeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityListViewerBinding

    data class AnalysisRow(val title: String, val detail: String)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityListViewerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.title = "Storage Analyzer"
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.progressBar.visibility = View.VISIBLE

        lifecycleScope.launch {
            val rows = withContext(Dispatchers.IO) { analyzeStorage(Environment.getExternalStorageDirectory()) }
            binding.progressBar.visibility = View.GONE
            binding.recyclerView.adapter = RowAdapter(rows)
        }
    }

    private fun analyzeStorage(root: File): List<AnalysisRow> {
        var totalFiles = 0
        var totalDirs = 0
        var imagesSize = 0L
        var videosSize = 0L
        var audioSize = 0L
        var docsSize = 0L
        var archivesSize = 0L
        var apksSize = 0L
        var otherSize = 0L
        val largest = mutableListOf<File>()

        val queue = ArrayDeque<File>()
        queue.add(root)
        while (queue.isNotEmpty()) {
            val dir = queue.removeFirst()
            val files = dir.listFiles() ?: continue
            for (f in files) {
                if (f.isDirectory) {
                    totalDirs++
                    queue.addLast(f)
                } else {
                    totalFiles++
                    val len = f.length()
                    largest.add(f)
                    val ext = f.name.substringAfterLast('.', "").lowercase(Locale.getDefault())
                    when (ext) {
                        "jpg", "jpeg", "png", "webp", "gif", "bmp", "heic" -> imagesSize += len
                        "mp4", "mkv", "avi", "mov", "webm", "flv" -> videosSize += len
                        "mp3", "flac", "wav", "ogg", "m4a", "aac" -> audioSize += len
                        "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "md", "epub", "mobi" -> docsSize += len
                        "zip", "7z", "rar", "tar", "gz", "xz", "bz2" -> archivesSize += len
                        "apk", "apks", "xapk" -> apksSize += len
                        else -> otherSize += len
                    }
                }
            }
        }

        val (used, total) = LocalFileOperations.getStorageStats(root)
        val rows = mutableListOf(
            AnalysisRow("Storage Overview", "${LocalFileOperations.formatSize(used)} used / ${LocalFileOperations.formatSize(total)} total"),
            AnalysisRow("Scanned Items", "$totalFiles files in $totalDirs folders"),
            AnalysisRow("Images", LocalFileOperations.formatSize(imagesSize)),
            AnalysisRow("Videos", LocalFileOperations.formatSize(videosSize)),
            AnalysisRow("Audio", LocalFileOperations.formatSize(audioSize)),
            AnalysisRow("Documents & eBooks", LocalFileOperations.formatSize(docsSize)),
            AnalysisRow("Archives", LocalFileOperations.formatSize(archivesSize)),
            AnalysisRow("APK / APKS Packages", LocalFileOperations.formatSize(apksSize)),
            AnalysisRow("Other Files", LocalFileOperations.formatSize(otherSize))
        )
        largest.sortByDescending { it.length() }
        largest.take(20).forEach { f ->
            rows.add(AnalysisRow("Large: ${f.name}", "${LocalFileOperations.formatSize(f.length())} · ${f.parent}"))
        }
        return rows
    }

    private class RowAdapter(private val items: List<AnalysisRow>) : RecyclerView.Adapter<RowAdapter.VH>() {
        class VH(val view: View) : RecyclerView.ViewHolder(view) {
            val title: TextView = view.findViewById(android.R.id.text1)
            val sub: TextView = view.findViewById(android.R.id.text2)
        }
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
            VH(LayoutInflater.from(parent.context).inflate(android.R.layout.simple_list_item_2, parent, false))
        override fun getItemCount(): Int = items.size
        override fun onBindViewHolder(holder: VH, position: Int) {
            holder.title.text = items[position].title
            holder.sub.text = items[position].detail
        }
    }
}
