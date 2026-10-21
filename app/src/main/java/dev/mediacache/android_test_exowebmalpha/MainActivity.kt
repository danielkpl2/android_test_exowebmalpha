package dev.mediacache.android_test_exowebmalpha

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.util.Log
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.decoder.vp9alpha.Vp9AlphaLibrary
import androidx.media3.decoder.vp9alpha.Vp9AlphaTextureView
import androidx.media3.decoder.vp9alpha.Vp9AlphaVideoRenderer
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.Renderer
import dev.mediacache.android_test_exowebmalpha.databinding.ActivityMainBinding

/**
 * Plays a transparent VP9 WebM with ExoPlayer over a checkerboard.
 *
 * ExoPlayer does what it does for any video: AssetDataSource reads the file, the fork's
 * MatroskaExtractor demuxes it and keeps the alpha BlockAdditionals, and the
 * decoder_vp9_alpha module's renderer decodes with FFmpeg's libvpx-vp9 into a
 * Vp9AlphaTextureView.
 */
@UnstableApi
class MainActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "Vp9AlphaTest"
        private const val VIDEO_URI = "asset:///test_webm.webm"
    }

    private lateinit var binding: ActivityMainBinding
    private lateinit var textureView: Vp9AlphaTextureView
    private lateinit var player: ExoPlayer
    private var resumeOnStart = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.checkerboard.background = CheckerboardDrawable()

        if (!Vp9AlphaLibrary.isAvailable()) {
            binding.statusText.text = "VP9 alpha library not available"
            return
        }
        Log.i(TAG, "FFmpeg ${Vp9AlphaLibrary.getFFmpegVersion()}, alpha: ${Vp9AlphaLibrary.supportsAlpha()}")

        textureView = Vp9AlphaTextureView(this)
        binding.playerContainer.addView(
            textureView,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        )

        lateinit var renderer: Vp9AlphaVideoRenderer
        player = ExoPlayer.Builder(this) { handler, videoListener, _, _, _ ->
            renderer = Vp9AlphaVideoRenderer(0, handler, videoListener, 10)
            arrayOf<Renderer>(renderer)
        }.build()
        player.createMessage(renderer)
            .setType(Renderer.MSG_SET_VIDEO_OUTPUT)
            .setPayload(textureView)
            .send()
        player.repeatMode = Player.REPEAT_MODE_ONE
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) = showStatus()
            override fun onIsPlayingChanged(isPlaying: Boolean) = showStatus()
            override fun onPlayerError(error: PlaybackException) {
                Log.e(TAG, "Playback failed", error)
                binding.statusText.text = "Error: ${error.errorCodeName}\n${error.cause?.message ?: ""}"
            }
        })
        player.setMediaItem(MediaItem.fromUri(VIDEO_URI))
        player.prepare()
        player.play()

        binding.btnPlay.setOnClickListener { player.play() }
        binding.btnPause.setOnClickListener { player.pause() }
        binding.btnStop.setOnClickListener { player.seekTo(0) }
    }

    private fun showStatus() {
        val state = when (player.playbackState) {
            Player.STATE_BUFFERING -> "Buffering"
            Player.STATE_READY -> if (player.isPlaying) "Playing" else "Paused"
            Player.STATE_ENDED -> "Ended"
            else -> "Idle"
        }
        val size = player.videoFormat?.let { "${it.width}x${it.height}, " } ?: ""
        binding.statusText.text =
            "$state\n${size}ExoPlayer + libvpx-vp9 (FFmpeg ${Vp9AlphaLibrary.getFFmpegVersion()})"
    }

    override fun onStart() {
        super.onStart()
        if (resumeOnStart) player.play()
        resumeOnStart = false
    }

    override fun onStop() {
        super.onStop()
        if (!::player.isInitialized) return
        resumeOnStart = player.playWhenReady
        player.pause()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::player.isInitialized) player.release()
        if (::textureView.isInitialized) textureView.release()
    }

    // Simple checkerboard drawable to show alpha transparency
    private class CheckerboardDrawable : Drawable() {
        private val lightPaint = Paint().apply { color = Color.parseColor("#CCCCCC") }
        private val darkPaint = Paint().apply { color = Color.parseColor("#999999") }
        private val tileSize = 32f

        override fun draw(canvas: Canvas) {
            val width = bounds.width()
            val height = bounds.height()

            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), lightPaint)

            var y = 0f
            var row = 0
            while (y < height) {
                var x = if (row % 2 == 0) 0f else tileSize
                while (x < width) {
                    canvas.drawRect(x, y, (x + tileSize).coerceAtMost(width.toFloat()),
                        (y + tileSize).coerceAtMost(height.toFloat()), darkPaint)
                    x += tileSize * 2
                }
                y += tileSize
                row++
            }
        }

        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = android.graphics.PixelFormat.OPAQUE
    }
}
