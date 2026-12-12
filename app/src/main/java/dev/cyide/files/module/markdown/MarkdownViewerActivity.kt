package dev.cyide.files.module.markdown

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import dev.cyide.app.databinding.ActivityMarkdownViewerBinding
import io.noties.markwon.Markwon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MarkdownViewerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMarkdownViewerBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMarkdownViewerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val path = intent.getStringExtra(EXTRA_FILE_PATH) ?: run { finish(); return }
        val file = File(path)
        binding.toolbar.title = file.name
        binding.toolbar.setNavigationOnClickListener { finish() }

        val markwon = Markwon.create(this)
        lifecycleScope.launch {
            val content = withContext(Dispatchers.IO) {
                runCatching { file.readText() }.getOrDefault("Failed to read file.")
            }
            markwon.setMarkdown(binding.tvMarkdown, content)
        }
    }

    companion object {
        const val EXTRA_FILE_PATH = "extra_file_path"
    }
}
