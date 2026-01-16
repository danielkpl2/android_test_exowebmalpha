package com.example.exowebmalphatest

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.util.Log
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.util.UnstableApi
import androidx.media3.decoder.vp9alpha.FfmpegVp9AlphaPlayer
import androidx.media3.decoder.vp9alpha.Vp9AlphaLibrary
import androidx.media3.decoder.vp9alpha.Vp9AlphaTextureView
import com.example.exowebmalphatest.databinding.ActivityMainBinding
import java.io.File
import java.io.FileOutputStream

/**
 * Test app for VP9 alpha video playback using FFmpeg demuxer.
 * 
 * This bypasses ExoPlayer's MediaSource/Extractor architecture to use FFmpeg's
 * demuxer directly, which properly extracts VP9 alpha data from WebM files.
 */
@UnstableApi
class MainActivity : AppCompatActivity() {
    
    companion object {
        private const val TAG = "Vp9AlphaTest"
    }
    
    private lateinit var binding: ActivityMainBinding
    private var player: FfmpegVp9AlphaPlayer? = null
    private var textureView: Vp9AlphaTextureView? = null
    private var videoFile: File? = null
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        // Set checkerboard background to show alpha
        binding.checkerboard.background = CheckerboardDrawable()
        
        // Check if library is available
        val available = Vp9AlphaLibrary.isAvailable()
        Log.i(TAG, "Vp9AlphaLibrary available: $available")
        if (available) {
            Log.i(TAG, "  FFmpeg: ${Vp9AlphaLibrary.getFFmpegVersion()}")
            Log.i(TAG, "  Supports alpha: ${Vp9AlphaLibrary.supportsAlpha()}")
        }
        binding.statusText.text = "VP9 Alpha Library: ${if (available) "✓ Available" else "✗ Not Available"}"
        
        // Copy test video from assets
        copyAssetToCache()
        
        // Setup buttons
        binding.btnPlay.setOnClickListener { play() }
        binding.btnPause.setOnClickListener { pause() }
        binding.btnStop.setOnClickListener { stop() }
        
        // Create texture view
        textureView = Vp9AlphaTextureView(this)
        val params = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        )
        binding.playerContainer.addView(textureView, params)
        
        // Create player
        createPlayer()
    }
    
    private fun copyAssetToCache() {
        try {
            val cacheFile = File(cacheDir, "test_webm.webm")
            if (!cacheFile.exists()) {
                assets.open("test_webm.webm").use { input ->
                    FileOutputStream(cacheFile).use { output ->
                        input.copyTo(output)
                    }
                }
                Log.i(TAG, "Copied test video to: ${cacheFile.absolutePath}")
            } else {
                Log.i(TAG, "Using existing cache: ${cacheFile.absolutePath}")
            }
            videoFile = cacheFile
        } catch (e: Exception) {
            Log.e(TAG, "Failed to copy asset: ${e.message}")
            binding.statusText.text = "Error: ${e.message}"
        }
    }
    
    private fun createPlayer() {
        try {
            player = FfmpegVp9AlphaPlayer().apply {
                setOutputView(textureView!!)
                setLooping(true)
                
                setListener(object : FfmpegVp9AlphaPlayer.Listener {
                    override fun onReady(width: Int, height: Int, frameRate: Double, hasAlpha: Boolean) {
                        Log.i(TAG, "Player ready: ${width}x${height} @ ${frameRate}fps, hasAlpha=$hasAlpha")
                        runOnUiThread {
                            binding.statusText.text = "Ready: ${width}x${height}, alpha=$hasAlpha"
                        }
                    }
                    
                    override fun onEnded() {
                        Log.i(TAG, "Playback ended")
                        runOnUiThread {
                            binding.statusText.text = "Playback ended"
                        }
                    }
                    
                    override fun onError(message: String) {
                        Log.e(TAG, "Player error: $message")
                        runOnUiThread {
                            binding.statusText.text = "Error: $message"
                        }
                    }
                })
            }
            
            Log.i(TAG, "FfmpegVp9AlphaPlayer created")
            binding.statusText.text = "Player ready - tap Play"
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create player: ${e.message}", e)
            binding.statusText.text = "Error: ${e.message}"
        }
    }
    
    private fun play() {
        val file = videoFile
        if (file == null || !file.exists()) {
            binding.statusText.text = "No video file"
            return
        }
        
        try {
            player?.let { p ->
                if (p.setFilePath(file.absolutePath)) {
                    p.start()
                    Log.i(TAG, "Playing: ${file.absolutePath}")
                    binding.statusText.text = "Playing..."
                } else {
                    binding.statusText.text = "Failed to load file"
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Play failed: ${e.message}", e)
            binding.statusText.text = "Play error: ${e.message}"
        }
    }
    
    private fun pause() {
        player?.pause()
        binding.statusText.text = "Paused"
    }
    
    private fun stop() {
        player?.pause()
        binding.statusText.text = "Stopped"
    }
    
    override fun onPause() {
        super.onPause()
        player?.pause()
    }
    
    override fun onDestroy() {
        super.onDestroy()
        player?.release()
        player = null
        textureView?.release()
        textureView = null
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
