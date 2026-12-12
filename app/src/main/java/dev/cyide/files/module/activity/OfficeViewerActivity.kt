package dev.cyide.files.module.activity

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import dev.cyide.app.databinding.ActivityPdfViewerBinding
import java.io.File

class OfficeViewerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPdfViewerBinding
    private var pfd: ParcelFileDescriptor? = null
    private var renderer: PdfRenderer? = null
    private var currentPageIndex = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPdfViewerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val path = intent.getStringExtra(EXTRA_FILE_PATH) ?: run { finish(); return }
        val file = File(path)
        binding.toolbar.title = file.name
        binding.toolbar.setNavigationOnClickListener { finish() }

        runCatching {
            pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            renderer = PdfRenderer(pfd!!)
            renderPage(0)
        }.onFailure {
            Toast.makeText(this, "Unable to open PDF: ${it.message}", Toast.LENGTH_LONG).show()
            finish()
        }

        binding.btnPrevPage.setOnClickListener {
            if (currentPageIndex > 0) renderPage(currentPageIndex - 1)
        }
        binding.btnNextPage.setOnClickListener {
            val count = renderer?.pageCount ?: 0
            if (currentPageIndex < count - 1) renderPage(currentPageIndex + 1)
        }
    }

    private fun renderPage(index: Int) {
        val r = renderer ?: return
        if (index !in 0 until r.pageCount) return
        currentPageIndex = index
        r.openPage(index).use { page ->
            val scale = 2
            val bmp = Bitmap.createBitmap(page.width * scale, page.height * scale, Bitmap.Config.ARGB_8888)
            bmp.eraseColor(android.graphics.Color.WHITE)
            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            binding.ivPdfPage.setImageBitmap(bmp)
        }
        binding.tvPageInfo.text = "${index + 1} / ${r.pageCount}"
        binding.btnPrevPage.isEnabled = index > 0
        binding.btnNextPage.isEnabled = index < r.pageCount - 1
    }

    override fun onDestroy() {
        runCatching { renderer?.close() }
        runCatching { pfd?.close() }
        super.onDestroy()
    }

    companion object {
        const val EXTRA_FILE_PATH = "extra_file_path"
    }
}
