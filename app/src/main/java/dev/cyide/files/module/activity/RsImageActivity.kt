package dev.cyide.files.module.activity

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import dev.cyide.app.databinding.ActivityImageViewerBinding
import java.io.File

class RsImageActivity : AppCompatActivity() {

    private lateinit var binding: ActivityImageViewerBinding
    private var currentRotation = 0f

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityImageViewerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val path = intent.getStringExtra(EXTRA_IMAGE_PATH) ?: run { finish(); return }
        val file = File(path)
        binding.toolbar.title = file.name
        binding.toolbar.setNavigationOnClickListener { finish() }

        Glide.with(this).load(file).into(binding.ivPreview)

        binding.btnRotate.setOnClickListener {
            currentRotation = (currentRotation + 90f) % 360f
            binding.ivPreview.rotation = currentRotation
        }

        binding.btnInfo.setOnClickListener {
            startActivity(
                Intent(this, DetailsActivity::class.java)
                    .putExtra(DetailsActivity.EXTRA_FILE_PATH, path)
            )
        }
    }

    companion object {
        const val EXTRA_IMAGE_PATH = "extra_image_path"
    }
}
