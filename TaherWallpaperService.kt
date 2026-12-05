package com.taher.wallpaper.engine

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.taher.wallpaper.TaherApp
import com.taher.wallpaper.data.MediaKind
import com.taher.wallpaper.data.ScaleMode
import com.taher.wallpaper.data.WallpaperSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Live wallpaper service. Renders one of:
 *  - a video through ExoPlayer, drawn straight onto the wallpaper Surface (hardware decoding);
 *  - an image or animated GIF through ImageDecoder, drawn on a Canvas at a capped frame rate;
 *  - a slideshow cycling through the images of a chosen collection.
 *
 * Everything is released whenever the wallpaper is not visible or its surface is destroyed.
 */
class TaherWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = TaherEngine()

    private inner class TaherEngine : Engine() {

        private val app: TaherApp get() = applicationContext as TaherApp
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        private val handler = Handler(Looper.getMainLooper())
        private val overlayPaint = Paint()

        private var holder: SurfaceHolder? = null
        private var isVisible = false
        private var settings = WallpaperSettings()
        private var session = 0

        private var player: ExoPlayer? = null
        private var content: Drawable? = null
        private var slides: List<Uri> = emptyList()
        private var slideIndex = 0

        private val frameRunnable = object : Runnable {
            override fun run() {
                drawFrame()
                if (isVisible && content is AnimatedImageDrawable) {
                    handler.postDelayed(this, frameDelayMs())
                }
            }
        }

        private val slideRunnable = Runnable {
            if (slides.isNotEmpty()) {
                slideIndex = (slideIndex + 1) % slides.size
                val s = session
                scope.launch { showSlide(s) }
            }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            holder = surfaceHolder
            setTouchEventsEnabled(false)
            scope.launch {
                app.settings.flow.distinctUntilChanged().collect { s ->
                    settings = s
                    if (isVisible) restart()
                }
            }
        }

        override fun onVisibilityChanged(visible: Boolean) {
            super.onVisibilityChanged(visible)
            isVisible = visible
            if (visible) restart() else stopPlayback()
        }

        override fun onSurfaceChanged(h: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(h, format, width, height)
            if (isVisible) restart()
        }

        override fun onSurfaceDestroyed(h: SurfaceHolder) {
            super.onSurfaceDestroyed(h)
            stopPlayback()
        }

        override fun onDestroy() {
            stopPlayback()
            scope.cancel()
            holder = null
            super.onDestroy()
        }

        private fun restart() {
            stopPlayback()
            if (!isVisible) return
            val s = ++session
            scope.launch {
                if (settings.slideshowCollectionId >= 0) startSlideshow(s) else startSingle(s)
            }
        }

        private suspend fun startSingle(s: Int) {
            val item = app.repository.byId(settings.activeId) ?: return
            if (s != session) return
            val uri = Uri.parse(item.uri)
            when (MediaKind.valueOf(item.kind)) {
                MediaKind.VIDEO -> startVideo(uri)
                MediaKind.GIF, MediaKind.IMAGE -> {
                    val d = withContext(Dispatchers.IO) { decode(uri) } ?: return
                    if (s != session) return
                    showDrawable(d)
                }
            }
        }

        private suspend fun startSlideshow(s: Int) {
            val items = app.repository.collectionItems(settings.slideshowCollectionId)
                .filter { it.kind != MediaKind.VIDEO.name }
            if (s != session || items.isEmpty()) return
            val uris = items.map { Uri.parse(it.uri) }
            slides = if (settings.randomize) uris.shuffled() else uris
            slideIndex = 0
            showSlide(s)
        }

        private suspend fun showSlide(s: Int) {
            if (slides.isEmpty()) return
            val d = withContext(Dispatchers.IO) { decode(slides[slideIndex]) }
            if (s != session) return
            if (d == null) {
                // Skip unreadable entries rather than stalling the slideshow.
                handler.postDelayed(slideRunnable, 0)
                return
            }
            showDrawable(d)
            handler.removeCallbacks(slideRunnable)
            if (slides.size > 1) {
                handler.postDelayed(slideRunnable, settings.slideshowIntervalSec * 1000L)
            }
        }

        /** Decodes a still or animated image, downsampled to roughly the surface size to save memory. */
        private fun decode(uri: Uri): Drawable? {
            val frame = holder?.surfaceFrame
            val targetW = frame?.width()?.takeIf { it > 0 } ?: 1080
            val targetH = frame?.height()?.takeIf { it > 0 } ?: 1920
            return try {
                ImageDecoder.decodeDrawable(ImageDecoder.createSource(contentResolver, uri)) { decoder, info, _ ->
                    val sample = max(1, min(info.size.width / targetW, info.size.height / targetH))
                    decoder.setTargetSampleSize(sample)
                }
            } catch (_: Exception) {
                null
            }
        }

        private fun showDrawable(d: Drawable) {
            handler.removeCallbacks(frameRunnable)
            (content as? AnimatedImageDrawable)?.stop()
            content = d
            if (d is AnimatedImageDrawable) {
                d.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                d.start()
                handler.post(frameRunnable)
            } else {
                drawFrame()
            }
        }

        private fun startVideo(uri: Uri) {
            val surface = holder?.surface?.takeIf { it.isValid } ?: return
            val p = ExoPlayer.Builder(this@TaherWallpaperService).build()
            p.setVideoSurface(surface)
            p.setVideoScalingMode(
                if (settings.scale == ScaleMode.FIT) C.VIDEO_SCALING_MODE_SCALE_TO_FIT
                else C.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING
            )
            p.setMediaItem(MediaItem.fromUri(uri))
            p.repeatMode = if (settings.loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            p.volume = if (settings.muted) 0f else 1f
            p.playbackParameters = PlaybackParameters(settings.speed)
            p.prepare()
            p.playWhenReady = !settings.batterySaver   // battery saver holds the first frame
            player = p
        }

        private fun stopPlayback() {
            handler.removeCallbacks(frameRunnable)
            handler.removeCallbacks(slideRunnable)
            player?.let {
                it.stop()
                it.clearVideoSurface()
                it.release()
            }
            player = null
            (content as? AnimatedImageDrawable)?.stop()
            content = null
            slides = emptyList()
        }

        private fun frameDelayMs(): Long = if (settings.batterySaver) 66L else 33L

        private fun drawFrame() {
            val h = holder ?: return
            val d = content ?: return
            if (!h.surface.isValid) return
            val canvas: Canvas = try {
                h.lockCanvas() ?: return
            } catch (_: Exception) {
                return
            }
            try {
                canvas.drawColor(Color.BLACK)
                val w = canvas.width
                val ht = canvas.height
                val iw = d.intrinsicWidth.coerceAtLeast(1)
                val ih = d.intrinsicHeight.coerceAtLeast(1)
                d.bounds = fitBounds(iw, ih, w, ht)
                d.draw(canvas)
                applyTone(canvas, w, ht)
            } finally {
                h.unlockCanvasAndPost(canvas)
            }
        }

        private fun fitBounds(iw: Int, ih: Int, w: Int, h: Int): Rect {
            val sx = w.toFloat() / iw
            val sy = h.toFloat() / ih
            val s = if (settings.scale == ScaleMode.FIT) min(sx, sy) else max(sx, sy)
            val dw = (iw * s).roundToInt()
            val dh = (ih * s).roundToInt()
            val left = (w - dw) / 2
            val top = (h - dh) / 2
            return Rect(left, top, left + dw, top + dh)
        }

        /** Brightness and dim applied as overlays (images and GIFs; video is left untouched). */
        private fun applyTone(canvas: Canvas, w: Int, h: Int) {
            val b = settings.brightness
            val dim = settings.dimPercent / 100f
            val darken = ((1f - b).coerceAtLeast(0f) + dim).coerceIn(0f, 1f)
            if (darken > 0f) {
                overlayPaint.color = Color.argb((darken * 255).toInt(), 0, 0, 0)
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), overlayPaint)
            }
            if (b > 1f) {
                val lighten = (b - 1f).coerceAtMost(0.5f)
                overlayPaint.color = Color.argb((lighten * 255).toInt(), 255, 255, 255)
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), overlayPaint)
            }
        }
    }
}
