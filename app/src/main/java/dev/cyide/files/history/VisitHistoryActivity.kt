package dev.cyide.files.history

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dev.cyide.files.FileManagerActivity
import dev.cyide.files.provider.HistoryEntry
import dev.cyide.files.provider.HistoryManager
import dev.cyide.files.provider.LocalFileOperations
import dev.cyide.app.databinding.ActivityListViewerBinding

class VisitHistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityListViewerBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityListViewerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.title = "Visit History"
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.recyclerView.layoutManager = LinearLayoutManager(this)

        val entries = HistoryManager.getHistory(this)
        binding.bottomBar.visibility = View.VISIBLE
        binding.btnPrimaryAction.text = "Clear History"
        binding.btnPrimaryAction.setOnClickListener {
            HistoryManager.clear(this)
            binding.recyclerView.adapter = HistoryAdapter(emptyList()) {}
        }

        binding.recyclerView.adapter = HistoryAdapter(entries) { entry ->
            startActivity(
                Intent(this, FileManagerActivity::class.java)
                    .putExtra(FileManagerActivity.EXTRA_START_PATH, entry.path)
            )
            finish()
        }
    }

    private class HistoryAdapter(
        private val items: List<HistoryEntry>,
        private val onClick: (HistoryEntry) -> Unit
    ) : RecyclerView.Adapter<HistoryAdapter.VH>() {
        class VH(val view: View) : RecyclerView.ViewHolder(view) {
            val title: TextView = view.findViewById(android.R.id.text1)
            val sub: TextView = view.findViewById(android.R.id.text2)
        }
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
            VH(LayoutInflater.from(parent.context).inflate(android.R.layout.simple_list_item_2, parent, false))
        override fun getItemCount(): Int = items.size
        override fun onBindViewHolder(holder: VH, position: Int) {
            val e = items[position]
            holder.title.text = e.title
            holder.sub.text = "${e.path} · ${LocalFileOperations.formatDate(e.timestamp)}"
            holder.itemView.setOnClickListener { onClick(e) }
        }
    }
}
