package dev.cyide.files.editor

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import dev.cyide.app.databinding.ActivityTextEditorBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class TextEditorActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTextEditorBinding
    private lateinit var targetFile: File

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTextEditorBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val path = intent.getStringExtra(EXTRA_FILE_PATH) ?: run { finish(); return }
        targetFile = File(path)
        binding.toolbar.title = targetFile.name
        binding.toolbar.setNavigationOnClickListener { finish() }

        lifecycleScope.launch {
            val content = withContext(Dispatchers.IO) {
                runCatching { targetFile.readText() }.getOrDefault("")
            }
            binding.etEditor.setText(content)
        }

        binding.btnSave.setOnClickListener {
            val text = binding.etEditor.text.toString()
            lifecycleScope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching { targetFile.writeText(text); true }.getOrDefault(false)
                }
                Toast.makeText(
                    this@TextEditorActivity,
                    if (ok) "Saved ${targetFile.name}" else "Failed to save",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    companion object {
        const val EXTRA_FILE_PATH = "extra_file_path"
    }
}
