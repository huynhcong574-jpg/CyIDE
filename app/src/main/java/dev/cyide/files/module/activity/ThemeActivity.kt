package dev.cyide.files.module.activity

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dev.cyide.files.provider.ThemeManager
import dev.cyide.app.databinding.ActivityListViewerBinding

class ThemeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityListViewerBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityListViewerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.title = "Theme"
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.recyclerView.layoutManager = LinearLayoutManager(this)

        val options = listOf(
            "System Default" to ThemeManager.THEME_SYSTEM,
            "Light" to ThemeManager.THEME_LIGHT,
            "Dark" to ThemeManager.THEME_DARK,
            "Black (AMOLED)" to ThemeManager.THEME_BLACK
        )
        val current = ThemeManager.getTheme(this)

        binding.recyclerView.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
                val v = LayoutInflater.from(parent.context)
                    .inflate(android.R.layout.simple_list_item_2, parent, false)
                return object : RecyclerView.ViewHolder(v) {}
            }

            override fun getItemCount(): Int = options.size

            override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
                val (label, key) = options[position]
                holder.itemView.findViewById<TextView>(android.R.id.text1).text = label
                holder.itemView.findViewById<TextView>(android.R.id.text2).text =
                    if (key == current) "Active" else ""
                holder.itemView.setOnClickListener {
                    ThemeManager.setTheme(this@ThemeActivity, key)
                    recreate()
                }
            }
        }
    }
}
