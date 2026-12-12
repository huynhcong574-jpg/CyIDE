package dev.cyide.files.ui.adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import dev.cyide.files.provider.FileItem
import dev.cyide.files.provider.LocalFileOperations
import dev.cyide.files.provider.ViewMode
import dev.cyide.app.R
import java.io.File

class FileListAdapter(
    private val onClick: (FileItem) -> Unit,
    private val onLongClick: (FileItem) -> Unit
) : RecyclerView.Adapter<FileListAdapter.FileViewHolder>() {

    private val items = mutableListOf<FileItem>()
    private val selectedPaths = linkedSetOf<String>()
    var viewMode: ViewMode = ViewMode.LIST
        set(value) {
            field = value
            notifyDataSetChanged()
        }

    fun submitList(newItems: List<FileItem>) {
        items.clear()
        items.addAll(newItems)
        selectedPaths.retainAll(newItems.map { it.path }.toSet())
        notifyDataSetChanged()
    }

    fun isSelectionMode(): Boolean = selectedPaths.isNotEmpty()

    fun getSelectedItems(): List<FileItem> = items.filter { it.path in selectedPaths }

    fun toggleSelection(path: String) {
        if (!selectedPaths.add(path)) {
            selectedPaths.remove(path)
        }
        notifyDataSetChanged()
    }

    fun selectAll() {
        selectedPaths.clear()
        items.forEach { selectedPaths.add(it.path) }
        notifyDataSetChanged()
    }

    fun clearSelection() {
        selectedPaths.clear()
        notifyDataSetChanged()
    }

    override fun getItemViewType(position: Int): Int =
        if (viewMode == ViewMode.GRID) 1 else 0

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FileViewHolder {
        val layout = if (viewType == 1) R.layout.item_file_grid else R.layout.item_file_list
        val view = LayoutInflater.from(parent.context).inflate(layout, parent, false)
        return FileViewHolder(view)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: FileViewHolder, position: Int) {
        val item = items[position]
        val isSelected = item.path in selectedPaths
        holder.bind(item, isSelected, isSelectionMode(), onClick, onLongClick)
    }

    class FileViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val ivIcon: ImageView = itemView.findViewById(R.id.ivIcon)
        private val tvName: TextView = itemView.findViewById(R.id.tvName)
        private val tvMeta: TextView = itemView.findViewById(R.id.tvMeta)
        private val cbSelect: CheckBox? = itemView.findViewById(R.id.cbSelect)

        fun bind(
            item: FileItem,
            selected: Boolean,
            selectionMode: Boolean,
            onClick: (FileItem) -> Unit,
            onLongClick: (FileItem) -> Unit
        ) {
            tvName.text = item.name
            tvMeta.text = if (item.isDirectory) {
                "${item.childCount} items · ${LocalFileOperations.formatDate(item.lastModified)}"
            } else {
                "${LocalFileOperations.formatSize(item.size)} · ${LocalFileOperations.formatDate(item.lastModified)}"
            }

            itemView.setBackgroundColor(
                if (selected) ContextCompat.getColor(itemView.context, R.color.rs_selection_bg)
                else Color.TRANSPARENT
            )

            cbSelect?.let { cb ->
                cb.visibility = if (selectionMode) View.VISIBLE else View.GONE
                cb.isChecked = selected
                cb.setOnClickListener { onLongClick(item) }
            }

            if (item.isDirectory) {
                Glide.with(itemView).clear(ivIcon)
                ivIcon.setImageResource(android.R.drawable.ic_menu_agenda)
                ivIcon.setColorFilter(ContextCompat.getColor(itemView.context, R.color.rs_folder_tint))
            } else if (item.mimeType.startsWith("image/") || item.mimeType.startsWith("video/")) {
                ivIcon.clearColorFilter()
                Glide.with(itemView)
                    .load(File(item.path))
                    .centerCrop()
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .into(ivIcon)
            } else {
                Glide.with(itemView).clear(ivIcon)
                ivIcon.clearColorFilter()
                ivIcon.setImageResource(android.R.drawable.ic_menu_edit)
            }

            itemView.setOnClickListener { onClick(item) }
            itemView.setOnLongClickListener {
                onLongClick(item)
                true
            }
        }
    }
}
