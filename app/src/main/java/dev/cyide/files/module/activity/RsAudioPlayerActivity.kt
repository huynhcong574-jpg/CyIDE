package dev.cyide.files.module.activity

import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.SeekBar
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import dev.cyide.app.databinding.ActivityAudioPlayerBinding
import java.io.File

class RsAudioPlayerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAudioPlayerBinding
    private var player: ExoPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private val progressUpdater = object : Runnable {
        override fun run() {
            val p = player ?: return
            val duration = p.duration.coerceAtLeast(0L)
            val pos = p.currentPosition.coerceAtLeast(0L)
            if (duration > 0) {
                binding.seekBar.max = duration.toInt()
                binding.seekBar.progress = pos.toInt()
            }
            binding.tvTime.text = "${formatMs(pos)} / ${formatMs(duration)}"
            handler.postDelayed(this, 500)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAudioPlayerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val path = intent.getStringExtra(EXTRA_AUDIO_PATH) ?: run { finish(); return }
        val file = File(path)
        binding.toolbar.title = "Audio Player"
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.tvTrackTitle.text = file.name

        val exo = ExoPlayer.Builder(this).build().also {
            it.setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
            it.prepare()
            it.playWhenReady = true
        }
        player = exo

        binding.btnPlayPause.setOnClickListener {
            if (exo.isPlaying) {
                exo.pause()
                binding.btnPlayPause.text = "Play"
            } else {
                exo.play()
                binding.btnPlayPause.text = "Pause"
            }
        }

        binding.seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) exo.seekTo(progress.toLong())
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        handler.post(progressUpdater)
    }

    override fun onDestroy() {
        handler.removeCallbacks(progressUpdater)
        player?.release()
        player = null
        super.onDestroy()
    }

    private fun formatMs(ms: Long): String {
        val totalSec = (ms / 1000).toInt()
        val min = totalSec / 60
        val sec = totalSec % 60
        return "%02d:%02d".format(min, sec)
    }

    companion object {
        const val EXTRA_AUDIO_PATH = "extra_audio_path"
    }
}
